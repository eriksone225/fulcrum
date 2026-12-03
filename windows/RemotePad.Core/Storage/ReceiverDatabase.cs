using System.Reflection;
using Microsoft.Data.Sqlite;

namespace RemotePad.Core.Storage;

public sealed record ReceiverSettingsRecord(
    int TcpPort,
    int UdpPort,
    bool MinimizeToTray,
    bool AutoStart,
    string EmulationMode,
    bool UsbBridgeEnabled);

public sealed record ActiveSessionRecord(
    string SessionId,
    string ClientDeviceId,
    string ClientDeviceName,
    string Transport,
    int PlayerSlot,
    string EmulationMode,
    string Status);

public sealed class ReceiverDatabase : IDisposable
{
    public const string HostProfileId = "windows-host-local";
    private readonly SqliteConnection _connection;
    private readonly object _gate = new();

    public ReceiverDatabase(string? dbPath = null)
    {
        var cs = string.IsNullOrWhiteSpace(dbPath)
            ? "Data Source=:memory:"
            : $"Data Source={dbPath}";

        if (!string.IsNullOrWhiteSpace(dbPath))
        {
            var dir = Path.GetDirectoryName(dbPath);
            if (!string.IsNullOrEmpty(dir))
                Directory.CreateDirectory(dir);
        }

        _connection = new SqliteConnection(cs);
        _connection.Open();
        EnsureInitialized();
    }

    private void EnsureInitialized()
    {
        lock (_gate)
        {
            using var pragma = _connection.CreateCommand();
            pragma.CommandText = "PRAGMA foreign_keys = ON;";
            pragma.ExecuteNonQuery();

            using var check = _connection.CreateCommand();
            check.CommandText = "SELECT count(*) FROM sqlite_master WHERE type='table' AND name='local_profiles';";
            var exists = Convert.ToInt32(check.ExecuteScalar()) > 0;
            if (!exists)
            {
                var sql = LoadSchemaSql();
                using var cmd = _connection.CreateCommand();
                cmd.CommandText = sql;
                cmd.ExecuteNonQuery();
            }

            // Ensure default Windows host profile & settings exist
            using var upsertProfile = _connection.CreateCommand();
            upsertProfile.CommandText = """
                INSERT OR IGNORE INTO local_profiles (id, role, display_name, pairing_secret_hash)
                VALUES ($id, 'windows_host', $name, 'local-ephemeral');
                INSERT OR IGNORE INTO app_settings (id, profile_id)
                VALUES ('settings-host-local', $id);
                UPDATE pairing_sessions
                SET status = 'disconnected',
                    disconnected_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
                WHERE profile_id = $id AND status IN ('pairing', 'connected', 'reconnecting');
                """;
            upsertProfile.Parameters.AddWithValue("$id", HostProfileId);
            upsertProfile.Parameters.AddWithValue("$name", Environment.MachineName);
            upsertProfile.ExecuteNonQuery();
        }
    }

    private static string LoadSchemaSql()
    {
        var asm = Assembly.GetExecutingAssembly();
        var resourceName = asm.GetManifestResourceNames()
            .FirstOrDefault(n => n.EndsWith("schema.sql", StringComparison.OrdinalIgnoreCase));
        if (resourceName is null)
            throw new InvalidOperationException("Embedded schema.sql resource not found.");
        using var stream = asm.GetManifestResourceStream(resourceName)!;
        using var reader = new StreamReader(stream);
        return reader.ReadToEnd();
    }

    public ReceiverSettingsRecord GetSettings()
    {
        lock (_gate)
        {
            using var cmd = _connection.CreateCommand();
            cmd.CommandText = """
                SELECT pc_tcp_port, pc_udp_port, pc_minimize_to_tray, pc_auto_start, pc_emulation_mode, pc_usb_bridge_enabled
                FROM app_settings
                WHERE profile_id = $pid;
                """;
            cmd.Parameters.AddWithValue("$pid", HostProfileId);
            using var r = cmd.ExecuteReader();
            if (!r.Read())
                return new ReceiverSettingsRecord(47901, 47902, true, false, "xbox360", true);
            return new ReceiverSettingsRecord(
                r.GetInt32(0),
                r.GetInt32(1),
                r.GetInt32(2) == 1,
                r.GetInt32(3) == 1,
                r.GetString(4),
                r.GetInt32(5) == 1);
        }
    }

