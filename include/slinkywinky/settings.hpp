#pragma once
#include "slinkywinky/combat.hpp"
#include "slinkywinky/movement.hpp"
#include "slinkywinky/source_movement.hpp"
#include "slinkywinky/source_interaction.hpp"
#include <filesystem>
#include <string>

namespace slinkywinky {
struct ClientSettings {
    unsigned version = 1;
    CombatSettings combat;
    VelocitySettings velocity;
    SprintSettings sprint;
    // Independently supported, disabled-by-default offline movement models.
    // These flags never grant game-thread, keyboard or module execution rights.
    bool strafe_enabled = false;
    StrafeSettings strafe{};
    bool fast_accel_enabled = false;
    FastAccelSettings fast_accel{};
    bool safe_walk_enabled = false;
    SafeWalkSettings safe_walk{};
    // First-party source-input/sprint policies. Defaults preserve the
    // previously supported no-key-write/no-game-action standalone mode.
    bool null_move_enabled = false;
    bool instant_stop_enabled = false;
    bool keep_sprint_enabled = false;
    bool keep_sprint_require_ground = false;
    bool keep_sprint_allow_reduce = false;
    float keep_sprint_multiplier = 1.f;
    // Independent source-interaction models. No packets or game writes.
    bool no_slow_enabled = false;
    NoSlowSettings no_slow{};
    bool no_hit_delay_enabled = false;
    unsigned no_hit_delay_mode = 0;
    bool item_use_fix_enabled = false;
    bool no_use_delay_enabled = false;
    bool no_use_delay_allow_desync = false;
    // Pure observed packet-event policy flags, never live network actions.
    bool no_item_release_enabled = false;
    unsigned no_item_release_mode = 0; // 0 sword, 1 non-sword, 2 both
    bool ping_fix_enabled = false;
    bool backtrack_enabled = false;
    unsigned backtrack_ms = 100;
};

// Parser is strict: invalid versions, duplicates, ranges and non-finite numbers
// are errors, not partially applied settings. Unknown keys are ignored to
// support forward-compatible profiles. Input is bounded to 64 KiB, uses
// locale-independent decimal numbers and rejects embedded NUL bytes.
struct SettingsResult {
    ClientSettings settings;
    bool valid = false;
    std::string error;
};
SettingsResult parse_settings(const std::string& document);
std::string serialize_settings(const ClientSettings& settings);
SettingsResult load_settings(const std::filesystem::path& path);
// Local standalone persistence: preserve a valid existing file as .bak,
// refuse corrupt existing files, publish using a unique scratch directory.
// Uses the same cooperative cross-process named document gate on Windows
// as StandalonePreviewApplication; POSIX gating remains process-local.
// Nested calls from an already-admitted GUI owner are reentrant.
// Trusted parent directories and external uncooperative writers remain
// outside the guarantee. The two files are not crash-durable as a unit.
bool save_settings(const std::filesystem::path& path, const ClientSettings& settings,
                   std::string* error = nullptr);
} // namespace slinkywinky
