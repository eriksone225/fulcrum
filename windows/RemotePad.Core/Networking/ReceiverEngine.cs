using System.Collections.Concurrent;
using System.Diagnostics;
using System.Net;
using System.Net.NetworkInformation;
using System.Net.Sockets;
using System.Security.Cryptography;
using System.Text;
using System.Text.Json;
using RemotePad.Core.Protocol;
using RemotePad.Core.Storage;
using RemotePad.Core.VirtualGamepad;

namespace RemotePad.Core.Networking;

public sealed record SlotSnapshot(
    int Slot,
    bool IsOccupied,
    string SessionId,
    string DeviceName,
    string Transport,
    string EmulationMode,
    string Status,
    int PingMs,
    int PacketRateHz,
    GamepadPacket LastPacket);

public sealed class ReceiverEngine : IDisposable
{
    private sealed class ActiveSlotState
    {
        public required string SessionId { get; init; }
        public required string ClientId { get; init; }
        public required string DeviceName { get; set; }
        public required string Transport { get; set; }
        public required int Slot { get; init; }
        public required string SessionKey { get; init; }
        public required string EmulationMode { get; set; }
        public string Status { get; set; } = "connected";
        public uint LastSequence { get; set; }
        public bool HasReceivedFrame { get; set; }
        public bool IsNeutralized { get; set; }
        public GamepadPacket LastPacket { get; set; }
        public long LastInputTimestamp { get; set; } = Stopwatch.GetTimestamp();
        public long LastHeartbeatTimestamp { get; set; } = Stopwatch.GetTimestamp();
        public int PingMs { get; set; }
        public int FramesInWindow { get; set; }
        public int PacketRateHz { get; set; }
        public StreamWriter? ControlWriter { get; set; }
        public readonly object WriteLock = new();
    }

    private readonly ReceiverDatabase _db;
    private IVirtualGamepadBackend _backend;
    private readonly object _backendLock = new();
    private readonly ConcurrentDictionary<int, ActiveSlotState> _slots = new();
    private readonly string _hostId = Environment.MachineName + "-" + RandomNumberGenerator.GetHexString(6);

    private UdpClient? _discoveryUdp;
    private TcpListener? _tcpListener;
    private UdpClient? _inputUdp;
    private CancellationTokenSource? _cts;
    private long _lastRateCheckTs = Stopwatch.GetTimestamp();

    public string HostName { get; } = Environment.MachineName;
    public string PairingPin { get; private set; } = GeneratePin();
    public int DiscoveryPort { get; private set; }
    public int TcpPort { get; private set; }
    public int UdpPort { get; private set; }
    public string DefaultEmulationMode { get; set; } = "xbox360";
    public bool RequirePinForPair { get; set; } = true;
    public bool IsRunning => _cts is { IsCancellationRequested: false };
    public IVirtualGamepadBackend Backend => _backend;

    public event Action<IReadOnlyList<SlotSnapshot>>? SlotsChanged;
    public event Action<string>? EngineError;

    public ReceiverEngine(ReceiverDatabase db, IVirtualGamepadBackend backend)
    {
        _db = db;
        _backend = backend;
        _backend.RumbleReceived += OnBackendRumble;
    }

    public static string GeneratePin() =>
        RandomNumberGenerator.GetInt32(100000, 999999).ToString();

    public void RegeneratePin() => PairingPin = GeneratePin();

    public void SwapBackend(IVirtualGamepadBackend newBackend)
    {
        lock (_backendLock)
        {
            if (ReferenceEquals(_backend, newBackend)) return;
            var old = _backend;
            old.RumbleReceived -= OnBackendRumble;
            foreach (var st in _slots.Values)
            {
                try { old.UnplugSlot(st.Slot); } catch { /* ignore */ }
            }
            _backend = newBackend;
            _backend.RumbleReceived += OnBackendRumble;
            foreach (var st in _slots.Values)
            {
                _backend.PlugSlot(st.Slot, st.EmulationMode);
            }
        }
    }

