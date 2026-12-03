using System.Collections.Concurrent;
using RemotePad.Core.Protocol;

namespace RemotePad.Core.VirtualGamepad;

public sealed class SimulatedGamepadBackend : IVirtualGamepadBackend
{
    private readonly ConcurrentDictionary<int, (string Mode, GamepadPacket LastPacket)> _slots = new();

    public string BackendName => "Simulated Virtual Gamepad (In-Memory)";
    public bool IsDriverAvailable => false;
    public string DriverStatusText => "ViGEmBus driver not detected (running in monitor/simulation mode)";

    public event Action<RumbleFeedbackEventArgs>? RumbleReceived;

    public void PlugSlot(int slot, string emulationMode)
    {
        _slots[slot] = (emulationMode, GamepadPacket.Neutral((byte)slot));
    }

    public void SubmitInput(int slot, GamepadPacket packet)
    {
        if (_slots.TryGetValue(slot, out var entry))
            _slots[slot] = (entry.Mode, packet);
    }

    public void UnplugSlot(int slot)
    {
        _slots.TryRemove(slot, out _);
    }

    public bool TryGetLastPacket(int slot, out GamepadPacket packet)
    {
        if (_slots.TryGetValue(slot, out var entry))
        {
            packet = entry.LastPacket;
            return true;
        }
        packet = default;
        return false;
    }

    public void TriggerTestRumble(int slot, byte largeMotor, byte smallMotor) =>
        RumbleReceived?.Invoke(new RumbleFeedbackEventArgs(slot, largeMotor, smallMotor));

    public void Dispose() => _slots.Clear();
}
