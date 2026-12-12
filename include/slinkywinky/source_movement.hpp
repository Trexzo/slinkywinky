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

// Canonical companion input and sprint lifecycle models.

// R180: independently authored offline Null Move movement-key policy.
// No JVM, input hooks, game state mutation, native module code or binaries.
#include <array>
#include <optional>

namespace slinkywinky {
enum class MoveKey : unsigned { forward = 0, left = 1, back = 2, right = 3 };
inline constexpr unsigned kMovementKeys = 4;

struct NullMoveInput {
    bool in_game = false;
    int ticks_existed = 0;
    // A key's effective game-pressed state entering this particular tick.
    std::array<bool, kMovementKeys> game_pressed{};
    // Whether the corresponding physical key is still being held.
    std::array<bool, kMovementKeys> physically_held{};
};

struct NullMoveDecision {
    std::array<bool, kMovementKeys> resulting_game_pressed{};
    std::array<std::optional<bool>, kMovementKeys> overrides{};
};

// Models the sequential original candidate key handling order:
// forward, left, back, right. Newly-pressed effective keys take precedence
// over their opposing direction; when released, previously held opposite
// keys may be restored according to physical key state.
// This is a TEST-ONLY proposed key state. It never writes a key binding.
class NullMoveController final {
public:
    NullMoveDecision evaluate(const NullMoveInput& input) noexcept {
        NullMoveDecision result;
        result.resulting_game_pressed = input.game_pressed;
        if (!input.in_game) return result;
        constexpr std::array<unsigned, kMovementKeys> opposite{2, 3, 0, 1};
        for (unsigned key = 0; key < kMovementKeys; ++key) {
            const unsigned other = opposite[key];
            const bool down = result.resulting_game_pressed[key];
            const bool opposite_down = result.resulting_game_pressed[other];
            if (down) {
                if (last_held_tick_[key] == 0 && opposite_down) {
                    result.resulting_game_pressed[other] = false;
                    result.overrides[other] = false;
                }
                // Source candidate uses 0 as the sentinel for "not held".
                // On tick 0 it also stores 0, matching that behavior.
                last_held_tick_[key] = input.ticks_existed;
            } else if (last_held_tick_[key] != 0) {
                last_held_tick_[key] = 0;
                if (input.physically_held[other]) {
                    result.resulting_game_pressed[other] = true;
                    result.overrides[other] = true;
                }
            } else {
                last_held_tick_[key] = 0;
            }
        }
        return result;
    }

    void reset() noexcept { last_held_tick_.fill(0); }
    const std::array<int, kMovementKeys>& last_held_tick() const noexcept {
        return last_held_tick_;
    }

private:
    std::array<int, kMovementKeys> last_held_tick_{};
};
} // namespace slinkywinky


// R181: independently authored Instant Stop *offline decision*.
// Uses a verified candidate movement comparison, never touches game keys,
// JNI, native hooks, player memory, or upstream proprietary code.

#include <algorithm>
#include <array>
#include <initializer_list>
#include <utility>
#include <cmath>
#include <cstdint>
#include <limits>
#include <optional>