    public void Start(int tcpPort = 47901, int udpPort = 47902, int discoveryPort = 47900)
    {
        Stop();
        _cts = new CancellationTokenSource();
        var ct = _cts.Token;

        _tcpListener = new TcpListener(IPAddress.Any, tcpPort);
        _tcpListener.Start();
        TcpPort = ((IPEndPoint)_tcpListener.LocalEndpoint).Port;

        _inputUdp = new UdpClient(udpPort);
        UdpPort = ((IPEndPoint)_inputUdp.Client.LocalEndPoint!).Port;

        if (discoveryPort >= 0)
        {
            try
            {
                _discoveryUdp = new UdpClient(discoveryPort) { EnableBroadcast = true };
                DiscoveryPort = ((IPEndPoint)_discoveryUdp.Client.LocalEndPoint!).Port;
                _ = Task.Run(() => RunDiscoveryLoopAsync(ct), ct);
            }
            catch (Exception ex)
            {
                EngineError?.Invoke($"Discovery UDP port {discoveryPort} unavailable: {ex.Message}");
            }
        }

        _ = Task.Run(() => RunTcpAcceptLoopAsync(ct), ct);
        _ = Task.Run(() => RunUdpInputLoopAsync(ct), ct);
        _ = Task.Run(() => RunWatchdogLoopAsync(ct), ct);
        NotifySlotsChanged();
    }

    public void Stop()
    {
        try { _cts?.Cancel(); } catch { /* ignore */ }
        try { _discoveryUdp?.Close(); } catch { /* ignore */ }
        try { _tcpListener?.Stop(); } catch { /* ignore */ }
        try { _inputUdp?.Close(); } catch { /* ignore */ }

        foreach (var slot in _slots.Keys.ToArray())
            DisconnectSlot(slot, "receiver_stopped");

        _discoveryUdp = null;
        _tcpListener = null;
        _inputUdp = null;
        _cts?.Dispose();
        _cts = null;
    }

    public IReadOnlyList<SlotSnapshot> GetSlotSnapshots()
    {
        var list = new List<SlotSnapshot>(4);
        for (int s = 1; s <= 4; s++)
        {
            if (_slots.TryGetValue(s, out var st))
            {
                list.Add(new SlotSnapshot(
                    s, true, st.SessionId, st.DeviceName, st.Transport,
                    st.EmulationMode, st.Status, st.PingMs, st.PacketRateHz, st.LastPacket));
            }
            else
            {
                list.Add(new SlotSnapshot(
                    s, false, "", "", "", DefaultEmulationMode, "empty", 0, 0, GamepadPacket.Neutral((byte)s)));
            }
        }
        return list;
    }

    public void DisconnectSlot(int slot, string reason = "host_disconnected")
    {
        if (_slots.TryRemove(slot, out var state))
        {
            SendOutboundEvent(state, new OutboundEvent { Event = "slot_revoked", Reason = reason });
            try { state.ControlWriter?.Dispose(); } catch { /* ignore */ }
            _backend.SubmitInput(slot, GamepadPacket.Neutral((byte)slot));
            _backend.UnplugSlot(slot);
            _db.CloseSession(state.SessionId);
            NotifySlotsChanged();
        }
    }

    private async Task RunDiscoveryLoopAsync(CancellationToken ct)
    {
        while (!ct.IsCancellationRequested && _discoveryUdp is { } udp)
        {
            try
            {
                var result = await udp.ReceiveAsync(ct);
                var req = JsonSerializer.Deserialize<DiscoverRequest>(result.Buffer);
                if (req?.Type != "DISCOVER_REQ") continue;

                var resp = new DiscoverResponse
                {
                    HostId = _hostId,
                    Name = HostName,
                    TcpPort = TcpPort,
                    UdpPort = UdpPort,
                    FreeSlots = Math.Max(0, 4 - _slots.Count),
                    SupportsXInput = true,
                    SupportsDs4 = true
                };
                var bytes = JsonSerializer.SerializeToUtf8Bytes(resp);
                await udp.SendAsync(bytes, result.RemoteEndPoint, ct);
            }
            catch (OperationCanceledException) { break; }
            catch { /* ignore malformed discovery probes */ }
        }
    }

