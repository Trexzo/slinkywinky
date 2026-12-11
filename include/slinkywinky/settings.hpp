#pragma once
#include "slinkywinky/combat.hpp"
#include "slinkywinky/movement.hpp"
#include "slinkywinky/source_movement.hpp"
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
// The caller owns cross-process coordination and the trusted directory.
bool save_settings(const std::filesystem::path& path, const ClientSettings& settings,
                   std::string* error = nullptr);
} // namespace slinkywinky
