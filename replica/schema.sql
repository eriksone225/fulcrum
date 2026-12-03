PRAGMA foreign_keys = ON;

-- 1. Local profiles (Android client or Windows host identity)
create table local_profiles (
  id text primary key,
  role text not null check (role in ('android_client', 'windows_host')),
  display_name text not null,
  pairing_secret_hash text not null,
  created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
);

-- 2. Discovered, manual, or USB-paired Windows PC hosts
create table host_devices (
  id text primary key,
  profile_id text not null references local_profiles(id) on delete cascade,
  name text not null,
  lan_ip text,
  tcp_port integer not null default 47901 check (tcp_port between 1024 and 65535),
  udp_port integer not null default 47902 check (udp_port between 1024 and 65535),
  usb_serial text,
  pairing_token text,
  supports_xinput integer not null default 1 check (supports_xinput in (0, 1)),
  supports_ds4 integer not null default 0 check (supports_ds4 in (0, 1)),
  is_trusted integer not null default 0 check (is_trusted in (0, 1)),
  last_seen_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
);

create index ix_host_devices_profile_seen
  on host_devices (profile_id, last_seen_at desc);

create unique index ux_host_devices_profile_usb
  on host_devices (profile_id, usb_serial)
  where usb_serial is not null;

-- 3. Built-in, custom, and imported touch controller layouts
create table layouts (
  id text primary key,
  profile_id text not null references local_profiles(id) on delete cascade,
  name text not null,
  category text not null default 'custom' check (category in ('builtin', 'custom', 'imported')),
  orientation text not null default 'landscape' check (orientation in ('landscape')),
  gyro_enabled integer not null default 0 check (gyro_enabled in (0, 1)),
  gyro_max_angle_deg real not null default 45.0 check (gyro_max_angle_deg between 15.0 and 180.0),
  schema_version integer not null default 1 check (schema_version >= 1),
  is_default integer not null default 0 check (is_default in (0, 1)),
  created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
);

create index ix_layouts_profile_cat_updated
  on layouts (profile_id, category, updated_at desc);

create unique index ux_layouts_single_default
  on layouts (profile_id)
  where is_default = 1;

-- 4. Individual controls placed on a layout canvas
create table layout_controls (
  id text primary key,
  layout_id text not null references layouts(id) on delete cascade,
  control_type text not null check (control_type in ('stick', 'dpad', 'button', 'trigger', 'pedal', 'paddle', 'toggle', 'slider')),
  binding text not null check (binding in ('A', 'B', 'X', 'Y', 'LB', 'RB', 'LT', 'RT', 'LS', 'RS', 'DPAD', 'START', 'BACK', 'GUIDE', 'STEER', 'AUX1', 'AUX2')),
  x_pct real not null check (x_pct >= 0.0 and x_pct <= 1.0),
  y_pct real not null check (y_pct >= 0.0 and y_pct <= 1.0),
  width_pct real not null check (width_pct > 0.0 and width_pct <= 1.0),
  height_pct real not null check (height_pct > 0.0 and height_pct <= 1.0),
  shape text not null default 'circle' check (shape in ('circle', 'rect', 'pill')),
  corner_radius real not null default 0.5 check (corner_radius >= 0.0 and corner_radius <= 1.0),
  color_hex text not null default '#3B82F6' check (color_hex glob '#[0-9A-Fa-f][0-9A-Fa-f][0-9A-Fa-f][0-9A-Fa-f][0-9A-Fa-f][0-9A-Fa-f]'),
  opacity real not null default 0.85 check (opacity >= 0.1 and opacity <= 1.0),
  label text not null default '',
  z_index integer not null default 0,
  config_json text not null default '{}',
  created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
);

create index ix_layout_controls_layout_z
  on layout_controls (layout_id, z_index);

create index ix_layout_controls_layout_binding
  on layout_controls (layout_id, binding);

