using System.ComponentModel;
using System.Diagnostics;
using System.IO;
using System.Windows;
using System.Windows.Controls;
using System.Windows.Media.Imaging;
using System.Windows.Threading;
using Button = System.Windows.Controls.Button;
using Microsoft.Win32;
using QRCoder;
using RemotePad.Core.Networking;
using RemotePad.Core.Protocol;
using RemotePad.Core.Storage;
using RemotePad.Core.SystemTools;
using RemotePad.Core.Usb;
using RemotePad.Core.VirtualGamepad;

namespace RemotePad.Windows;

public partial class MainWindow : Window
{
    private const string RunRegistryKey = @"Software\Microsoft\Windows\CurrentVersion\Run";
    private const string AppRunName = "RemotePadReceiver";

    private readonly ReceiverDatabase _db;
    private IVirtualGamepadBackend _backend;
    private readonly ReceiverEngine _engine;
    private readonly UsbAdbBridgeService _usbBridge;
    private readonly TrayService _tray;
    private readonly DispatcherTimer _uiTimer;
    private ReceiverSettingsRecord _settings;
    private int _inspectedSlot = 1;
    private bool _allowRealClose;

    public MainWindow()
    {
        InitializeComponent();

        var dbPath = Path.Combine(
            Environment.GetFolderPath(Environment.SpecialFolder.LocalApplicationData),
            "RemotePad", "receiver.db");
        _db = new ReceiverDatabase(dbPath);
        _settings = _db.GetSettings();

        _backend = ViGEmGamepadBackend.CreateBestAvailable();
        _engine = new ReceiverEngine(_db, _backend) { DefaultEmulationMode = _settings.EmulationMode };
        _engine.SlotsChanged += OnSlotsChanged;
        _engine.EngineError += msg => Dispatcher.Invoke(() => HeaderEnginePill.Text = msg);

        _usbBridge = new UsbAdbBridgeService { Enabled = _settings.UsbBridgeEnabled };
        _usbBridge.StatusChanged += status => Dispatcher.Invoke(() => RenderUsbStatus(status));

        _tray = new TrayService(
            onOpenDashboard: () => Dispatcher.Invoke(RestoreFromTray),
            onCheckDriver: () => Dispatcher.Invoke(() => { RestoreFromTray(); ShowView("Wizard"); }),
            onDisconnectAll: () => Dispatcher.Invoke(DisconnectAllSlots),
            onQuit: () => Dispatcher.Invoke(QuitCompletely));

        _uiTimer = new DispatcherTimer { Interval = TimeSpan.FromMilliseconds(50) };
        _uiTimer.Tick += (_, _) => RenderMonitor(_engine.GetSlotSnapshots());
        _uiTimer.Start();

        StartServices();
        LoadSettingsUi();
        RefreshDriverUi();
        RefreshFirewallUi();
        RenderPairingCard();
        RenderUsbStatus(_usbBridge.CurrentStatus);
        RenderSlots(_engine.GetSlotSnapshots());
        ShowView("Dashboard");
    }

    private void StartServices()
    {
        try
        {
            _engine.Start(_settings.TcpPort, _settings.UdpPort, 47900);
        }
        catch
        {
            _engine.Start(0, 0, -1);
        }
        if (_settings.UsbBridgeEnabled)
            _usbBridge.Start(_engine.TcpPort);
    }

    private void ShowView(string name)
    {
        ViewDashboard.Visibility = name == "Dashboard" ? Visibility.Visible : Visibility.Collapsed;
        ViewMonitor.Visibility = name == "Monitor" ? Visibility.Visible : Visibility.Collapsed;
        ViewWizard.Visibility = name == "Wizard" ? Visibility.Visible : Visibility.Collapsed;
        ViewSettings.Visibility = name == "Settings" ? Visibility.Visible : Visibility.Collapsed;
        HeaderTitle.Text = name switch
        {
            "Dashboard" => "Dashboard",
            "Monitor" => "Live Input Monitor",
            "Wizard" => "Driver & Firewall Setup",
            "Settings" => "Settings & System Tray",
            _ => "RemotePad"
        };
    }

