# Standalone host-session trace replay

This first-party utility reuses the canonical HostSession, validated ClientSettings,
RuntimeMailbox and world lifecycle. It is not game injection, packet interception,
input automation, or authenticated original-Slinky parity.

Commands, from a built standalone directory:

~~~text
slinkywinky_offline_demo
slinkywinky_offline_demo path/to/profile.conf
slinkywinky_offline_demo --trace path/to/trace.csv
slinkywinky_offline_demo --trace path/to/trace.csv path/to/profile.conf
~~~

Existing default use retains the original 30-row time/attack/edge/rotation CSV
contract, but now exercises the configured HostSession instead of bypassing it.

Trace grammar: one ASCII record per line, comments beginning with #, no quoting.
Event records are exactly "start", "leave" or "shutdown". Tick records are:

~~~text
tick,time_ms,world_valid,gui_open,mouse_left,mouse_right,holding_weapon,sprinting,hurt_time,last_attacker_time,yaw,pitch,target_distance,target_visible,target_alive
~~~

The line above is the SCHEMA, not a literal data row. The committed acceptance
fixture in tests/fixtures/standalone_host_trace.csv is a valid sample.
Flags use 0/1, time is an unsigned millisecond counter, and target distance
0 means no target with both target flags 0. A positive distance creates a
synthetic independent target at (distance, 0, 0) solely for the existing C++
decision model; this does not read a Minecraft entity.

The runner requires an explicit start, at least one tick and final shutdown.
Leave and shutdown emit release receipts without executing commands. A
source-clock rewind or missing world causes the canonical host to fail
closed; further active ticks require another explicit start. Per-event CSV
reports validity, generation, attack proposal, command count and release
count. Summary TRACE_REPLAY_PASS displays ticks, starts, release receipts,
attack proposals and refused ticks, not externally observed actions.

The trace is bounded to 10,000 rows of 512 bytes maximum; malformed or
out-of-order records fail with line-numbered errors. The preexisting v1
settings parser validates any supplied profile. Replay never writes files,
runs a game, adds a dispatcher or grants module authority.

This improves reproducibility for independent supported standalone C++ code;
it does not replace Java8, JNI, live original-game, provenance or 66-module
original-parity acceptance gates.

## Explicit profile and delayed-packet transactions

The replay grammar also accepts these offline-only records:

~~~text
profile,standalone_host_disabled.conf
packet,41,100
~~~

`profile` loads a strictly validated version-1 settings document from the
**same directory as the trace**. Only ASCII filenames of at most 96 characters
(letters, digits, dot, underscore and hyphen) are admitted. Path separators,
traversal and absolute paths are refused. An unchanged profile is idempotent.
A changed profile during a running world produces one old-generation release
and requires an explicit `start` before further active ticks. The profile event
does not save or modify any file.

`packet` queues only a nonzero 32-bit identity and an unsigned receipt
timestamp in the existing bounded `PacketHoldQueue`; no packet contents are
read, retained, transmitted or intercepted. A packet record requires a
running world. Subsequent tick rows report `packet_releases`, and the final
summary reports accepted profile requests, profile-triggered restarts,
queued packet identities and expired/released identities. Packet notices
remaining at world retirement are discarded rather than replayed.

Trace lines are read with a fixed-size buffer, so even malformed oversized
input is rejected **before** any unbounded line allocation. The added
standalone fixtures exercise idempotent profiles, profile-switch retirement,
packet delay/expiry, refused ticks before explicit restart, unsafe filenames,
invalid event phase and oversized lines. These are native decision receipts,
not genuine network or gameplay operations.
