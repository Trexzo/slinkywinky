#pragma once
// First-party, value-only use/input/attack decisions.
// Independent semantics; never writes game state, packets, keys or JNI.


// R182: independent, pure offline No Slow input-scaling decision. No JVM/game I/O.
#include <cmath>

namespace slinkywinky {
inline constexpr unsigned kNoSlowEvent = 21;

struct NoSlowSettings {
    float bow_multiplier = 1.0f;
    float sword_multiplier = 1.0f;
    float consumable_multiplier = 1.0f;
};

struct NoSlowInput {
    bool using_item = false;
    bool held_item_present = false;
    int item_id = -1;
    float strafe = 0.0f;
    float forward = 0.0f;
    NoSlowSettings settings{};
};

struct NoSlowDecision {
    bool replace_input = false;
    float strafe = 0.0f;
    float forward = 0.0f;
};

class NoSlowController final {
public:
    NoSlowDecision evaluate(const NoSlowInput& input) const noexcept {
        NoSlowDecision out{false, input.strafe, input.forward};
        if (!input.using_item || !input.held_item_present) return out;
        float multiplier = input.settings.consumable_multiplier;
        if (input.item_id == 261) {
            multiplier = input.settings.bow_multiplier;
        } else if (input.item_id == 267 || input.item_id == 268 ||
                   input.item_id == 272 || input.item_id == 276 ||
                   input.item_id == 283) {
            multiplier = input.settings.sword_multiplier;
        }
        // The reference hook rescales input already slowed to 0.2x.
        // We deliberately reject nonfinite/negative magnitudes instead
        // of propagating unsafe proposals into a downstream adapter.
        if (!std::isfinite(multiplier) || multiplier < 0.0f ||
            !std::isfinite(input.strafe) || !std::isfinite(input.forward))
            return out;
        const double factor = static_cast<double>(multiplier) / 0.2;
        const double strafe = static_cast<double>(input.strafe) * factor;
        const double forward = static_cast<double>(input.forward) * factor;
        if (!std::isfinite(strafe) || !std::isfinite(forward) ||
            std::abs(strafe) > 3.402823466e38 ||
            std::abs(forward) > 3.402823466e38)
            return out;
        out.replace_input = true;
        out.strafe = static_cast<float>(strafe);
        out.forward = static_cast<float>(forward);
        return out;
    }
};
} // namespace slinkywinky


// R183: independently authored, offline-only No Hit Delay decision.
// Does not access JVM state, clear Minecraft fields or synthesize inputs.
namespace slinkywinky {
inline constexpr unsigned kNoHitDelayEvent = 14;

struct NoHitDelayInput {
    bool attack_click = false;
    bool jvm_ready = false;
    int left_click_counter = 0;
    unsigned mode = 0;                  // 0: always clear; 1: selective
    bool target_present = false;
    int target_type_ordinal = 0;       // candidate: 0 denotes miss
    bool player_using_item = false;
};

struct NoHitDelayDecision {
    bool clear_click_counter = false;  // proposed new counter is zero
    bool swing_arm = false;            // proposed arm-swing only; no real input
};

class NoHitDelayController final {
public:
    NoHitDelayDecision evaluate(const NoHitDelayInput& in) const noexcept {
        if (!in.attack_click || !in.jvm_ready || in.left_click_counter <= 0)
            return {};
        if (in.mode == 1 &&
            (!in.target_present || in.target_type_ordinal == 0)) {
            // The candidate's selective mode only swings on a miss,
            // provided the player is not already using an item.
            return {false, !in.player_using_item};
        }
        return {true, false};
    }
};
} // namespace slinkywinky


// R185: independent offline Item Use Fix. Never writes JVM/game state.
#include <optional>
namespace slinkywinky {
inline constexpr unsigned kItemUseFixBeforeEvent=14;
inline constexpr unsigned kItemUseFixAfterEvent=15;
struct ItemUseFixInput {bool skip=false; bool hitting_block=false;};
struct ItemUseFixDecision {
    std::optional<bool> proposed_hitting_block{};
    bool restore_pending=false;
};
class ItemUseFixController final {
public:
    ItemUseFixDecision before(const ItemUseFixInput& in) noexcept {
        ItemUseFixDecision out;
        if (!in.skip) {
            restore_pending_=in.hitting_block;
            if (in.hitting_block) out.proposed_hitting_block=false;
        }
        out.restore_pending=restore_pending_;
        return out;
    }
    ItemUseFixDecision after(const ItemUseFixInput& in) noexcept {
        ItemUseFixDecision out;
        if (restore_pending_ && !in.skip) out.proposed_hitting_block=true;
        // The candidate does not clear this flag in the after handler.
        out.restore_pending=restore_pending_;
        return out;
    }
    bool restore_pending() const noexcept {return restore_pending_;}
    void reset() noexcept {restore_pending_=false;}
private:
    bool restore_pending_=false;
};
} // namespace slinkywinky


// R184: first-party offline No Use Delay decision. It never writes game
// key states or calls Java/JNI; the original candidate is not executed.
#include <optional>

namespace slinkywinky {
inline constexpr unsigned kNoUseDelayEvent = 18;

struct NoUseDelayInput {
    bool in_game = false;
    bool use_key_down = false;      // effective state sampled before slot check
    bool physical_use_held = false; // physical key held, used on slot restoration
    int selected_slot = 0;
    int use_ticks_left = 0;
    bool allow_desync = false;
};

struct NoUseDelayDecision {
    std::optional<bool> proposed_use_key_pressed{};
    int tracked_remaining_ticks = 0;
    int tracked_slot = 0;
};

// Offline model of the observed candidate decision sequence. In particular,
// a slot change restores the physically held key before the pre-sampled
// effective use-key check; early desync release is optional.
class NoUseDelayController final {
public:
    NoUseDelayDecision evaluate(const NoUseDelayInput& input) noexcept {
        NoUseDelayDecision result;
        if (!input.in_game) {
            remaining_ticks_ = 0;
            return snapshot(result);
        }
        if (input.selected_slot != last_slot_) {
            remaining_ticks_ = 0;
            last_slot_ = input.selected_slot;
            result.proposed_use_key_pressed = input.physical_use_held;
        }
        if (!input.use_key_down) return snapshot(result);
        if (remaining_ticks_ <= 0) {
            remaining_ticks_ = input.use_ticks_left;
            return snapshot(result);
        }
        --remaining_ticks_;
        if (remaining_ticks_ == 0 ||
            (input.use_ticks_left == 0 && input.allow_desync)) {
            result.proposed_use_key_pressed = false;
        }
        return snapshot(result);
    }

    void reset() noexcept {
        remaining_ticks_ = 0;
        last_slot_ = 0;
    }
    int remaining_ticks() const noexcept { return remaining_ticks_; }
    int last_slot() const noexcept { return last_slot_; }

private:
    NoUseDelayDecision snapshot(NoUseDelayDecision value) const noexcept {
        value.tracked_remaining_ticks = remaining_ticks_;
        value.tracked_slot = last_slot_;
        return value;
    }
    int remaining_ticks_ = 0;
    int last_slot_ = 0;
};
} // namespace slinkywinky
