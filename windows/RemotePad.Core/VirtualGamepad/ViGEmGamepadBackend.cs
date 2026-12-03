using System.Collections.Concurrent;
using Nefarius.ViGEm.Client;
using Nefarius.ViGEm.Client.Targets;
using Nefarius.ViGEm.Client.Targets.DualShock4;
using Nefarius.ViGEm.Client.Targets.Xbox360;
using RemotePad.Core.Protocol;

namespace RemotePad.Core.VirtualGamepad;

public sealed class ViGEmGamepadBackend : IVirtualGamepadBackend
{
    private readonly ViGEmClient? _client;
    private readonly ConcurrentDictionary<int, SlotHandle> _slots = new();
    private readonly string _status;

    private sealed class SlotHandle
    {
        public required string Mode { get; init; }
        public IXbox360Controller? Xbox { get; init; }
        public IDualShock4Controller? Ds4 { get; init; }
    }

    public string BackendName => IsDriverAvailable ? "ViGEmBus Kernel Driver" : "ViGEmBus Unavailable";
    public bool IsDriverAvailable { get; }
    public string DriverStatusText => _status;

    public event Action<RumbleFeedbackEventArgs>? RumbleReceived;

    public ViGEmGamepadBackend()
    {
        try
        {
            _client = new ViGEmClient();
            IsDriverAvailable = true;
            _status = "ViGEmBus driver ready (XInput Xbox 360 & DS4 supported)";
        }
        catch (Exception ex)
        {
            IsDriverAvailable = false;
            _status = $"ViGEmBus not installed or unavailable ({ex.GetType().Name})";
        }
    }

    public static IVirtualGamepadBackend CreateBestAvailable()
    {
        var vigem = new ViGEmGamepadBackend();
        if (vigem.IsDriverAvailable)
            return vigem;
        vigem.Dispose();
        return new SimulatedGamepadBackend();
    }

    public void PlugSlot(int slot, string emulationMode)
    {
        if (!IsDriverAvailable || _client is null)
            return;

        UnplugSlot(slot);

        if (string.Equals(emulationMode, "ds4", StringComparison.OrdinalIgnoreCase))
        {
            var ds4 = _client.CreateDualShock4Controller();
            ds4.FeedbackReceived += (_, e) =>
                RumbleReceived?.Invoke(new RumbleFeedbackEventArgs(slot, e.LargeMotor, e.SmallMotor));
            ds4.Connect();
            _slots[slot] = new SlotHandle { Mode = "ds4", Ds4 = ds4 };
        }
        else
        {
            var xbox = _client.CreateXbox360Controller();
            xbox.FeedbackReceived += (_, e) =>
                RumbleReceived?.Invoke(new RumbleFeedbackEventArgs(slot, e.LargeMotor, e.SmallMotor));
            xbox.Connect();
            _slots[slot] = new SlotHandle { Mode = "xbox360", Xbox = xbox };
        }
    }

