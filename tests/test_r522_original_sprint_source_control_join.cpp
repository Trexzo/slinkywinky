#include "slinkywinky/original_sprint_source_control_join.hpp"
#include <iostream>
#include <stdexcept>
#include <thread>
#define CHECK(x) do {if(!(x))throw std::runtime_error("R522 " #x);}while(false)
using namespace slinkywinky;
static ObservationFrame observed(int tick) {
    ObservationFrame frame{};
    frame.time_ms=static_cast<std::uint64_t>(tick*100);
    frame.generation=7;frame.flags=3;
    return frame;
}
static void advance(OriginalSprintDisabledOwnerBridge& owner,int n) {
    OriginalSprintSourceReceipt source{
        static_cast<std::uint64_t>(n),7,true,true,false
    };
    CHECK(owner.observe(observed(n),source,1));
}
static OriginalSprintInputIntent intent() {
    return {1,1,2,7,9,25,false,false};
}
int main() {
    try {
        OriginalSprintDisabledOwnerBridge owner;
        OriginalSprintReadOnlyInputLedger inputs;
        advance(owner,1);
        auto state=owner.snapshot();
        CHECK(state && inputs.record(*state,1,7,0.5f,-1.0f,true,true));
        advance(owner,2);
        state=owner.snapshot();
        CHECK(state && state->source_tick==2);
        OriginalSprintOwnerRequestGate stale;
        CHECK(stale.offer(intent(),*state));
        CHECK(!OriginalSprintSourceControlJoin::review(
            stale,owner,inputs,1,2,7));
        CHECK(stale.phase()==OriginalSprintRequestPhase::Denied);
        CHECK(!stale.last_denial());
        CHECK(owner.snapshot() && !owner.snapshot()->requested_enabled);
        CHECK(inputs.record(*state,2,7,0.25f,0.0f,false,false));
        OriginalSprintOwnerRequestGate wrong_world;
        CHECK(wrong_world.offer(intent(),*state));
        CHECK(!OriginalSprintSourceControlJoin::review(
            wrong_world,owner,inputs,1,2,8));
        CHECK(wrong_world.phase()==OriginalSprintRequestPhase::Denied);
        OriginalSprintOwnerRequestGate wrong_candidate;
        CHECK(wrong_candidate.offer(intent(),*state));
        CHECK(!OriginalSprintSourceControlJoin::review(
            wrong_candidate,owner,inputs,2,2,7));
        CHECK(wrong_candidate.phase()==OriginalSprintRequestPhase::Denied);
        OriginalSprintOwnerRequestGate good;
        CHECK(good.offer(intent(),*state));
        bool foreign_result=true;
        std::thread foreign([&]{
            foreign_result=OriginalSprintSourceControlJoin::review(
                good,owner,inputs,1,2,7).has_value();
        });
        foreign.join();
        CHECK(!foreign_result);
        CHECK(good.phase()==OriginalSprintRequestPhase::Pending);
        const auto denied=OriginalSprintSourceControlJoin::review(
            good,owner,inputs,1,2,7);
        CHECK(denied && denied->request_id==1 && denied->candidate_id==1 &&
              denied->source_tick==2 && denied->world_generation==7 &&
              denied->forward==0.25f && denied->strafe==0.0f &&
              !denied->sprint_key_pressed && !denied->using_item &&
              denied->source_inputs_matched &&
              !denied->physical_input_owned &&
              !denied->gameplay_permission &&
              !denied->dispatched_to_live_controller &&
              !denied->acknowledged && !denied->active_in_world);
        CHECK(good.phase()==OriginalSprintRequestPhase::Denied);
        CHECK(!OriginalSprintSourceControlJoin::review(
            good,owner,inputs,1,2,7));
        const auto actual=owner.snapshot();
        CHECK(actual && !actual->requested_enabled &&
              !actual->active_in_world);
        inputs.revoke();
        CHECK(!inputs.snapshot(*actual));
        CHECK(owner.retire());
        std::cout<<"R522_ORIGINAL_SPRINT_SOURCE_CONTROL_JOIN_DENIED_PASS "
                    "readOnlyTriple=1 nativeIntent=1 sourceMatched=1 "
                    "physicalOwnership=0 nativeActivation=0 ack=0\n";
    } catch(const std::exception& e) {
        std::cerr<<e.what()<<'\n';
        return 1;
    }
}
