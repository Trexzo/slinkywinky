#pragma once
// R522: native-side same-tick JOIN of R517 painted Sprint intent and
// R521 source movement/key/item-use receipt. This is read-only.
#include "slinkywinky/original_sprint_owner_request_gate.hpp"
#include "slinkywinky/original_sprint_read_only_inputs.hpp"
#include <cstdint>
#include <optional>

namespace slinkywinky {
struct OriginalSprintSourceControlDenial final {
    std::uint64_t request_id=0,candidate_id=0,source_tick=0;
    std::uint64_t world_generation=0;
    float forward=0.0f,strafe=0.0f;
    bool sprint_key_pressed=false,using_item=false;
    bool source_inputs_matched=true;
    bool physical_input_owned=false,gameplay_permission=false;
    bool dispatched_to_live_controller=false,acknowledged=false;
    bool active_in_world=false;
};
class OriginalSprintSourceControlJoin final {
public:
    // The intent must already be pending on the same owner.
    // Success is an explicit DENIAL receipt, not activation.
    static std::optional<OriginalSprintSourceControlDenial> review(
            OriginalSprintOwnerRequestGate& request,
            OriginalSprintDisabledOwnerBridge& owner,
            const OriginalSprintReadOnlyInputLedger& inputs,
            std::uint64_t candidate_id,std::uint64_t tick,
            std::uint64_t generation) noexcept {
        const auto actual=owner.snapshot();
        if(candidate_id==0 || tick==0 || generation==0 || !actual ||
           actual->source_tick!=tick || actual->generation!=generation ||
           !actual->world_ready || !actual->sprint_known ||
           actual->original_gui_state!=1 ||
           actual->requested_enabled || actual->active_in_world) {
            request.retire();
            return std::nullopt;
        }
        const auto sample=inputs.snapshot(*actual);
        if(!sample || sample->source_tick!=tick ||
           sample->world_generation!=generation ||
           !sample->movement_known || !sample->sprint_key_known ||
           !sample->item_use_known || sample->physical_input_owned ||
           sample->gameplay_permission || sample->module_activated) {
            request.retire();
            return std::nullopt;
        }
        // The R517 denied_missing_authenticated_inputs field describes
        // the legacy enable gate, NOT R521 data-sample presence.
        const auto denied=request.review_on_real_owner(
            owner,candidate_id,*actual);
        if(!denied || !denied->denied_missing_authenticated_inputs ||
           denied->request_id==0 || denied->candidate_id!=candidate_id ||
           denied->source_tick!=tick ||
           denied->world_generation!=generation ||
           denied->dispatched_to_live_controller ||
           denied->acknowledged || denied->active_in_world)
            return std::nullopt;
        return OriginalSprintSourceControlDenial{
            denied->request_id,candidate_id,tick,generation,
            sample->forward,sample->strafe,
            sample->sprint_key_pressed,sample->using_item,
            true,false,false,false,false,false
        };
    }
};
} // namespace slinkywinky