    public void SubmitInput(int slot, GamepadPacket packet)
    {
        if (!_slots.TryGetValue(slot, out var handle))
            return;

        // Blend gyro steering with left stick X when gyro steer is non-zero
        var effectiveLx = packet.GyroSteer != 0 ? packet.GyroSteer : packet.LeftStickX;

        if (handle.Xbox is { } xbox)
        {
            xbox.SetButtonState(Xbox360Button.A, packet.Buttons.HasFlag(ButtonsMask.A));
            xbox.SetButtonState(Xbox360Button.B, packet.Buttons.HasFlag(ButtonsMask.B));
            xbox.SetButtonState(Xbox360Button.X, packet.Buttons.HasFlag(ButtonsMask.X));
            xbox.SetButtonState(Xbox360Button.Y, packet.Buttons.HasFlag(ButtonsMask.Y));
            xbox.SetButtonState(Xbox360Button.LeftShoulder, packet.Buttons.HasFlag(ButtonsMask.Lb));
            xbox.SetButtonState(Xbox360Button.RightShoulder, packet.Buttons.HasFlag(ButtonsMask.Rb));
            xbox.SetButtonState(Xbox360Button.Back, packet.Buttons.HasFlag(ButtonsMask.Back));
            xbox.SetButtonState(Xbox360Button.Start, packet.Buttons.HasFlag(ButtonsMask.Start));
            xbox.SetButtonState(Xbox360Button.Guide, packet.Buttons.HasFlag(ButtonsMask.Guide));
            xbox.SetButtonState(Xbox360Button.LeftThumb, packet.Buttons.HasFlag(ButtonsMask.Ls));
            xbox.SetButtonState(Xbox360Button.RightThumb, packet.Buttons.HasFlag(ButtonsMask.Rs));
            xbox.SetButtonState(Xbox360Button.Up, packet.Buttons.HasFlag(ButtonsMask.DpadUp));
            xbox.SetButtonState(Xbox360Button.Down, packet.Buttons.HasFlag(ButtonsMask.DpadDown));
            xbox.SetButtonState(Xbox360Button.Left, packet.Buttons.HasFlag(ButtonsMask.DpadLeft));
            xbox.SetButtonState(Xbox360Button.Right, packet.Buttons.HasFlag(ButtonsMask.DpadRight));
            xbox.SetAxisValue(Xbox360Axis.LeftThumbX, effectiveLx);
            xbox.SetAxisValue(Xbox360Axis.LeftThumbY, packet.LeftStickY);
            xbox.SetAxisValue(Xbox360Axis.RightThumbX, packet.RightStickX);
            xbox.SetAxisValue(Xbox360Axis.RightThumbY, packet.RightStickY);
            xbox.SetSliderValue(Xbox360Slider.LeftTrigger, packet.LeftTrigger);
            xbox.SetSliderValue(Xbox360Slider.RightTrigger, packet.RightTrigger);
            xbox.SubmitReport();
        }
        else if (handle.Ds4 is { } ds4)
        {
            ds4.SetButtonState(DualShock4Button.Cross, packet.Buttons.HasFlag(ButtonsMask.A));
            ds4.SetButtonState(DualShock4Button.Circle, packet.Buttons.HasFlag(ButtonsMask.B));
            ds4.SetButtonState(DualShock4Button.Square, packet.Buttons.HasFlag(ButtonsMask.X));
            ds4.SetButtonState(DualShock4Button.Triangle, packet.Buttons.HasFlag(ButtonsMask.Y));
            ds4.SetButtonState(DualShock4Button.ShoulderLeft, packet.Buttons.HasFlag(ButtonsMask.Lb));
            ds4.SetButtonState(DualShock4Button.ShoulderRight, packet.Buttons.HasFlag(ButtonsMask.Rb));
            ds4.SetButtonState(DualShock4Button.Share, packet.Buttons.HasFlag(ButtonsMask.Back));
            ds4.SetButtonState(DualShock4Button.Options, packet.Buttons.HasFlag(ButtonsMask.Start));
            ds4.SetButtonState(DualShock4SpecialButton.Ps, packet.Buttons.HasFlag(ButtonsMask.Guide));
            ds4.SetButtonState(DualShock4Button.ThumbLeft, packet.Buttons.HasFlag(ButtonsMask.Ls));
            ds4.SetButtonState(DualShock4Button.ThumbRight, packet.Buttons.HasFlag(ButtonsMask.Rs));
            ds4.SetAxisValue(DualShock4Axis.LeftThumbX, ToDs4Axis(effectiveLx));
            ds4.SetAxisValue(DualShock4Axis.LeftThumbY, ToDs4Axis((short)-Math.Clamp((int)packet.LeftStickY, -32767, 32767)));
            ds4.SetAxisValue(DualShock4Axis.RightThumbX, ToDs4Axis(packet.RightStickX));
            ds4.SetAxisValue(DualShock4Axis.RightThumbY, ToDs4Axis((short)-Math.Clamp((int)packet.RightStickY, -32767, 32767)));
            ds4.SetSliderValue(DualShock4Slider.LeftTrigger, packet.LeftTrigger);
            ds4.SetSliderValue(DualShock4Slider.RightTrigger, packet.RightTrigger);
            ds4.SubmitReport();
        }
    }

    private static byte ToDs4Axis(short value) => (byte)Math.Clamp((value + 32768) >> 8, 0, 255);

    public void UnplugSlot(int slot)
    {
        if (_slots.TryRemove(slot, out var handle))
        {
            try { handle.Xbox?.Disconnect(); } catch { /* ignore */ }
            try { handle.Ds4?.Disconnect(); } catch { /* ignore */ }
        }
    }

    public void Dispose()
    {
        foreach (var slot in _slots.Keys.ToArray())
            UnplugSlot(slot);
        _client?.Dispose();
    }
}
