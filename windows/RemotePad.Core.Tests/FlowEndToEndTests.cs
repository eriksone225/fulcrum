using System.Net;
using System.Net.Sockets;
using System.Text;
using System.Text.Json;
using RemotePad.Core.Networking;
using RemotePad.Core.Protocol;
using RemotePad.Core.Storage;
using RemotePad.Core.VirtualGamepad;
using Xunit;

namespace RemotePad.Core.Tests;

public sealed class FlowEndToEndTests
{
    private static async Task<(TcpClient Tcp, StreamReader Reader, StreamWriter Writer, ControlResponse PairResp)> PairClientAsync(
        int tcpPort, string clientId, string deviceName, string pin, string transport = "wifi")
    {
        var tcp = new TcpClient();
        await tcp.ConnectAsync("127.0.0.1", tcpPort);
        tcp.NoDelay = true;
        var stream = tcp.GetStream();
        var reader = new StreamReader(stream, Encoding.UTF8);
        var writer = new StreamWriter(stream, new UTF8Encoding(false)) { AutoFlush = true };

        var req = JsonSerializer.Serialize(new ControlRequest
        {
            Cmd = "pair",
            ClientId = clientId,
            DeviceName = deviceName,
            PairToken = pin,
            Transport = transport
        });
        await writer.WriteLineAsync(req);
        var line = await reader.ReadLineAsync();
        Assert.NotNull(line);
        var resp = JsonSerializer.Deserialize<ControlResponse>(line!)!;
        return (tcp, reader, writer, resp);
    }

    [Fact]
    public async Task F01_SwapBackend_ReplugsActiveSlotsAndForwardsInputAndRumble()
    {
        using var db = new ReceiverDatabase();
        using var oldBackend = new SimulatedGamepadBackend();
        using var newBackend = new SimulatedGamepadBackend();
        using var engine = new ReceiverEngine(db, oldBackend);
        engine.Start(tcpPort: 0, udpPort: 0, discoveryPort: -1);

        var (tcp, reader, _, pair) = await PairClientAsync(engine.TcpPort, "dev-1", "Pixel 8", engine.PairingPin);
        using var _ = tcp;
        Assert.True(pair.Ok);

        engine.SwapBackend(newBackend);

        using var udp = new UdpClient();
        var frame = new GamepadPacket(
            GamepadPacket.CurrentVersion, (byte)pair.PlayerSlot!.Value, 1, 50,
            ButtonsMask.Y, 0, 0, 0, 0, 0, 0, 0).Encode(pair.SessionKey!);
        await udp.SendAsync(frame, "127.0.0.1", pair.UdpPort!.Value);

        GamepadPacket got = default;
        var deadline = DateTime.UtcNow.AddSeconds(2);
        while (DateTime.UtcNow < deadline)
        {
            if (newBackend.TryGetLastPacket(1, out got) && got.Buttons == ButtonsMask.Y) break;
            await Task.Delay(15);
        }
        Assert.Equal(ButtonsMask.Y, got.Buttons);

        newBackend.TriggerTestRumble(1, 200, 120);
        var eventLine = await reader.ReadLineAsync();
        Assert.NotNull(eventLine);
        var evt = JsonSerializer.Deserialize<OutboundEvent>(eventLine!)!;
        Assert.Equal("rumble", evt.Event);
        Assert.Equal((byte)200, evt.LargeMotor);
        Assert.Equal((byte)120, evt.SmallMotor);
    }

    [Fact]
    public async Task F02_LanDiscovery_And_WrongPinRejection()
    {
        using var db = new ReceiverDatabase();
        using var backend = new SimulatedGamepadBackend();
        using var engine = new ReceiverEngine(db, backend);
        engine.Start(tcpPort: 0, udpPort: 0, discoveryPort: 0);

        using var udp = new UdpClient();
        udp.Client.ReceiveTimeout = 2000;
        var reqBytes = JsonSerializer.SerializeToUtf8Bytes(new DiscoverRequest { ClientId = "c1" });
        await udp.SendAsync(reqBytes, new IPEndPoint(IPAddress.Loopback, engine.DiscoveryPort));
        var res = await udp.ReceiveAsync();
        var disc = JsonSerializer.Deserialize<DiscoverResponse>(res.Buffer)!;
        Assert.Equal("DISCOVER_RES", disc.Type);
        Assert.Equal(engine.TcpPort, disc.TcpPort);
        Assert.Equal(4, disc.FreeSlots);

        var (tcp, _, _, wrong) = await PairClientAsync(engine.TcpPort, "c1", "Phone", "000000");
        using var _ = tcp;
        Assert.False(wrong.Ok);
        Assert.Equal("invalid_pair_token", wrong.Error);
    }

