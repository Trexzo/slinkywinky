#pragma once
// Canonical maintained first-party, value-only movement decisions.
// Derived from independently authored reference_compat models with their
// defensive bounds intact. This is not authenticated commercial parity.
// NO game writes, packet manipulation, or native input operations.


// R222: independently authored offline steering policy for the candidate
// Strafe module. Evaluates typed observations only: no Minecraft/JNI writes.
// The public fd9c592 reference defines two native callbacks, but no
// original commercial source or executable instructions are included.
#include <cmath>
#include <optional>

namespace slinkywinky {

inline constexpr unsigned kStrafeSnapshotEvent = 21;
inline constexpr unsigned kStrafeSteeringEvent = 22;

struct StrafeSettings {
    double max_hurt_time = 10.0;
    double strength_air = 1.0;
    double strength_jump = 1.0;
    double strength_ground = 1.0;
    bool require_weapon = false;
};

struct StrafeMotionInput {
    float forward = 0.0f;
    float strafe = 0.0f;
    bool jump_phase = false;
    bool on_ground = true;
    bool weapon_accepted = true;
    int hurt_time = 0;
    float yaw_degrees = 0.0f;
    double motion_x = 0.0;
    double motion_y = 0.0;
    double motion_z = 0.0;
    StrafeSettings settings{};
};

struct StrafeMotionProposal {
    double x = 0.0;
    double y = 0.0;
    double z = 0.0;
};

struct StrafeMotionDecision {
    std::optional<StrafeMotionProposal> proposed_motion{};
};

class StrafeController final {
public:
    void observe_sprinting(bool sprinting) noexcept {
        last_sprinting_ = sprinting;
        observed_ = true;
    }

    void reset() noexcept {
        last_sprinting_ = false;
        observed_ = false;
    }

    bool has_snapshot() const noexcept { return observed_; }

    StrafeMotionDecision evaluate(const StrafeMotionInput& in) const noexcept {
        StrafeMotionDecision out;
        if (!observed_ || (in.forward == 0.0f && in.strafe == 0.0f) ||
            (in.settings.require_weapon && !in.weapon_accepted) ||
            in.hurt_time < 0 || !std::isfinite(in.settings.max_hurt_time) ||
            static_cast<double>(in.hurt_time) > in.settings.max_hurt_time)
            return out;

        if (!std::isfinite(in.forward) || !std::isfinite(in.strafe) ||
            !std::isfinite(in.yaw_degrees) ||
            !std::isfinite(in.motion_x) || !std::isfinite(in.motion_y) ||
            !std::isfinite(in.motion_z) ||
            !std::isfinite(in.settings.strength_air) ||
            !std::isfinite(in.settings.strength_jump) ||
            !std::isfinite(in.settings.strength_ground))
            return out;

        const double strength = in.on_ground ?
            (in.jump_phase ? in.settings.strength_jump :
                             in.settings.strength_ground) :
            in.settings.strength_air;
        // Reject malformed settings rather than asking a future live
        // action adapter to extrapolate or store non-finite motion.
        if (strength <= 0.0 || strength > 1.0)
            return out;

        const bool jump_boost = in.on_ground && in.jump_phase && !last_sprinting_;
        const double horizontal_speed =
            std::hypot(in.motion_x, in.motion_z) + (jump_boost ? 0.2 : 0.0);
        if (!std::isfinite(horizontal_speed) || horizontal_speed == 0.0)
            return out;

        double sideways = in.strafe > 0.0f ? 1.0 :
                          (in.strafe < 0.0f ? -1.0 : 0.0);
        double heading = static_cast<double>(in.yaw_degrees);
        if (in.forward > 0.0f) {
            sideways *= -45.0;
        } else if (in.forward < 0.0f) {
            heading += 180.0;
            sideways *= 45.0;
        } else {
            sideways *= -90.0;
        }
        const double radians = (heading + sideways) *
                               (3.14159265358979323846 / 180.0);
        const double target_x = -std::sin(radians) * horizontal_speed;
        const double target_z =  std::cos(radians) * horizontal_speed;
        const double new_x = in.motion_x + (target_x - in.motion_x) * strength;
        const double new_z = in.motion_z + (target_z - in.motion_z) * strength;
        if (!std::isfinite(new_x) || !std::isfinite(new_z))
            return out;
        out.proposed_motion = StrafeMotionProposal{new_x, in.motion_y, new_z};
        return out;
    }

private:
    bool observed_ = false;
    bool last_sprinting_ = false;
};

} // namespace slinkywinky


// R189: independently authored pure Fast Accel decision. No original source
// copied, no game memory writes, JNI calls, keyboard or network interactions.
#include <cmath>
#include <limits>
#include <optional>

