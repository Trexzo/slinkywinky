#include "slinkywinky/original_sprint_source_receipt.hpp"
#include <thread>
#include <cstdio>

int main() {
    using slinkywinky::OriginalSprintSourceLedger;
    using slinkywinky::ObservationStatus;
    OriginalSprintSourceLedger ledger;
    ObservationStatus accepted{};
    // No accepted native tick and no synthetic GUI-provided enable bit.
    if(ledger.record(accepted,false,false)||ledger.snapshot())return 1;
    accepted.valid_ticks=1;accepted.generation=3;accepted.flags=0;
    if(!ledger.record(accepted,false,false))return 2;
    auto first=ledger.snapshot();
    if(!first||first->world_ready||first->sprint_known||
       first->observed_sprinting||first->source_tick!=1)return 3;
    // Same native tick cannot be replayed, even with a different value.
    if(ledger.record(accepted,false,false))return 4;
    accepted.valid_ticks=2;accepted.generation=4;accepted.flags=3;
    if(!ledger.record(accepted,true,true))return 5;
    auto inWorld=ledger.snapshot();
    if(!inWorld||!inWorld->world_ready||!inWorld->sprint_known||
       !inWorld->observed_sprinting||inWorld->world_generation!=4)return 6;
    accepted.valid_ticks=3;
    if(!ledger.record(accepted,true,false))return 7;
    auto idle=ledger.snapshot();
    if(!idle||!idle->sprint_known||idle->observed_sprinting)return 8;
    // Bad data must never overwrite the last admitted receipt.
    accepted.valid_ticks=4;accepted.generation=5;accepted.flags=0;
    if(ledger.record(accepted,true,true)||ledger.record(accepted,false,true))
        return 9;
    if(!ledger.snapshot()||ledger.snapshot()->source_tick!=3)return 10;
    if(!ledger.record(accepted,false,false))return 11;
    auto left=ledger.snapshot();
    if(!left||left->world_ready||left->sprint_known||left->observed_sprinting)
        return 12;
    // Foreign-thread calls cannot read, write or retire session ownership.
    bool wrote=false,read=false,closed=false;
    std::thread foreign([&]{
        accepted.valid_ticks=5;
        wrote=ledger.record(accepted,false,false);
        read=ledger.snapshot().has_value();
        closed=ledger.revoke();
    });
    foreign.join();
    if(wrote||read||closed||!ledger.snapshot()||
       ledger.snapshot()->source_tick!=4)return 13;
    // A generation regression is not an authoritative new world.
    accepted.valid_ticks=5;accepted.generation=4;accepted.flags=0;
    if(ledger.record(accepted,false,false))return 14;
    accepted.generation=6;accepted.flags=3;
    // Unknown is not silently translated into a known "not sprinting".
    if(!ledger.record(accepted,false,false))return 15;
    auto unknown=ledger.snapshot();
    if(!unknown||!unknown->world_ready||unknown->sprint_known||
       unknown->observed_sprinting)return 16;
    if(!ledger.revoke()||ledger.snapshot()||ledger.revoke())return 17;
    accepted.valid_ticks=6;
    if(ledger.record(accepted,true,true))return 18;
    std::puts("R466_ORIGINAL_SPRINT_SOURCE_LEDGER_PASS source_only=1 actions=0");
    return 0;
}
