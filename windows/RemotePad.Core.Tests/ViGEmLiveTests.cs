using System.Net.Sockets;
using System.Text;
using System.Text.Json;
using RemotePad.Core.Networking;
using RemotePad.Core.Protocol;
using RemotePad.Core.Storage;
using RemotePad.Core.VirtualGamepad;
using Xunit;

namespace RemotePad.Core.Tests;

public sealed class ViGEmLiveTests
{
    [Fact]
    public async Task LiveViGEmBus_PlugsVirtualXbox360_ReceivesUdpFrame_AndUnplugsCleanly()
    {
        using var backend = new ViGEmGamepadBackend();
        Assert.True(backend.IsDriverAvailable, backend.DriverStatusText);

        using var db = new ReceiverDatabase();
        using var engine = new ReceiverEngine(db, backend);
        engine.Start(tcpPort: 0, udpPort: 0, discoveryPort: -1);

        using var tcp = new TcpClient();
        await tcp.ConnectAsync("127.0.0.1", engine.TcpPort);
        tcp.NoDelay = true;

        using var stream = tcp.GetStream();
        using var reader = new StreamReader(stream, Encoding.UTF8);
        using var writer = new StreamWriter(stream, new UTF8Encoding(false)) { AutoFlush = true };

        await writer.WriteLineAsync(JsonSerializer.Serialize(new ControlRequest
        {
            Cmd = "pair",
            ClientId = "live-vigem-test",
            DeviceName = "PC ViGEm Verification",
            PairToken = engine.PairingPin,
            Transport = "wifi"
        }));

        var pairLine = await reader.ReadLineAsync();
        Assert.NotNull(pairLine);
        var pairResp = JsonSerializer.Deserialize<ControlResponse>(pairLine!)!;
        Assert.True(pairResp.Ok);
        Assert.Equal(1, pairResp.PlayerSlot);

        using var udp = new UdpClient();
        var frame = new GamepadPacket(
            GamepadPacket.CurrentVersion,
            (byte)pairResp.PlayerSlot!.Value,
            Sequence: 1,
            TimestampMs: 100,
            Buttons: ButtonsMask.A | ButtonsMask.DpadUp,
            LeftStickX: 16000,
            LeftStickY: 0,
            RightStickX: 0,
            RightStickY: 0,
            LeftTrigger: 0,
            RightTrigger: 200,
            GyroSteer: 0).Encode(pairResp.SessionKey!);

        await udp.SendAsync(frame, "127.0.0.1", pairResp.UdpPort!.Value);
        await Task.Delay(150);

        var slots = engine.GetSlotSnapshots();
        Assert.True(slots[0].IsOccupied);
        Assert.Equal(ButtonsMask.A | ButtonsMask.DpadUp, slots[0].LastPacket.Buttons);
        Assert.Equal((short)16000, slots[0].LastPacket.LeftStickX);

        engine.DisconnectSlot(1, "test_complete");
        Assert.False(engine.GetSlotSnapshots()[0].IsOccupied);
    }
}
