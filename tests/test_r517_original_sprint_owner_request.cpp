#include "slinkywinky/original_sprint_owner_request_gate.hpp"
#include <iostream>
#include <stdexcept>
#include <thread>
#define CHECK(x) do {if(!(x))throw std::runtime_error("R517 " #x);}while(false)
using namespace slinkywinky;
static OriginalSprintInputIntent intent(){
    return {1,1,2,7,9,25,false,false};
}
static ObservationFrame observed(){
    ObservationFrame frame{};
    frame.time_ms=100;frame.generation=7;frame.flags=3;
    return frame;
}
static void source_owner(OriginalSprintDisabledOwnerBridge& owner){
    auto frame=observed();
    OriginalSprintSourceReceipt one{1,7,true,true,false};
    CHECK(owner.observe(frame,one,1));
    frame.time_ms=200;
    OriginalSprintSourceReceipt two{2,7,true,true,false};
    CHECK(owner.observe(frame,two,1));
}
int main() {
    try {
        OriginalSprintDisabledOwnerBridge owner;
        source_owner(owner);
        const auto actual=owner.snapshot();
        CHECK(actual && actual->source_tick==2 &&
              actual->generation==7 && actual->world_ready &&
              !actual->requested_enabled && !actual->active_in_world);
        OriginalSprintOwnerRequestGate gate;
        CHECK(gate.offer(intent(),*actual));
        CHECK(gate.phase()==OriginalSprintRequestPhase::Pending);
        CHECK(!gate.offer(intent(),*actual));
        auto denied=gate.review_on_real_owner(owner,1,*actual);
        CHECK(denied && denied->request_id==1 &&
              denied->candidate_id==1 && denied->source_tick==2 &&
              denied->world_generation==7 && denied->catalog_index==25 &&
              denied->enable &&
              denied->denied_missing_authenticated_inputs &&
              !denied->dispatched_to_live_controller &&
              !denied->acknowledged && !denied->active_in_world);
        CHECK(gate.phase()==OriginalSprintRequestPhase::Denied);
        CHECK(gate.last_denial().has_value());
        CHECK(!gate.review_on_real_owner(owner,1,*actual));
        CHECK(!gate.offer(intent(),*actual));
        CHECK(owner.snapshot() && !owner.snapshot()->requested_enabled);
        // Retired trials cannot be reused, even by changing candidate IDs.
        OriginalSprintOwnerRequestGate wrong_world;
        auto stale=*actual;stale.generation=8;
        CHECK(!wrong_world.offer(intent(),stale));
        OriginalSprintOwnerRequestGate wrong_source;
        stale=*actual;stale.source_tick=3;
        CHECK(!wrong_source.offer(intent(),stale));
        OriginalSprintOwnerRequestGate bad_origin;
        auto forgery=intent();forgery.native_module_request=true;
        CHECK(!bad_origin.offer(forgery,*actual));
        forgery=intent();forgery.native_module_ack=true;
        CHECK(!bad_origin.offer(forgery,*actual));
        OriginalSprintOwnerRequestGate bad_candidate;
        CHECK(bad_candidate.offer(intent(),*actual));
        CHECK(!bad_candidate.review_on_real_owner(owner,2,*actual));
        CHECK(bad_candidate.phase()==OriginalSprintRequestPhase::Denied);
        CHECK(!bad_candidate.review_on_real_owner(owner,1,*actual));
        OriginalSprintOwnerRequestGate foreign;
        bool foreign_result=true;
        std::thread wrong([&]{
            foreign_result=foreign.offer(intent(),*actual);
            foreign.retire();
        });
        wrong.join();
        CHECK(!foreign_result &&
              foreign.phase()==OriginalSprintRequestPhase::Idle);
        CHECK(foreign.offer(intent(),*actual));
        CHECK(foreign.review_on_real_owner(owner,1,*actual));
        CHECK(owner.snapshot() && !owner.snapshot()->active_in_world);
        std::cout<<"R517_REAL_ORIGINAL_SPRINT_OWNER_REQUEST_DENIED_PASS "
                    "sourceRequest=real acceptedIntent=1 noAck=1 "
                    "nativeOwnerSelection=disabled gameWrites=0\n";
    } catch(const std::exception& e){std::cerr<<e.what()<<'\n';return 1;}
}