    public void SaveSettings(ReceiverSettingsRecord settings)
    {
        lock (_gate)
        {
            using var cmd = _connection.CreateCommand();
            cmd.CommandText = """
                UPDATE app_settings
                SET pc_tcp_port = $tcp,
                    pc_udp_port = $udp,
                    pc_minimize_to_tray = $tray,
                    pc_auto_start = $auto,
                    pc_emulation_mode = $mode,
                    pc_usb_bridge_enabled = $usb,
                    updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
                WHERE profile_id = $pid;
                """;
            cmd.Parameters.AddWithValue("$tcp", settings.TcpPort);
            cmd.Parameters.AddWithValue("$udp", settings.UdpPort);
            cmd.Parameters.AddWithValue("$tray", settings.MinimizeToTray ? 1 : 0);
            cmd.Parameters.AddWithValue("$auto", settings.AutoStart ? 1 : 0);
            cmd.Parameters.AddWithValue("$mode", settings.EmulationMode);
            cmd.Parameters.AddWithValue("$usb", settings.UsbBridgeEnabled ? 1 : 0);
            cmd.Parameters.AddWithValue("$pid", HostProfileId);
            cmd.ExecuteNonQuery();
        }
    }

    public ActiveSessionRecord CreateOrReuseSession(
        string clientDeviceId,
        string clientDeviceName,
        string transport,
        int? preferredSlot,
        string emulationMode)
    {
        lock (_gate)
        {
            using var tx = _connection.BeginTransaction();

            // Check idempotent active session for this device
            using (var existingCmd = _connection.CreateCommand())
            {
                existingCmd.Transaction = tx;
                existingCmd.CommandText = """
                    SELECT id, player_slot, emulation_mode
                    FROM pairing_sessions
                    WHERE profile_id = $pid AND client_device_id = $cid
                      AND status IN ('pairing', 'connected', 'reconnecting')
                    LIMIT 1;
                    """;
                existingCmd.Parameters.AddWithValue("$pid", HostProfileId);
                existingCmd.Parameters.AddWithValue("$cid", clientDeviceId);
                using var reader = existingCmd.ExecuteReader();
                if (reader.Read())
                {
                    var existingId = reader.GetString(0);
                    var existingSlot = reader.GetInt32(1);
                    var existingMode = reader.GetString(2);
                    reader.Close();

                    using var upd = _connection.CreateCommand();
                    upd.Transaction = tx;
                    upd.CommandText = """
                        UPDATE pairing_sessions
                        SET status = 'connected', transport = $tr, client_device_name = $name,
                            updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
                        WHERE id = $sid;
                        """;
                    upd.Parameters.AddWithValue("$tr", transport);
                    upd.Parameters.AddWithValue("$name", clientDeviceName);
                    upd.Parameters.AddWithValue("$sid", existingId);
                    upd.ExecuteNonQuery();
                    tx.Commit();
                    return new ActiveSessionRecord(existingId, clientDeviceId, clientDeviceName, transport, existingSlot, existingMode, "connected");
                }
            }

            // Determine occupied slots
            var occupied = new HashSet<int>();
            using (var occCmd = _connection.CreateCommand())
            {
                occCmd.Transaction = tx;
                occCmd.CommandText = """
                    SELECT player_slot FROM pairing_sessions
                    WHERE profile_id = $pid AND status IN ('pairing', 'connected', 'reconnecting');
                    """;
                occCmd.Parameters.AddWithValue("$pid", HostProfileId);
                using var r = occCmd.ExecuteReader();
                while (r.Read()) occupied.Add(r.GetInt32(0));
            }

            int chosenSlot = 0;
            if (preferredSlot is >= 1 and <= 4 && !occupied.Contains(preferredSlot.Value))
            {
                chosenSlot = preferredSlot.Value;
            }
            else
            {
                for (int s = 1; s <= 4; s++)
                {
                    if (!occupied.Contains(s))
                    {
                        chosenSlot = s;
                        break;
                    }
                }
            }

            if (chosenSlot == 0)
                throw new InvalidOperationException("All 4 controller player slots are occupied.");

            var sessionId = Guid.NewGuid().ToString("N");
            using (var ins = _connection.CreateCommand())
            {
                ins.Transaction = tx;
                ins.CommandText = """
                    INSERT INTO pairing_sessions (
                        id, profile_id, host_id, client_device_id, client_device_name,
                        transport, player_slot, emulation_mode, status
                    ) VALUES (
                        $id, $pid, NULL, $cid, $cname, $tr, $slot, $mode, 'connected'
                    );
                    """;
                ins.Parameters.AddWithValue("$id", sessionId);
                ins.Parameters.AddWithValue("$pid", HostProfileId);
                ins.Parameters.AddWithValue("$cid", clientDeviceId);
                ins.Parameters.AddWithValue("$cname", clientDeviceName);
                ins.Parameters.AddWithValue("$tr", transport);
                ins.Parameters.AddWithValue("$slot", chosenSlot);
                ins.Parameters.AddWithValue("$mode", emulationMode);
                ins.ExecuteNonQuery();
            }

            tx.Commit();
            return new ActiveSessionRecord(sessionId, clientDeviceId, clientDeviceName, transport, chosenSlot, emulationMode, "connected");
        }
    }

