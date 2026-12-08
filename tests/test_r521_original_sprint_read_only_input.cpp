#include "slinkywinky/original_sprint_read_only_inputs.hpp"
#include <limits>
#include <iostream>
#include <stdexcept>
#include <thread>
#define CHECK(x) do {if(!(x))throw std::runtime_error("R521 " #x);}while(false)
using namespace slinkywinky;

static ObservationFrame observed(std::uint64_t ms) {
    ObservationFrame frame{};
    frame.time_ms=ms;frame.generation=7;frame.flags=3;
    return frame;
}
static void tick(OriginalSprintDisabledOwnerBridge& owner,int n) {
    auto sample=observed(static_cast<std::uint64_t>(n*100));
    const OriginalSprintSourceReceipt source{
        static_cast<std::uint64_t>(n),7,true,true,false
    };
    CHECK(owner.observe(sample,source,1));
}
int main() {
    try {
        OriginalSprintDisabledOwnerBridge owner;
        tick(owner,1);
        auto state=owner.snapshot();
        CHECK(state && !state->requested_enabled && !state->active_in_world);
        OriginalSprintReadOnlyInputLedger inputs;
        CHECK(inputs.record(*state,1,7,0.5f,-1.0f,true,true));
        const auto first=inputs.snapshot(*state);
        CHECK(first && first->source_tick==1 && first->world_generation==7 &&
              first->forward==0.5f && first->strafe==-1.0f &&
              first->sprint_key_pressed && first->using_item &&
              first->movement_known && first->sprint_key_known &&
              first->item_use_known && !first->physical_input_owned &&
              !first->gameplay_permission && !first->module_activated);
        CHECK(!inputs.record(*state,1,7,0.0f,0.0f,false,false));
        CHECK(!inputs.record(*state,3,7,0.0f,0.0f,false,false));
        CHECK(!inputs.record(*state,2,7,0.0f,0.0f,false,false));
        CHECK(!inputs.record(*state,1,8,0.0f,0.0f,false,false));
        CHECK(!inputs.record(*state,1,7,
             std::numeric_limits<float>::quiet_NaN(),0.0f,false,false));
        CHECK(!inputs.record(*state,1,7,1.01f,0.0f,false,false));
        CHECK(inputs.snapshot(*state)->forward==0.5f);
        bool workerResult=true;
        std::thread foreign([&]{
            workerResult=inputs.record(*state,1,7,0,0,false,false);
            inputs.revoke();
        });
        foreign.join();
        CHECK(!workerResult && inputs.snapshot(*state).has_value());
        tick(owner,2);
        state=owner.snapshot();
        CHECK(state && !inputs.snapshot(*state));
        CHECK(inputs.record(*state,2,7,0.0f,0.0f,false,false));
        const auto second=inputs.snapshot(*state);
        CHECK(second && !second->sprint_key_pressed &&
              !second->using_item && !second->physical_input_owned);
        OriginalSprintReadOnlyInputLedger forged;
        auto stale=*state;stale.original_gui_state=0;
        CHECK(!forged.record(stale,2,7,0.0f,0.0f,false,false));
        stale=*state;stale.requested_enabled=true;
        CHECK(!forged.record(stale,2,7,0.0f,0.0f,false,false));
        CHECK(owner.snapshot() && !owner.snapshot()->active_in_world);
        inputs.revoke();
        CHECK(!inputs.snapshot(*state));
        CHECK(!inputs.record(*state,2,7,0.0f,0.0f,false,false));
        CHECK(owner.retire());
        std::cout<<"R521_NATIVE_SPRINT_INPUT_TRIPLE_READ_ONLY_PASS "
                    "sourceTicks=2 worldGeneration=7 noModuleChange=1 "
                    "physicalInputOwned=0 gameplayPermission=0\n";
    }catch(const std::exception& e){std::cerr<<e.what()<<'\n';return 1;}
}
