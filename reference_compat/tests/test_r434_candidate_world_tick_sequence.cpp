#include "slinkywinky/candidate_world_tick_sequence.hpp"
#include "slinkywinky/native_event18_claim_ledger.hpp"
#include "slinkywinky/reference_event_model.hpp"
#include <iostream>
#include <stdexcept>
#include <thread>
#include <vector>
#include <utility>
#include <string>
using namespace slinkywinky::reference_compat;
#define CHECK(x) do {if(!(x))throw std::runtime_error("R434 line "+std::to_string(__LINE__)+": " #x);}while(false)
int main() {
    CandidateWorldTickSequence gate;
    std::vector<unsigned> events;
    auto dispatch=[&](unsigned id) {events.push_back(id);return true;};
    CHECK(gate.attach_world(8));
    CHECK(!gate.attach_world(8));
    CHECK(gate.begin_tick(8,1));
    CHECK(!gate.event17(dispatch));  // order violation aborts tick
    CHECK(gate.phase()==CandidateWorldTickSequence::Phase::Aborted);
    CHECK(!gate.event16(dispatch) && events.empty());
    CHECK(gate.abort_tick() && !gate.begin_tick(8,1));
    CHECK(gate.begin_tick(8,2));
    CHECK(gate.event16(dispatch) && gate.event17(dispatch));
    CHECK(!gate.event18(dispatch)); // missing actual world-update step
    CHECK(gate.abort_tick() && gate.begin_tick(8,3));
    CHECK(gate.event16(dispatch) && gate.event17(dispatch));
    unsigned updates=0;
    CHECK(gate.run_world_update([&]{++updates;}));
    CHECK(gate.event18(dispatch) && gate.rotation_gate(false,dispatch));
    CHECK(gate.finish_tick());
    CHECK((events==std::vector<unsigned>{16,17,16,17,18,13}));
    CHECK(gate.last_receipt().tick==3 && gate.last_receipt().event13==1 &&
          gate.last_receipt().world_update_completed && updates==1);
    events.clear();
    CHECK(gate.begin_tick(8,4));
    CHECK(gate.event16(dispatch) && gate.event17(dispatch));
    CHECK(gate.run_world_update([&]{++updates;}));
    CHECK(gate.event18(dispatch) && gate.rotation_gate(true,dispatch));
    CHECK(gate.finish_tick() && gate.last_receipt().event13_skipped_by_gate);
    CHECK((events==std::vector<unsigned>{16,17,18}));
    CHECK(gate.begin_tick(8,5));
    bool foreign=false;
    std::thread other([&]{foreign=gate.event16(dispatch);});
    other.join();
    CHECK(!foreign && gate.phase()==CandidateWorldTickSequence::Phase::Await16);
    CHECK(gate.event16(dispatch) && !gate.event16(dispatch));
    CHECK(gate.abort_tick() && gate.begin_tick(8,6));
    bool threw=false;
    try{gate.event16([](unsigned)->bool{throw std::runtime_error("callback");});}
    catch(const std::runtime_error&){threw=true;}
    CHECK(threw && gate.phase()==CandidateWorldTickSequence::Phase::Aborted);
    CHECK(gate.abort_tick() && gate.begin_tick(8,7));
    CHECK(gate.event16(dispatch) && gate.event17(dispatch));
    threw=false;
    try{gate.run_world_update([]{throw std::runtime_error("world");});}
    catch(const std::runtime_error&){threw=true;}
    CHECK(threw && gate.phase()==CandidateWorldTickSequence::Phase::Aborted);
    CHECK(gate.abort_tick() && gate.lose_world());
    CHECK(!gate.begin_tick(8,8) && !gate.attach_world(8));
    CHECK(gate.attach_world(9) && !gate.begin_tick(8,1));
    CHECK(gate.begin_tick(9,1));
    CHECK(gate.event16(dispatch) && gate.event17(dispatch));
    CHECK(gate.run_world_update([]{}));
    CHECK(gate.event18(dispatch) && gate.rotation_gate(true,dispatch));
    CHECK(gate.finish_tick() && gate.last_receipt().world_generation==9);

    // Drive the existing EventReplay's real priority-ordered callbacks.
    std::vector<std::pair<unsigned,std::size_t>> delivered;
    EventReplay replay([&](const Delivery& d,bool&) {
        delivered.emplace_back(d.event,d.recipient);
    });
    const auto slow=replay.add(ModuleSpec{"e16-low",0,{{16,1}},true});
    const auto fast=replay.add(ModuleSpec{"e16-high",0,{{16,9}},true});
    const auto move=replay.add(ModuleSpec{"e17",0,{{17,3}},true});
    const auto anti=replay.add(ModuleSpec{"e18",2,{{18,0}},true});
    const auto rotation=replay.add(ModuleSpec{"e13",0,{{13,0}},true});
    CandidateWorldTickSequence admitted;
    auto callback=[&](unsigned event){return replay.dispatch(event);};
    CHECK(admitted.attach_world(88) && admitted.begin_tick(88,100));
    CHECK(admitted.event16(callback) && admitted.event17(callback));
    int worldCalls=0;
    CHECK(admitted.run_world_update([&]{++worldCalls;}));
    CHECK(admitted.event18(callback) && admitted.rotation_gate(false,callback));
    CHECK(admitted.finish_tick() && worldCalls==1);
    CHECK((delivered==std::vector<std::pair<unsigned,std::size_t>>{
        {16,fast},{16,slow},{17,move},{18,anti},{13,rotation}}));
    delivered.clear();
    CHECK(admitted.begin_tick(88,101));
    CHECK(admitted.event16(callback) && admitted.event17(callback));
    CHECK(admitted.run_world_update([&]{++worldCalls;}));
    CHECK(admitted.event18(callback) && admitted.rotation_gate(true,callback));
    CHECK(admitted.finish_tick() && worldCalls==2);
    CHECK((delivered==std::vector<std::pair<unsigned,std::size_t>>{
        {16,fast},{16,slow},{17,move},{18,anti}}));
    // R436: two externally marked call sites must bracket the *actual*
    // world-update operation. Event18 before return is always rejected.
    CandidateWorldTickSequence external;
    CHECK(external.attach_world(13) && external.begin_tick(13,1));
    CHECK(external.event16(dispatch) && external.event17(dispatch));
    CHECK(external.begin_world_update());
    CHECK(external.phase()==CandidateWorldTickSequence::Phase::ExecutingWorldUpdate);
    bool wrongOwnerComplete=true;
    std::thread otherComplete([&]{wrongOwnerComplete=external.complete_world_update();});
    otherComplete.join();
    CHECK(!wrongOwnerComplete && 
          external.phase()==CandidateWorldTickSequence::Phase::ExecutingWorldUpdate);
    CHECK(external.complete_world_update());
    CHECK(external.event18(dispatch) && external.rotation_gate(true,dispatch));
    CHECK(external.finish_tick() && external.last_receipt().world_update_completed);
    CHECK(external.last_receipt().event18==1);
    CHECK(external.begin_tick(13,2));
    CHECK(external.event16(dispatch) && external.event17(dispatch));
    CHECK(external.begin_world_update());
    CHECK(!external.event18(dispatch));  // early dispatch invalidates the tick
    CHECK(external.phase()==CandidateWorldTickSequence::Phase::Aborted);
    CHECK(!external.complete_world_update());
    CHECK(external.abort_tick() && !external.begin_tick(13,2));
    // R438: native-owned E18 claim fails on wrong epoch, early phase,
    // a duplicated claim, and after retirement. The C++ receipt, not
    // a caller's "event18=true", is authoritative for this ledger.
    NativeEvent18ClaimLedger claims;
    const auto receipt=external.last_receipt();
    CHECK(receipt.tick==1 && receipt.event18==1);
    CHECK(!claims.claim(13,2,receipt,true,true));
    CHECK(!claims.claim(14,1,receipt,true,true));
    CHECK(!claims.claim(13,1,receipt,false,true));
    CHECK(!claims.claim(13,1,receipt,true,false));
    CHECK(claims.claim(13,1,receipt,true,true));
    CHECK(claims.last_claimed_tick()==1);
    CHECK(!claims.claim(13,1,receipt,true,true));
    CandidateWorldTickSequence::Receipt incomplete=receipt;
    incomplete.tick=2;
    incomplete.world_update_completed=false;
    CHECK(!claims.claim(13,2,incomplete,true,true));
    claims.retire();
    CHECK(claims.is_retired());
    CHECK(!claims.claim(13,1,receipt,true,true));
    // R442: an original-like descriptor starting disabled must not
    // receive any event18 callbacks merely because the phase is fired.
    unsigned coldCalls=0;
    EventReplay coldStart([&](const Delivery& d,bool&) {
        if(d.event==18u)++coldCalls;
    });
    coldStart.add(ModuleSpec{"R436-Observed-Phase",0,
                            {{16,30},{17,20},{13,0}},true});
    const auto coldAnti=coldStart.add(
        ModuleSpec{"Anti Debuff",2,{{18,0}},false});
    CHECK(!coldStart.enabled(coldAnti) && coldStart.handlers(18).empty());
    CandidateWorldTickSequence coldWorld;
    auto coldDispatch=[&](unsigned event){return coldStart.dispatch(event);};
    CHECK(coldWorld.attach_world(992) && coldWorld.begin_tick(992,1));
    CHECK(coldWorld.event16(coldDispatch));
    CHECK(coldWorld.event17(coldDispatch));
    CHECK(coldWorld.run_world_update([]{}));
    CHECK(coldWorld.event18(coldDispatch));
    CHECK(coldWorld.rotation_gate(true,coldDispatch));
    CHECK(coldWorld.finish_tick() && coldCalls==0);
    CHECK(coldStart.request(coldAnti,true) && coldStart.apply(true,true));
    CHECK(coldWorld.begin_tick(992,2));
    CHECK(coldWorld.event16(coldDispatch));
    CHECK(coldWorld.event17(coldDispatch));
    CHECK(coldWorld.run_world_update([]{}));
    CHECK(coldWorld.event18(coldDispatch));
    CHECK(coldWorld.rotation_gate(true,coldDispatch));
    CHECK(coldWorld.finish_tick() && coldCalls==1);
    coldStart.stop();
    std::cout<<"R442_PREWORLD_DISABLED_SUBSCRIBER_SUPPRESSES_FIRST_E18_PASS\n";
    // R439: model the recovered Anti Debuff event-18 descriptor as a
    // separate owner callback, not as the generic event phase observer.
    std::size_t anti_id=kCandidateModules;
    unsigned anti_calls=0;
    EventReplay subscribed([&](const Delivery& d,bool&) {
        if(d.event==18u) {
            CHECK(d.recipient==anti_id);
            ++anti_calls;
        }
    });
    const auto phase_id=subscribed.add(ModuleSpec{"R436-Observed-Phase",0,
        {{16,30},{17,20},{13,0}},true});
    anti_id=subscribed.add(ModuleSpec{"Anti Debuff",2,{{18,0}},true});
    CHECK(phase_id!=anti_id && anti_id==1);
    CHECK((subscribed.handlers(18)==std::vector<std::size_t>{anti_id}));
    CHECK((subscribed.handlers(16)==std::vector<std::size_t>{phase_id}));
    CHECK(subscribed.dispatch(16) && subscribed.dispatch(17));
    CHECK(subscribed.dispatch(18) && anti_calls==1);
    CHECK(subscribed.request(anti_id,false) && subscribed.apply(true,true));
    CHECK(subscribed.handlers(18).empty());
    CHECK(subscribed.dispatch(18) && anti_calls==1);
    // A disabled module leaves the world-update E18 *phase* intact
    // while no E18 module callback is delivered. That must not abort
    // subsequent owner ticks.
    CandidateWorldTickSequence disabledPhase;
    auto subscribedDispatch=[&](unsigned id){return subscribed.dispatch(id);};
    CHECK(disabledPhase.attach_world(991));
    CHECK(disabledPhase.begin_tick(991,1));
    CHECK(disabledPhase.event16(subscribedDispatch));
    CHECK(disabledPhase.event17(subscribedDispatch));
    CHECK(disabledPhase.run_world_update([]{}));
    CHECK(disabledPhase.event18(subscribedDispatch));
    CHECK(disabledPhase.rotation_gate(true,subscribedDispatch));
    CHECK(disabledPhase.finish_tick());
    CHECK(disabledPhase.last_receipt().event18==1 && anti_calls==1);
    CHECK(subscribed.request(anti_id,true) && subscribed.apply(true,true));
    CHECK((subscribed.handlers(18)==std::vector<std::size_t>{anti_id}));
    CHECK(subscribed.dispatch(18) && anti_calls==2);
    CHECK(disabledPhase.begin_tick(991,2));
    CHECK(disabledPhase.event16(subscribedDispatch));
    CHECK(disabledPhase.event17(subscribedDispatch));
    CHECK(disabledPhase.run_world_update([]{}));
    CHECK(disabledPhase.event18(subscribedDispatch));
    CHECK(disabledPhase.rotation_gate(true,subscribedDispatch));
    CHECK(disabledPhase.finish_tick() && anti_calls==3);
    subscribed.stop();
    CHECK(!subscribed.dispatch(18) && anti_calls==3);
    std::cout<<"R441_DISABLED_EVENT18_PHASE_CONTINUES_AND_REENABLE_PASS\n";
    std::cout<<"R439_DISTINCT_NATIVE_ANTI_DEBUFF_EVENT18_SUBSCRIPTION_PASS\n";
    std::cout<<"R438_NATIVE_EVENT18_ONE_SHOT_LEDGER_PASS\n";
    std::cout<<"R436_SPLIT_WORLD_UPDATE_NATIVE_OWNER_GATES_PASS\n";
    std::cout<<"R434_WORLD_TICK_PHASE_OWNER_GENERATION_AND_BRANCH_PASS\n";
}