    private void RenderPairingCard()
    {
        var ip = ReceiverEngine.GetPrimaryLanIpv4();
        var port = _engine.TcpPort;
        var pin = _engine.PairingPin;
        PairingIpText.Text = $"{ip}:{port} (UDP {_engine.UdpPort})";
        PairingPinText.Text = $"PIN: {pin}";

        var payload = $"remotepad://pair?ip={Uri.EscapeDataString(ip)}&port={port}&pin={pin}";
        using var gen = new QRCodeGenerator();
        using var data = gen.CreateQrCode(payload, QRCodeGenerator.ECCLevel.M);
        var pngQr = new PngByteQRCode(data);
        var bytes = pngQr.GetGraphic(8);

        var bmp = new BitmapImage();
        bmp.BeginInit();
        bmp.StreamSource = new MemoryStream(bytes);
        bmp.CacheOption = BitmapCacheOption.OnLoad;
        bmp.EndInit();
        bmp.Freeze();
        PairingQrImage.Source = bmp;
    }

    private void RefreshDriverUi()
    {
        var ready = _backend.IsDriverAvailable;
        SidebarDriverBadge.Text = ready ? "ViGEmBus Ready" : "Missing (Monitor Mode)";
        SidebarDriverBadge.Foreground = (System.Windows.Media.Brush)FindResource(ready ? "BrushSuccess" : "BrushWarning");
        DriverWarningBanner.Visibility = ready ? Visibility.Collapsed : Visibility.Visible;
        DriverWarningDetail.Text = _backend.DriverStatusText;
        WizardDriverStatus.Text = _backend.DriverStatusText;
    }

    private void RefreshFirewallUi()
    {
        var res = WindowsFirewallHelper.CheckRules();
        WizardFirewallStatus.Text = res.Message;
    }

    private void RenderUsbStatus(UsbBridgeStatus status)
    {
        UsbStatusBadge.Text = status.State.ToString();
        UsbStatusDetail.Text = status.Message;
    }

    private void OnSlotsChanged(IReadOnlyList<SlotSnapshot> slots) =>
        Dispatcher.Invoke(() => RenderSlots(slots));

    private void RenderSlots(IReadOnlyList<SlotSnapshot> slots)
    {
        var active = slots.Count(s => s.IsOccupied);
        HeaderEnginePill.Text = $"Listening · {active}/4 slots";
        _tray.UpdateActiveCount(active, _backend.IsDriverAvailable);

        UpdateSlotCard(slots[0], SlotTransport1, SlotName1, SlotStats1);
        UpdateSlotCard(slots[1], SlotTransport2, SlotName2, SlotStats2);
        UpdateSlotCard(slots[2], SlotTransport3, SlotName3, SlotStats3);
        UpdateSlotCard(slots[3], SlotTransport4, SlotName4, SlotStats4);
    }

    private static void UpdateSlotCard(SlotSnapshot slot, TextBlock transport, TextBlock name, TextBlock stats)
    {
        if (!slot.IsOccupied)
        {
            transport.Text = "EMPTY";
            name.Text = "Waiting for phone...";
            stats.Text = "—";
            return;
        }
        transport.Text = $"{slot.Transport.ToUpperInvariant()} · {slot.Status.ToUpperInvariant()}";
        name.Text = slot.DeviceName;
        stats.Text = $"{slot.EmulationMode.ToUpperInvariant()} · {slot.PingMs} ms · {slot.PacketRateHz} Hz";
    }