    private async Task RunTcpAcceptLoopAsync(CancellationToken ct)
    {
        while (!ct.IsCancellationRequested && _tcpListener is { } listener)
        {
            try
            {
                var client = await listener.AcceptTcpClientAsync(ct);
                client.NoDelay = true;
                _ = Task.Run(() => HandleTcpClientAsync(client, ct), ct);
            }
            catch (OperationCanceledException) { break; }
            catch (ObjectDisposedException) { break; }
            catch (Exception ex) { EngineError?.Invoke(ex.Message); }
        }
    }

    private async Task HandleTcpClientAsync(TcpClient client, CancellationToken ct)
    {
        using var _ = client;
        using var stream = client.GetStream();
        using var reader = new StreamReader(stream, Encoding.UTF8);
        var writer = new StreamWriter(stream, new UTF8Encoding(false)) { AutoFlush = true };

        ActiveSlotState? boundSlot = null;
        try
        {
            while (!ct.IsCancellationRequested)
            {
                var line = await reader.ReadLineAsync(ct);
                if (line is null) break;

                ControlRequest? req;
                try { req = JsonSerializer.Deserialize<ControlRequest>(line); }
                catch { continue; }
                if (req is null) continue;

                ControlResponse resp = req.Cmd switch
                {
                    "pair" => HandlePair(req, writer, out boundSlot),
                    "heartbeat" => HandleHeartbeat(req),
                    "session_config" => HandleSessionConfig(req),
                    "disconnect" => HandleDisconnect(req),
                    "input_frame" => HandleTcpInputFrame(req),
                    _ => new ControlResponse { Ok = false, Error = "unknown_cmd" }
                };

                if (req.Cmd != "input_frame")
                {
                    var json = JsonSerializer.Serialize(resp);
                    var writeLock = boundSlot?.WriteLock ?? new object();
                    lock (writeLock) { writer.WriteLine(json); }
                }

                if (req.Cmd == "disconnect" && resp.Ok)
                    break;
            }
        }
        catch (OperationCanceledException) { /* shutdown */ }
        catch { /* client dropped; watchdog cleans up after 10s */ }
        finally
        {
            if (boundSlot is not null && ReferenceEquals(boundSlot.ControlWriter, writer))
                boundSlot.ControlWriter = null;
        }
    }

    private ControlResponse HandlePair(ControlRequest req, StreamWriter writer, out ActiveSlotState? boundSlot)
    {
        boundSlot = null;
        var clientId = string.IsNullOrWhiteSpace(req.ClientId) ? Guid.NewGuid().ToString("N") : req.ClientId.Trim();
        var deviceName = string.IsNullOrWhiteSpace(req.DeviceName) ? "Android Device" : req.DeviceName.Trim();
        var transport = req.Transport == "usb" ? "usb" : "wifi";

        if (RequirePinForPair && !string.Equals(req.PairToken?.Trim(), PairingPin, StringComparison.Ordinal))
        {
            return new ControlResponse { Ok = false, Error = "invalid_pair_token" };
        }

        ActiveSessionRecord session;
        try
        {
            session = _db.CreateOrReuseSession(clientId, deviceName, transport, req.PreferredSlot, DefaultEmulationMode);
        }
        catch (Exception ex)
        {
            return new ControlResponse { Ok = false, Error = ex.Message };
        }

        if (_slots.TryGetValue(session.PlayerSlot, out var existing) && existing.SessionId == session.SessionId)
        {
            existing.DeviceName = deviceName;
            existing.Transport = transport;
            existing.Status = "connected";
            existing.LastHeartbeatTimestamp = Stopwatch.GetTimestamp();
            existing.ControlWriter = writer;
            boundSlot = existing;
            NotifySlotsChanged();
            return new ControlResponse
            {
                Ok = true,
                SessionId = existing.SessionId,
                PlayerSlot = existing.Slot,
                UdpPort = UdpPort,
                SessionKey = existing.SessionKey,
                EmulationMode = existing.EmulationMode
            };
        }

        var sessionKey = RandomNumberGenerator.GetHexString(32);
        var state = new ActiveSlotState
        {
            SessionId = session.SessionId,
            ClientId = clientId,
            DeviceName = deviceName,
            Transport = transport,
            Slot = session.PlayerSlot,
            SessionKey = sessionKey,
            EmulationMode = session.EmulationMode,
            LastPacket = GamepadPacket.Neutral((byte)session.PlayerSlot),
            ControlWriter = writer
        };

        _slots[session.PlayerSlot] = state;
        _backend.PlugSlot(session.PlayerSlot, session.EmulationMode);
        boundSlot = state;
        NotifySlotsChanged();

        return new ControlResponse
        {
            Ok = true,
            SessionId = state.SessionId,
            PlayerSlot = state.Slot,
            UdpPort = UdpPort,
            SessionKey = state.SessionKey,
            EmulationMode = state.EmulationMode
        };
    }