    [Fact]
    public async Task F03_UsbTcpFallbackInput_And_F04_GyroAndSessionConfig()
    {
        using var db = new ReceiverDatabase();
        using var backend = new SimulatedGamepadBackend();
        using var engine = new ReceiverEngine(db, backend);
        engine.Start(tcpPort: 0, udpPort: 0, discoveryPort: -1);

        var (tcp, reader, writer, pair) = await PairClientAsync(engine.TcpPort, "usb-dev", "Pixel 8", engine.PairingPin, "usb");
        using var _ = tcp;
        Assert.True(pair.Ok);

        // Send gyro steer + RT over TCP /input/frame (USB bridge path)
        var raw = new GamepadPacket(
            GamepadPacket.CurrentVersion, (byte)pair.PlayerSlot!.Value, 5, 100,
            ButtonsMask.Rb, 0, 0, 0, 0, 0, 240, -16384).Encode(pair.SessionKey!);
        await writer.WriteLineAsync(JsonSerializer.Serialize(new ControlRequest
        {
            Cmd = "input_frame",
            FrameB64 = Convert.ToBase64String(raw)
        }));

        GamepadPacket got = default;
        var deadline = DateTime.UtcNow.AddSeconds(2);
        while (DateTime.UtcNow < deadline)
        {
            if (backend.TryGetLastPacket(1, out got) && got.Sequence == 5) break;
            await Task.Delay(15);
        }
        Assert.Equal((short)-16384, got.GyroSteer);
        Assert.Equal((byte)240, got.RightTrigger);

        // Switch emulation mode to ds4
        await writer.WriteLineAsync(JsonSerializer.Serialize(new ControlRequest
        {
            Cmd = "session_config",
            SessionId = pair.SessionId,
            EmulationMode = "ds4"
        }));
        var cfgLine = await reader.ReadLineAsync();
        var cfgResp = JsonSerializer.Deserialize<ControlResponse>(cfgLine!)!;
        Assert.True(cfgResp.Ok);
        Assert.Equal("ds4", engine.GetSlotSnapshots()[0].EmulationMode);
    }

    [Fact]
    public async Task F07_Heartbeat_UsesReportedPingMs_IgnoringClockSkew()
    {
        using var db = new ReceiverDatabase();
        using var backend = new SimulatedGamepadBackend();
        using var engine = new ReceiverEngine(db, backend);
        engine.Start(tcpPort: 0, udpPort: 0, discoveryPort: -1);

        var (tcp, reader, writer, pair) = await PairClientAsync(engine.TcpPort, "skew-dev", "Phone", engine.PairingPin);
        using var _ = tcp;

        var skewedTs = DateTimeOffset.UtcNow.AddSeconds(-60).ToUnixTimeMilliseconds();
        await writer.WriteLineAsync(JsonSerializer.Serialize(new ControlRequest
        {
            Cmd = "heartbeat",
            SessionId = pair.SessionId,
            ClientTsMs = skewedTs,
            PingMs = 11
        }));

        var line = await reader.ReadLineAsync();
        var hb = JsonSerializer.Deserialize<ControlResponse>(line!)!;
        Assert.True(hb.Ok);
        Assert.Equal(11, engine.GetSlotSnapshots()[0].PingMs);
    }

    [Fact]
    public async Task F08_FourPlayerSlots_Isolation_And_FifthRejected()
    {
        using var db = new ReceiverDatabase();
        using var backend = new SimulatedGamepadBackend();
        using var engine = new ReceiverEngine(db, backend);
        engine.Start(tcpPort: 0, udpPort: 0, discoveryPort: -1);

        var p1 = await PairClientAsync(engine.TcpPort, "d1", "P1", engine.PairingPin);
        var p2 = await PairClientAsync(engine.TcpPort, "d2", "P2", engine.PairingPin);
        var p3 = await PairClientAsync(engine.TcpPort, "d3", "P3", engine.PairingPin);
        var p4 = await PairClientAsync(engine.TcpPort, "d4", "P4", engine.PairingPin);
        using var _1 = p1.Tcp; using var _2 = p2.Tcp; using var _3 = p3.Tcp; using var _4 = p4.Tcp;

        Assert.Equal(1, p1.PairResp.PlayerSlot);
        Assert.Equal(2, p2.PairResp.PlayerSlot);
        Assert.Equal(3, p3.PairResp.PlayerSlot);
        Assert.Equal(4, p4.PairResp.PlayerSlot);

        var p5 = await PairClientAsync(engine.TcpPort, "d5", "P5", engine.PairingPin);
        using var _5 = p5.Tcp;
        Assert.False(p5.PairResp.Ok);

        // Disconnect slot 2; new phone claims slot 2 while 1, 3, 4 remain occupied
        engine.DisconnectSlot(2);
        var p6 = await PairClientAsync(engine.TcpPort, "d6", "P6", engine.PairingPin);
        using var _6 = p6.Tcp;
        Assert.True(p6.PairResp.Ok);
        Assert.Equal(2, p6.PairResp.PlayerSlot);
    }
}
