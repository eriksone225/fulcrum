using System.Buffers.Binary;
using System.Security.Cryptography;
using System.Text;

namespace RemotePad.Core.Protocol;

[Flags]
public enum ButtonsMask : ushort
{
    None = 0,
    A = 1 << 0,
    B = 1 << 1,
    X = 1 << 2,
    Y = 1 << 3,
    Lb = 1 << 4,
    Rb = 1 << 5,
    Back = 1 << 6,
    Start = 1 << 7,
    Guide = 1 << 8,
    Ls = 1 << 9,
    Rs = 1 << 10,
    DpadUp = 1 << 11,
    DpadDown = 1 << 12,
    DpadLeft = 1 << 13,
    DpadRight = 1 << 14
}

public readonly record struct GamepadPacket(
    byte Version,
    byte PlayerSlot,
    uint Sequence,
    uint TimestampMs,
    ButtonsMask Buttons,
    short LeftStickX,
    short LeftStickY,
    short RightStickX,
    short RightStickY,
    byte LeftTrigger,
    byte RightTrigger,
    short GyroSteer)
{
    public const int FrameSize = 32;
    public const byte Magic0 = 0x52; // 'R'
    public const byte Magic1 = 0x50; // 'P'
    public const byte CurrentVersion = 0x01;

    public static GamepadPacket Neutral(byte playerSlot, uint sequence = 0, uint timestampMs = 0) =>
        new(CurrentVersion, playerSlot, sequence, timestampMs, ButtonsMask.None, 0, 0, 0, 0, 0, 0, 0);

    public byte[] Encode(string sessionKey)
    {
        var buffer = new byte[FrameSize];
        EncodeInto(buffer, sessionKey);
        return buffer;
    }

    public void EncodeInto(Span<byte> buffer, string sessionKey)
    {
        if (buffer.Length < FrameSize)
            throw new ArgumentException($"Buffer must be at least {FrameSize} bytes.", nameof(buffer));

        buffer[0] = Magic0;
        buffer[1] = Magic1;
        buffer[2] = Version;
        buffer[3] = PlayerSlot;
        BinaryPrimitives.WriteUInt32LittleEndian(buffer.Slice(4, 4), Sequence);
        BinaryPrimitives.WriteUInt32LittleEndian(buffer.Slice(8, 4), TimestampMs);
        BinaryPrimitives.WriteUInt16LittleEndian(buffer.Slice(12, 2), (ushort)Buttons);
        BinaryPrimitives.WriteInt16LittleEndian(buffer.Slice(14, 2), LeftStickX);
        BinaryPrimitives.WriteInt16LittleEndian(buffer.Slice(16, 2), LeftStickY);
        BinaryPrimitives.WriteInt16LittleEndian(buffer.Slice(18, 2), RightStickX);
        BinaryPrimitives.WriteInt16LittleEndian(buffer.Slice(20, 2), RightStickY);
        buffer[22] = LeftTrigger;
        buffer[23] = RightTrigger;
        BinaryPrimitives.WriteInt16LittleEndian(buffer.Slice(24, 2), GyroSteer);

        Span<byte> mac = stackalloc byte[32];
        ComputeHmac(buffer.Slice(0, 26), sessionKey, mac);
        mac.Slice(0, 6).CopyTo(buffer.Slice(26, 6));
    }

    public static bool TryDecode(ReadOnlySpan<byte> buffer, Func<byte, string?> resolveSessionKey, out GamepadPacket packet)
    {
        packet = default;
        if (buffer.Length < FrameSize)
            return false;
        if (buffer[0] != Magic0 || buffer[1] != Magic1 || buffer[2] != CurrentVersion)
            return false;

        var slot = buffer[3];
        if (slot < 1 || slot > 4)
            return false;

        var sessionKey = resolveSessionKey(slot);
        if (string.IsNullOrEmpty(sessionKey))
            return false;

        Span<byte> expectedMac = stackalloc byte[32];
        ComputeHmac(buffer.Slice(0, 26), sessionKey, expectedMac);
        if (!CryptographicOperations.FixedTimeEquals(buffer.Slice(26, 6), expectedMac.Slice(0, 6)))
            return false;

        packet = new GamepadPacket(
            Version: buffer[2],
            PlayerSlot: slot,
            Sequence: BinaryPrimitives.ReadUInt32LittleEndian(buffer.Slice(4, 4)),
            TimestampMs: BinaryPrimitives.ReadUInt32LittleEndian(buffer.Slice(8, 4)),
            Buttons: (ButtonsMask)BinaryPrimitives.ReadUInt16LittleEndian(buffer.Slice(12, 2)),
            LeftStickX: BinaryPrimitives.ReadInt16LittleEndian(buffer.Slice(14, 2)),
            LeftStickY: BinaryPrimitives.ReadInt16LittleEndian(buffer.Slice(16, 2)),
            RightStickX: BinaryPrimitives.ReadInt16LittleEndian(buffer.Slice(18, 2)),
            RightStickY: BinaryPrimitives.ReadInt16LittleEndian(buffer.Slice(20, 2)),
            LeftTrigger: buffer[22],
            RightTrigger: buffer[23],
            GyroSteer: BinaryPrimitives.ReadInt16LittleEndian(buffer.Slice(24, 2))
        );
        return true;
    }

    public static bool IsNewerSequence(uint incoming, uint previous) =>
        incoming != previous && unchecked((int)(incoming - previous)) > 0;

    private static void ComputeHmac(ReadOnlySpan<byte> payload, string sessionKey, Span<byte> destination)
    {
        var keyBytes = Encoding.UTF8.GetBytes(sessionKey);
        using var hmac = new HMACSHA256(keyBytes);
        hmac.TryComputeHash(payload, destination, out _);
    }
}