namespace slinkywinky {

enum class InstantStopPhase : unsigned char { idle, watching_forward, counter_active };
enum class InstantStopChoice : unsigned char {
    none, back_right, back_only, back_left
};

struct InstantStopInput {
    bool in_game = false;
    bool forward_pressed = false; // effective forward key state
    bool on_ground = false;
    bool sprinting = false;
    std::array<bool, kMovementKeys> physically_held{}; // F L B R
    double motion_x = 0.0;
    double motion_z = 0.0;
    float yaw_degrees = 0.0f;
    float land_movement_factor = 0.0f;
};

struct InstantStopDecision {
    InstantStopChoice choice = InstantStopChoice::none;
    InstantStopPhase phase = InstantStopPhase::idle;
    std::array<std::optional<bool>, kMovementKeys> overrides{};
    double predicted_speed_squared = 0.0;
};

class InstantStopController final {
public:
    InstantStopDecision evaluate(const InstantStopInput& in) noexcept {
        InstantStopDecision out;
        out.phase = phase_;
        out.predicted_speed_squared = squared(in.motion_x, in.motion_z);
        if (!in.in_game) {
            // Fail-closed world exit: stale simulated counter key ownership
            // must not continue. This is stricter than the candidate's
            // observable out-of-game branch; actual game key reset is NOT done.
            if (phase_ == InstantStopPhase::counter_active)
                restore(in, out);
            reset();
            out.phase = phase_;
            return out;
        }
        if (phase_ == InstantStopPhase::counter_active) {
            restore(in, out);
            phase_ = InstantStopPhase::idle;
            out.phase = phase_;
            return out;
        }
        if (phase_ == InstantStopPhase::idle) {
            if (in.forward_pressed) phase_ = InstantStopPhase::watching_forward;
            out.phase = phase_;
            return out;
        }
        // In flight, or while forward remains held, preserve the watch phase.
        if (in.forward_pressed || !in.on_ground) return out;
        // Reject NaN/Inf and negative movement factors; do not generate a
        // potentially dangerous synthetic counter-key proposal.
        if (!std::isfinite(in.motion_x) || !std::isfinite(in.motion_z) ||
            !std::isfinite(in.yaw_degrees) ||
            !std::isfinite(in.land_movement_factor) ||
            in.land_movement_factor < 0.0f) {
            phase_ = InstantStopPhase::idle;
            out.phase = phase_;
            return out;
        }
        const double speed = static_cast<double>(in.land_movement_factor) /
                             (in.sprinting ? 1.3 : 1.0);
        double best = out.predicted_speed_squared;
        InstantStopChoice chosen = InstantStopChoice::none;
        for (const auto& [strafe, choice] : {
                 std::pair<float, InstantStopChoice>{-1.0f, InstantStopChoice::back_right},
                 std::pair<float, InstantStopChoice>{ 0.0f, InstantStopChoice::back_only},
                 std::pair<float, InstantStopChoice>{ 1.0f, InstantStopChoice::back_left}
             }) {
            const auto delta = predicted_push(in.yaw_degrees, -1.0f, strafe, speed);
            const double candidate = squared(in.motion_x + delta[0],
                                             in.motion_z + delta[1]);
            // Strict improvement ensures the original candidate's
            // back-right -> back-only -> back-left tie preference.
            if (candidate < best) {
                best = candidate;
                chosen = choice;
            }
        }
        out.predicted_speed_squared = best;
        out.choice = chosen;
        if (chosen != InstantStopChoice::none) {
            out.overrides[static_cast<unsigned>(MoveKey::back)] = true;
            out.overrides[static_cast<unsigned>(MoveKey::left)] =
                chosen == InstantStopChoice::back_left;
            out.overrides[static_cast<unsigned>(MoveKey::right)] =
                chosen == InstantStopChoice::back_right;
            phase_ = InstantStopPhase::counter_active;
        } else {
            phase_ = InstantStopPhase::idle;
        }
        out.phase = phase_;
        return out;
    }

    void reset() noexcept { phase_ = InstantStopPhase::idle; }
    InstantStopPhase phase() const noexcept { return phase_; }

private:
    static double squared(double x, double z) noexcept { return x*x + z*z; }

    // Derived from the original candidate's public movement math invariants;
    // numerical rounding is not claimed to be bit-for-bit original.
    static std::array<double, 2> predicted_push(float yaw, float forward,
                                                 float strafe, double speed) noexcept {
        constexpr float friction = 0.9800000190734863f;
        constexpr float one = 0.9999998211860657f;
        constexpr double pi = 3.14159265358979323846;
        forward *= friction;
        strafe *= friction;
        const float magnitude_squared = forward*forward + strafe*strafe;
        if (magnitude_squared < 0.0001f) return {0.0, 0.0};
        const double normalizer = std::max(1.0,
                                          std::sqrt(static_cast<double>(magnitude_squared)));
        const double k = speed * static_cast<double>(one) / normalizer;
        const double f = static_cast<double>(forward) * k;
        const double s = static_cast<double>(strafe) * k;
        const double radians = static_cast<double>(yaw) * pi / 180.0;
        const double sn = std::sin(radians), cs = std::cos(radians);
        return {s*cs - f*sn, f*cs + s*sn};
    }

