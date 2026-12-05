#include "slinkywinky/original_sprint_disabled_owner_bridge.hpp"
#include <cstdio>
#include <thread>
int main() {
    using namespace slinkywinky;
    ObservationLedger observations;
    OriginalSprintSourceLedger source;
    OriginalSprintDisabledOwnerBridge owner;
    ObservationFrame frame{};
    frame.time_ms=100;frame.generation=3;frame.flags=0;
    if(!observations.can_accept(frame))return 1;
    observations.commit(frame);
    if(!source.record(*observations.snapshot(),false,false))return 2;
    if(!owner.observe(frame,*source.snapshot()))return 3;
    auto first=owner.snapshot();
    if(!first || first->source_tick!=1 || first->generation!=3 ||
       first->world_ready || first->requested_enabled ||
       first->active_in_world || first->sprint_known)return 4;
    if(owner.observe(frame,*source.snapshot()) || owner.snapshot())return 5;
    // A quarantined adapter cannot re-admit source after a replay;
    // the real native session must close instead.
    if(owner.observe(frame,*source.snapshot()))return 6;

    OriginalSprintDisabledOwnerBridge consecutive;
    frame.time_ms=100;frame.generation=3;frame.flags=0;
    if(!consecutive.observe(frame,*source.snapshot(),0))return 7;
    auto firstGui=consecutive.snapshot();
    if(!firstGui || firstGui->original_gui_state!=0)return 19;
    frame.time_ms=200;frame.generation=4;frame.flags=3;
    if(!observations.can_accept(frame))return 8;
    observations.commit(frame);
    if(!source.record(*observations.snapshot(),true,true) ||
       !consecutive.observe(frame,*source.snapshot(),1))return 9;
    auto known=consecutive.snapshot();
    if(!known || known->source_tick!=2 || known->generation!=4 ||
       !known->world_ready || !known->sprint_known ||
       !known->observed_sprinting || known->requested_enabled ||
       known->active_in_world || known->original_gui_state!=1)return 10;
    frame.time_ms=300;frame.generation=4;frame.flags=3;
    if(!observations.can_accept(frame))return 11;
    observations.commit(frame);
    if(!source.record(*observations.snapshot(),true,false) ||
       !consecutive.observe(frame,*source.snapshot(),0))return 12;
    auto idle=consecutive.snapshot();
    if(!idle || idle->observed_sprinting || !idle->sprint_known ||
       idle->requested_enabled || idle->active_in_world ||
       idle->original_gui_state!=0)return 13;
    bool deniedRead=false,deniedClose=false;
    std::thread foreign([&]{
        deniedRead=!consecutive.snapshot().has_value();
        deniedClose=!consecutive.retire();
    });
    foreign.join();
    if(!deniedRead||!deniedClose||!consecutive.snapshot())return 14;
    frame.time_ms=400;frame.generation=5;frame.flags=0;
    if(!observations.can_accept(frame))return 15;
    observations.commit(frame);
    if(!source.record(*observations.snapshot(),false,false) ||
       !consecutive.observe(frame,*source.snapshot(),-1))return 16;
    auto left=consecutive.snapshot();
    if(!left || left->world_ready || left->requested_enabled ||
       left->active_in_world || left->observed_sprinting ||
       left->original_gui_state!=-1)return 17;
    if(!consecutive.retire() || consecutive.snapshot() ||
       consecutive.retire() || owner.retire())return 18;
    // A forged screen-state value must retire a fresh manager rather
    // than being misinterpreted as a false/closed GUI.
    OriginalSprintDisabledOwnerBridge invalidGui;
    if(invalidGui.observe(frame,*source.snapshot(),2) ||
       invalidGui.snapshot() || invalidGui.observe(frame,*source.snapshot(),0))
        return 20;
    std::puts("R468_ORIGINAL_GUI_TRI_STATE_OWNER_PASS states=0,1,-1 invalid=refused");
    std::puts("R467_ORIGINAL_SPRINT_DISABLED_OWNER_PASS admitted_source=4 policy_actions=0");
    return 0;
}
