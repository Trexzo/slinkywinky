#pragma once
#include "slinkywinky/observation.hpp"
#include <cstdint>
#include <mutex>
#include <optional>
#include <thread>

namespace slinkywinky {

struct PublishedObservation {
    ObservationStatus status;
    std::uint64_t sequence = 0;
};

// Shared first-party admission contract for value-only HUD snapshots.
// The sequence and accepted tick must advance; an observer can skip sequence
// numbers when best-effort IPC publication loses an intermediate frame.
// This deliberately does not grant game input, rendering or module authority.
inline bool observation_continues(
        const PublishedObservation& previous,
        const PublishedObservation& next) noexcept {
    return next.sequence>previous.sequence &&
           next.status.valid_ticks>previous.status.valid_ticks &&
           next.status.generation>=previous.status.generation &&
           next.status.time_ms>=previous.status.time_ms;
}

// Re-reading the same unchanged publication is allowed; republishing an
// altered payload under an old sequence is not.
inline bool same_published_observation(
        const PublishedObservation& a,
        const PublishedObservation& b) noexcept {
    return a.sequence==b.sequence &&
           a.status.valid_ticks==b.status.valid_ticks &&
           a.status.session_transitions==b.status.session_transitions &&
           a.status.generation==b.status.generation &&
           a.status.time_ms==b.status.time_ms &&
           a.status.flags==b.status.flags &&
           a.status.target_distance==b.status.target_distance &&
           a.status.eye_y==b.status.eye_y &&
           a.status.yaw==b.status.yaw &&
           a.status.pitch==b.status.pitch;
}

// In-process, read-only, fixed-capacity client-thread -> render-thread handoff.
// The owning game thread publishes a copy only AFTER the C++ engine accepts a
// zero-action frame. Other threads can read coherent copies; no JVM pointers or
// render hooks are stored here. The owner must revoke the mailbox on shutdown.
class HudSnapshotMailbox {
public:
    HudSnapshotMailbox() noexcept;
    HudSnapshotMailbox(const HudSnapshotMailbox&) = delete;
    HudSnapshotMailbox& operator=(const HudSnapshotMailbox&) = delete;

    bool publish(const ObservationStatus& status) noexcept;
    std::optional<PublishedObservation> read() const noexcept;
    bool revoke() noexcept;
private:
    const std::thread::id owner_;
    mutable std::mutex mutex_;
    std::optional<PublishedObservation> latest_;
    bool revoked_ = false;
};

} // namespace slinkywinky
