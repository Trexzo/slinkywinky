#include "slinkywinky/session.hpp"
#include <cmath>
#include <limits>
#include "slinkywinky/menu_profile.hpp"
#include <array>
#include <atomic>
#include <vector>
#include <filesystem>
#include <set>
#include <iostream>
#include <stdexcept>
#include <string>
#include <thread>
using namespace slinkywinky;
#define CHECK(x) do {if(!(x))throw std::runtime_error("FAIL line "+std::to_string(__LINE__)+" " #x);}while(false)
int main(){
    HostSession session({5,7,11,13});
    TickSnapshot snap;
    ClientSettings settings;
    settings.combat.auto_clicker_enabled=true;
    settings.combat.require_mouse_down=false;
    settings.combat.aim_enabled=true;
    settings.combat.aim_range=5;
    settings.backtrack_enabled=true;
    settings.backtrack_ms=100;
    CHECK(session.attach());CHECK(session.start_world());
    snap.world_valid=true;snap.generation=session.mailbox().generation();
    snap.holding_weapon=true;snap.elapsed_ms=100;
    snap.target=Target{1,{2,0,0},true,true};
    // An ordinary producer, including a direct low-level mailbox user,
    // cannot inject a lifecycle receipt into a valid HostSession batch.
    // These attempts must not mutate epoch/queue admission.
    const auto protectedEpoch=session.mailbox().generation();
    CHECK(!session.mailbox().submit(CommandKind::release_all));
    CHECK(!session.mailbox().submit(CommandKind::world_changed));
    CHECK(!session.mailbox().submit(CommandKind::set_attack,2.f));
    CHECK(!session.mailbox().submit(CommandKind::attack_pulse,1.f));
    CHECK(session.mailbox().queued()==0u &&
          session.mailbox().generation()==protectedEpoch);
    CHECK(session.queue_packet_notice(50,90));
    auto batch=session.tick(snap,settings);
    CHECK(batch.valid);CHECK(batch.decision.attempt_attack);
    CHECK(batch.released_packet_notices.empty());
    CHECK(!batch.commands.empty());
    bool attack_pulse=false;
    for(const auto& command:batch.commands) if(command.kind==CommandKind::attack_pulse) attack_pulse=true;
    CHECK(attack_pulse);
    snap.elapsed_ms=191;
    batch=session.tick(snap,settings);
    CHECK(batch.valid && batch.released_packet_notices.size()==1);
    CHECK(batch.released_packet_notices[0].identifier==50);
    CHECK(session.queue_packet_notice(60,192));
    settings.backtrack_enabled=false;
    snap.elapsed_ms=200;
    batch=session.tick(snap,settings);
    CHECK(batch.valid && batch.released_packet_notices.size()==1);
    CHECK(session.queue_packet_notice(61,201));
    batch=session.leave_world(false,false);
    CHECK(batch.valid && batch.emergency_release);
    CHECK(batch.commands.size()==1 && batch.commands[0].kind==CommandKind::release_all);
    CHECK(!session.queue_packet_notice(63,202));
    CHECK(!session.start_world()); // no implicit release acknowledgement
    auto forged=batch.commands.front();
    forged.generation++;
    CHECK(!session.acknowledge_release_applied(forged));
    forged=batch.commands.front();
    forged.kind=CommandKind::set_attack;
    CHECK(!session.acknowledge_release_applied(forged));
    forged=batch.commands.front();
    CHECK(forged.sequence!=0u);
    forged.sequence=0u;
    CHECK(!session.acknowledge_release_applied(forged));
    forged=batch.commands.front();
    ++forged.sequence;
    CHECK(!session.acknowledge_release_applied(forged));
    forged=batch.commands.front();
    forged.first=1.f;
    CHECK(!session.acknowledge_release_applied(forged));
    bool otherOwnerAck=false;
    const auto releaseForOther=batch.commands.front();
    std::thread otherOwner([&]{
        otherOwnerAck=session.acknowledge_release_applied(releaseForOther);
    });
    otherOwner.join();
    CHECK(!otherOwnerAck && !session.start_world());
    CHECK(session.acknowledge_release_applied(batch.commands.front()));
    CHECK(!session.acknowledge_release_applied(batch.commands.front()));
    CHECK(session.start_world());
    snap.generation=session.mailbox().generation();snap.elapsed_ms=1000;
    batch=session.tick(snap,settings);
    CHECK(batch.valid && batch.released_packet_notices.empty());
    const auto stale_generation=session.mailbox().generation();
    CHECK(session.mailbox().submit(CommandKind::set_attack,1.f));
    CHECK(session.queue_packet_notice(62,1001));
    snap.generation--;
    batch=session.tick(snap,settings);
    CHECK(!batch.valid && batch.emergency_release);
    CHECK(batch.commands.size()==1);
    CHECK(batch.commands[0].kind==CommandKind::release_all);
    CHECK(batch.commands[0].generation==stale_generation);
    CHECK(session.mailbox().phase()==RuntimePhase::attached);
    CHECK(session.mailbox().generation()==stale_generation+1);
    CHECK(session.mailbox().queued()==0);
    CHECK(!session.queue_packet_notice(64,1002));
    CHECK(!session.start_world());
    CHECK(session.acknowledge_release_applied(batch.commands.front()));
    CHECK(session.start_world());
    snap.generation=session.mailbox().generation();
    // An absent world has the same fail-closed release and epoch rotation.
    snap.world_valid=false;
    const auto missing_world_generation=session.mailbox().generation();
    batch=session.tick(snap,settings);
    CHECK(!batch.valid && batch.emergency_release);
    CHECK(batch.commands.size()==1 &&
          batch.commands[0].kind==CommandKind::release_all);
    CHECK(batch.commands[0].generation==missing_world_generation);
    CHECK(session.mailbox().phase()==RuntimePhase::attached &&
          session.mailbox().generation()==missing_world_generation+1);
    CHECK(!session.start_world());
    CHECK(session.acknowledge_release_applied(batch.commands.front()));
    CHECK(session.start_world());
    snap.world_valid=true;
    snap.generation=session.mailbox().generation();
    int thread_failed=-100;
    std::thread worker([&]{
        auto rejected_tick=session.tick(snap,settings);
        if(rejected_tick.valid) {thread_failed=2;return;}
        if(session.queue_packet_notice(100,1)) {thread_failed=3;return;}
        thread_failed=session.leave_world(false,false).valid?1:0;
    });
    worker.join();CHECK(thread_failed==0);
    batch=session.shutdown(false,false);
    CHECK(batch.valid && session.mailbox().phase()==RuntimePhase::stopped);
    CHECK(!session.start_world());


    // Packet identities from a retired world must not acquire the new
    // HostSession epoch when processed after an acknowledged transition.
    {
        HostSession guarded({239,241,251,257});
        CHECK(guarded.attach() && guarded.start_world());
        const auto firstEpoch=guarded.mailbox().generation();
        CHECK(guarded.queue_packet_notice_for_generation(firstEpoch,900,20));
        const auto old=guarded.leave_world(false,false);
        CHECK(old.valid && old.commands.size()==1u);
        CHECK(!guarded.queue_packet_notice_for_generation(firstEpoch,901,21));
        CHECK(guarded.acknowledge_release_applied(old.commands.front()));
        CHECK(guarded.start_world());
        const auto newEpoch=guarded.mailbox().generation();
        CHECK(newEpoch!=firstEpoch);
        CHECK(!guarded.queue_packet_notice_for_generation(firstEpoch,902,22));
        CHECK(guarded.queue_packet_notice_for_generation(newEpoch,903,23));
        TickSnapshot acceptedWorld;
        acceptedWorld.world_valid=true;
        acceptedWorld.generation=newEpoch;
        acceptedWorld.elapsed_ms=24;
        const auto accepted=guarded.tick(acceptedWorld,ClientSettings{});
        CHECK(accepted.valid && accepted.released_packet_notices.size()==1u &&
              accepted.released_packet_notices.front().identifier==903);
        CHECK(guarded.shutdown(false,false).valid);
    }

    // Two independent standalone sessions can have the SAME mailbox world
    // generation. Their release receipts must nevertheless be distinct:
    // accepting a different session's release would falsely rearm a host
    // whose controls have not been independently confirmed as released.
    {
        HostSession one({79,83,89,97}),two({101,103,107,109});
        CHECK(one.attach() && two.attach());
        CHECK(one.start_world() && two.start_world());
        CHECK(one.mailbox().generation()==two.mailbox().generation());
        const auto first=one.leave_world(false,false);
        const auto second=two.leave_world(false,false);
        CHECK(first.valid && second.valid && first.commands.size()==1u &&
              second.commands.size()==1u);
        const auto& a=first.commands.front();
        const auto& b=second.commands.front();
        CHECK(a.kind==CommandKind::release_all &&
              b.kind==CommandKind::release_all &&
              a.generation==b.generation &&
              a.sequence!=0u && b.sequence!=0u &&
              a.sequence!=b.sequence);
        CHECK(!one.acknowledge_release_applied(b));
        CHECK(!two.acknowledge_release_applied(a));
        CHECK(!one.start_world() && !two.start_world());
        const auto terminal=two.shutdown(false,false);
        CHECK(terminal.valid && terminal.commands.size()==1u &&
              terminal.commands.front().generation==b.generation &&
              terminal.commands.front().sequence==b.sequence);
        CHECK(!two.attach()); // terminal release still unacknowledged
        CHECK(!two.acknowledge_release_applied(a)); // cross-session
        CHECK(one.acknowledge_release_applied(a));
        CHECK(!one.acknowledge_release_applied(a));
        CHECK(one.start_world());
        CHECK(!one.acknowledge_release_applied(a));
        CHECK(one.shutdown(false,false).valid);
        CHECK(!two.attach());
        CHECK(two.acknowledge_release_applied(b)); // exact terminal receipt
        CHECK(!two.acknowledge_release_applied(b)); // one-shot
        CHECK(two.attach() && two.start_world());
        CHECK(!two.acknowledge_release_applied(b));
        CHECK(two.shutdown(false,false).valid);

        // Independent owner threads share no per-host receipt counter.
        // Verify distinct nonzero receipt identities under concurrent
        // retirement, without adding a second controller or runner.
        std::array<Command,12> issued{};
        std::array<bool,12> accepted{};
        std::vector<std::thread> owners;
        owners.reserve(issued.size());
        for(std::size_t i=0;i<issued.size();++i) {
            owners.emplace_back([&,i] {
                HostSession owner({113,127,131,137});
                if(!owner.attach() || !owner.start_world())return;
                const auto release=owner.leave_world(false,false);
                if(!release.valid || release.commands.size()!=1u)return;
                issued[i]=release.commands.front();
                accepted[i]=!owner.start_world() &&
                    owner.acknowledge_release_applied(issued[i]) &&
                    owner.start_world() &&
                    owner.shutdown(false,false).valid;
            });
        }
        for(auto& owner:owners)owner.join();
        std::set<std::uint64_t> unique{a.sequence,b.sequence};
        for(std::size_t i=0;i<issued.size();++i) {
            CHECK(accepted[i] && issued[i].sequence!=0u &&
                  issued[i].kind==CommandKind::release_all &&
                  issued[i].generation==a.generation);
            CHECK(unique.insert(issued[i].sequence).second);
        }
        std::cout<<"R_RELEASE_PER_HOST_RECEIPT_IDENTITY_PASS\n";
    }

    // A saturated concurrent-producer mailbox must fail CLOSED: release the
    // previous generation exactly once, discard all queued commands and
    // delayed packets, and refuse further actions until explicit rearm.
    {
        HostSession overloaded({13,17,19,23});
        CHECK(overloaded.attach());
        CHECK(overloaded.start_world());
        ClientSettings enabled;
        enabled.combat.auto_clicker_enabled=true;
        enabled.combat.require_mouse_down=false;
        TickSnapshot source;
        source.world_valid=true;
        source.holding_weapon=true;
        source.elapsed_ms=1000;
        source.generation=overloaded.mailbox().generation();
        CHECK(overloaded.queue_packet_notice(201,999));
        for(std::size_t i=0;i<512;++i)
            CHECK(overloaded.mailbox().submit(CommandKind::set_block));
        CHECK(overloaded.mailbox().queued()==512u);
        CHECK(!overloaded.mailbox().submit(CommandKind::set_block));
        const auto old_generation=source.generation;
        const auto emergency=overloaded.tick(source,enabled);
        CHECK(!emergency.valid && emergency.emergency_release);
        CHECK(emergency.commands.size()==1u &&
              emergency.commands[0].kind==CommandKind::release_all &&
              emergency.commands[0].generation==old_generation);
        CHECK(emergency.released_packet_notices.empty());
        CHECK(overloaded.mailbox().phase()==RuntimePhase::attached);
        CHECK(overloaded.mailbox().generation()==old_generation+1u);
        CHECK(overloaded.mailbox().queued()==0u);
        CHECK(!overloaded.queue_packet_notice(202,1000));
        CHECK(!overloaded.mailbox().submit(CommandKind::set_attack));
        CHECK(!overloaded.tick(source,enabled).valid);
        CHECK(!overloaded.start_world());
        CHECK(overloaded.acknowledge_release_applied(
            emergency.commands.front()));
        CHECK(overloaded.start_world());
        source.generation=overloaded.mailbox().generation();
        source.elapsed_ms=10; // new world gets an independent clock
        const auto resumed=overloaded.tick(source,enabled);
        CHECK(resumed.valid && resumed.released_packet_notices.empty());
        CHECK(overloaded.shutdown(false,false).valid);
    }

    // A fully async producer can lose the ONLY important command (for
    // example a key release) when the queue is full. An otherwise idle
    // HostSession tick must notice that loss even when it emits no command
    // itself. Draining the surviving FIFO must not make the fault vanish.
    {
        HostSession asyncOverflow({211,223,227,229});
        CHECK(asyncOverflow.attach() && asyncOverflow.start_world());
        const auto oldGeneration=asyncOverflow.mailbox().generation();
        CHECK(asyncOverflow.queue_packet_notice(811,999));
        bool admittedAll=true,lostOne=false;
        std::thread producer([&] {
            for(int i=0;i<512;++i)
                admittedAll&=asyncOverflow.mailbox().submit_for_generation(
                    oldGeneration,CommandKind::set_attack,1.f);
            lostOne=!asyncOverflow.mailbox().submit_for_generation(
                oldGeneration,CommandKind::set_attack,0.f);
        });
        producer.join();
        CHECK(admittedAll && lostOne && asyncOverflow.mailbox().overflowed());
        TickSnapshot idle{};
        idle.world_valid=true;
        idle.generation=oldGeneration;
        idle.elapsed_ms=1000;
        const auto emergency=asyncOverflow.tick(idle,ClientSettings{});
        CHECK(!emergency.valid && emergency.emergency_release &&
              emergency.commands.size()==1u &&
              emergency.commands.front().kind==CommandKind::release_all &&
              emergency.commands.front().generation==oldGeneration &&
              emergency.released_packet_notices.empty());
        CHECK(asyncOverflow.mailbox().phase()==RuntimePhase::attached &&
              asyncOverflow.mailbox().queued()==0u &&
              !asyncOverflow.mailbox().overflowed());
        CHECK(!asyncOverflow.start_world());
        CHECK(asyncOverflow.acknowledge_release_applied(
            emergency.commands.front()));
        CHECK(asyncOverflow.start_world());
        CHECK(!asyncOverflow.mailbox().submit_for_generation(
            oldGeneration,CommandKind::set_attack,0.f));
        CHECK(!asyncOverflow.mailbox().overflowed());
        idle.generation=asyncOverflow.mailbox().generation();
        idle.elapsed_ms=10;
        const auto recovered=asyncOverflow.tick(idle,ClientSettings{});
        CHECK(recovered.valid && recovered.commands.empty() &&
              recovered.released_packet_notices.empty());
        CHECK(asyncOverflow.shutdown(false,false).valid);
    }
    std::cout<<"R_ASYNC_MAILBOX_OVERFLOW_RELEASE_FENCE_PASS\\n";

    // Within one accepted world epoch, a source-clock rewind must revoke
    // delayed packet identities and pending commands rather than allow them
    // to reappear when elapsed_ms later catches up.
    {
        HostSession rewound({29,31,37,41});
        CHECK(rewound.attach() && rewound.start_world());
        ClientSettings delayed;
        delayed.backtrack_enabled=true;
        delayed.backtrack_ms=1000;
        TickSnapshot source;
        source.world_valid=true;
        source.generation=rewound.mailbox().generation();
        source.elapsed_ms=1000;
        CHECK(rewound.tick(source,delayed).valid);
        CHECK(rewound.queue_packet_notice(301,1010));
        source.elapsed_ms=1100;
        CHECK(rewound.tick(source,delayed).valid);
        CHECK(rewound.tick(source,delayed).valid); // equal time is allowed
        CHECK(rewound.mailbox().submit(CommandKind::set_block));
        const auto old_generation=source.generation;
        source.elapsed_ms=999;
        const auto emergency=rewound.tick(source,delayed);
        CHECK(!emergency.valid && emergency.emergency_release);
        CHECK(emergency.commands.size()==1u &&
              emergency.commands[0].kind==CommandKind::release_all &&
              emergency.commands[0].generation==old_generation);
        CHECK(rewound.mailbox().phase()==RuntimePhase::attached);
        CHECK(rewound.mailbox().queued()==0u);
        CHECK(!rewound.queue_packet_notice(302,1000));
        CHECK(!rewound.start_world());
        CHECK(rewound.acknowledge_release_applied(
            emergency.commands.front()));
        CHECK(rewound.start_world());
        source.generation=rewound.mailbox().generation();
        source.elapsed_ms=1;
        const auto resumed=rewound.tick(source,delayed);
        CHECK(resumed.valid && resumed.released_packet_notices.empty());
        CHECK(rewound.shutdown(false,false).valid);
    }

    // A terminal close may supersede a pending old-epoch release. It must
    // retain the ORIGINAL release identity and invalidate its receipt on
    // a later attach, instead of mislabelling the attached generation.
    {
        HostSession stoppedPending({43,47,53,59});
        CHECK(stoppedPending.attach() && stoppedPending.start_world());
        const auto old_generation=stoppedPending.mailbox().generation();
        auto oldRelease=stoppedPending.leave_world(false,false);
        CHECK(oldRelease.valid && oldRelease.commands.size()==1u);
        CHECK(!stoppedPending.start_world());
        const auto terminal=stoppedPending.shutdown(false,false);
        CHECK(terminal.valid && terminal.emergency_release &&
              terminal.commands.size()==1u &&
              terminal.commands[0].kind==CommandKind::release_all &&
              terminal.commands[0].generation==old_generation);
        CHECK(!stoppedPending.attach());
        auto badTerminal=oldRelease.commands.front();
        ++badTerminal.sequence;
        CHECK(!stoppedPending.acknowledge_release_applied(badTerminal));
        CHECK(!stoppedPending.attach());
        bool foreignTerminalAck=false;
        std::thread foreignTerminal([&]{
            foreignTerminalAck=stoppedPending.acknowledge_release_applied(
                oldRelease.commands.front());
        });
        foreignTerminal.join();
        CHECK(!foreignTerminalAck && !stoppedPending.attach());
        CHECK(stoppedPending.acknowledge_release_applied(
            terminal.commands.front()));
        CHECK(!stoppedPending.acknowledge_release_applied(
            oldRelease.commands.front()));
        CHECK(stoppedPending.attach() && stoppedPending.start_world());
        CHECK(!stoppedPending.acknowledge_release_applied(
            oldRelease.commands.front()));
        CHECK(stoppedPending.shutdown(false,false).valid);
    }
    // Even the PUBLIC compatibility mailbox cannot use a direct
    // stopped->attached transition to bypass terminal release identity:
    // neither start_world, configure nor a second shutdown can replace
    // the still-unacknowledged original command.
    {
        HostSession rawTerminal({41,43,47,53});
        CHECK(rawTerminal.attach() && rawTerminal.start_world());
        const auto first=rawTerminal.shutdown(false,false);
        CHECK(first.valid && first.commands.size()==1u);
        CHECK(!rawTerminal.attach() && !rawTerminal.start_world());
        CHECK(rawTerminal.mailbox().attach_owner()); // unsupported raw bypass
        CHECK(!rawTerminal.attach() && !rawTerminal.start_world());
        CHECK(!rawTerminal.configure(ClientSettings{},false,false));
        CHECK(!rawTerminal.shutdown(false,false).valid); // cannot replace receipt
        CHECK(!rawTerminal.acknowledge_release_applied(
            first.commands.front())); // wrong low-level phase
        CHECK(!rawTerminal.start_world());
        // This instance deliberately remains sealed. Only an authorized
        // lifecycle can acknowledge while still Stopped; never fake it.
        std::cout<<"R_TERMINAL_RELEASE_RAW_MAILBOX_BYPASS_DENIED_PASS\n";
    }

    // Even a direct legacy use of the low-level mailbox cannot bypass
    // HostSession dispatch while its prior release remains outstanding.
    {
        HostSession bypassed({61,67,71,73});
        CHECK(bypassed.attach() && bypassed.start_world());
        const auto prior=bypassed.leave_world(false,false);
        CHECK(prior.valid && prior.commands.size()==1u);
        CHECK(bypassed.mailbox().begin_world()); // unsupported raw bypass
        TickSnapshot source;
        source.world_valid=true;
        source.generation=bypassed.mailbox().generation();
        CHECK(!bypassed.tick(source,ClientSettings{}).valid);
        CHECK(!bypassed.queue_packet_notice(501,1));
        CHECK(!bypassed.acknowledge_release_applied(
            prior.commands.front())); // wrong mailbox phase
        CHECK(bypassed.shutdown(false,false).valid);
    }

    // The low-level mailbox is public for standalone compatibility. Without
    // a HostSession-admitted active world, its raw begin_world() must not
    // authorize legacy ticks, packet notices, profile admission or leave.
    {
        HostSession rawStarted({149,151,157,163});
        CHECK(rawStarted.attach());
        CHECK(rawStarted.mailbox().begin_world()); // unsupported raw start
        TickSnapshot observation;
        observation.world_valid=true;
        observation.generation=rawStarted.mailbox().generation();
        observation.elapsed_ms=1000;
        CHECK(!rawStarted.tick(observation,ClientSettings{}).valid);
        CHECK(!rawStarted.configure(ClientSettings{},false,false));
        CHECK(!rawStarted.queue_packet_notice(701,1000));
        CHECK(!rawStarted.leave_world(false,false).valid);
        CHECK(!rawStarted.start_world()); // cannot silently adopt raw phase
        const auto terminal=rawStarted.shutdown(false,false);
        CHECK(terminal.valid && terminal.commands.size()==1u &&
              terminal.commands.front().kind==CommandKind::release_all &&
              terminal.commands.front().generation==observation.generation);
        CHECK(!rawStarted.attach());
        CHECK(rawStarted.acknowledge_release_applied(
            terminal.commands.front()));
        CHECK(rawStarted.attach() && rawStarted.start_world());
        CHECK(rawStarted.shutdown(false,false).valid);
    }
    // More dangerous: a raw mailbox world_changed() can rotate away the
    // original world while a HostSession still owns settings/held packets.
    // The new generation must NOT inherit those old owner transactions,
    // even if the caller also uses raw begin_world() to reach Running.
    {
        HostSession rawRotated({167,173,179,181});
        CHECK(rawRotated.attach());
        ClientSettings configured;
        configured.backtrack_enabled=true;
        configured.backtrack_ms=1000;
        CHECK(rawRotated.configure(configured,false,false));
        CHECK(rawRotated.start_world());
        const auto admitted=rawRotated.mailbox().generation();
        TickSnapshot observation;
        observation.world_valid=true;
        observation.generation=admitted;
        observation.elapsed_ms=100;
        CHECK(rawRotated.queue_packet_notice(702,100));
        CHECK(rawRotated.tick(observation).valid);
        CHECK(rawRotated.mailbox().world_changed()); // unsupported bypass
        CHECK(!rawRotated.start_world());
        CHECK(!rawRotated.configure(configured,false,false));
        CHECK(!rawRotated.queue_packet_notice(703,101));
        CHECK(!rawRotated.tick(observation).valid);
        CHECK(!rawRotated.leave_world(false,false).valid);
        CHECK(rawRotated.mailbox().begin_world()); // another raw bypass
        observation.generation=rawRotated.mailbox().generation();
        CHECK(observation.generation!=admitted);
        CHECK(!rawRotated.tick(observation).valid);
        CHECK(!rawRotated.tick(observation,configured).valid);
        CHECK(!rawRotated.configure(configured,false,false));
        CHECK(!rawRotated.queue_packet_notice(704,102));
        CHECK(!rawRotated.leave_world(false,false).valid);
        const auto terminal=rawRotated.shutdown(false,false);
        CHECK(terminal.valid && terminal.emergency_release &&
              terminal.commands.size()==1u &&
              terminal.commands.front().kind==CommandKind::release_all &&
              terminal.commands.front().generation==admitted);
        CHECK(!rawRotated.attach());
        CHECK(rawRotated.acknowledge_release_applied(
            terminal.commands.front()));
        CHECK(rawRotated.attach() && rawRotated.start_world());
        observation.generation=rawRotated.mailbox().generation();
        CHECK(!rawRotated.tick(observation).valid); // old profile revoked
        CHECK(rawRotated.shutdown(false,false).valid);
    }
    // A raw mailbox shutdown does not prove that the originally admitted
    // release was applied. A later raw reattach must remain fail-closed in
    // this same HostSession, instead of erasing its pending world owner.
    {
        HostSession rawStopped({191,193,197,199});
        CHECK(rawStopped.attach() && rawStopped.start_world());
        CHECK(rawStopped.mailbox().shutdown()); // unsupported raw stop
        CHECK(!rawStopped.attach());
        CHECK(!rawStopped.start_world());
        CHECK(!rawStopped.configure(ClientSettings{},false,false));
        CHECK(!rawStopped.shutdown(false,false).valid);
    }
    std::cout<<"R_HOST_SESSION_WORLD_EPOCH_OWNER_FENCE_PASS\n";

    // End-to-end independently specified standalone integration, using
    // the existing GUI source editor, strict persisted profile and native
    // host mailbox. No Minecraft API, synthetic injector or extra harness.
    const auto file=std::filesystem::temp_directory_path()/
        "slinkywinky-standalone-owner-session-profile.ini";
    std::error_code cleanup_error;
    std::filesystem::remove(file,cleanup_error);
    std::filesystem::remove(file.string()+".bak",cleanup_error);
    MenuState menu;
    MenuProfileBridge editor(menu);
    CHECK(editor.toggle(2)); // visible Auto Clicker GUI profile bit
    ClientSettings edited=editor.settings();
    edited.combat.require_mouse_down=false;
    CHECK(editor.adopt(edited));
    CHECK(editor.save(file));
    MenuState loaded_menu;
    MenuProfileBridge loaded(loaded_menu);
    CHECK(loaded.load(file));
    CHECK(loaded.enabled(2) &&
          loaded.settings().combat.auto_clicker_enabled &&
          !loaded.settings().combat.require_mouse_down);
    HostSession managed({5,7,11,13});
    CHECK(!managed.configure(loaded.settings(),false,false));
    CHECK(managed.attach());
    auto applied=managed.configure(loaded.settings(),false,false);
    CHECK(applied && applied->valid && !applied->emergency_release &&
          applied->commands.empty());
    CHECK(managed.start_world());
    TickSnapshot host;
    host.world_valid=true;
    host.generation=managed.mailbox().generation();
    host.elapsed_ms=1000;
    host.holding_weapon=true;
    const auto native_result=managed.tick(host);
    CHECK(native_result.valid && native_result.decision.attempt_attack);
    CHECK(!native_result.commands.empty());
    // An immutable profile cannot be silently overridden by an arbitrary
    // legacy per-frame settings pointer while a configured owner is live.
    ClientSettings arbitrary;
    CHECK(!managed.tick(host,arbitrary).valid);
    const auto before=managed.mailbox().generation();
    auto unchanged=managed.configure(loaded.settings(),false,false);
    CHECK(unchanged && unchanged->valid && !unchanged->emergency_release);
    CHECK(managed.mailbox().generation()==before &&
          managed.mailbox().phase()==RuntimePhase::running);

    ClientSettings invalid=loaded.settings();
    invalid.combat.clicks_per_second=9999.f;
    CHECK(!managed.configure(invalid,false,false));
    invalid=loaded.settings();
    invalid.version=2;
    CHECK(!managed.configure(invalid,false,false));
    CHECK(managed.mailbox().generation()==before &&
          managed.mailbox().phase()==RuntimePhase::running);
    CHECK(managed.mailbox().submit(CommandKind::set_attack,1.f));
    CHECK(managed.queue_packet_notice(90,1001));
    CHECK(editor.toggle(2)); // user turns the profile OFF via the GUI
    CHECK(editor.save(file));
    CHECK(loaded.load(file));
    CHECK(!loaded.enabled(2));
    const auto retired=managed.configure(loaded.settings(),false,false);
    CHECK(retired && retired->valid && retired->emergency_release &&
          retired->commands.size()==1 &&
          retired->commands[0].kind==CommandKind::release_all &&
          retired->commands[0].generation==before);
    CHECK(managed.mailbox().queued()==0 &&
          managed.mailbox().generation()==before+1 &&
          managed.mailbox().phase()==RuntimePhase::attached);
    CHECK(!managed.queue_packet_notice(91,1002));
    CHECK(!managed.tick(host).valid);
    CHECK(!managed.start_world());
    CHECK(!managed.configure(loaded.settings(),false,false));
    CHECK(managed.acknowledge_release_applied(retired->commands.front()));
    CHECK(!managed.acknowledge_release_applied(retired->commands.front()));
    CHECK(managed.start_world());
    host.generation=managed.mailbox().generation();
    host.elapsed_ms=1200;
    const auto disabled=managed.tick(host);
    CHECK(disabled.valid && !disabled.decision.attempt_attack &&
          disabled.commands.empty() &&
          disabled.released_packet_notices.empty());
    // Configured sessions retain the admitted profile, but NEVER implicitly
    // resume their old mailbox generation after a clock rewind.
    host.elapsed_ms=1199;
    const auto configured_generation=managed.mailbox().generation();
    const auto configured_rewind=managed.tick(host);
    CHECK(!configured_rewind.valid && configured_rewind.emergency_release);
    CHECK(configured_rewind.commands.size()==1u &&
          configured_rewind.commands[0].generation==configured_generation);
    CHECK(managed.mailbox().phase()==RuntimePhase::attached);
    CHECK(!managed.tick(host).valid);
    CHECK(!managed.start_world());
    CHECK(managed.acknowledge_release_applied(
        configured_rewind.commands.front()));
    CHECK(managed.start_world());
    host.generation=managed.mailbox().generation();
    host.elapsed_ms=1;
    CHECK(managed.tick(host).valid);

    int nonowner=0;
    std::thread foreign([&]{
        if(managed.configure(editor.settings(),false,false))nonowner=1;
        if(managed.tick(host).valid)nonowner=2;
        if(managed.tick(host,editor.settings()).valid)nonowner=3;
    });
    foreign.join();
    CHECK(nonowner==0 && managed.mailbox().phase()==RuntimePhase::running);
    const auto shut=managed.shutdown(false,false);
    CHECK(shut.valid && shut.emergency_release &&
          managed.mailbox().phase()==RuntimePhase::stopped);
    CHECK(!managed.configure(editor.settings(),false,false));
    CHECK(!managed.tick(host).valid);
    CHECK(!managed.attach()); // terminal release not a proof of application
    CHECK(managed.acknowledge_release_applied(shut.commands.front()));
    CHECK(!managed.acknowledge_release_applied(shut.commands.front()));
    CHECK(managed.attach());
    CHECK(managed.start_world()); // allowed only for legacy mode
    host.generation=managed.mailbox().generation();
    CHECK(!managed.tick(host).valid); // new attach revoked prior profile
    CHECK(managed.shutdown(false,false).valid);
    std::filesystem::remove(file,cleanup_error);
    std::filesystem::remove(file.string()+".bak",cleanup_error);
    std::filesystem::remove(file.string()+".tmp",cleanup_error);

    // First-party movement group: 3 previously reference_compat-only
    // models share the production GUI/settings/HostSession lifecycle.
    // These are OFFLINE proposals, not original-client action dispatch.
    {
        MenuState movementMenu;
        MenuProfileBridge movementProfile(movementMenu);
        CHECK(movementProfile.select(MenuTab::Move));
        CHECK(movementProfile.toggle(17)); // Fast Accel
        CHECK(movementMenu.toggle_expanded(17));
        CHECK(movementProfile.adjust_primary(17,-1));
        CHECK(movementProfile.toggle(24)); // Safe Walk
        CHECK(movementMenu.toggle_expanded(24));
        CHECK(movementProfile.adjust_primary(24,-1));
        CHECK(movementProfile.scroll_by(2));
        CHECK(movementProfile.toggle(26)); // Strafe now visible
        CHECK(movementMenu.toggle_expanded(26));
        CHECK(movementProfile.adjust_primary(26,-1));
        const auto persisted=parse_settings(
            serialize_settings(movementProfile.settings()));
        CHECK(persisted.valid &&
              persisted.settings.fast_accel_enabled &&
              persisted.settings.safe_walk_enabled &&
              persisted.settings.strafe_enabled);
        CHECK(persisted.settings.fast_accel.acceleration==0.45f);
        CHECK(persisted.settings.safe_walk.motion_multiplier==0.95f);
        CHECK(std::fabs(persisted.settings.strafe.strength_ground-0.95)<0.0001);
        HostSession motionHost({91,92,93,94});
        CHECK(motionHost.attach());
        CHECK(motionHost.configure(persisted.settings,false,false));
        CHECK(motionHost.start_world());
        const auto epoch=motionHost.mailbox().generation();
        HostMovementEvent22 ev{};
        ev.generation=epoch;ev.sequence=1;
        ev.world_valid=ev.player_valid=true;
        ev.strafe.forward=1.0f;
        ev.strafe.motion_x=0.3;
        ev.strafe.motion_y=0.2;
        ev.strafe.on_ground=true;
        ev.fast_accel.forward=1.0f;
        ev.fast_accel.motion_x=ev.strafe.motion_x;
        ev.fast_accel.motion_y=ev.strafe.motion_y;
        ev.fast_accel.on_ground=true;
        ev.fast_accel.movement_speed=0.4f;
        const auto noSprintSnapshot=motionHost.evaluate_event22(ev);
        CHECK(noSprintSnapshot && noSprintSnapshot->proposed_motion &&
              noSprintSnapshot->owner==HostMotionOwner::FastAccel);
        CHECK(!motionHost.evaluate_event22(ev)); // replayed event
        CHECK(!motionHost.observe_event21_sprint(epoch,1,false));
        CHECK(motionHost.observe_event21_sprint(epoch,2,false));
        ev.sequence=3;
        const auto strafeFirst=motionHost.evaluate_event22(ev);
        CHECK(strafeFirst && strafeFirst->proposed_motion &&
              strafeFirst->owner==HostMotionOwner::Strafe);
        CHECK(strafeFirst->proposed_motion->y==0.2);
        ev.sequence=4;
        ev.fast_accel.motion_y+=1.0; // conflicting source snapshot
        CHECK(!motionHost.evaluate_event22(ev));
        ev.fast_accel.motion_y=ev.strafe.motion_y;
        const auto consistent=motionHost.evaluate_event22(ev);
        CHECK(consistent && consistent->owner==HostMotionOwner::Strafe);
        SafeWalkInput edge{};
        edge.in_game=edge.on_ground=true;
        edge.motion_x=0.4;edge.motion_y=0.2;edge.motion_z=0.5;
        auto edgeDecision=motionHost.evaluate_safe_walk_event0(epoch,1,edge);
        CHECK(edgeDecision && edgeDecision->proposed_edge_guard_active &&
              *edgeDecision->proposed_edge_guard_active &&
              edgeDecision->proposed_motion &&
              std::abs(edgeDecision->proposed_motion->x-0.38)<0.000001);
        CHECK(!motionHost.evaluate_safe_walk_event0(epoch,1,edge));
        CHECK(!motionHost.evaluate_safe_walk_event0(epoch+1,2,edge));
        bool foreignDenied=false;
        std::thread wrongMovementThread([&]{
            foreignDenied=!motionHost.observe_event21_sprint(epoch,5,false) &&
                !motionHost.evaluate_event22(ev) &&
                !motionHost.evaluate_safe_walk_event0(epoch,2,edge);
        });
        wrongMovementThread.join();
        CHECK(foreignDenied);
        auto disabledSettings=persisted.settings;
        disabledSettings.strafe_enabled=false;
        disabledSettings.fast_accel_enabled=false;
        disabledSettings.safe_walk_enabled=false;
        const auto released=motionHost.configure(disabledSettings,false,false);
        CHECK(released && released->emergency_release &&
              released->commands.size()==1u &&
              released->commands.front().generation==epoch);
        ev.generation=epoch;ev.sequence=5;
        CHECK(!motionHost.evaluate_event22(ev)); // pending release
        CHECK(!motionHost.start_world());
        CHECK(motionHost.acknowledge_release_applied(
            released->commands.front()));
        CHECK(motionHost.start_world());
        ev.generation=motionHost.mailbox().generation();ev.sequence=1;
        const auto inactive=motionHost.evaluate_event22(ev);
        CHECK(inactive && !inactive->proposed_motion &&
              inactive->owner==HostMotionOwner::None);
        auto disabledEdge=motionHost.evaluate_safe_walk_event0(
            ev.generation,1,edge);
        CHECK(disabledEdge && !disabledEdge->proposed_edge_guard_active &&
              !disabledEdge->proposed_motion);
        CHECK(motionHost.shutdown(false,false).valid);
        CHECK(!motionHost.evaluate_event22(ev));
        std::cout<<"HOST_THREE_MOVEMENT_POLICY_OWNER_PASS\n";
    }

    // Second independently supported maintained movement group. One
    // canonical HostSession owns input conflict rejection and cross-event
    // Keep Sprint lifecycle, never physical key or game-state actions.
    {
        MenuState menu;
        MenuProfileBridge profile(menu);
        CHECK(profile.select(MenuTab::Move));
        CHECK(profile.toggle(18)); // Instant Stop
        CHECK(profile.toggle(20)); // Keep Sprint
        CHECK(profile.toggle(23)); // Null Move
        CHECK(menu.toggle_expanded(20));
        CHECK(profile.adjust_primary(20,-1));
        const auto verified=parse_settings(
            serialize_settings(profile.settings()));
        CHECK(verified.valid &&
              verified.settings.instant_stop_enabled &&
              verified.settings.keep_sprint_enabled &&
              verified.settings.null_move_enabled &&
              std::abs(verified.settings.keep_sprint_multiplier-0.95f)<0.0001f);
        HostSession owner({22,33,44,55});
        CHECK(owner.attach());
        CHECK(owner.configure(verified.settings,false,false));
        CHECK(owner.start_world());
        const auto gen=owner.mailbox().generation();
        HostInputEvent0 e{};
        e.generation=gen;e.sequence=1;
        e.world_valid=e.player_valid=true;
        e.null_move.in_game=e.instant_stop.in_game=true;
        e.null_move.ticks_existed=1;
        e.null_move.game_pressed[0]=true;
        e.null_move.physically_held[0]=true;
        e.instant_stop.forward_pressed=true;
        e.instant_stop.physically_held=e.null_move.physically_held;
        e.instant_stop.on_ground=true;
        e.instant_stop.motion_x=0.25;
        e.instant_stop.motion_z=0.1;
        e.instant_stop.land_movement_factor=0.3f;
        const auto watched=owner.evaluate_input_event0(e);
        CHECK(watched && watched->null_move_consulted &&
              watched->instant_stop_consulted &&
              watched->instant_stop_choice==InstantStopChoice::none);
        CHECK(!owner.evaluate_input_event0(e)); // duplicate source receipt
        // Event 2 induces a real model conflict: a newly pressed Left
        // cancels Right in Null Move while Instant Stop proposes Right.
        // Neither state machine nor the source sequence may advance.
        e.sequence=2;e.null_move.ticks_existed=2;
        e.null_move.game_pressed.fill(false);
        e.null_move.game_pressed[1]=true;
        e.null_move.game_pressed[3]=true;
        e.null_move.physically_held.fill(false);
        e.null_move.physically_held[1]=true;
        e.null_move.physically_held[3]=true;
        e.instant_stop.forward_pressed=false;
        e.instant_stop.physically_held=e.null_move.physically_held;
        CHECK(!owner.evaluate_input_event0(e));
        // Retry same source sequence from a coherent non-conflicting
        // input snapshot; refusal did not mutate the watch phase.
        e.null_move.game_pressed.fill(false);
        e.null_move.physically_held.fill(false);
        e.instant_stop.physically_held=e.null_move.physically_held;
        const auto counter=owner.evaluate_input_event0(e);
        CHECK(counter && counter->instant_stop_choice==
              InstantStopChoice::back_right);
        CHECK(counter->key_overrides[2] &&
              *counter->key_overrides[2] &&
              counter->key_overrides[3] &&
              *counter->key_overrides[3]);
        e.sequence=3;e.null_move.ticks_existed=3;
        const auto restored=owner.evaluate_input_event0(e);
        CHECK(restored && restored->key_overrides[2] &&
              !*restored->key_overrides[2]);
        CHECK(!owner.evaluate_input_event0(e));
        e.sequence=4;
        e.instant_stop.physically_held[1]=true; // mismatched producer
        CHECK(!owner.evaluate_input_event0(e));
        e.instant_stop.physically_held[1]=false;
        e.generation=gen+1;
        CHECK(!owner.evaluate_input_event0(e)); // wrong epoch
        e.generation=gen;

        KeepSprintPostInput post{};
        post.phase_active=post.player_present=post.on_ground=true;
        post.ticks_existed=post.last_attacker_time=10;
        CHECK(!owner.keep_sprint_event15(gen,5,post)); // no attack yet
        KeepSprintAttackInput attack{};
        attack.phase_active=attack.in_game=attack.player_present=true;
        attack.sprinting=attack.chance_succeeded=true;
        attack.motion={0.3,0.2,0.4};
        auto armed=owner.keep_sprint_event14(gen,5,attack);
        CHECK(armed && armed->armed);
        CHECK(!owner.keep_sprint_event14(gen,5,attack));
        auto after=owner.keep_sprint_event15(gen,6,post);
        CHECK(after && after->sprint_reapply_pending &&
              after->proposed_motion &&
              std::abs(after->proposed_motion->x-0.285)<0.000001);
        CHECK(!owner.keep_sprint_event15(gen,6,post));
        // New receipt number, same originating attack: a second post
        // must not multiply the stored motion again or publish a new
        // pending sprint action. Rejected sequence 7 remains available
        // to the actual event-17 update source phase.
        CHECK(!owner.keep_sprint_event15(gen,7,post));
        const auto update=owner.keep_sprint_event17(
            gen,7,KeepSprintUpdateInput{true});
        CHECK(update && update->propose_set_sprinting);
        CHECK(!owner.keep_sprint_event17(gen,7,
            KeepSprintUpdateInput{true}));
        CHECK(!owner.keep_sprint_event14(gen-1,8,attack));
        // A fresh admitted attack has an independent post allowance.
        auto nextAttack=owner.keep_sprint_event14(gen,9,attack);
        CHECK(nextAttack && nextAttack->armed);
        auto nextPost=owner.keep_sprint_event15(gen,10,post);
        CHECK(nextPost && nextPost->sprint_reapply_pending &&
              nextPost->proposed_motion &&
              std::abs(nextPost->proposed_motion->x-0.285)<0.000001);
        CHECK(!owner.keep_sprint_event15(gen,11,post));
        bool foreignDenied=false;
        std::thread foreign([&]{
            foreignDenied=!owner.evaluate_input_event0(e) &&
                !owner.keep_sprint_event14(gen,8,attack) &&
                !owner.keep_sprint_event15(gen,8,post) &&
                !owner.keep_sprint_event17(gen,8,
                    KeepSprintUpdateInput{true});
        });
        foreign.join();
        CHECK(foreignDenied);
        auto off=verified.settings;
        off.null_move_enabled=off.instant_stop_enabled=
            off.keep_sprint_enabled=false;
        const auto closing=owner.configure(off,false,false);
        CHECK(closing && closing->emergency_release &&
              closing->commands.size()==1u &&
              closing->commands.front().generation==gen);
        CHECK(!owner.evaluate_input_event0(e));
        CHECK(!owner.keep_sprint_event14(gen,8,attack));
        CHECK(!owner.start_world());
        CHECK(owner.acknowledge_release_applied(
            closing->commands.front()));
        CHECK(owner.start_world());
        e.generation=owner.mailbox().generation();e.sequence=1;
        const auto disabledInput=owner.evaluate_input_event0(e);
        CHECK(disabledInput && !disabledInput->null_move_consulted &&
              !disabledInput->instant_stop_consulted);
        for(const auto& key:disabledInput->key_overrides)CHECK(!key);
        auto disabledAttack=owner.keep_sprint_event14(
            e.generation,1,attack);
        CHECK(disabledAttack && !disabledAttack->armed);
        auto disabledPost=owner.keep_sprint_event15(
            e.generation,2,post);
        CHECK(disabledPost && !disabledPost->proposed_motion);
        auto disabledUpdate=owner.keep_sprint_event17(
            e.generation,3,KeepSprintUpdateInput{true});
        CHECK(disabledUpdate && !disabledUpdate->propose_set_sprinting);
        CHECK(owner.shutdown(false,false).valid);
        CHECK(!owner.evaluate_input_event0(e));
        CHECK(!owner.keep_sprint_event14(e.generation,4,attack));
        std::cout<<"HOST_INPUT_AND_KEEP_SPRINT_OWNER_PASS\n";
    }

    // R-new: canonical first-party use/attack interaction owner across
    // four formerly reference-compat-only policies. No game/key/JNI action.
    {
        MenuState menu;
        MenuProfileBridge profile(menu);
        CHECK(profile.select(MenuTab::Move));
        CHECK(profile.toggle(22)); // No Slow
        CHECK(profile.select(MenuTab::Utility));
        // Utility has 18 catalog rows; 59-62 are on its second page.
        CHECK(profile.scroll_by(10));
        CHECK(profile.toggle(59)); // Item Use Fix
        CHECK(profile.toggle(60)); // No Hit Delay
        CHECK(profile.toggle(62)); // No Use Delay
        auto config=profile.settings();
        config.no_slow.bow_multiplier=0.8f;
        config.no_hit_delay_mode=1;
        config.no_use_delay_allow_desync=true;
        const auto verified=parse_settings(serialize_settings(config));
        CHECK(verified.valid && verified.settings.no_slow_enabled &&
              verified.settings.item_use_fix_enabled &&
              verified.settings.no_hit_delay_enabled &&
              verified.settings.no_use_delay_enabled);
        HostSession host({901,902,903,904});
        CHECK(host.attach());
        CHECK(host.configure(verified.settings,false,false));
        CHECK(host.start_world());
        const auto gen=host.mailbox().generation();
        NoSlowInput slow{};
        slow.using_item=slow.held_item_present=true;
        slow.item_id=261;slow.strafe=0.1f;slow.forward=0.2f;
        slow.settings.bow_multiplier=0.01f; // cannot override profile
        const auto slowed=host.evaluate_no_slow_event21(gen,1,slow);
        CHECK(slowed && slowed->replace_input &&
              std::abs(slowed->strafe-0.4f)<0.00001f &&
              std::abs(slowed->forward-0.8f)<0.00001f);
        CHECK(!host.evaluate_no_slow_event21(gen,1,slow));
        slow.forward=std::numeric_limits<float>::infinity();
        CHECK(!host.evaluate_no_slow_event21(gen,2,slow));
        slow.forward=0.2f;
        CHECK(host.evaluate_no_slow_event21(gen,2,slow));
        HostInteractionEvent14 attack{};
        attack.generation=gen;attack.sequence=3;
        attack.world_valid=attack.player_valid=true;
        attack.no_hit_delay.attack_click=true;
        attack.no_hit_delay.jvm_ready=true;
        attack.no_hit_delay.left_click_counter=4;
        attack.no_hit_delay.target_present=false; // selective miss
        attack.no_hit_delay.mode=0; // source cannot override owner profile
        attack.item_use_fix.hitting_block=true;
        const auto before=host.evaluate_interaction_event14(attack);
        CHECK(before && before->no_hit_delay_consulted &&
              before->item_use_fix_consulted &&
              !before->no_hit_delay.clear_click_counter &&
              before->no_hit_delay.swing_arm &&
              before->item_use_fix.proposed_hitting_block &&
              !*before->item_use_fix.proposed_hitting_block &&
              before->item_use_fix.restore_pending);
        CHECK(!host.evaluate_interaction_event14(attack));
        ItemUseFixInput post{};
        const auto after=host.evaluate_item_use_event15(gen,4,post);
        CHECK(after && after->restore_pending &&
              after->proposed_hitting_block &&
              *after->proposed_hitting_block);
        CHECK(!host.evaluate_item_use_event15(gen,5,post));
        attack.sequence=6;
        attack.item_use_fix.hitting_block=false;
        attack.no_hit_delay.target_present=true;
        attack.no_hit_delay.target_type_ordinal=1;
        const auto next=host.evaluate_interaction_event14(attack);
        CHECK(next && next->no_hit_delay.clear_click_counter &&
              !next->item_use_fix.restore_pending);
        const auto nextAfter=host.evaluate_item_use_event15(gen,7,post);
        CHECK(nextAfter && !nextAfter->proposed_hitting_block &&
              !nextAfter->restore_pending);
        NoUseDelayInput use{};
        use.in_game=use.use_key_down=use.physical_use_held=true;
        use.selected_slot=1;use.use_ticks_left=2;
        use.allow_desync=false;
        const auto initial=host.evaluate_no_use_delay_event18(gen,1,use);
        CHECK(initial && initial->tracked_remaining_ticks==2 &&
              initial->proposed_use_key_pressed &&
              *initial->proposed_use_key_pressed);
        CHECK(!host.evaluate_no_use_delay_event18(gen,1,use));
        use.selected_slot=100; // invalid producer values do not mutate
        CHECK(!host.evaluate_no_use_delay_event18(gen,2,use));
        use.selected_slot=1;
        const auto progress=host.evaluate_no_use_delay_event18(gen,2,use);
        CHECK(progress && progress->tracked_remaining_ticks==1);
        use.use_ticks_left=0;
        const auto complete=host.evaluate_no_use_delay_event18(gen,3,use);
        CHECK(complete && complete->tracked_remaining_ticks==0 &&
              complete->proposed_use_key_pressed &&
              !*complete->proposed_use_key_pressed);
        bool foreignDenied=false;
        std::thread foreign([&]{
            foreignDenied=
                !host.evaluate_no_slow_event21(gen,8,slow) &&
                !host.evaluate_no_use_delay_event18(gen,4,use) &&
                !host.evaluate_interaction_event14(attack) &&
                !host.evaluate_item_use_event15(gen,9,post);
        });
        foreign.join();
        CHECK(foreignDenied);
        auto disabled=verified.settings;
        disabled.no_slow_enabled=disabled.no_hit_delay_enabled=
            disabled.item_use_fix_enabled=disabled.no_use_delay_enabled=false;
        const auto release=host.configure(disabled,false,false);
        CHECK(release && release->emergency_release &&
              release->commands.size()==1u);
        CHECK(!host.evaluate_no_slow_event21(gen,8,slow));
        CHECK(!host.start_world());
        CHECK(host.acknowledge_release_applied(release->commands.front()));
        CHECK(host.start_world());
        const auto nextGen=host.mailbox().generation();
        CHECK(nextGen!=gen);
        const auto offSlow=host.evaluate_no_slow_event21(nextGen,1,slow);
        CHECK(offSlow && !offSlow->replace_input);
        const auto offUse=host.evaluate_no_use_delay_event18(nextGen,1,use);
        CHECK(offUse && !offUse->proposed_use_key_pressed &&
              offUse->tracked_remaining_ticks==0);
        attack.generation=nextGen;attack.sequence=1;
        const auto offAttack=host.evaluate_interaction_event14(attack);
        CHECK(offAttack && !offAttack->no_hit_delay_consulted &&
              !offAttack->item_use_fix_consulted);
        const auto offPost=host.evaluate_item_use_event15(nextGen,2,post);
        CHECK(offPost && !offPost->proposed_hitting_block);
        CHECK(host.shutdown(false,false).valid);
        CHECK(!host.evaluate_no_slow_event21(nextGen,3,slow));
        CHECK(!host.evaluate_no_use_delay_event18(nextGen,2,use));
        std::cout<<"HOST_FOUR_INTERACTION_MODELS_OWNER_PASS\n";
    }

    // Grouped real-source *observation* receipts: event 21 Sprint+No
    // Slow and one event 14/15 pair for Keep Sprint, No Hit Delay and
    // Item Use Fix. No original dispatcher or game action is inferred.
    {
        ClientSettings cfg{};
        cfg.no_slow_enabled=true;
        cfg.no_slow.bow_multiplier=0.8f;
        cfg.keep_sprint_enabled=true;
        cfg.keep_sprint_multiplier=0.95f;
        cfg.no_hit_delay_enabled=true;
        cfg.no_hit_delay_mode=1;
        cfg.item_use_fix_enabled=true;
        cfg.safe_walk_enabled=true;
        cfg.safe_walk.motion_multiplier=0.95f;
        HostSession host({9011,9012,9013,9014});
        CHECK(host.attach());
        CHECK(host.configure(cfg,false,false));
        CHECK(host.start_world());
        const auto gen=host.mailbox().generation();
        HostSourceEvent21 e21{};
        e21.generation=gen;
        e21.sequence=1;
        e21.world_valid=e21.player_valid=true;
        e21.sprinting=true;
        e21.no_slow.using_item=e21.no_slow.held_item_present=true;
        e21.no_slow.item_id=261;
        e21.no_slow.strafe=0.1f;
        e21.no_slow.forward=0.2f;
        const auto first21=host.evaluate_source_event21(e21);
        CHECK(first21 && first21->replace_input &&
              std::abs(first21->strafe-0.4f)<0.00001f);
        CHECK(!host.evaluate_source_event21(e21));
        // A bad event-21 companion input never publishes a Sprint
        // observation or consumes the source sequence.
        e21.sequence=2;
        e21.no_slow.forward=std::numeric_limits<float>::quiet_NaN();
        CHECK(!host.evaluate_source_event21(e21));
        e21.no_slow.forward=0.2f;
        CHECK(host.evaluate_source_event21(e21));
        SafeWalkInput edge{};
        edge.in_game=edge.on_ground=true;
        edge.motion_x=std::numeric_limits<double>::quiet_NaN();
        CHECK(!host.evaluate_safe_walk_event0(gen,1,edge));
        edge.motion_x=0.4;edge.motion_y=0.2;edge.motion_z=0.5;
        const auto validEdge=host.evaluate_safe_walk_event0(gen,1,edge);
        CHECK(validEdge && validEdge->proposed_motion &&
              std::abs(validEdge->proposed_motion->x-0.38)<0.000001);
        HostSourceEvent14 before{};
        before.generation=gen;
        before.sequence=4;
        before.world_valid=before.player_valid=true;
        before.keep_sprint.phase_active=true;
        before.keep_sprint.in_game=true;
        before.keep_sprint.player_present=true;
        before.keep_sprint.sprinting=true;
        before.keep_sprint.chance_succeeded=true;
        before.keep_sprint.motion={0.3,0.2,0.4};
        before.no_hit_delay.attack_click=true;
        before.no_hit_delay.jvm_ready=true;
        before.no_hit_delay.left_click_counter=3;
        before.item_use_fix.hitting_block=true;
        // A malformed click counter in the SECOND event-14 policy must
        // reject the whole original-shaped source. Same-sequence repair
        // must still arm Keep Sprint AND Item Use Fix exactly once.
        before.no_hit_delay.left_click_counter=-1;
        CHECK(!host.evaluate_source_event14(before));
        before.no_hit_delay.left_click_counter=3;
        before.no_hit_delay.target_type_ordinal=-1;
        CHECK(!host.evaluate_source_event14(before));
        before.no_hit_delay.target_type_ordinal=0;
        const auto armed=host.evaluate_source_event14(before);
        CHECK(armed && armed->keep_sprint.armed &&
              armed->interaction.no_hit_delay_consulted &&
              armed->interaction.item_use_fix_consulted &&
              armed->interaction.no_hit_delay.swing_arm &&
              armed->interaction.item_use_fix.restore_pending);
        CHECK(!host.evaluate_source_event14(before));
        HostSourceEvent15 after{};
        after.generation=gen;
        after.sequence=5;
        after.world_valid=after.player_valid=true;
        after.keep_sprint.phase_active=true;
        after.keep_sprint.player_present=true;
        after.keep_sprint.on_ground=true;
        after.keep_sprint.ticks_existed=10;
        after.keep_sprint.last_attacker_time=10;
        after.originating_attack_sequence=3; // forged older attack
        CHECK(!host.evaluate_source_event15(after));
        after.originating_attack_sequence=4;
        // Negative player ages are malformed observations. Without a
        // grouped preflight, Keep Sprint could consume event-15 while
        // Item Use Fix also restored an unrelated saved state. Do not
        // lose this attack's one valid post-receipt after correction.
        after.keep_sprint.ticks_existed=-1;
        CHECK(!host.evaluate_source_event15(after));
        after.keep_sprint.ticks_existed=10;
        after.keep_sprint.last_attacker_time=-1;
        CHECK(!host.evaluate_source_event15(after));
        after.keep_sprint.last_attacker_time=10;
        const auto committed=host.evaluate_source_event15(after);
        CHECK(committed && committed->keep_sprint.sprint_reapply_pending &&
              committed->keep_sprint.proposed_motion &&
              std::abs(committed->keep_sprint.proposed_motion->x-0.285)<0.000001 &&
              committed->item_use_fix.proposed_hitting_block &&
              *committed->item_use_fix.proposed_hitting_block);
        after.sequence=6;
        CHECK(!host.evaluate_source_event15(after)); // no replay
        // Previously Item Use Fix's skip=true could inherit a saved
        // restoration from the last attack. The canonical owner retires
        // the prior flag when a new source event-14 begins.
        before.sequence=7;
        before.item_use_fix.skip=true;
        const auto skipped=host.evaluate_source_event14(before);
        CHECK(skipped && !skipped->interaction.item_use_fix.restore_pending);
        after.sequence=8;
        after.originating_attack_sequence=7;
        const auto skippedPost=host.evaluate_source_event15(after);
        CHECK(skippedPost && !skippedPost->item_use_fix.restore_pending &&
              !skippedPost->item_use_fix.proposed_hitting_block);
        before.sequence=9;
        before.item_use_fix.skip=false;
        before.item_use_fix.hitting_block=true;
        CHECK(host.evaluate_source_event14(before));
        after.sequence=10;
        after.originating_attack_sequence=7; // genuine but stale receipt
        CHECK(!host.evaluate_source_event15(after));
        after.originating_attack_sequence=9;
        const auto latest=host.evaluate_source_event15(after);
        CHECK(latest && latest->item_use_fix.proposed_hitting_block &&
              *latest->item_use_fix.proposed_hitting_block);
        // The individual compatibility API shares the canonical source
        // validator: an invalid click counter does not consume seq=11.
        HostInteractionEvent14 direct{};
        direct.generation=gen;direct.sequence=11;
        direct.world_valid=direct.player_valid=true;
        direct.no_hit_delay.attack_click=true;
        direct.no_hit_delay.jvm_ready=true;
        direct.no_hit_delay.left_click_counter=-1;
        CHECK(!host.evaluate_interaction_event14(direct));
        direct.no_hit_delay.left_click_counter=2;
        CHECK(host.evaluate_interaction_event14(direct));
        // The corresponding independent Keep Sprint event-15 API must
        // refuse impossible negative player ages without consuming a
        // valid post. The same source sequence then succeeds on repair.
        KeepSprintAttackInput directSprint{};
        directSprint.phase_active=directSprint.in_game=true;
        directSprint.player_present=directSprint.sprinting=true;
        directSprint.chance_succeeded=true;
        directSprint.motion={0.25,0.0,0.3};
        const auto directArm=host.keep_sprint_event14(gen,12,directSprint);
        CHECK(directArm && directArm->armed);
        KeepSprintPostInput badDirectPost{};
        badDirectPost.phase_active=badDirectPost.player_present=true;
        badDirectPost.ticks_existed=-1;
        badDirectPost.last_attacker_time=15;
        CHECK(!host.keep_sprint_event15(gen,13,badDirectPost));
        badDirectPost.ticks_existed=15;
        const auto directPost=host.keep_sprint_event15(gen,13,badDirectPost);
        CHECK(directPost && directPost->sprint_reapply_pending &&
              directPost->proposed_motion);
        bool foreignDenied=false;
        std::thread foreign([&]{
            foreignDenied=!host.evaluate_source_event21(e21) &&
                !host.evaluate_source_event14(before) &&
                !host.evaluate_source_event15(after);
        });
        foreign.join();
        CHECK(foreignDenied);
        auto off=cfg;
        off.no_slow_enabled=off.keep_sprint_enabled=
            off.no_hit_delay_enabled=off.item_use_fix_enabled=false;
        const auto release=host.configure(off,false,false);
        CHECK(release && release->emergency_release &&
              release->commands.size()==1u);
        CHECK(!host.evaluate_source_event15(after));
        CHECK(!host.start_world());
        CHECK(host.acknowledge_release_applied(
            release->commands.front()));
        CHECK(host.start_world());
        e21.generation=host.mailbox().generation();
        e21.sequence=1;
        const auto inactive=host.evaluate_source_event21(e21);
        CHECK(inactive && !inactive->replace_input);
        CHECK(host.shutdown(false,false).valid);
        CHECK(!host.evaluate_source_event21(e21));
        std::cout<<"HOST_GROUPED_SOURCE_EVENTS_AND_ATTACK_RECEIPTS_PASS\n";
    }


    // Maintained first-party event-2/3 packet policy owner: source identity
    // and direction preflight, one-shot release lease, two independent
    // monotonically ordered channels. No real network/packet mutations.
    {
        // Distinct new policy and source guard unit checks, before any
        // host starts. Malformed enums and source metadata are inert.
        SourcePacketEvent purePacket{};
        purePacket.generation=purePacket.sequence=1;
        purePacket.world_valid=purePacket.player_valid=true;
        purePacket.kind=SourcePacketKind::ClientUseItem;
        purePacket.stack_present=purePacket.item_present=true;
        purePacket.item_id=260;
        CHECK(valid_source_packet(purePacket));
        NoItemReleasePolicy pure;
        CHECK(!pure.evaluate(purePacket,0) && !pure.armed());
        CHECK(!pure.evaluate(purePacket,2) && pure.armed());
        purePacket.kind=SourcePacketKind::ClientDigging;
        purePacket.stack_present=purePacket.item_present=false;
        purePacket.item_id=-1;purePacket.digging_status=5;
        CHECK(pure.evaluate(purePacket,2) && !pure.armed());
        purePacket.kind=SourcePacketKind::ClientUseItem;
        purePacket.stack_present=purePacket.item_present=true;
        purePacket.item_id=346;purePacket.digging_status=0;
        CHECK(!pure.evaluate(purePacket,2) && !pure.armed());
        // A new empty-stack-use observation revokes a previously armed
        // lease; rejecting it would incorrectly preserve an old cancel.
        purePacket.item_id=267;
        CHECK(!pure.evaluate(purePacket,0) && pure.armed());
        purePacket.item_present=false;
        purePacket.item_id=-1;
        CHECK(valid_source_packet(purePacket));
        CHECK(!pure.evaluate(purePacket,0) && !pure.armed());
        purePacket.item_present=true;
        purePacket.stack_present=false;
        purePacket.item_id=267;
        CHECK(!valid_source_packet(purePacket));
        purePacket.stack_present=true;
        purePacket.direction=static_cast<SourcePacketDirection>(255);
        CHECK(!valid_source_packet(purePacket));
        purePacket.direction=SourcePacketDirection::Outgoing;
        purePacket.kind=static_cast<SourcePacketKind>(255);
        CHECK(!valid_source_packet(purePacket));

        ClientSettings cfg{};
        cfg.no_item_release_enabled=true;
        cfg.no_item_release_mode=0; // swords only
        cfg.ping_fix_enabled=true;
        HostSession host({9401,9402,9403,9404});
        CHECK(host.attach());
        CHECK(host.configure(cfg,false,false));
        CHECK(host.start_world());
        const auto gen=host.mailbox().generation();
        SourcePacketEvent packet{};
        packet.generation=gen;
        packet.sequence=1;
        packet.world_valid=packet.player_valid=true;
        packet.direction=SourcePacketDirection::Outgoing;
        packet.kind=SourcePacketKind::ClientUseItem;
        packet.stack_present=packet.item_present=true;
        packet.item_id=267;
        const auto armed=host.evaluate_packet_event(packet);
        CHECK(armed && armed->no_item_release_consulted &&
              armed->ping_fix_consulted && armed->release_armed &&
              !armed->suppress_release_proposed &&
              !armed->suppress_keepalive_proposed);
        CHECK(!host.evaluate_packet_event(packet)); // duplicate out
        packet.sequence=2;
        packet.kind=SourcePacketKind::ServerKeepAlive;
        packet.stack_present=packet.item_present=false;
        packet.item_id=-1;
        CHECK(!host.evaluate_packet_event(packet)); // inbound kind on out
        packet.kind=SourcePacketKind::ClientDigging;
        packet.digging_status=5;
        auto released=host.evaluate_packet_event(packet);
        CHECK(released && released->suppress_release_proposed &&
              !released->release_armed &&
              !released->suppress_keepalive_proposed);
        packet.sequence=3;
        packet.digging_status=-1; // malformed, source not consumed
        CHECK(!host.evaluate_packet_event(packet));
        packet.digging_status=5;
        released=host.evaluate_packet_event(packet);
        CHECK(released && !released->suppress_release_proposed);
        // Incoming and outgoing sequences are individually monotonically
        // admitted; a forged opposite-direction packet is not relabeled.
        packet.direction=SourcePacketDirection::Incoming;
        packet.kind=SourcePacketKind::ServerKeepAlive;
        packet.digging_status=0;
        packet.sequence=1;
        const auto server=host.evaluate_packet_event(packet);
        CHECK(server && server->suppress_keepalive_proposed &&
              !server->no_item_release_consulted &&
              !server->release_armed);
        packet.direction=SourcePacketDirection::Outgoing;
        packet.kind=SourcePacketKind::ClientKeepAlive;
        packet.sequence=4;
        const auto client=host.evaluate_packet_event(packet);
        CHECK(client && client->suppress_keepalive_proposed);
        packet.sequence=5;
        packet.stack_present=true; // unrelated packet carries foreign data
        CHECK(!host.evaluate_packet_event(packet));
        packet.stack_present=false;
        CHECK(host.evaluate_packet_event(packet));
        // Valid but non-release C07 consumes the one-shot lease.
        packet.sequence=6;packet.kind=SourcePacketKind::ClientUseItem;
        packet.stack_present=packet.item_present=true;
        packet.item_id=276;
        CHECK(host.evaluate_packet_event(packet)->release_armed);
        packet.sequence=7;packet.kind=SourcePacketKind::ClientDigging;
        packet.stack_present=packet.item_present=false;
        packet.item_id=-1;packet.digging_status=1;
        CHECK(!host.evaluate_packet_event(packet)->release_armed);
        packet.sequence=8;packet.digging_status=5;
        CHECK(!host.evaluate_packet_event(packet)->suppress_release_proposed);
        // Wrong-thread ingress cannot consume the next source sequence.
        bool foreignDenied=false;
        packet.sequence=9;packet.kind=SourcePacketKind::ClientUseItem;
        packet.item_id=267;packet.stack_present=packet.item_present=true;
        packet.digging_status=0;
        std::thread foreign([&]{
            foreignDenied=!host.evaluate_packet_event(packet);
        });
        foreign.join();
        CHECK(foreignDenied);
        CHECK(host.evaluate_packet_event(packet)->release_armed);
        // Profile mode change retires the packet lease and requires an
        // exact old-generation release acknowledgement before rearming.
        auto nextCfg=cfg;
        nextCfg.no_item_release_mode=1; // non-swords only
        const auto closing=host.configure(nextCfg,false,false);
        CHECK(closing && closing->commands.size()==1u &&
              closing->emergency_release);
        CHECK(!host.evaluate_packet_event(packet));
        CHECK(!host.start_world());
        CHECK(host.acknowledge_release_applied(closing->commands.front()));
        CHECK(host.start_world());
        packet.generation=host.mailbox().generation();
        packet.sequence=1;packet.kind=SourcePacketKind::ClientDigging;
        packet.digging_status=5;
        packet.item_id=-1;packet.item_present=packet.stack_present=false;
        CHECK(!host.evaluate_packet_event(packet)->suppress_release_proposed);
        packet.sequence=2;packet.kind=SourcePacketKind::ClientUseItem;
        packet.digging_status=0;packet.stack_present=packet.item_present=true;
        packet.item_id=267;
        CHECK(!host.evaluate_packet_event(packet)->release_armed);
        packet.sequence=3;packet.item_id=260;
        CHECK(host.evaluate_packet_event(packet)->release_armed);
        packet.sequence=4;packet.item_id=261; // bow explicitly excluded
        CHECK(!host.evaluate_packet_event(packet)->release_armed);
        packet.sequence=5;packet.item_id=260;
        CHECK(host.evaluate_packet_event(packet)->release_armed);
        packet.sequence=6;packet.kind=SourcePacketKind::ClientDigging;
        packet.digging_status=5;packet.stack_present=packet.item_present=false;
        packet.item_id=-1;
        CHECK(host.evaluate_packet_event(packet)->suppress_release_proposed);
        nextCfg.no_item_release_enabled=false;
        nextCfg.ping_fix_enabled=false;
        const auto disable=host.configure(nextCfg,false,false);
        CHECK(disable && disable->commands.size()==1u);
        CHECK(host.acknowledge_release_applied(disable->commands.front()));
        CHECK(host.start_world());
        packet.generation=host.mailbox().generation();
        packet.sequence=1;packet.kind=SourcePacketKind::ClientKeepAlive;
        packet.digging_status=0;
        const auto inert=host.evaluate_packet_event(packet);
        CHECK(inert && !inert->no_item_release_consulted &&
              !inert->ping_fix_consulted &&
              !inert->suppress_keepalive_proposed && !inert->release_armed);
        CHECK(host.shutdown(false,false).valid);
        CHECK(!host.evaluate_packet_event(packet));
        std::cout<<"HOST_PACKET_POLICIES_SOURCE_OWNER_PASS\n";
    }

    // R1288: complete an independently implemented GUI-configured Velocity
    // policy through the canonical incoming packet owner. The SAME source
    // generation/sequence fence handles Velocity and Ping Fix: no invented
    // second listener, no real packet rewrite or gameplay action.
    {
        SourcePacketEvent velocity{};
        velocity.world_valid=velocity.player_valid=true;
        velocity.direction=SourcePacketDirection::Incoming;
        velocity.kind=SourcePacketKind::ServerVelocity;
        velocity.generation=1u;
        velocity.sequence=1u;
        velocity.velocity_targets_local_player=true;
        velocity.local_velocity=Knockback{10.f,5.f,-20.f};
        velocity.velocity_unit_random=0.25f;
        CHECK(valid_source_packet(velocity));
        auto malformed=velocity;
        malformed.velocity_targets_local_player=false;
        CHECK(!valid_source_packet(malformed));
        malformed=velocity;
        malformed.kind=SourcePacketKind::ServerKeepAlive;
        CHECK(!valid_source_packet(malformed)); // cannot smuggle metadata
        malformed=velocity;
        malformed.direction=SourcePacketDirection::Outgoing;
        CHECK(!valid_source_packet(malformed));
        malformed=velocity;
        malformed.local_velocity->x=
            std::numeric_limits<float>::quiet_NaN();
        CHECK(!valid_source_packet(malformed));
        malformed=velocity;
        malformed.velocity_unit_random=1.f;
        CHECK(!valid_source_packet(malformed));
        malformed.velocity_unit_random=
            std::numeric_limits<float>::infinity();
        CHECK(!valid_source_packet(malformed));
        malformed=velocity;
        malformed.stack_present=true;
        CHECK(!valid_source_packet(malformed));

        ClientSettings cfg{};
        cfg.velocity.enabled=true;
        cfg.velocity.horizontal=0.4f;
        cfg.velocity.vertical=0.8f;
        cfg.velocity.chance_percent=50.f;
        cfg.ping_fix_enabled=true;
        HostSession host({9521,9522,9523,9524});
        CHECK(host.attach() && host.configure(cfg,false,false));
        CHECK(host.start_world());
        velocity.generation=host.mailbox().generation();
        malformed=velocity;
        malformed.velocity_targets_local_player=false;
        CHECK(!host.evaluate_packet_event(malformed));
        const auto first=host.evaluate_packet_event(velocity);
        CHECK(first && first->velocity_consulted &&
              first->ping_fix_consulted && !first->release_armed &&
              !first->suppress_release_proposed &&
              !first->suppress_keepalive_proposed &&
              first->proposed_velocity &&
              std::abs(first->proposed_velocity->x-4.f)<0.00001f &&
              std::abs(first->proposed_velocity->y-4.f)<0.00001f &&
              std::abs(first->proposed_velocity->z+8.f)<0.00001f);
        CHECK(!host.evaluate_packet_event(velocity)); // one-shot
        velocity.sequence=2u;
        velocity.velocity_unit_random=0.9f;
        const auto missed=host.evaluate_packet_event(velocity);
        CHECK(missed && missed->velocity_consulted &&
              !missed->proposed_velocity &&
              !host.evaluate_packet_event(velocity)); // miss still consumes
        velocity.sequence=3u;
        velocity.velocity_unit_random=0.1f;
        malformed=velocity;
        malformed.local_velocity->y=
            std::numeric_limits<float>::infinity();
        CHECK(!host.evaluate_packet_event(malformed));
        bool foreignDenied=false;
        std::thread wrongOwner([&]{
            foreignDenied=!host.evaluate_packet_event(velocity);
        });
        wrongOwner.join();
        CHECK(foreignDenied);
        CHECK(host.evaluate_packet_event(velocity)->proposed_velocity);
        CHECK(!host.evaluate_packet_event(velocity));
        auto keepalive=velocity;
        keepalive.sequence=4u;
        keepalive.kind=SourcePacketKind::ServerKeepAlive;
        keepalive.local_velocity.reset();
        keepalive.velocity_targets_local_player=false;
        keepalive.velocity_unit_random=0.f;
        const auto server=host.evaluate_packet_event(keepalive);
        CHECK(server && server->ping_fix_consulted &&
              server->suppress_keepalive_proposed &&
              !server->velocity_consulted && !server->proposed_velocity);
        // Packet directions preserve their independent source sequences.
        auto client=keepalive;
        client.direction=SourcePacketDirection::Outgoing;
        client.kind=SourcePacketKind::ClientKeepAlive;
        client.sequence=1u;
        CHECK(host.evaluate_packet_event(client)->suppress_keepalive_proposed);
        cfg.velocity.horizontal=0.7f;
        cfg.velocity.chance_percent=100.f;
        const auto retired=host.configure(cfg,false,false);
        CHECK(retired && retired->valid && retired->emergency_release &&
              retired->commands.size()==1u);
        CHECK(!host.evaluate_packet_event(velocity));
        CHECK(!host.start_world());
        CHECK(host.acknowledge_release_applied(retired->commands.front()));
        CHECK(host.start_world());
        velocity.generation=host.mailbox().generation();
        velocity.sequence=1u;
        velocity.velocity_unit_random=0.99f;
        const auto rebound=host.evaluate_packet_event(velocity);
        CHECK(rebound && rebound->proposed_velocity &&
              std::abs(rebound->proposed_velocity->x-7.f)<0.00001f &&
              !host.evaluate_packet_event(velocity));
        cfg.velocity.enabled=false;
        const auto disabledRelease=host.configure(cfg,false,false);
        CHECK(disabledRelease && disabledRelease->commands.size()==1u &&
              host.acknowledge_release_applied(
                  disabledRelease->commands.front()) &&
              host.start_world());
        velocity.generation=host.mailbox().generation();
        velocity.sequence=1u;
        const auto inert=host.evaluate_packet_event(velocity);
        CHECK(inert && !inert->velocity_consulted &&
              !inert->proposed_velocity &&
              !host.evaluate_packet_event(velocity));
        const auto stopped=host.shutdown(false,false);
        CHECK(stopped.valid && stopped.commands.size()==1u &&
              !host.evaluate_packet_event(velocity) &&
              host.acknowledge_release_applied(stopped.commands.front()));
        std::cout<<"R1288_HOST_VELOCITY_SHARED_PACKET_OWNER_PASS "
                 <<"localPlayerOnly=1 malformedNonConsuming=1 "
                 <<"inOutSequenceIndependent=1 chanceMissOneShot=1 "
                 <<"profileReleaseRearm=2 foreignThreadDenied=1 "
                 <<"disabledInert=1 originalPacketWrite=0\n";
    }

    // Compound event-0 source owner: Safe Walk and movement key policies
    // must share an admitted epoch, with no partial receipt on a rejected
    // Null Move / Instant Stop source conflict.
    {
        ClientSettings cfg{};
        cfg.null_move_enabled=true;
        cfg.instant_stop_enabled=true;
        cfg.safe_walk_enabled=true;
        cfg.safe_walk.motion_multiplier=0.95f;
        HostSession joined({1001,1002,1003,1004});
        CHECK(joined.attach());
        CHECK(joined.configure(cfg,false,false));
        CHECK(joined.start_world());
        const auto generation=joined.mailbox().generation();
        HostSourceEvent0 source{};
        source.generation=source.input.generation=generation;
        source.sequence=source.input.sequence=1u;
        source.world_valid=source.player_valid=true;
        source.input.world_valid=source.input.player_valid=true;
        source.input.null_move.in_game=true;
        source.input.instant_stop.in_game=true;
        source.input.null_move.ticks_existed=1;
        source.input.null_move.game_pressed[0]=true;
        source.input.null_move.physically_held[0]=true;
        source.input.instant_stop.forward_pressed=true;
        source.input.instant_stop.physically_held=
            source.input.null_move.physically_held;
        source.input.instant_stop.on_ground=true;
        source.input.instant_stop.motion_x=0.25;
        source.input.instant_stop.motion_z=0.1;
        source.input.instant_stop.land_movement_factor=0.3f;
        source.safe_walk.in_game=source.safe_walk.on_ground=true;
        source.safe_walk.motion_x=0.4;
        source.safe_walk.motion_y=0.2;
        source.safe_walk.motion_z=0.5;
        source.safe_walk.motion_x=std::numeric_limits<double>::quiet_NaN();
        CHECK(!joined.evaluate_source_event0(source));
        source.safe_walk.motion_x=0.4;
        auto good=joined.evaluate_source_event0(source);
        CHECK(good && good->input.null_move_consulted &&
              good->input.instant_stop_consulted &&
              good->safe_walk.proposed_edge_guard_active &&
              *good->safe_walk.proposed_edge_guard_active &&
              good->safe_walk.proposed_motion &&
              std::abs(good->safe_walk.proposed_motion->x-0.38)<0.000001);
        CHECK(!joined.evaluate_source_event0(source)); // duplicate

        source.sequence=source.input.sequence=2u;
        source.input.null_move.ticks_existed=2;
        source.input.null_move.game_pressed.fill(false);
        source.input.null_move.game_pressed[1]=true;
        source.input.null_move.game_pressed[3]=true;
        source.input.null_move.physically_held.fill(false);
        source.input.null_move.physically_held[1]=true;
        source.input.null_move.physically_held[3]=true;
        source.input.instant_stop.forward_pressed=false;
        source.input.instant_stop.physically_held=
            source.input.null_move.physically_held;
        CHECK(!joined.evaluate_source_event0(source));
        // A corrected observation with the same sequence must be
        // admitted by ALL three policies, not just the input pair.
        source.input.null_move.game_pressed.fill(false);
        source.input.null_move.physically_held.fill(false);
        source.input.instant_stop.physically_held=
            source.input.null_move.physically_held;
        good=joined.evaluate_source_event0(source);
        CHECK(good && good->input.instant_stop_choice==
              InstantStopChoice::back_right &&
              good->safe_walk.proposed_edge_guard_active &&
              *good->safe_walk.proposed_edge_guard_active);
        CHECK(!joined.evaluate_source_event0(source));
        source.sequence=source.input.sequence=3u;
        source.input.generation=generation+1u;
        CHECK(!joined.evaluate_source_event0(source));
        source.input.generation=generation;
        bool rejectedElsewhere=false;
        std::thread foreign([&]{
            rejectedElsewhere=!joined.evaluate_source_event0(source);
        });
        foreign.join();
        CHECK(rejectedElsewhere);
        CHECK(joined.evaluate_source_event0(source));
        const auto retired=joined.leave_world(false,false);
        CHECK(retired.valid && retired.commands.size()==1u);
        CHECK(!joined.evaluate_source_event0(source));
        CHECK(joined.acknowledge_release_applied(retired.commands[0]));
        CHECK(joined.start_world());
        source.generation=source.input.generation=joined.mailbox().generation();
        source.sequence=source.input.sequence=1u;
        CHECK(joined.evaluate_source_event0(source));
        CHECK(joined.shutdown(false,false).valid);
        std::cout<<"HOST_COMPOUND_EVENT0_ATOMIC_OWNER_PASS\\n";
    }


    // R1287: concurrent first-attachment claims must be linearized
    // before ANY HostSession mutable profile or release fields are read.
    // The winner owns the native session; every other claimant is
    // rejected while genuine lifecycle work and an exact release ACK
    // occur. The same owner can reattach only after its old terminal
    // release has been separately acknowledged.
    for(unsigned round=0;round<24;++round) {
        HostSession firstClaim({7401u+round,7402u,7403u,7404u});
        constexpr unsigned kClaimants=8;
        std::atomic<bool> fire{false},valid{true};
        std::atomic<unsigned> admitted{0u},tried{0u},finished{0u};
        std::vector<std::thread> candidates;
        candidates.reserve(kClaimants);
        for(unsigned n=0;n<kClaimants;++n) {
            candidates.emplace_back([&,n]{
                while(!fire.load(std::memory_order_acquire))
                    std::this_thread::yield();
                const bool won=firstClaim.attach();
                if(won) {
                    admitted.fetch_add(1u,std::memory_order_relaxed);
                    ClientSettings cfg{};
                    cfg.no_slow_enabled=true;
                    const auto applied=firstClaim.configure(
                        cfg,false,false);
                    const bool started=applied && applied->valid &&
                        firstClaim.start_world();
                    if(!started)valid.store(false,std::memory_order_release);
                    if(started) {
                        NoSlowInput input{};
                        input.forward=0.25f;
                        input.strafe=0.125f;
                        const auto epoch=firstClaim.mailbox().generation();
                        TickSnapshot frame{};
                        frame.world_valid=true;
                        frame.generation=epoch;
                        frame.elapsed_ms=100u;
                        if(!firstClaim.evaluate_no_slow_event21(
                                epoch,1u,input) ||
                           !firstClaim.tick(frame).valid)
                            valid.store(false,std::memory_order_release);
                    }
                }
                tried.fetch_add(1u,std::memory_order_acq_rel);
                while(tried.load(std::memory_order_acquire)<kClaimants)
                    std::this_thread::yield();
                if(won) {
                    const auto closed=firstClaim.shutdown(false,false);
                    if(!closed.valid || closed.commands.size()!=1u ||
                       closed.commands[0].kind!=CommandKind::release_all ||
                       !firstClaim.acknowledge_release_applied(
                           closed.commands.front()) ||
                       !firstClaim.attach() || !firstClaim.start_world())
                        valid.store(false,std::memory_order_release);
                    else {
                        const auto second=firstClaim.shutdown(false,false);
                        if(!second.valid || second.commands.size()!=1u ||
                           !firstClaim.acknowledge_release_applied(
                               second.commands.front()))
                            valid.store(false,std::memory_order_release);
                    }
                } else {
                    if(firstClaim.attach() || firstClaim.start_world() ||
                       firstClaim.shutdown(false,false).valid)
                        valid.store(false,std::memory_order_release);
                }
                finished.fetch_add(1u,std::memory_order_release);
            });
        }
        fire.store(true,std::memory_order_release);
        for(auto& thread:candidates)thread.join();
        CHECK(valid.load(std::memory_order_acquire) &&
              admitted.load(std::memory_order_acquire)==1u &&
              tried.load(std::memory_order_acquire)==kClaimants &&
              finished.load(std::memory_order_acquire)==kClaimants &&
              firstClaim.mailbox().phase()==RuntimePhase::stopped);
    }
    std::cout<<"R1287_HOST_FIRST_ATTACH_OWNER_CLAIM_PASS "
             <<"rounds=24 contenders=192 singleWinner=1 "
             <<"winnerReattachAfterExactAck=1 foreignReattachDenied=1\\n";

    // R1286: HostSession is the existing independent C++ production owner
    // of configured module policy, packet state, and profile release.
    // A foreign source callback cannot READ its mutable configured flag
    // before acquiring the owner fence. Exercise ALL event entrypoints
    // while the actual owner changes profiles and rotates world epochs.
    {
        HostSession guarded({6401,6402,6403,6404});
        ClientSettings profile{};
        profile.no_slow_enabled=true;
        CHECK(guarded.attach());
        CHECK(guarded.configure(profile,false,false));
        CHECK(guarded.start_world());
        const auto firstEpoch=guarded.mailbox().generation();
        std::atomic<bool> launch{false}, denied{true};
        std::atomic<unsigned> probes{0u};
        std::thread foreign([&] {
            while(!launch.load(std::memory_order_acquire))
                std::this_thread::yield();
            for(unsigned n=0;n<1024;++n) {
                bool blocked=true;
                blocked &= !guarded.attach();
                blocked &= !guarded.start_world();
                blocked &= !guarded.acknowledge_release_applied(Command{});
                blocked &= !guarded.configure(ClientSettings{},false,false);
                blocked &= !guarded.tick(TickSnapshot{}).valid;
                blocked &= !guarded.tick(TickSnapshot{},ClientSettings{}).valid;
                blocked &= !guarded.observe_event21_sprint(firstEpoch,99999u,true);
                blocked &= !guarded.evaluate_event22(HostMovementEvent22{});
                blocked &= !guarded.evaluate_safe_walk_event0(
                    firstEpoch,99999u,SafeWalkInput{});
                blocked &= !guarded.evaluate_input_event0(HostInputEvent0{});
                blocked &= !guarded.evaluate_source_event0(HostSourceEvent0{});
                blocked &= !guarded.keep_sprint_event14(
                    firstEpoch,99999u,KeepSprintAttackInput{});
                blocked &= !guarded.keep_sprint_event15(
                    firstEpoch,99999u,KeepSprintPostInput{});
                blocked &= !guarded.keep_sprint_event17(
                    firstEpoch,99999u,KeepSprintUpdateInput{});
                blocked &= !guarded.evaluate_no_slow_event21(
                    firstEpoch,99999u,NoSlowInput{});
                blocked &= !guarded.evaluate_no_use_delay_event18(
                    firstEpoch,99999u,NoUseDelayInput{});
                blocked &= !guarded.evaluate_interaction_event14(
                    HostInteractionEvent14{});
                blocked &= !guarded.evaluate_item_use_event15(
                    firstEpoch,99999u,ItemUseFixInput{});
                blocked &= !guarded.evaluate_source_event21(HostSourceEvent21{});
                blocked &= !guarded.evaluate_source_event14(HostSourceEvent14{});
                blocked &= !guarded.evaluate_source_event15(HostSourceEvent15{});
                blocked &= !guarded.evaluate_packet_event(SourcePacketEvent{});
                blocked &= !guarded.queue_packet_notice(301u,100u);
                blocked &= !guarded.queue_packet_notice_for_generation(
                    firstEpoch,302u,100u);
                blocked &= !guarded.leave_world(false,false).valid;
                blocked &= !guarded.shutdown(false,false).valid;
                if(!blocked)denied.store(false,std::memory_order_release);
                probes.fetch_add(1,std::memory_order_relaxed);
            }
        });
        launch.store(true,std::memory_order_release);
        bool hostIntact=true;
        for(std::uint64_t i=1;i<=128;++i) {
            if(i%16u==0u) {
                profile.no_slow_enabled=!profile.no_slow_enabled;
                const auto release=guarded.configure(profile,false,false);
                if(!release || !release->valid ||
                   !release->emergency_release ||
                   release->commands.size()!=1u ||
                   !guarded.acknowledge_release_applied(
                       release->commands.front()) ||
                   !guarded.start_world()){
                    hostIntact=false;break;
                }
            }
            const auto epoch=guarded.mailbox().generation();
            NoSlowInput source{};
            source.forward=0.25f;
            source.strafe=0.125f;
            if(!guarded.evaluate_no_slow_event21(epoch,i,source) ||
               !guarded.observe_event21_sprint(epoch,i,true)){
                hostIntact=false;break;
            }
            TickSnapshot observed{};
            observed.world_valid=true;
            observed.generation=epoch;
            observed.elapsed_ms=5000+i;
            if(!guarded.tick(observed).valid ||
               !guarded.queue_packet_notice(
                   static_cast<std::uint32_t>(i),5000+i)){
                hostIntact=false;break;
            }
            if(i%8u==0u)std::this_thread::yield();
        }
        foreign.join();
        CHECK(probes.load(std::memory_order_acquire)==1024u &&
              denied.load(std::memory_order_acquire) && hostIntact &&
              guarded.mailbox().phase()==RuntimePhase::running);
        const auto closed=guarded.shutdown(false,false);
        CHECK(closed.valid && closed.emergency_release &&
              closed.commands.size()==1u &&
              closed.commands[0].kind==CommandKind::release_all);
        std::cout<<"R1286_HOST_SOURCE_OWNER_EVENT_AND_PROFILE_FENCE_PASS "
                 <<"foreignProbes=1024 methods=26 profileRotations=8 "
                 <<"sourceFrames=128 releaseAcknowledged=8 "
                 <<"ownerShutdown=1 noOriginalGame=1\n";
    }

    std::cout<<"PASS host session, GUI persisted profile to owner-only "
                "dispatch, release acknowledgements before rearm, "
                "idempotent admission, atomic profile switch, "
                "input release, stale command purge, shutdown\n";
}
