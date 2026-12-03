using RemotePad.Core.Protocol;

namespace RemotePad.Core.VirtualGamepad;

public sealed record RumbleFeedbackEventArgs(int Slot, byte LargeMotor, byte SmallMotor);

public interface IVirtualGamepadBackend : IDisposable
{
    string BackendName { get; }
    bool IsDriverAvailable { get; }
    string DriverStatusText { get; }

    event Action<RumbleFeedbackEventArgs>? RumbleReceived;

    void PlugSlot(int slot, string emulationMode);
    void SubmitInput(int slot, GamepadPacket packet);
    void UnplugSlot(int slot);
}
