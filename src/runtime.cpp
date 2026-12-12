#include "slinkywinky/runtime.hpp"
#include <cmath>
#include <stdexcept>
#include <utility>

namespace slinkywinky {
namespace {
// The mailbox is a producer/consumer queue, never a second lifecycle
// owner. Release and world transition are exclusive to the existing
// HostSession/RuntimeMailbox owner methods, not submitted actions.
bool admitted_producer_command(CommandKind kind,float first,float second) noexcept {
    if(!std::isfinite(first) || !std::isfinite(second))return false;
    switch(kind) {
        case CommandKind::set_rotation:
            return true;
        case CommandKind::set_attack:
        case CommandKind::set_block:
            return (first==0.f || first==1.f) && second==0.f;
        case CommandKind::attack_pulse:
            return first==0.f && second==0.f;
        case CommandKind::release_all:
        case CommandKind::world_changed:
            return false;
    }
    return false; // Reject unknown future/forged underlying enum values.
}
}
RuntimeMailbox::RuntimeMailbox(std::size_t capacity) : capacity_(capacity) {
    if (!capacity) throw std::invalid_argument("mailbox capacity must be positive");
}
bool RuntimeMailbox::is_owner() const noexcept { return owner_ == std::this_thread::get_id(); }
bool RuntimeMailbox::attach_owner() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (phase_ != RuntimePhase::detached && phase_ != RuntimePhase::stopped) return false;
    owner_ = std::this_thread::get_id();
    phase_ = RuntimePhase::attached;
    queue_.clear();
    overflowed_=false;
    return true;
}
bool RuntimeMailbox::begin_world() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!is_owner() || phase_ != RuntimePhase::attached) return false;
    ++generation_;
    phase_ = RuntimePhase::running;
    queue_.clear();
    overflowed_=false;
    return true;
}
bool RuntimeMailbox::submit(CommandKind kind, float first, float second) {
    // Without a source epoch only the synchronous owner may submit.
    if(!admitted_producer_command(kind,first,second))return false;
    std::lock_guard<std::mutex> lock(mutex_);
    if(!is_owner() || phase_!=RuntimePhase::running)return false;
    if(overflowed_)return false; // loss cannot be hidden by draining
    if(queue_.size()>=capacity_) {
        overflowed_=true; // A valid active-world command was lost.
        return false;
    }
    queue_.push_back({kind,generation_,++sequence_,first,second});
    return true;
}
bool RuntimeMailbox::submit_for_generation(
        std::uint64_t source_generation,CommandKind kind,
        float first,float second) {
    // Compare the source epoch under the SAME lock as world rotation:
    // delayed producers cannot be relabeled or consume sequence/capacity.
    if(source_generation==0u ||
       !admitted_producer_command(kind,first,second))return false;
    std::lock_guard<std::mutex> lock(mutex_);
    if(phase_!=RuntimePhase::running ||
       generation_!=source_generation)return false;
    if(overflowed_)return false; // loss cannot be hidden by draining
    if(queue_.size()>=capacity_) {
        overflowed_=true; // Only the current source epoch can fault it.
        return false;
    }
    queue_.push_back({kind,source_generation,++sequence_,first,second});
    return true;
}
std::vector<Command> RuntimeMailbox::drain() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!is_owner() || phase_ != RuntimePhase::running) return {};
    std::vector<Command> result;
    result.reserve(queue_.size());
    while (!queue_.empty()) {
        auto command = queue_.front();
        queue_.pop_front();
        if (command.generation == generation_) result.push_back(command);
    }
    return result;
}
bool RuntimeMailbox::world_changed() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!is_owner() || phase_ != RuntimePhase::running) return false;
    queue_.clear();
    overflowed_=false;
    ++generation_;
    phase_ = RuntimePhase::attached;
    return true;
}
bool RuntimeMailbox::shutdown() {
    std::lock_guard<std::mutex> lock(mutex_);
    if (!is_owner() || phase_ == RuntimePhase::detached || phase_ == RuntimePhase::stopped) return false;
    queue_.clear();
    overflowed_=false;
    ++generation_;
    phase_ = RuntimePhase::stopped;
    return true;
}
bool RuntimeMailbox::on_owner_thread() const {
    std::lock_guard<std::mutex> lock(mutex_);
    return is_owner();
}
RuntimePhase RuntimeMailbox::phase() const {
    std::lock_guard<std::mutex> lock(mutex_);
    return phase_;
}
std::uint64_t RuntimeMailbox::generation() const {
    std::lock_guard<std::mutex> lock(mutex_);
    return generation_;
}
std::size_t RuntimeMailbox::queued() const {
    std::lock_guard<std::mutex> lock(mutex_);
    return queue_.size();
}
bool RuntimeMailbox::overflowed() const {
    std::lock_guard<std::mutex> lock(mutex_);
    return overflowed_;
}
PacketHoldQueue::PacketHoldQueue(std::size_t capacity): max_pending_(capacity) {
    if (!capacity) throw std::invalid_argument("packet capacity must be positive");
}
bool PacketHoldQueue::enqueue(std::uint32_t identifier, std::uint64_t received_ms,
                               std::uint64_t generation) {
    if (queue_.size() >= max_pending_) return false;
    if (!queue_.empty() && (received_ms < queue_.back().received_ms ||
                            generation != queue_.back().generation)) return false;
    queue_.push_back({identifier, received_ms, generation});
    return true;
}
std::vector<PacketNotice> PacketHoldQueue::expire(std::uint64_t now_ms, std::uint64_t max_delay_ms,
                                                   std::uint64_t generation) {
    std::vector<PacketNotice> result;
    while (!queue_.empty()) {
        const auto& front = queue_.front();
        if (front.generation != generation) { queue_.pop_front(); continue; }
        if (now_ms < front.received_ms || now_ms-front.received_ms < max_delay_ms) break;
        result.push_back(front);
        queue_.pop_front();
    }
    return result;
}
std::vector<PacketNotice> PacketHoldQueue::release_all(std::uint64_t generation) {
    std::vector<PacketNotice> result;
    while (!queue_.empty()) {
        if (queue_.front().generation == generation) result.push_back(queue_.front());
        queue_.pop_front();
    }
    return result;
}
void PacketHoldQueue::discard_all() noexcept { queue_.clear(); }
} // namespace slinkywinky