    private void RenderMonitor(IReadOnlyList<SlotSnapshot> slots)
    {
        if (ViewMonitor.Visibility != Visibility.Visible) return;
        var slot = slots.FirstOrDefault(s => s.Slot == _inspectedSlot);
        if (slot is null || !slot.IsOccupied)
        {
            MonitorLatencyBanner.Text = $"Player {_inspectedSlot}: Disconnected";
            MonitorButtonsText.Text = "Buttons: None";
            MonitorSteerText.Text = "Gyro Steer: 0";
            MonitorSteerBar.Value = 0;
            MonitorLtBar.Value = 0;
            MonitorRtBar.Value = 0;
            Canvas.SetLeft(MonitorLeftDot, 60);
            Canvas.SetTop(MonitorLeftDot, 60);
            Canvas.SetLeft(MonitorRightDot, 60);
            Canvas.SetTop(MonitorRightDot, 60);
            MonitorNumericReadout.Text = "LX: 0  LY: 0  RX: 0  RY: 0  LT: 0  RT: 0  Hz: 0  Ping: 0 ms";
            return;
        }

        var p = slot.LastPacket;
        MonitorLatencyBanner.Text = $"{slot.DeviceName} · {slot.PingMs} ms · {slot.PacketRateHz} Hz";
        MonitorLatencyBanner.Foreground = (System.Windows.Media.Brush)FindResource(slot.PingMs > 40 ? "BrushWarning" : "BrushSuccess");

        Canvas.SetLeft(MonitorLeftDot, 60 + (p.LeftStickX / 32767.0) * 52.0);
        Canvas.SetTop(MonitorLeftDot, 60 - (p.LeftStickY / 32767.0) * 52.0);
        Canvas.SetLeft(MonitorRightDot, 60 + (p.RightStickX / 32767.0) * 52.0);
        Canvas.SetTop(MonitorRightDot, 60 - (p.RightStickY / 32767.0) * 52.0);

        MonitorLtBar.Value = p.LeftTrigger;
        MonitorRtBar.Value = p.RightTrigger;
        MonitorSteerText.Text = $"Gyro Steer: {p.GyroSteer}";
        MonitorSteerBar.Value = p.GyroSteer;
        MonitorButtonsText.Text = p.Buttons == ButtonsMask.None ? "Buttons: None" : $"Buttons: {p.Buttons}";
        MonitorNumericReadout.Text =
            $"LX: {p.LeftStickX}  LY: {p.LeftStickY}  RX: {p.RightStickX}  RY: {p.RightStickY}  LT: {p.LeftTrigger}  RT: {p.RightTrigger}  Hz: {slot.PacketRateHz}  Ping: {slot.PingMs} ms";
    }

    private void LoadSettingsUi()
    {
        SettingMinimizeTray.IsChecked = _settings.MinimizeToTray;
        SettingAutoStart.IsChecked = _settings.AutoStart;
        SettingUsbBridge.IsChecked = _settings.UsbBridgeEnabled;
        SettingTcpPort.Text = _settings.TcpPort.ToString();
        SettingUdpPort.Text = _settings.UdpPort.ToString();
        SettingEmulationMode.SelectedIndex = _settings.EmulationMode == "ds4" ? 1 : 0;
    }

    private void SaveSettings_Click(object sender, RoutedEventArgs e)
    {
        if (!int.TryParse(SettingTcpPort.Text, out var tcp) || tcp is < 1024 or > 65535 ||
            !int.TryParse(SettingUdpPort.Text, out var udp) || udp is < 1024 or > 65535)
        {
            SettingsFeedback.Text = "Ports must be 1024-65535.";
            return;
        }

        var mode = (SettingEmulationMode.SelectedItem as ComboBoxItem)?.Tag?.ToString() ?? "xbox360";
        var next = new ReceiverSettingsRecord(
            tcp,
            udp,
            SettingMinimizeTray.IsChecked == true,
            SettingAutoStart.IsChecked == true,
            mode,
            SettingUsbBridge.IsChecked == true);

        _db.SaveSettings(next);
        _settings = next;
        _engine.DefaultEmulationMode = mode;
        _usbBridge.Enabled = next.UsbBridgeEnabled;
        ApplyWindowsAutoStart(next.AutoStart);
        StartServices();
        RenderPairingCard();
        SettingsFeedback.Text = "Settings saved.";
    }