    static void restore(const InstantStopInput& in,
                        InstantStopDecision& out) noexcept {
        for (auto key : {MoveKey::back, MoveKey::left, MoveKey::right})
            out.overrides[static_cast<unsigned>(key)] =
                in.physically_held[static_cast<unsigned>(key)];
    }
    InstantStopPhase phase_ = InstantStopPhase::idle;
};
} // namespace slinkywinky


// R202: independently authored, typed offline Keep Sprint state machine.
// Based on source-grounded event phases in the candidate references.
// Does not interact with Minecraft, JNI, keyboard input or combat.
#include <cmath>
#include <optional>

namespace slinkywinky {

inline constexpr unsigned kKeepSprintAttackEvent = 14;
inline constexpr unsigned kKeepSprintPostEvent = 15;
inline constexpr unsigned kKeepSprintUpdateEvent = 17;

struct KeepSprintMotion {
    double x = 0.0;
    double y = 0.0;
    double z = 0.0;
};

struct KeepSprintAttackInput {
    bool phase_active = false;
    bool in_game = false;
    bool player_present = false;
    bool sprinting = false;
    // The candidate native random_chance() call is modelled as an
    // externally provided deterministic result, not an invented RNG.
    bool chance_succeeded = false;
    KeepSprintMotion motion{};
};

struct KeepSprintAttackDecision {
    bool armed = false;
};

struct KeepSprintPostInput {
    bool phase_active = false;
    bool player_present = false;
    bool on_ground = false;
    int ticks_existed = 0;
    int last_attacker_time = 0;
    bool target_valid = false;
    bool require_on_ground = false;
    bool allow_reduce = false;
    float motion_multiplier = 1.0f;
};

struct KeepSprintPostDecision {
    std::optional<KeepSprintMotion> proposed_motion{};
    bool sprint_reapply_pending = false;
};

struct KeepSprintUpdateInput {
    bool player_present = false;
};

struct KeepSprintUpdateDecision {
    bool propose_set_sprinting = false;
};

class KeepSprintController final {
public:
    KeepSprintAttackDecision on_attack(const KeepSprintAttackInput& input) noexcept {
        // The original before-hit callback ignores inactive phases without
        // changing the previously armed state.
        if (!input.phase_active) return {armed_};
        armed_ = input.in_game && input.player_present && input.sprinting &&
                 input.chance_succeeded && finite(input.motion);
        if (armed_) saved_motion_ = input.motion;
        return {armed_};
    }

    KeepSprintPostDecision on_attack_post(const KeepSprintPostInput& input) noexcept {
        KeepSprintPostDecision decision;
        if (!armed_ || !input.phase_active || !input.player_present ||
            (input.require_on_ground && !input.on_ground) ||
            input.ticks_existed != input.last_attacker_time ||
            (input.allow_reduce && input.target_valid) ||
            !std::isfinite(input.motion_multiplier) ||
            input.motion_multiplier < 0.0f)
            return decision;
        const double mult = static_cast<double>(input.motion_multiplier);
        KeepSprintMotion candidate{saved_motion_.x * mult,
                                   saved_motion_.y,
                                   saved_motion_.z * mult};
        // Defensive divergence: avoid emitting invalid motion proposals
        // when a setting or earlier state is malformed.
        if (!finite(candidate)) return decision;
        saved_motion_ = candidate;
        pending_ = true;
        decision.proposed_motion = saved_motion_;
        decision.sprint_reapply_pending = true;
        return decision;
    }

    KeepSprintUpdateDecision on_player_update(
        const KeepSprintUpdateInput& input) noexcept {
        // Consuming the pending flag even if the player is missing matches
        // both candidate native and Java lifecycle semantics.
        const bool was_pending = pending_;
        pending_ = false;
        return {was_pending && input.player_present};
    }

    void reset() noexcept {
        armed_ = false;
        pending_ = false;
        saved_motion_ = {};
    }

    bool armed() const noexcept { return armed_; }
    bool pending_reapply() const noexcept { return pending_; }
    KeepSprintMotion saved_motion() const noexcept { return saved_motion_; }

private:
    static bool finite(const KeepSprintMotion& motion) noexcept {
        return std::isfinite(motion.x) && std::isfinite(motion.y) &&
               std::isfinite(motion.z);
    }

    KeepSprintMotion saved_motion_{};
    bool armed_ = false;
    bool pending_ = false;
};

} // namespace slinkywinky
