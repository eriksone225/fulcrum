using RemotePad.Core.Protocol;
using Xunit;

namespace RemotePad.Core.Tests;

public sealed class GamepadPacketTests
{
    [Fact]
    public void EncodeDecode_RoundTrip_And_DeterministicVector()
    {
        var key = "test-session-key";
        var packet = new GamepadPacket(
            Version: GamepadPacket.CurrentVersion,
            PlayerSlot: 1,
            Sequence: 42,
            TimestampMs: 123456,
            Buttons: ButtonsMask.A | ButtonsMask.Rb | ButtonsMask.DpadUp,
            LeftStickX: 16384,
            LeftStickY: -8192,
            RightStickX: -32767,
            RightStickY: 32767,
            LeftTrigger: 128,
            RightTrigger: 255,
            GyroSteer: -4096);

        var bytes = packet.Encode(key);
        Assert.Equal(32, bytes.Length);
        Assert.Equal((byte)'R', bytes[0]);
        Assert.Equal((byte)'P', bytes[1]);
        Assert.Equal(0x01, bytes[2]);
        Assert.Equal(0x01, bytes[3]);

        // Deterministic expected header + payload bytes (0..25)
        var prefixHex = Convert.ToHexString(bytes.AsSpan(0, 26));
        Assert.Equal("525001012A00000040E201002108004000E00180FF7F80FF00F0", prefixHex);

        var ok = GamepadPacket.TryDecode(bytes, slot => slot == 1 ? key : null, out var decoded);
        Assert.True(ok);
        Assert.Equal(packet, decoded);
    }

    [Fact]
    public void TryDecode_RejectsWrongKey()
    {
        var bytes = GamepadPacket.Neutral(1, sequence: 7).Encode("correct-key");
        var ok = GamepadPacket.TryDecode(bytes, _ => "wrong-key", out _);
        Assert.False(ok);
    }

    [Fact]
    public void SequenceComparison_HandlesWrapAroundAndStaleDrop()
    {
        Assert.True(GamepadPacket.IsNewerSequence(2, 1));
        Assert.False(GamepadPacket.IsNewerSequence(1, 2));
        Assert.False(GamepadPacket.IsNewerSequence(5, 5));
        Assert.True(GamepadPacket.IsNewerSequence(1, uint.MaxValue - 1));
        Assert.False(GamepadPacket.IsNewerSequence(uint.MaxValue - 1, 1));
    }
}
