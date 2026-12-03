using System.Net.Sockets;
using System.Text;
using System.Text.Json;
using RemotePad.Core.Networking;
using RemotePad.Core.Protocol;
using RemotePad.Core.Storage;
using RemotePad.Core.VirtualGamepad;
using Xunit;

namespace RemotePad.Core.Tests;

public sealed class ReceiverEngineTests
{
    [Fact]
    public async Task Pair_StreamUdpInput_And_WatchdogResetsToNeutralAfterSilence()
    {
        using var db = new ReceiverDatabase();
        using var backend = new SimulatedGamepadBackend();
        using var engine = new ReceiverEngine(db, backend);
        engine.Start(tcpPort: 0, udpPort: 0, discoveryPort: -1);

        using var tcp = new TcpClient();
        await tcp.ConnectAsync("127.0.0.1", engine.TcpPort);
        tcp.NoDelay = true;

        using var stream = tcp.GetStream();
        using var reader = new StreamReader(stream, Encoding.UTF8);
        using var writer = new StreamWriter(stream, new UTF8Encoding(false)) { AutoFlush = true };

        var pairJson = JsonSerializer.Serialize(new ControlRequest
        {
            Cmd = "pair",
            ClientId = "android-test-1",
            DeviceName = "Pixel 8",
            PairToken = engine.PairingPin,
            Transport = "wifi"
        });
        await writer.WriteLineAsync(pairJson);

        var respLine = await reader.ReadLineAsync();
        Assert.NotNull(respLine);
        var pairResp = JsonSerializer.Deserialize<ControlResponse>(respLine!);
        Assert.NotNull(pairResp);
        Assert.True(pairResp!.Ok);
        Assert.Equal(1, pairResp.PlayerSlot);
        Assert.False(string.IsNullOrEmpty(pairResp.SessionKey));

        using var udp = new UdpClient();
        var frame = new GamepadPacket(
            GamepadPacket.CurrentVersion,
            (byte)pairResp.PlayerSlot!.Value,
            Sequence: 1,
            TimestampMs: 100,
            Buttons: ButtonsMask.A | ButtonsMask.X,
            LeftStickX: 20000,
            LeftStickY: -15000,
            RightStickX: 0,
            RightStickY: 0,
            LeftTrigger: 50,
            RightTrigger: 220,
            GyroSteer: 0).Encode(pairResp.SessionKey!);

        await udp.SendAsync(frame, "127.0.0.1", pairResp.UdpPort!.Value);

        // Wait briefly for UDP processing
        GamepadPacket received = default;
        var deadline = DateTime.UtcNow.AddSeconds(2);
        while (DateTime.UtcNow < deadline)
        {
            if (backend.TryGetLastPacket(1, out received) && received.Sequence == 1 && received.Buttons != ButtonsMask.None)
                break;
            await Task.Delay(15);
        }

        Assert.Equal(ButtonsMask.A | ButtonsMask.X, received.Buttons);
        Assert.Equal((short)20000, received.LeftStickX);
        Assert.Equal((byte)220, received.RightTrigger);

        // Wait >250ms so watchdog neutralizes stuck inputs
        await Task.Delay(400);
        Assert.True(backend.TryGetLastPacket(1, out var afterSilence));
        Assert.Equal(ButtonsMask.None, afterSilence.Buttons);
        Assert.Equal((short)0, afterSilence.LeftStickX);
        Assert.Equal((byte)0, afterSilence.RightTrigger);
    }
}
