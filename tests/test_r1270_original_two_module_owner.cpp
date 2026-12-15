// R1270 real first-party R211 native owner; disposable primitive source.
#include "slinkywinky/original_two_module_owner_gate.hpp"
#include <stdexcept>
#include <cmath>
#include <limits>
#include <atomic>
#include <thread>
#include <cstdio>

// The root Windows CI builds this executable in Release, where assert()
// removes BOTH validation and expressions with native tick side effects.
// A real CTest must execute these checks in every CMake configuration.
#define REQUIRE(expr) do { \
    if(!(expr))throw std::runtime_error("R1270 " #expr); \
} while(false)

int main(){
    using slinkywinky::OriginalTwoModuleOwnerGate;
    OriginalTwoModuleOwnerGate owner;
    REQUIRE(owner.ready());
    auto idle=owner.tick(1,0,8,0.0f,false,false);
    REQUIRE(idle && idle->requested_mask==0 &&
           idle->active_mask==0 && idle->proposal_mask==0);
    REQUIRE(owner.confirm_effect(1,0,8,false,false,false,false));
    auto jump=owner.tick(2,1,7,0.0f,false,false);
    REQUIRE(jump && jump->requested_mask==1 &&
           jump->active_mask==1 && jump->proposal_mask==1);
    REQUIRE(owner.confirm_effect(2,1,0,true,false,false,false));
    auto both=owner.tick(3,3,6,1.0f,false,false);
    REQUIRE(both && both->requested_mask==3 &&
           both->active_mask==3 && both->proposal_mask==3);
    REQUIRE(owner.confirm_effect(3,3,0,true,true,true,true));
    auto sprint=owner.tick(4,2,5,1.0f,false,true);
    REQUIRE(sprint && sprint->requested_mask==2 &&
           sprint->active_mask==2 && sprint->proposal_mask==2);
    REQUIRE(owner.confirm_effect(4,2,5,false,false,true,true));
    auto off=owner.tick(5,0,8,0.0f,false,false);
    REQUIRE(off && off->requested_mask==0 &&
           off->active_mask==0 && off->proposal_mask==0);
    REQUIRE(owner.confirm_effect(5,0,8,false,false,false,false));
    REQUIRE(owner.retire_on_owner());
    REQUIRE(!owner.tick(6,0,8,0.0f,false,false));
    REQUIRE(!owner.retire_on_owner());

    OriginalTwoModuleOwnerGate replay;
    REQUIRE(replay.tick(1,0,8,0.0f,false,false));
    REQUIRE(replay.confirm_effect(1,0,8,false,false,false,false));
    REQUIRE(!replay.tick(1,3,8,1.0f,false,false));
    REQUIRE(replay.retired());
    OriginalTwoModuleOwnerGate badMovement;
    REQUIRE(!badMovement.tick(1,3,8,NAN,false,false));
    REQUIRE(badMovement.retired());
    OriginalTwoModuleOwnerGate wrongOwner;
    std::atomic<bool> denied{false};
    std::thread foreign([&]{
        denied=!wrongOwner.tick(1,1,8,0.0f,false,false);
    });
    foreign.join();
    REQUIRE(denied && wrongOwner.ready());
    REQUIRE(wrongOwner.tick(1,1,8,0.0f,false,false));
    REQUIRE(wrongOwner.confirm_effect(1,1,0,true,false,false,false));
    REQUIRE(wrongOwner.retire_on_owner());

    // A foreign reader racing the actual source owner must never touch
    // unprotected ready/retired state, including in the failed tick path.
    // The first-party module manager remains owned by the creator thread.
    OriginalTwoModuleOwnerGate concurrent;
    std::atomic<bool> start{false},finished{false},foreignAccepted{false};
    std::thread observer([&] {
        while(!start.load(std::memory_order_acquire)) {}
        for(int i=0;i<8000;++i) {
            if(concurrent.ready() || concurrent.retired() ||
               concurrent.tick(1,3,8,1.0f,false,false).has_value())
                foreignAccepted.store(true,std::memory_order_relaxed);
        }
        finished.store(true,std::memory_order_release);
    });
    start.store(true,std::memory_order_release);
    for(std::uint64_t step=1;step<=96;++step) {
        const auto mask=static_cast<unsigned>(step%4u);
        auto accepted=concurrent.tick(step,mask,8,1.0f,false,false);
        REQUIRE(accepted && accepted->source_tick==step &&
               accepted->requested_mask==mask &&
               accepted->active_mask==mask &&
               accepted->proposal_mask==mask &&
               concurrent.ready() && !concurrent.retired());
        REQUIRE(concurrent.confirm_effect(step,mask,
            (mask&1u)?0:8,(mask&1u)!=0u,
            (mask&2u)!=0u,(mask&2u)!=0u,(mask&2u)!=0u));
    }
    observer.join();
    REQUIRE(finished.load(std::memory_order_acquire) &&
           !foreignAccepted.load(std::memory_order_relaxed) &&
           concurrent.retire_on_owner() && concurrent.retired() &&
           !concurrent.ready());

    // Invalid source retires only on the owning thread. It cannot
    // rearm a failed native module manager or recycle a source epoch.
    OriginalTwoModuleOwnerGate invalidOwner;
    REQUIRE(invalidOwner.ready());
    REQUIRE(!invalidOwner.tick(1,4,8,1.0f,false,false));
    REQUIRE(invalidOwner.retired() && !invalidOwner.ready());
    REQUIRE(!invalidOwner.tick(1,0,8,1.0f,false,false));

    // Source ordering, movement bounds and jump-counter admission are
    // separate contracts. A failed tick terminally retires its own
    // native R211 manager, without affecting another admitted owner.
    OriginalTwoModuleOwnerGate missingTick;
    REQUIRE(missingTick.tick(1,0,8,0.0f,false,false));
    REQUIRE(missingTick.confirm_effect(1,0,8,false,false,false,false));
    REQUIRE(!missingTick.tick(3,1,7,0.0f,false,false));
    REQUIRE(missingTick.retired());
    REQUIRE(!missingTick.tick(2,1,7,0.0f,false,false));

    OriginalTwoModuleOwnerGate invalidJump;
    REQUIRE(!invalidJump.tick(1,1,-1,0.0f,false,false));
    REQUIRE(invalidJump.retired());
    OriginalTwoModuleOwnerGate excessiveJump;
    REQUIRE(!excessiveJump.tick(1,1,11,0.0f,false,false));
    REQUIRE(excessiveJump.retired());

    OriginalTwoModuleOwnerGate invalidForward;
    REQUIRE(!invalidForward.tick(1,2,8,1.01f,false,false));
    REQUIRE(invalidForward.retired());
    OriginalTwoModuleOwnerGate reverseBound;
    REQUIRE(!reverseBound.tick(1,2,8,-1.01f,false,false));
    REQUIRE(reverseBound.retired());
    OriginalTwoModuleOwnerGate notFinite;
    REQUIRE(!notFinite.tick(1,2,8,std::numeric_limits<float>::infinity(),
                           false,false));
    REQUIRE(notFinite.retired());

    OriginalTwoModuleOwnerGate independent;
    auto valid=independent.tick(1,3,7,1.0f,false,false);
    REQUIRE(valid && independent.ready() &&
            valid->active_mask==3u && valid->proposal_mask==3u);
    REQUIRE(independent.confirm_effect(1,3,0,true,true,true,true));
    REQUIRE(independent.retire_on_owner() && independent.retired());

    // R1291: source-owned post-effect handshake is mandatory, exact-once,
    // owner-thread only, and never an independently observed game effect.
    OriginalTwoModuleOwnerGate noPost;
    REQUIRE(noPost.tick(1,0,8,0.0f,false,false));
    REQUIRE(!noPost.tick(2,0,8,0.0f,false,false));
    REQUIRE(noPost.retired());
    OriginalTwoModuleOwnerGate replayPost;
    REQUIRE(replayPost.tick(1,0,8,0.0f,false,false));
    REQUIRE(replayPost.confirm_effect(1,0,8,false,false,false,false));
    REQUIRE(!replayPost.confirm_effect(1,0,8,false,false,false,false));
    REQUIRE(replayPost.retired());
    OriginalTwoModuleOwnerGate wrongPost;
    REQUIRE(wrongPost.tick(1,1,8,0.0f,false,false));
    REQUIRE(!wrongPost.confirm_effect(1,1,8,true,false,false,false));
    REQUIRE(wrongPost.retired());
    OriginalTwoModuleOwnerGate invalidSprintPost;
    REQUIRE(invalidSprintPost.tick(1,2,8,1.0f,false,false));
    REQUIRE(!invalidSprintPost.confirm_effect(1,2,8,false,false,true,false));
    REQUIRE(invalidSprintPost.retired());
    OriginalTwoModuleOwnerGate crossThreadPost;
    REQUIRE(crossThreadPost.tick(1,0,8,0.0f,false,false));
    std::atomic<bool> postDenied{false};
    std::thread foreignPost([&]{
        postDenied=!crossThreadPost.confirm_effect(1,0,8,false,false,false,false);
    });
    foreignPost.join();
    REQUIRE(postDenied && crossThreadPost.ready());
    REQUIRE(crossThreadPost.confirm_effect(1,0,8,false,false,false,false));
    REQUIRE(crossThreadPost.retire_on_owner());

    // R1292: an unobserved Sprint value must not masquerade as false.
    // Jump-only still runs without binding a Sprint source reader.
    OriginalTwoModuleOwnerGate jumpOnly;
    REQUIRE(jumpOnly.tick(1,1,7,0.0f,false,false));
    REQUIRE(jumpOnly.confirm_effect(1,1,0,true,false,false,false));
    REQUIRE(jumpOnly.tick(2,0,8,0.0f,false,false));
    REQUIRE(jumpOnly.confirm_effect(2,0,8,false,false,false,false));
    REQUIRE(jumpOnly.retire_on_owner());

    OriginalTwoModuleOwnerGate missingSprintObservation;
    REQUIRE(missingSprintObservation.tick(1,2,8,1.0f,false,false));
    REQUIRE(!missingSprintObservation.confirm_effect(
        1,2,8,false,true,false,false));
    REQUIRE(missingSprintObservation.retired());
    OriginalTwoModuleOwnerGate fabricatedSprintObservation;
    REQUIRE(fabricatedSprintObservation.tick(1,0,8,0.0f,false,false));
    REQUIRE(!fabricatedSprintObservation.confirm_effect(
        1,0,8,false,false,true,false));
    REQUIRE(fabricatedSprintObservation.retired());
    OriginalTwoModuleOwnerGate forgedUnobservedSprint;
    REQUIRE(forgedUnobservedSprint.tick(1,0,8,0.0f,false,false));
    REQUIRE(!forgedUnobservedSprint.confirm_effect(
        1,0,8,false,false,false,true));
    REQUIRE(forgedUnobservedSprint.retired());

    std::puts("R1270_NATIVE_ORIGINAL_TWO_MODULE_OWNER_PASS realR211=1 "
              "disabledByDefault=1 sourceTicks=5 nativeACK=1 "
              "replayDenied=1 invalidMovementDenied=1 "
              "foreignOwnerDenied=1 concurrentOwnerFenced=1 "
              "invalidOwnerRetired=1 sourceBoundsRetired=1 "
              "postEffectWitness=1 replayPostDenied=1 noPostDenied=1 "
              "unknownSprintNeverClaimed=1 missingSprintRefused=1 "
              "releaseAssertionsActive=1 originalMinecraft=NOT_LAUNCHED");
}