    private static void ApplyWindowsAutoStart(bool enable)
    {
        try
        {
            using var key = Registry.CurrentUser.OpenSubKey(RunRegistryKey, true);
            if (key is null) return;
            if (enable && Environment.ProcessPath is { } exe)
                key.SetValue(AppRunName, $"\"{exe}\"");
            else
                key.DeleteValue(AppRunName, false);
        }
        catch { /* ignore registry denial */ }
    }

    private void NavDashboard_Click(object sender, RoutedEventArgs e) => ShowView("Dashboard");
    private void NavMonitor_Click(object sender, RoutedEventArgs e) => ShowView("Monitor");
    private void NavWizard_Click(object sender, RoutedEventArgs e) => ShowView("Wizard");
    private void NavSettings_Click(object sender, RoutedEventArgs e) => ShowView("Settings");

    private void CopyEndpoint_Click(object sender, RoutedEventArgs e) =>
        System.Windows.Clipboard.SetText($"{ReceiverEngine.GetPrimaryLanIpv4()}:{_engine.TcpPort} PIN {_engine.PairingPin}");

    private void RegeneratePin_Click(object sender, RoutedEventArgs e)
    {
        _engine.RegeneratePin();
        RenderPairingCard();
    }

    private async void RefreshUsb_Click(object sender, RoutedEventArgs e) =>
        RenderUsbStatus(await _usbBridge.RefreshNowAsync());

    private void InspectSlot_Click(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: string tag } && int.TryParse(tag, out var slot))
        {
            _inspectedSlot = slot;
            MonitorSlotCombo.SelectedIndex = slot - 1;
            ShowView("Monitor");
        }
    }

    private void DisconnectSlot_Click(object sender, RoutedEventArgs e)
    {
        if (sender is Button { Tag: string tag } && int.TryParse(tag, out var slot))
            _engine.DisconnectSlot(slot);
    }

    private void DisconnectAll_Click(object sender, RoutedEventArgs e) => DisconnectAllSlots();

    private void DisconnectAllSlots()
    {
        for (int s = 1; s <= 4; s++)
            _engine.DisconnectSlot(s);
    }

    private void MonitorSlotCombo_SelectionChanged(object sender, SelectionChangedEventArgs e)
    {
        if (MonitorSlotCombo.SelectedItem is ComboBoxItem { Tag: string tag } && int.TryParse(tag, out var slot))
            _inspectedSlot = slot;
    }

    private void OpenViGEmRelease_Click(object sender, RoutedEventArgs e)
    {
        Process.Start(new ProcessStartInfo("https://github.com/nefarius/ViGEmBus/releases") { UseShellExecute = true });
    }

    private void RecheckDriver_Click(object sender, RoutedEventArgs e)
    {
        var probe = ViGEmGamepadBackend.CreateBestAvailable();
        if (probe.IsDriverAvailable)
        {
            var previous = _backend;
            _engine.SwapBackend(probe);
            _backend = probe;
            previous.Dispose();
        }
        else
        {
            probe.Dispose();
        }
        RefreshDriverUi();
    }

    private void AllowFirewall_Click(object sender, RoutedEventArgs e)
    {
        var res = WindowsFirewallHelper.EnsureInboundRules(47900, _engine.TcpPort, _engine.UdpPort);
        WizardFirewallStatus.Text = res.Message;
    }

    private void CheckFirewall_Click(object sender, RoutedEventArgs e) => RefreshFirewallUi();

    private void RestoreFromTray()
    {
        Show();
        WindowState = WindowState.Normal;
        Activate();
    }

    private void MainWindow_Closing(object? sender, CancelEventArgs e)
    {
        if (!_allowRealClose && _settings.MinimizeToTray)
        {
            e.Cancel = true;
            Hide();
            return;
        }
        Cleanup();
    }

    private void QuitCompletely()
    {
        _allowRealClose = true;
        Close();
    }

    private void Cleanup()
    {
        _uiTimer.Stop();
        _usbBridge.Dispose();
        _engine.Dispose();
        _backend.Dispose();
        _db.Dispose();
        _tray.Dispose();
    }
}
