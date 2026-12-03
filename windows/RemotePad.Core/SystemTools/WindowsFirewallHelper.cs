using System.Diagnostics;

namespace RemotePad.Core.SystemTools;

public sealed record FirewallRuleResult(bool Allowed, bool RequiresElevation, string Message);

public static class WindowsFirewallHelper
{
    public const string RulePrefix = "RemotePad Receiver";

    public static FirewallRuleResult CheckRules()
    {
        try
        {
            var (exit, output) = RunNetsh($"advfirewall firewall show rule name=\"{RulePrefix} TCP\"");
            var allowed = exit == 0 && output.Contains(RulePrefix, StringComparison.OrdinalIgnoreCase);
            return allowed
                ? new FirewallRuleResult(true, false, "Windows Firewall inbound rules are active.")
                : new FirewallRuleResult(false, false, "Inbound rule not found yet for RemotePad ports.");
        }
        catch (Exception ex)
        {
            return new FirewallRuleResult(false, false, $"Firewall check unavailable: {ex.Message}");
        }
    }

    public static FirewallRuleResult EnsureInboundRules(int discoveryPort, int tcpPort, int udpPort)
    {
        try
        {
            var cmds = new[]
            {
                $"advfirewall firewall delete rule name=\"{RulePrefix} TCP\"",
                $"advfirewall firewall delete rule name=\"{RulePrefix} UDP\"",
                $"advfirewall firewall add rule name=\"{RulePrefix} TCP\" dir=in action=allow protocol=TCP localport={tcpPort} profile=private,domain",
                $"advfirewall firewall add rule name=\"{RulePrefix} UDP\" dir=in action=allow protocol=UDP localport={discoveryPort},{udpPort} profile=private,domain"
            };

            foreach (var c in cmds)
            {
                var (exit, output) = RunNetsh(c);
                if (c.Contains(" add ") && exit != 0)
                {
                    var needsAdmin = output.Contains("elevation", StringComparison.OrdinalIgnoreCase)
                        || output.Contains("administrator", StringComparison.OrdinalIgnoreCase);
                    return new FirewallRuleResult(false, needsAdmin,
                        needsAdmin
                            ? "Administrator elevation required to add Windows Firewall rules."
                            : $"netsh failed: {output.Trim()}");
                }
            }
            return new FirewallRuleResult(true, false, $"Allowed TCP {tcpPort} and UDP {discoveryPort},{udpPort} on Private network.");
        }
        catch (Exception ex)
        {
            return new FirewallRuleResult(false, false, ex.Message);
        }
    }

    private static (int ExitCode, string Output) RunNetsh(string args)
    {
        using var proc = new Process
        {
            StartInfo = new ProcessStartInfo("netsh", args)
            {
                RedirectStandardOutput = true,
                RedirectStandardError = true,
                UseShellExecute = false,
                CreateNoWindow = true
            }
        };
        proc.Start();
        var stdout = proc.StandardOutput.ReadToEnd();
        var stderr = proc.StandardError.ReadToEnd();
        proc.WaitForExit(5000);
        return (proc.ExitCode, stdout + "\n" + stderr);
    }
}
