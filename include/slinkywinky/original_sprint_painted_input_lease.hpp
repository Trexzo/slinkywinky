#pragma once
// R516: source-painted Sprint input INTENT only, never a request/ACK.
// The original GL11 owner publishes one exact source tick/frame and
// source-derived Sprint switch rectangle. A future game-owner tick may
// consume ONE matching source callback candidate. This never changes
// the game's Sprint key, native manager selection or gameplay output.
#include <cstdint>
#include <optional>
#include <thread>

namespace slinkywinky {
struct OriginalSprintPaintedSwitch final {
    std::uint64_t source_tick=0,world_generation=0,frame_sequence=0;
    int framebuffer_width=0,framebuffer_height=0;
    int left=0,top=0,right=0,bottom=0;
    int catalog_index=-1,preview_origin=0;
};
struct OriginalSprintInputIntent final {
    std::uint64_t candidate_id=0,painted_tick=0,observed_tick=0;
    std::uint64_t world_generation=0,frame_sequence=0;
    int catalog_index=25;
    bool native_module_request=false;
    bool native_module_ack=false;
};
class OriginalSprintPaintedInputLease final {
public:
    OriginalSprintPaintedInputLease() noexcept:
        owner_(std::this_thread::get_id()) {}
    OriginalSprintPaintedInputLease(const OriginalSprintPaintedInputLease&)=delete;
    OriginalSprintPaintedInputLease& operator=(const OriginalSprintPaintedInputLease&)=delete;

    bool publish(const OriginalSprintPaintedSwitch& source) noexcept {
        if(std::this_thread::get_id()!=owner_ ||
           source.source_tick==0 || source.world_generation==0 ||
           source.frame_sequence==0 ||
           source.catalog_index!=25 || source.preview_origin!=1 ||
           source.framebuffer_width<320 || source.framebuffer_width>8192 ||
           source.framebuffer_height<240 || source.framebuffer_height>8192 ||
           source.left<0 || source.top<0 ||
           source.right>source.framebuffer_width ||
           source.bottom>source.framebuffer_height ||
           source.right-source.left<4 || source.bottom-source.top<4 ||
           (painted_ && (source.frame_sequence<=painted_->frame_sequence ||
              source.source_tick<painted_->source_tick ||
              source.world_generation<painted_->world_generation))) {
            revoke();
            return false;
        }
        painted_=source;
        return true;
    }

    std::optional<OriginalSprintInputIntent> consume(
            std::uint64_t candidate_id,std::uint64_t frame_sequence,
            std::uint64_t current_source_tick,
            std::uint64_t current_world_generation,int button,
            int down_x,int down_y,int up_x,int up_y) noexcept {
        if(std::this_thread::get_id()!=owner_)return std::nullopt;
        const auto painted=painted_;
        // A failed attempt retires this painted frame too: a caller may
        // not retry with newly fabricated coordinates or another ID.
        painted_.reset();
        if(!painted || candidate_id==0 || candidate_id<=last_candidate_id_ ||
           current_source_tick==0 || current_source_tick<=painted->source_tick ||
           current_source_tick-painted->source_tick!=1 ||
           current_world_generation!=painted->world_generation ||
           frame_sequence!=painted->frame_sequence || button!=0)
            return std::nullopt;
        const auto inside=[&](int x,int y) noexcept {
            return x>=painted->left && x<painted->right &&
                   y>=painted->top && y<painted->bottom;
        };
        if(!inside(down_x,down_y) || !inside(up_x,up_y))
            return std::nullopt;
        last_candidate_id_=candidate_id;
        return OriginalSprintInputIntent{
            candidate_id,painted->source_tick,current_source_tick,
            painted->world_generation,painted->frame_sequence,
            25,false,false
        };
    }

    void revoke() noexcept {
        if(std::this_thread::get_id()==owner_)painted_.reset();
    }
    bool has_painted_frame() const noexcept {
        return std::this_thread::get_id()==owner_ && painted_.has_value();
    }
private:
    const std::thread::id owner_;
    std::optional<OriginalSprintPaintedSwitch> painted_;
    std::uint64_t last_candidate_id_=0;
};
} // namespace slinkywinky