-- 5. Exported and imported share-link layout audit & deduplication
create table shared_layout_history (
  id text primary key,
  profile_id text not null references local_profiles(id) on delete cascade,
  layout_id text references layouts(id) on delete set null,
  direction text not null check (direction in ('exported', 'imported')),
  schema_version integer not null check (schema_version >= 1),
  payload_hash text not null,
  share_url text not null check (length(share_url) <= 8192),
  created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
);

create index ix_shared_layout_history_profile_created
  on shared_layout_history (profile_id, created_at desc);

create index ix_shared_layout_history_layout
  on shared_layout_history (layout_id);

create unique index ux_shared_layout_history_dedup
  on shared_layout_history (profile_id, direction, payload_hash);

-- 6. Active & historical phone-to-PC pairing sessions (enforces XInput slot exclusivity)
create table pairing_sessions (
  id text primary key,
  profile_id text not null references local_profiles(id) on delete cascade,
  host_id text references host_devices(id) on delete set null,
  client_device_id text not null,
  client_device_name text not null,
  transport text not null check (transport in ('wifi', 'usb')),
  player_slot integer not null check (player_slot between 1 and 4),
  emulation_mode text not null default 'xbox360' check (emulation_mode in ('xbox360', 'ds4')),
  status text not null default 'pairing' check (status in ('pairing', 'connected', 'reconnecting', 'disconnected')),
  ping_ms integer not null default 0 check (ping_ms >= 0),
  packet_rate_hz integer not null default 0 check (packet_rate_hz >= 0),
  connected_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  disconnected_at text,
  created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  constraint valid_disconnect check (disconnected_at is null or disconnected_at >= connected_at)
);

create index ix_pairing_sessions_profile_status
  on pairing_sessions (profile_id, status);

create index ix_pairing_sessions_host
  on pairing_sessions (host_id);

create index ix_pairing_sessions_client
  on pairing_sessions (client_device_id);

-- Hard constraint: two active phones can never claim the same XInput player slot (1-4)
create unique index ux_active_player_slot
  on pairing_sessions (profile_id, player_slot)
  where status in ('pairing', 'connected', 'reconnecting');

-- Hard constraint: idempotent reconnect per client device
create unique index ux_active_client_device
  on pairing_sessions (profile_id, client_device_id)
  where status in ('pairing', 'connected', 'reconnecting');

-- 7. Per-profile mobile & PC receiver settings
create table app_settings (
  id text primary key,
  profile_id text not null unique references local_profiles(id) on delete cascade,
  haptics_enabled integer not null default 1 check (haptics_enabled in (0, 1)),
  haptics_strength real not null default 0.7 check (haptics_strength between 0.0 and 1.0),
  stick_deadzone real not null default 0.08 check (stick_deadzone between 0.0 and 0.5),
  stick_sensitivity real not null default 1.0 check (stick_sensitivity between 0.2 and 3.0),
  gyro_sensitivity real not null default 1.0 check (gyro_sensitivity between 0.2 and 3.0),
  gyro_deadzone_deg real not null default 2.0 check (gyro_deadzone_deg between 0.0 and 15.0),
  gyro_invert integer not null default 0 check (gyro_invert in (0, 1)),
  keep_screen_awake integer not null default 1 check (keep_screen_awake in (0, 1)),
  immersive_mode integer not null default 1 check (immersive_mode in (0, 1)),
  preferred_slot integer check (preferred_slot is null or preferred_slot between 1 and 4),
  pc_tcp_port integer not null default 47901 check (pc_tcp_port between 1024 and 65535),
  pc_udp_port integer not null default 47902 check (pc_udp_port between 1024 and 65535),
  pc_minimize_to_tray integer not null default 1 check (pc_minimize_to_tray in (0, 1)),
  pc_auto_start integer not null default 0 check (pc_auto_start in (0, 1)),
  pc_emulation_mode text not null default 'xbox360' check (pc_emulation_mode in ('xbox360', 'ds4')),
  pc_usb_bridge_enabled integer not null default 1 check (pc_usb_bridge_enabled in (0, 1)),
  created_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now')),
  updated_at text not null default (strftime('%Y-%m-%dT%H:%M:%fZ', 'now'))
);