namespace slinkywinky {
inline constexpr unsigned kFastAccelEvent = 22;

struct FastAccelSettings {
    float acceleration = 0.5f;  // interpolation between current and terminal
    bool require_weapon = false;
    bool require_not_damaged = false;
};
struct FastAccelInput {
    float strafe = 0.0f;
    float forward = 0.0f;
    float movement_speed = 0.0f;
    bool sprint_hook = false;
    bool entity_sprinting = false;
    bool on_ground = false;
    bool accepted_weapon = false;
    int hurt_time = 0;
    double motion_x = 0.0;
    double motion_y = 0.0;
    double motion_z = 0.0;
    FastAccelSettings settings{};
};
struct FastAccelMotion { double x = 0.0, y = 0.0, z = 0.0; };
struct FastAccelDecision {
    std::optional<FastAccelMotion> proposed_motion{};
    double target_horizontal_speed = 0.0;
    double current_horizontal_speed = 0.0;
};

class FastAccelController final {
public:
    FastAccelDecision evaluate(const FastAccelInput& in) const noexcept {
        FastAccelDecision out;
        if ((in.forward == 0.0f && in.strafe == 0.0f) ||
            (in.settings.require_weapon && !in.accepted_weapon) ||
            (in.settings.require_not_damaged && in.hurt_time > 0) ||
            !in.on_ground) return out;

        // Fail closed for malformed numeric state. The original callback
        // does not necessarily implement the same guards.
        if (!std::isfinite(in.forward) || !std::isfinite(in.strafe) ||
            !std::isfinite(in.movement_speed) || in.movement_speed < 0.0f ||
            !std::isfinite(in.motion_x) || !std::isfinite(in.motion_y) ||
            !std::isfinite(in.motion_z) ||
            !std::isfinite(in.settings.acceleration) ||
            in.settings.acceleration < 0.0f ||
            in.settings.acceleration > 1.0f) return out;

        const double current = std::hypot(in.motion_x, in.motion_z);
        if (!std::isfinite(current) || current == 0.0) return out;
        out.current_horizontal_speed = current;

        // Use float intermediate input operations to mirror the typed
        // movement-hook contract, then accumulate 20 ticks in double.
        const float length = std::hypot(in.strafe, in.forward);
        if (!std::isfinite(length)) return out;
        const float scale = in.movement_speed /
                            (length > 1.0f ? length : 1.0f);
        const float push_strafe = in.strafe * scale;
        const float push_forward = in.forward * scale;
        const float push_float = std::hypot(push_strafe, push_forward);
        if (!std::isfinite(push_float)) return out;
        const double push = static_cast<double>(push_float);

        constexpr double kGroundFriction = 0.546;
        double terminal = push;
        for (int tick = 0; tick < 19; ++tick)
            terminal = terminal * kGroundFriction + push;
        if (in.sprint_hook && in.entity_sprinting)
            terminal += 0.2;
        if (!std::isfinite(terminal)) return out;
        out.target_horizontal_speed = terminal;
        // Already above target: do NOT slow the player.
        if (current > terminal) return out;

        const double alpha = static_cast<double>(in.settings.acceleration);
        const double next = current + (terminal - current) * alpha;
        const double result_x = in.motion_x / current * next;
        const double result_z = in.motion_z / current * next;
        if (!std::isfinite(result_x) || !std::isfinite(result_z))
            return out;
        out.proposed_motion = FastAccelMotion{result_x, in.motion_y, result_z};
        return out;
    }
};
} // namespace slinkywinky


// R190: independently authored pure Safe Walk policy.
// The actual edge-collision hook belongs to the separate game engine.
// No JNI, Minecraft field writes or movement input injection.
#include <cmath>
#include <optional>

namespace slinkywinky {
inline constexpr unsigned kSafeWalkEvent = 0;

struct SafeWalkSettings {
    bool require_looking_down = false;
    bool require_not_forward = false;
    bool require_holding_blocks = false;
    float motion_multiplier = 1.0f;
};

struct SafeWalkInput {
    bool in_game = false;
    float pitch_degrees = 0.0f;
    float move_forward = 0.0f;
    bool holding_blocks = false;
    bool on_ground = false;
    double motion_x = 0.0;
    double motion_y = 0.0;
    double motion_z = 0.0;
    SafeWalkSettings settings{};
};

struct SafeWalkMotion {
    double x = 0.0;
    double y = 0.0;
    double z = 0.0;
};

struct SafeWalkDecision {
    std::optional<bool> proposed_edge_guard_active{};
    std::optional<SafeWalkMotion> proposed_motion{};
};

class SafeWalkController final {
public:
    SafeWalkDecision evaluate(const SafeWalkInput& in) const noexcept {
        SafeWalkDecision decision;
        if (!in.in_game) return decision;
        // Non-finite settings or comparisons are deliberately rejected,
        // unlike the candidate's unguarded arithmetic.
        if (!std::isfinite(in.pitch_degrees) ||
            !std::isfinite(in.move_forward) ||
            !std::isfinite(in.settings.motion_multiplier) ||
            in.settings.motion_multiplier < 0.0f) return decision;

        if ((in.settings.require_looking_down && in.pitch_degrees < 65.0f) ||
            (in.settings.require_not_forward && in.move_forward > 0.0f) ||
            (in.settings.require_holding_blocks && !in.holding_blocks)) {
            decision.proposed_edge_guard_active = false;
            return decision;
        }
        decision.proposed_edge_guard_active = true;
        // The edge guard remains active airborne or with normal speed.
        if (!in.on_ground || in.settings.motion_multiplier == 1.0f)
            return decision;
        if (!std::isfinite(in.motion_x) || !std::isfinite(in.motion_y) ||
            !std::isfinite(in.motion_z)) return decision;
        const double scalar = static_cast<double>(in.settings.motion_multiplier);
        const double nx = in.motion_x * scalar;
        const double nz = in.motion_z * scalar;
        if (!std::isfinite(nx) || !std::isfinite(nz)) return decision;
        decision.proposed_motion = SafeWalkMotion{nx, in.motion_y, nz};
        return decision;
    }
};
} // namespace slinkywinky