    private ControlResponse HandleHeartbeat(ControlRequest req)
    {
        var state = FindBySessionId(req.SessionId);
        if (state is null)
            return new ControlResponse { Ok = false, Error = "session_not_found" };

        state.LastHeartbeatTimestamp = Stopwatch.GetTimestamp();
        if (state.Status != "connected")
        {
            state.Status = "connected";
            NotifySlotsChanged();
        }

        if (req.PingMs is { } reportedPing)
        {
            state.PingMs = Math.Clamp(reportedPing, 0, 999);
        }
        else if (req.ClientTsMs is { } cts)
        {
            var nowMs = DateTimeOffset.UtcNow.ToUnixTimeMilliseconds();
            var diff = Math.Abs(nowMs - cts);
            if (diff < 2000) state.PingMs = (int)diff;
        }

        return new ControlResponse
        {
            Ok = true,
            ServerTsMs = req.ClientTsMs ?? DateTimeOffset.UtcNow.ToUnixTimeMilliseconds(),
            PlayerSlot = state.Slot,
            Status = state.Status
        };
    }

    private ControlResponse HandleSessionConfig(ControlRequest req)
    {
        var state = FindBySessionId(req.SessionId);
        if (state is null)
            return new ControlResponse { Ok = false, Error = "session_not_found" };

        if (req.EmulationMode is "xbox360" or "ds4" && req.EmulationMode != state.EmulationMode)
        {
            state.EmulationMode = req.EmulationMode;
            _backend.PlugSlot(state.Slot, state.EmulationMode);
            _db.UpdateSessionStats(state.SessionId, state.Status, state.PingMs, state.PacketRateHz, state.EmulationMode);
            NotifySlotsChanged();
        }
        return new ControlResponse { Ok = true, PlayerSlot = state.Slot };
    }

    private ControlResponse HandleDisconnect(ControlRequest req)
    {
        var state = FindBySessionId(req.SessionId);
        if (state is null)
            return new ControlResponse { Ok = false, Error = "session_not_found" };

        DisconnectSlot(state.Slot, req.Reason ?? "client_disconnect");
        return new ControlResponse { Ok = true };
    }

    private ControlResponse HandleTcpInputFrame(ControlRequest req)
    {
        if (string.IsNullOrEmpty(req.FrameB64))
            return new ControlResponse { Ok = false };
        try
        {
            var bytes = Convert.FromBase64String(req.FrameB64);
            ProcessRawFrame(bytes);
            return new ControlResponse { Ok = true };
        }
        catch
        {
            return new ControlResponse { Ok = false };
        }
    }

    private async Task RunUdpInputLoopAsync(CancellationToken ct)
    {
        while (!ct.IsCancellationRequested && _inputUdp is { } udp)
        {
            try
            {
                var result = await udp.ReceiveAsync(ct);
                ProcessRawFrame(result.Buffer);
            }
            catch (OperationCanceledException) { break; }
            catch (ObjectDisposedException) { break; }
            catch { /* ignore malformed UDP packet */ }
        }
    }

    private void ProcessRawFrame(ReadOnlySpan<byte> raw)
    {
        if (!GamepadPacket.TryDecode(raw, slot => _slots.TryGetValue(slot, out var s) ? s.SessionKey : null, out var packet))
            return;

        if (!_slots.TryGetValue(packet.PlayerSlot, out var state))
            return;

        if (state.HasReceivedFrame && !GamepadPacket.IsNewerSequence(packet.Sequence, state.LastSequence))
            return;

        state.HasReceivedFrame = true;
        state.LastSequence = packet.Sequence;
        state.LastPacket = packet;
        state.LastInputTimestamp = Stopwatch.GetTimestamp();
        state.LastHeartbeatTimestamp = state.LastInputTimestamp;
        state.IsNeutralized = false;
        state.FramesInWindow++;
        if (state.Status != "connected") state.Status = "connected";

        _backend.SubmitInput(state.Slot, packet);
    }

