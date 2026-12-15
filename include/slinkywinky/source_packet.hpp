#pragma once
// Independently authored, read-only packet-event policies. This header has
// NO sockets, packet buffers, Minecraft/JNI calls or cancellation authority.
#include "slinkywinky/combat.hpp"
#include <cmath>
#include <cstdint>
#include <optional>

namespace slinkywinky {
enum class SourcePacketDirection : unsigned char { Incoming, Outgoing };
enum class SourcePacketKind : unsigned char {
    Other, ClientUseItem, ClientDigging, ClientKeepAlive, ServerKeepAlive,
    ServerVelocity
};
struct SourcePacketEvent {
    std::uint64_t generation=0,sequence=0;
    bool world_valid=false,player_valid=false;
    SourcePacketDirection direction=SourcePacketDirection::Outgoing;
    SourcePacketKind kind=SourcePacketKind::Other;
    // Meaningful only for ClientUseItem, and never an item pointer.
    bool stack_present=false,item_present=false;
    int item_id=-1;
    // Meaningful only for ClientDigging; status 5 is release-use-item.
    int digging_status=0;
    // ServerVelocity is a locally classified incoming *value snapshot*.
    // The source owner must independently establish that the real packet
    // targets its own player. This boolean is NOT such proof by itself.
    std::optional<Knockback> local_velocity{};
    bool velocity_targets_local_player=false;
    // An admitted source owner supplies one bounded sample to the
    // existing independent Velocity policy. Never derive new randomness
    // from a packet pointer or an unauthenticated original dispatcher.
    float velocity_unit_random=0.f;
};
struct PacketPolicyDecision {
    bool no_item_release_consulted=false;
    bool ping_fix_consulted=false;
    bool suppress_release_proposed=false;
    bool suppress_keepalive_proposed=false;
    bool release_armed=false;
    bool velocity_consulted=false;
    // Optional independent POLICY proposal, never a packet edit/write.
    std::optional<Knockback> proposed_velocity{};
};
// Pure input contract: reject direction/type contradictions and borrowed
// item/digging metadata on unrelated packet kinds BEFORE updating state.
inline bool valid_source_packet(const SourcePacketEvent& e) noexcept {
    if(!e.world_valid || !e.player_valid || !e.generation || !e.sequence)
        return false;
    const bool incoming=e.direction==SourcePacketDirection::Incoming;
    if(!incoming && e.direction!=SourcePacketDirection::Outgoing)return false;
    // Preserve one coherent packet identity. Foreign velocity data cannot
    // hitchhike on a keepalive, use-item or digging event.
    if(e.kind!=SourcePacketKind::ServerVelocity &&
       (e.local_velocity.has_value() || e.velocity_targets_local_player ||
        e.velocity_unit_random!=0.f))return false;
    switch(e.kind) {
        case SourcePacketKind::ClientUseItem:
            // A present stack may contain no usable item. It is still a
            // valid new-use observation and must revoke an old lease.
            return !incoming && (!e.item_present || e.stack_present) &&
                e.digging_status==0 &&
                (e.item_present ? e.item_id>=0 && e.item_id<=4095 :
                                  e.item_id==-1);
        case SourcePacketKind::ClientDigging:
            return !incoming && !e.stack_present && !e.item_present &&
                e.item_id==-1 && e.digging_status>=0 &&
                e.digging_status<=15;
        case SourcePacketKind::ClientKeepAlive:
            return !incoming && !e.stack_present && !e.item_present &&
                e.item_id==-1 && e.digging_status==0;
        case SourcePacketKind::ServerKeepAlive:
            return incoming && !e.stack_present && !e.item_present &&
                e.item_id==-1 && e.digging_status==0;
        case SourcePacketKind::ServerVelocity:
            return incoming && !e.stack_present && !e.item_present &&
                e.item_id==-1 && e.digging_status==0 &&
                e.velocity_targets_local_player &&
                e.local_velocity.has_value() &&
                std::isfinite(e.local_velocity->x) &&
                std::isfinite(e.local_velocity->y) &&
                std::isfinite(e.local_velocity->z) &&
                std::isfinite(e.velocity_unit_random) &&
                e.velocity_unit_random>=0.f &&
                e.velocity_unit_random<1.f;
        case SourcePacketKind::Other:
            return !e.stack_present && !e.item_present &&
                e.item_id==-1 && e.digging_status==0;
    }
    return false;
}
class NoItemReleasePolicy final {
public:
    // Mode 0: sword; 1: non-sword; 2: both; bows/rods excluded.
    // These are independent policy proposals, not original code.
    bool evaluate(const SourcePacketEvent& e,unsigned mode) noexcept {
        bool suppress=false;
        if(e.kind==SourcePacketKind::ClientUseItem) {
            armed_=false;
            if(e.item_present && e.stack_present) {
                const int id=e.item_id;
                const bool sword=id==267 || id==268 || id==272 ||
                                 id==276 || id==283;
                const bool excluded=id==261 || id==346;
                armed_=!excluded &&
                       ((mode==0 && sword) ||
                        (mode==1 && !sword) || mode==2);
            }
        } else if(e.kind==SourcePacketKind::ClientDigging && armed_) {
            suppress=e.digging_status==5;
            armed_=false; // one-use lease, including other digging statuses
        }
        return suppress;
    }
    void reset() noexcept { armed_=false; }
    bool armed() const noexcept {return armed_;}
private:
    bool armed_=false;
};
class PingFixPolicy final {
public:
    static bool propose_suppress(const SourcePacketEvent& e) noexcept {
        // Explicitly offline: an adapter must not interpret this as an
        // authorized keepalive cancellation on any live network.
        return e.kind==SourcePacketKind::ClientKeepAlive ||
               e.kind==SourcePacketKind::ServerKeepAlive;
    }
};
} // namespace slinkywinky
