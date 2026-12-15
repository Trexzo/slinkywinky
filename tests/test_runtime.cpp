#include "slinkywinky/runtime.hpp"
#include <algorithm>
#include <atomic>
#include <iostream>
#include <limits>
#include <stdexcept>
#include <string>
#include <thread>
#include <vector>
using namespace slinkywinky;
#define CHECK(c) do { if(!(c)) throw std::runtime_error("FAIL line "+std::to_string(__LINE__)+": " #c); } while(false)
int main(){
    RuntimeMailbox m(16);
    CHECK(!m.begin_world()); CHECK(m.attach_owner()); CHECK(m.begin_world());
    const auto generation=m.generation();
    // Only the canonical lifecycle owner can produce release/epoch
    // transitions. Producer misuse must not consume FIFO capacity or an
    // otherwise-valid command sequence.
    const float nan=std::numeric_limits<float>::quiet_NaN();
    const float infinity=std::numeric_limits<float>::infinity();
    CHECK(!m.submit(CommandKind::release_all));
    CHECK(!m.submit(CommandKind::world_changed));
    CHECK(!m.submit(static_cast<CommandKind>(255)));
    CHECK(!m.submit(CommandKind::set_rotation,nan,0.f));
    CHECK(!m.submit(CommandKind::set_rotation,0.f,infinity));
    CHECK(!m.submit(CommandKind::set_attack,2.f));
    CHECK(!m.submit(CommandKind::set_attack,0.5f));
    CHECK(!m.submit(CommandKind::set_attack,1.f,1.f));
    CHECK(!m.submit(CommandKind::set_block,-1.f));
    CHECK(!m.submit(CommandKind::set_block,1.f,0.01f));
    CHECK(!m.submit(CommandKind::attack_pulse,1.f));
    CHECK(!m.submit(CommandKind::attack_pulse,0.f,1.f));
    CHECK(m.queued()==0);
    CHECK(m.submit(CommandKind::set_rotation,90.f,-30.f));
    const auto first=m.drain();
    CHECK(first.size()==1u && first.front().sequence==1u &&
          first.front().generation==generation &&
          first.front().kind==CommandKind::set_rotation &&
          first.front().first==90.f && first.front().second==-30.f);
    std::thread bad_owner([&]{ CHECK(!m.begin_world()); CHECK(m.drain().empty()); CHECK(!m.shutdown()); });
    bad_owner.join();
    constexpr int producers=4;
    std::atomic<int> admitted{0};
    std::vector<std::thread> workers;
    for(int t=0;t<producers;t++) workers.emplace_back([&]{
        for(int i=0;i<40;i++) {
            // Legitimate key-edge producers submit only 0/1 payloads.
            if(m.submit_for_generation(
                  generation,CommandKind::set_attack,
                  static_cast<float>(i%2)))admitted++;
            CHECK(!m.submit(CommandKind::release_all));
            CHECK(!m.submit(CommandKind::world_changed));
        }
    });
    for(auto& w:workers) w.join();
    CHECK(admitted==16);
    CHECK(m.overflowed()); // dropped active-generation producer commands
    auto commands=m.drain();
    CHECK(m.overflowed()); // owner drain cannot erase a lost release
    CHECK(commands.size()==16);
    CHECK(commands.front().sequence==2u); // refused producers never advance it
    for(std::size_t i=1;i<commands.size();i++) CHECK(commands[i].sequence>commands[i-1].sequence);
    for(const auto& cmd:commands) CHECK(cmd.generation==generation);
    CHECK(!m.submit(CommandKind::set_block)); // sticky capacity loss
    CHECK(!m.submit_for_generation(
        generation,CommandKind::set_attack,0.f));
    CHECK(m.world_changed()); CHECK(m.queued()==0);
    CHECK(!m.overflowed()); // new world does not inherit old overflow
    CHECK(!m.submit(CommandKind::set_block)); CHECK(m.begin_world());
    CHECK(m.generation()==generation+2);
    // Source-bound asynchronous producers may submit in the new world
    // only with its actually observed generation.
    bool staleAccepted=true,unstampedAccepted=true,freshAccepted=false;
    const auto freshGeneration=m.generation();
    std::thread delayed([&]{
        staleAccepted=m.submit_for_generation(
            generation,CommandKind::set_attack,1.f);
        unstampedAccepted=m.submit(CommandKind::set_attack,1.f);
        freshAccepted=m.submit_for_generation(
            freshGeneration,CommandKind::set_attack,1.f);
    });
    delayed.join();
    CHECK(!staleAccepted && !unstampedAccepted && freshAccepted);
    CHECK(!m.overflowed()); // stale/unstamped refusals do not fault current world
    const auto freshCommands=m.drain();
    CHECK(freshCommands.size()==1u &&
          freshCommands.front().generation==freshGeneration &&
          freshCommands.front().kind==CommandKind::set_attack);
    CHECK(!m.submit_for_generation(0u,CommandKind::set_attack,1.f));
    CHECK(!m.submit_for_generation(
        freshGeneration,CommandKind::release_all));
    CHECK(!m.submit(CommandKind::release_all));
    CHECK(!m.submit(CommandKind::world_changed));
    CHECK(m.submit(CommandKind::attack_pulse));
    CHECK(m.drain().size()==1u);
    CHECK(m.shutdown()); CHECK(m.queued()==0);
    CHECK(!m.submit(CommandKind::set_attack));
    CHECK(m.attach_owner()); CHECK(m.begin_world()); CHECK(m.drain().empty());
    CHECK(m.shutdown());

    PacketHoldQueue p(3);
    CHECK(p.enqueue(1,10,42)); CHECK(p.enqueue(2,20,42)); CHECK(p.enqueue(3,30,42));
    CHECK(!p.enqueue(4,40,42));
    CHECK(p.expire(29,20,42).empty());
    auto due=p.expire(30,20,42); CHECK(due.size()==1 && due[0].identifier==1);
    CHECK(!p.enqueue(5,19,42));
    auto rest=p.release_all(42); CHECK(rest.size()==2);
    CHECK(p.size()==0);
    CHECK(p.enqueue(6,100,7));
    CHECK(p.expire(1000,0,8).empty()); CHECK(p.size()==0);
    std::cout<<"PASS runtime mailbox thread admission, bounded FIFO, "
                "reserved command and payload rejection, generations, packet release\n";
}
