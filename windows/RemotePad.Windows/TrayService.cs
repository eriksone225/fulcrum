using System.Drawing;
using Forms = System.Windows.Forms;

namespace RemotePad.Windows;

public sealed class TrayService : IDisposable
{
    private readonly Forms.NotifyIcon _notifyIcon;
    private readonly Forms.ToolStripMenuItem _statusItem;

    public TrayService(
        Action onOpenDashboard,
        Action onCheckDriver,
        Action onDisconnectAll,
        Action onQuit)
    {
        _statusItem = new Forms.ToolStripMenuItem("RemotePad · 0 active") { Enabled = false };

        var menu = new Forms.ContextMenuStrip();
        menu.Items.Add(_statusItem);
        menu.Items.Add(new Forms.ToolStripSeparator());
        menu.Items.Add("Open Dashboard", null, (_, _) => onOpenDashboard());
        menu.Items.Add("Check ViGEmBus Driver", null, (_, _) => onCheckDriver());
        menu.Items.Add("Disconnect All Controllers", null, (_, _) => onDisconnectAll());
        menu.Items.Add(new Forms.ToolStripSeparator());
        menu.Items.Add("Quit Receiver", null, (_, _) => onQuit());

        _notifyIcon = new Forms.NotifyIcon
        {
            Icon = SystemIcons.Application,
            Text = "RemotePad PC Receiver",
            ContextMenuStrip = menu,
            Visible = true
        };
        _notifyIcon.DoubleClick += (_, _) => onOpenDashboard();
    }

    public void UpdateActiveCount(int activeCount, bool driverReady)
    {
        var suffix = driverReady ? "Ready" : "Driver Missing";
        _statusItem.Text = $"RemotePad · {activeCount} active ({suffix})";
        _notifyIcon.Text = $"RemotePad · {activeCount}/4 slots";
    }

    public void Dispose()
    {
        _notifyIcon.Visible = false;
        _notifyIcon.Dispose();
    }
}
