// R1270 real first-party R211 native owner; disposable primitive source.
#include "slinkywinky/original_two_module_owner_gate.hpp"
#include <cassert>
#include <cmath>
#include <atomic>
#include <thread>
#include <cstdio>

int main(){
    using slinkywinky::OriginalTwoModuleOwnerGate;
    OriginalTwoModuleOwnerGate owner;
    assert(owner.ready());
    auto idle=owner.tick(1,0,8,0.0f,false,false);
    assert(idle && idle->requested_mask==0 &&
           idle->active_mask==0 && idle->proposal_mask==0);
    auto jump=owner.tick(2,1,7,0.0f,false,false);
    assert(jump && jump->requested_mask==1 &&
           jump->active_mask==1 && jump->proposal_mask==1);
    auto both=owner.tick(3,3,6,1.0f,false,false);
    assert(both && both->requested_mask==3 &&
           both->active_mask==3 && both->proposal_mask==3);
    auto sprint=owner.tick(4,2,5,1.0f,false,true);
    assert(sprint && sprint->requested_mask==2 &&
           sprint->active_mask==2 && sprint->proposal_mask==2);
    auto off=owner.tick(5,0,8,0.0f,false,false);
    assert(off && off->requested_mask==0 &&
           off->active_mask==0 && off->proposal_mask==0);
    assert(owner.retire_on_owner());
    assert(!owner.tick(6,0,8,0.0f,false,false));
    assert(!owner.retire_on_owner());

    OriginalTwoModuleOwnerGate replay;
    assert(replay.tick(1,0,8,0.0f,false,false));
    assert(!replay.tick(1,3,8,1.0f,false,false));
    assert(replay.retired());
    OriginalTwoModuleOwnerGate badMovement;
    assert(!badMovement.tick(1,3,8,NAN,false,false));
    assert(badMovement.retired());
    OriginalTwoModuleOwnerGate wrongOwner;
    std::atomic<bool> denied{false};
    std::thread foreign([&]{
        denied=!wrongOwner.tick(1,1,8,0.0f,false,false);
    });
    foreign.join();
    assert(denied && wrongOwner.ready());
    assert(wrongOwner.tick(1,1,8,0.0f,false,false));
    assert(wrongOwner.retire_on_owner());
    std::puts("R1270_NATIVE_ORIGINAL_TWO_MODULE_OWNER_PASS realR211=1 "
              "disabledByDefault=1 sourceTicks=5 nativeACK=1 "
              "replayDenied=1 invalidMovementDenied=1 "
              "foreignOwnerDenied=1 originalMinecraft=NOT_LAUNCHED");
}
