using System.Diagnostics;

namespace RemotePad.Core.Usb;

public enum UsbBridgeState
{
    AdbNotFound,
    WaitingForDevice,
    UnauthorizedDevice,
    Bridged,
    Disabled
}

public sealed record UsbBridgeStatus(UsbBridgeState State, string? DeviceSerial, string Message);

public sealed class UsbAdbBridgeService : IDisposable
{
    private CancellationTokenSource? _cts;
    private int _tcpPort = 47901;
    private string? _lastBridgedSerial;

    public bool Enabled { get; set; } = true;
    public UsbBridgeStatus CurrentStatus { get; private set; } =
        new(UsbBridgeState.WaitingForDevice, null, "Waiting for USB Android device");

    public event Action<UsbBridgeStatus>? StatusChanged;

    public static string? FindAdbExecutable()
    {
        var localSdkAdb = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "Android", "Sdk", "platform-tools", "adb.exe");
        if (File.Exists(localSdkAdb))
            return localSdkAdb;

        var pathEnv = Environment.GetEnvironmentVariable("PATH") ?? "";
        foreach (var dir in pathEnv.Split(Path.PathSeparator, StringSplitOptions.RemoveEmptyEntries))
        {
            var candidate = Path.Combine(dir.Trim(), "adb.exe");
            if (File.Exists(candidate))
                return candidate;
        }
        return null;
    }

    public void Start(int tcpPort)
    {
        Stop();
        _tcpPort = tcpPort;
        _cts = new CancellationTokenSource();
        var ct = _cts.Token;
        _ = Task.Run(() => PollLoopAsync(ct), ct);
    }

    public void Stop()
    {
        try { _cts?.Cancel(); } catch { /* ignore */ }
        _cts?.Dispose();
        _cts = null;
        _lastBridgedSerial = null;
    }

    public async Task<UsbBridgeStatus> RefreshNowAsync(CancellationToken ct = default)
    {
        if (!Enabled)
            return UpdateStatus(new(UsbBridgeState.Disabled, null, "USB bridge disabled in settings"));

        var adb = FindAdbExecutable();
        if (adb is null)
            return UpdateStatus(new(UsbBridgeState.AdbNotFound, null, "ADB platform-tools not found (Wi-Fi pairing still works)"));

        var devicesOutput = await RunProcessAsync(adb, "devices", ct);
        var lines = devicesOutput.Split(['\r', '\n'], StringSplitOptions.RemoveEmptyEntries)
            .Skip(1)
            .Select(l => l.Trim())
            .Where(l => !string.IsNullOrEmpty(l))
            .ToList();

        foreach (var line in lines)
        {
            var parts = line.Split(['\t', ' '], StringSplitOptions.RemoveEmptyEntries);
            if (parts.Length < 2) continue;
            var serial = parts[0];
            var state = parts[1];

            if (state == "unauthorized")
                return UpdateStatus(new(UsbBridgeState.UnauthorizedDevice, serial, $"Authorize USB debugging prompt on {serial}"));

            if (state == "device")
            {
                if (_lastBridgedSerial != serial)
                {
                    await RunProcessAsync(adb, $"-s {serial} reverse tcp:{_tcpPort} tcp:{_tcpPort}", ct);
                    _lastBridgedSerial = serial;
                }
                return UpdateStatus(new(UsbBridgeState.Bridged, serial, $"USB bridged to {serial} (tcp:{_tcpPort})"));
            }
        }

        _lastBridgedSerial = null;
        return UpdateStatus(new(UsbBridgeState.WaitingForDevice, null, "Plug in Android via USB with USB debugging enabled"));
    }

    private async Task PollLoopAsync(CancellationToken ct)
    {
        while (!ct.IsCancellationRequested)
        {
            try
            {
                await RefreshNowAsync(ct);
                await Task.Delay(2000, ct);
            }
            catch (OperationCanceledException) { break; }
            catch (Exception ex)
            {
                UpdateStatus(new(UsbBridgeState.WaitingForDevice, null, $"USB bridge check error: {ex.Message}"));
                try { await Task.Delay(3000, ct); } catch { break; }
            }
        }
    }

    private UsbBridgeStatus UpdateStatus(UsbBridgeStatus next)
    {
        if (next != CurrentStatus)
        {
            CurrentStatus = next;
            StatusChanged?.Invoke(next);
        }
        return next;
    }

    private static async Task<string> RunProcessAsync(string exe, string args, CancellationToken ct)
    {
        using var proc = new Process
        {
            StartInfo = new ProcessStartInfo(exe, args)
            {
                RedirectStandardOutput = true,
                RedirectStandardError = true,
                UseShellExecute = false,
                CreateNoWindow = true
            }
        };
        proc.Start();
        var stdout = await proc.StandardOutput.ReadToEndAsync(ct);
        await proc.WaitForExitAsync(ct);
        return stdout;
    }

    public void Dispose() => Stop();
}