    private async Task RunWatchdogLoopAsync(CancellationToken ct)
    {
        while (!ct.IsCancellationRequested)
        {
            try
            {
                await Task.Delay(50, ct);
                var now = Stopwatch.GetTimestamp();
                var rateElapsedSec = (now - _lastRateCheckTs) / (double)Stopwatch.Frequency;
                bool updateRates = rateElapsedSec >= 1.0;
                if (updateRates) _lastRateCheckTs = now;

                bool changed = false;
                foreach (var kv in _slots.ToArray())
                {
                    var st = kv.Value;
                    var inputSilenceMs = (now - st.LastInputTimestamp) * 1000.0 / Stopwatch.Frequency;
                    var hbSilenceMs = (now - st.LastHeartbeatTimestamp) * 1000.0 / Stopwatch.Frequency;

                    if (inputSilenceMs > 250 && !st.IsNeutralized && st.HasReceivedFrame)
                    {
                        var neutral = GamepadPacket.Neutral((byte)st.Slot, st.LastSequence);
                        st.LastPacket = neutral;
                        st.IsNeutralized = true;
                        _backend.SubmitInput(st.Slot, neutral);
                        changed = true;
                    }

                    if (hbSilenceMs > 10000)
                    {
                        DisconnectSlot(st.Slot, "heartbeat_timeout");
                        changed = true;
                        continue;
                    }

                    if (hbSilenceMs > 3000 && st.Status == "connected")
                    {
                        st.Status = "reconnecting";
                        changed = true;
                    }

                    if (updateRates)
                    {
                        st.PacketRateHz = (int)Math.Round(st.FramesInWindow / rateElapsedSec);
                        st.FramesInWindow = 0;
                        _db.UpdateSessionStats(st.SessionId, st.Status, st.PingMs, st.PacketRateHz);
                        changed = true;
                    }
                }

                if (changed) NotifySlotsChanged();
            }
            catch (OperationCanceledException) { break; }
        }
    }

    private void OnBackendRumble(RumbleFeedbackEventArgs e)
    {
        if (_slots.TryGetValue(e.Slot, out var st))
        {
            SendOutboundEvent(st, new OutboundEvent
            {
                Event = "rumble",
                LargeMotor = e.LargeMotor,
                SmallMotor = e.SmallMotor,
                DurationMs = 150
            });
        }
    }

    private static void SendOutboundEvent(ActiveSlotState state, OutboundEvent evt)
    {
        if (state.ControlWriter is not { } writer) return;
        try
        {
            var json = JsonSerializer.Serialize(evt);
            lock (state.WriteLock) { writer.WriteLine(json); }
        }
        catch { /* ignore closed pipe */ }
    }

    private ActiveSlotState? FindBySessionId(string? sessionId)
    {
        if (string.IsNullOrEmpty(sessionId)) return null;
        return _slots.Values.FirstOrDefault(s => s.SessionId == sessionId);
    }

    private void NotifySlotsChanged() => SlotsChanged?.Invoke(GetSlotSnapshots());

    public static string GetPrimaryLanIpv4()
    {
        foreach (var ni in NetworkInterface.GetAllNetworkInterfaces())
        {
            if (ni.OperationalStatus != OperationalStatus.Up) continue;
            if (ni.NetworkInterfaceType == NetworkInterfaceType.Loopback) continue;
            foreach (var ua in ni.GetIPProperties().UnicastAddresses)
            {
                if (ua.Address.AddressFamily == AddressFamily.InterNetwork && !IPAddress.IsLoopback(ua.Address))
                    return ua.Address.ToString();
            }
        }
        return "127.0.0.1";
    }

    public void Dispose()
    {
        _backend.RumbleReceived -= OnBackendRumble;
        Stop();
    }
}