    public void InsertRawSessionForTest(string id, string clientId, int slot, string status)
    {
        lock (_gate)
        {
            using var cmd = _connection.CreateCommand();
            cmd.CommandText = """
                INSERT INTO pairing_sessions (id, profile_id, client_device_id, client_device_name, transport, player_slot, status)
                VALUES ($id, $pid, $cid, 'Test Device', 'wifi', $slot, $status);
                """;
            cmd.Parameters.AddWithValue("$id", id);
            cmd.Parameters.AddWithValue("$pid", HostProfileId);
            cmd.Parameters.AddWithValue("$cid", clientId);
            cmd.Parameters.AddWithValue("$slot", slot);
            cmd.Parameters.AddWithValue("$status", status);
            cmd.ExecuteNonQuery();
        }
    }

    public void UpdateSessionStats(string sessionId, string status, int pingMs, int packetRateHz, string? emulationMode = null)
    {
        lock (_gate)
        {
            using var cmd = _connection.CreateCommand();
            cmd.CommandText = """
                UPDATE pairing_sessions
                SET status = $status,
                    ping_ms = $ping,
                    packet_rate_hz = $hz,
                    emulation_mode = COALESCE($mode, emulation_mode),
                    updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
                WHERE id = $sid;
                """;
            cmd.Parameters.AddWithValue("$status", status);
            cmd.Parameters.AddWithValue("$ping", Math.Max(0, pingMs));
            cmd.Parameters.AddWithValue("$hz", Math.Max(0, packetRateHz));
            cmd.Parameters.AddWithValue("$mode", (object?)emulationMode ?? DBNull.Value);
            cmd.Parameters.AddWithValue("$sid", sessionId);
            cmd.ExecuteNonQuery();
        }
    }

    public void CloseSession(string sessionId)
    {
        lock (_gate)
        {
            using var cmd = _connection.CreateCommand();
            cmd.CommandText = """
                UPDATE pairing_sessions
                SET status = 'disconnected',
                    disconnected_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now'),
                    updated_at = strftime('%Y-%m-%dT%H:%M:%fZ', 'now')
                WHERE id = $sid;
                """;
            cmd.Parameters.AddWithValue("$sid", sessionId);
            cmd.ExecuteNonQuery();
        }
    }

    public int CountActiveSessions()
    {
        lock (_gate)
        {
            using var cmd = _connection.CreateCommand();
            cmd.CommandText = """
                SELECT count(*) FROM pairing_sessions
                WHERE profile_id = $pid AND status IN ('pairing', 'connected', 'reconnecting');
                """;
            cmd.Parameters.AddWithValue("$pid", HostProfileId);
            return Convert.ToInt32(cmd.ExecuteScalar());
        }
    }

    public void Dispose() => _connection.Dispose();
}
