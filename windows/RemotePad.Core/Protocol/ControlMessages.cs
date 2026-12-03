using System.Text.Json.Serialization;

namespace RemotePad.Core.Protocol;

public sealed class DiscoverRequest
{
    [JsonPropertyName("type")] public string Type { get; set; } = "DISCOVER_REQ";
    [JsonPropertyName("proto_v")] public int ProtoV { get; set; } = 1;
    [JsonPropertyName("client_id")] public string ClientId { get; set; } = "";
}

public sealed class DiscoverResponse
{
    [JsonPropertyName("type")] public string Type { get; set; } = "DISCOVER_RES";
    [JsonPropertyName("host_id")] public string HostId { get; set; } = "";
    [JsonPropertyName("name")] public string Name { get; set; } = "";
    [JsonPropertyName("tcp_port")] public int TcpPort { get; set; } = 47901;
    [JsonPropertyName("udp_port")] public int UdpPort { get; set; } = 47902;
    [JsonPropertyName("free_slots")] public int FreeSlots { get; set; } = 4;
    [JsonPropertyName("supports_xinput")] public bool SupportsXInput { get; set; } = true;
    [JsonPropertyName("supports_ds4")] public bool SupportsDs4 { get; set; } = true;
}

public sealed class ControlRequest
{
    [JsonPropertyName("cmd")] public string Cmd { get; set; } = "";
    [JsonPropertyName("client_id")] public string? ClientId { get; set; }
    [JsonPropertyName("device_name")] public string? DeviceName { get; set; }
    [JsonPropertyName("pair_token")] public string? PairToken { get; set; }
    [JsonPropertyName("preferred_slot")] public int? PreferredSlot { get; set; }
    [JsonPropertyName("transport")] public string? Transport { get; set; }
    [JsonPropertyName("session_id")] public string? SessionId { get; set; }
    [JsonPropertyName("client_ts_ms")] public long? ClientTsMs { get; set; }
    [JsonPropertyName("ping_ms")] public int? PingMs { get; set; }
    [JsonPropertyName("emulation_mode")] public string? EmulationMode { get; set; }
    [JsonPropertyName("gyro_enabled")] public bool? GyroEnabled { get; set; }
    [JsonPropertyName("reason")] public string? Reason { get; set; }
    [JsonPropertyName("frame_b64")] public string? FrameB64 { get; set; }
}

public sealed class ControlResponse
{
    [JsonPropertyName("ok")] public bool Ok { get; set; }
    [JsonPropertyName("error")] public string? Error { get; set; }
    [JsonPropertyName("session_id")] public string? SessionId { get; set; }
    [JsonPropertyName("player_slot")] public int? PlayerSlot { get; set; }
    [JsonPropertyName("udp_port")] public int? UdpPort { get; set; }
    [JsonPropertyName("session_key")] public string? SessionKey { get; set; }
    [JsonPropertyName("emulation_mode")] public string? EmulationMode { get; set; }
    [JsonPropertyName("server_ts_ms")] public long? ServerTsMs { get; set; }
    [JsonPropertyName("status")] public string? Status { get; set; }
}

public sealed class OutboundEvent
{
    [JsonPropertyName("event")] public string Event { get; set; } = "";
    [JsonPropertyName("large_motor")] public byte? LargeMotor { get; set; }
    [JsonPropertyName("small_motor")] public byte? SmallMotor { get; set; }
    [JsonPropertyName("duration_ms")] public int? DurationMs { get; set; }
    [JsonPropertyName("reason")] public string? Reason { get; set; }
}
