#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/menu_profile.hpp"
#include <algorithm>
#include <array>
#include <chrono>
#include <iostream>
#include <string_view>
#include <vector>
#include <atomic>
#include <cstdint>
#include <limits>
#include <locale>
#include <stdexcept>
#include <thread>
#define CHECK(c) do {if(!(c)) throw std::runtime_error("render session: " #c);}while(false)

using namespace slinkywinky;
namespace {
class CommaDecimal : public std::numpunct<char> {
    char do_decimal_point() const override { return ','; }
};
class LocaleScope {
    std::locale previous_;
public:
    LocaleScope():previous_(std::locale()) {
        std::locale::global(std::locale(std::locale::classic(),new CommaDecimal));
    }
    ~LocaleScope(){std::locale::global(previous_);}
};

// Opt-in sustained workload for the existing standalone presentation session.
// This builds and destroys immutable CPU snapshots; it never draws or connects
// to a game, calls a native game owner, or changes any runtime module state.
int profile(std::string_view mode) {
    const bool catalogue=mode=="--profile-catalogue";
    const bool nativeCatalogue=mode=="--profile-catalogue-native";
    const bool stable=mode=="--profile-profiles";
    const bool resize=mode=="--profile-resize";
    const bool lifecycle=mode=="--profile-lifecycle";
    if(!catalogue && !nativeCatalogue && !stable && !resize && !lifecycle)return 2;
    constexpr std::size_t warmup=1024, samples=65536;
    using Clock=std::chrono::steady_clock;
    MenuState menu;
    if(!catalogue && !nativeCatalogue)CHECK(menu.select(MenuTab::Profiles));
    MenuProfileBridge nativeProfile(menu);
    // An ordinary source-catalog page with one admitted enabled module:
    // exercise the real 12-field native overlay and module-row painting.
    // No new profiler, synthetic runtime, injected game or replay input.
    if(nativeCatalogue)CHECK(nativeProfile.toggle(2));
    MenuRenderSession session;
    std::uint64_t epoch=1, expected=0, cycles=0;
    unsigned width=676, height=620;
    CHECK(session.attach(epoch,width,height));
    std::vector<std::uint64_t> elapsed;
    elapsed.reserve(samples);
    const auto run_begin=Clock::now();
    for(std::size_t i=0;i<warmup+samples;++i) {
        const auto start=Clock::now();
        if(lifecycle && i && i%128==0) {
            CHECK(session.detach());
            CHECK(!session.attached());
            CHECK(session.attach(++epoch,width,height));
            expected=0;
            ++cycles;
        }
        if(resize && i%32==0) {
            width=width==676?844:676;
            height=height==620?700:620;
            CHECK(session.resize(width,height));
        }
        {
            const auto frame=session.next(
                menu,nativeCatalogue?&nativeProfile:nullptr);
            CHECK(frame && frame->epoch==epoch && frame->sequence==++expected);
            CHECK(frame->viewport_width==width && frame->viewport_height==height);
            if(catalogue || nativeCatalogue)
                CHECK(!frame->visible.empty() && frame->profile_cards.empty());
            else CHECK(frame->is_placeholder && frame->visible.empty() &&
                       frame->profile_cards.size()==1);
            if(nativeCatalogue)
                CHECK(frame->visible.size()>2u &&
                      frame->visible[2].preview_enabled);
        } // Include immutable snapshot destruction in the timed interval.
        const auto end=Clock::now();
        if(i>=warmup)elapsed.push_back(static_cast<std::uint64_t>(
            std::chrono::duration_cast<std::chrono::nanoseconds>(end-start).count()));
    }
    const auto total=std::chrono::duration<double,std::milli>(Clock::now()-run_begin).count();
    CHECK(session.detach());
    CHECK(!session.attached());
    CHECK(elapsed.size()==samples);
    std::sort(elapsed.begin(),elapsed.end());
    const auto percentile=[&](unsigned p){return elapsed[(elapsed.size()-1)*p/100];};
    std::cout<<"STANDALONE_SNAPSHOT_PROFILE mode="<<mode
             <<" warmup="<<warmup<<" samples="<<samples
             <<" p50_ns="<<percentile(50)<<" p95_ns="<<percentile(95)
             <<" p99_ns="<<percentile(99)<<" max_ns="<<elapsed.back()
             <<" total_ms_including_warmup="<<total
             <<" lifecycle_restarts="<<cycles
             <<" frame_object_bytes="<<sizeof(MenuRenderFrame)
             <<" timing_buffer_bytes="<<elapsed.capacity()*sizeof(elapsed[0])
             <<'\n';
    return 0;
}
}
int main(int argc,char** argv) {
    if(argc==2)return profile(argv[1]);
    if(argc!=1)return 2;
    MenuState menu;
    MenuRenderSession render;
    CHECK(!render.attached());
    CHECK(!render.next(menu));
    CHECK(!render.detach());
    CHECK(!render.attach(0,676,620));
    CHECK(!render.attach(1,0,620));
    CHECK(!render.attach(1,676,0));
    CHECK(!render.attach(1,319,620));
    CHECK(!render.attach(1,676,239));
    CHECK(!render.attach(1,8193,620));
    CHECK(!render.attach(1,676,8193));
    CHECK(render.attach(1,676,620));
    CHECK(render.attached() && render.sequence()==0);
    CHECK(!render.attach(2,676,620));
    auto a=render.next(menu);
    CHECK(a && a->epoch==1 && a->sequence==1);
    CHECK(a->viewport_width==676 && a->viewport_height==620);
    CHECK(a->tab==MenuTab::Combat && a->visible.size()==8);
    CHECK(a->visible[0].title=="Aim Assist");
    CHECK(!a->visible[0].preview_enabled);
    CHECK(a->recovered_text_overrides.empty());
    // On the supported standard libraries, a default empty vector has
    // no allocated capacity. Guard against the former unconditional reserve.
    CHECK(a->recovered_text_overrides.capacity()==0u);
    CHECK(menu.toggle_preview(0));
    auto b=render.next(menu);
    CHECK(b && b->sequence==2 && b->visible[0].preview_enabled);
    CHECK(!a->visible[0].preview_enabled); // snapshot is independent
    CHECK(render.sequence()==2);
    CHECK(!render.resize(0,620));
    CHECK(!render.resize(9000,620));
    CHECK(render.resize(844,620));
    CHECK(menu.select(MenuTab::Profiles));
    auto profiles=render.next(menu);
    CHECK(profiles && profiles->is_placeholder && profiles->visible.empty());
    CHECK(profiles->profile_cards.size()==1 &&
          profiles->profile_cards[0].is_default &&
          profiles->profile_cards[0].name=="Default");
    CHECK(profiles->profile_cards[0].bind.empty());
    CHECK(profiles->recovered_text_overrides.capacity()==0u);
    CHECK(profiles->viewport_width==844 && profiles->sequence==3);
    std::atomic<bool> wrongFrame{false},wrongResize{false},wrongDetach{false};
    std::thread wrong([&] {
        wrongFrame.store(!render.next(menu));
        wrongResize.store(!render.resize(676,620));
        wrongDetach.store(!render.detach());
    });
    wrong.join();
    CHECK(wrongFrame && wrongResize && wrongDetach);
    CHECK(render.attached() && render.sequence()==3);
    CHECK(menu.select(MenuTab::Block));
    auto blocks=render.next(menu);
    CHECK(blocks && blocks->visible.size()==7);
    CHECK(render.detach());
    CHECK(!render.attached() && render.sequence()==0);
    CHECK(!render.next(menu));
    CHECK(!render.resize(676,620));
    CHECK(!render.attach(1,676,620)); // never resurrect stale context epoch
    CHECK(render.attach(2,676,620));
    CHECK(render.next(menu)->epoch==2);
    CHECK(render.detach());
    // The session is owner bound: a nonowner can't shut it down or render.
    std::atomic<bool> workerAttached{false},workerStopped{false};
    std::thread worker([&] {
        workerAttached=render.attach(3,676,620);
        workerStopped=render.detach();
    });
    worker.join();
    CHECK(workerAttached && workerStopped);
    CHECK(!render.attached());
    CHECK(!render.attach(3,676,620));
    CHECK(render.attach(4,676,620));
    CHECK(render.detach());
    // R88: the graphics-owner snapshot contains only expanded, visible
    // first-party numeric profile text; it never retains live profile data.
    MenuState editorMenu;
    MenuProfileBridge editor(editorMenu);
    CHECK(render.attach(5,676,620));
    auto noExpansion=render.next(editorMenu,&editor);
    CHECK(noExpansion && noExpansion->parameters.empty());
    CHECK(editorMenu.toggle_expanded(0));
    auto initial=render.next(editorMenu,&editor);
    CHECK(initial && initial->parameters.size()==1);
    CHECK(initial->parameters[0].catalog_index==0);
    CHECK(initial->parameters[0].caption=="Range: 4.00");
    CHECK(initial->visible[0].settings_offset==0);
    CHECK(editorMenu.change_settings_page(0,1));
    auto page2=render.next(editorMenu,&editor);
    CHECK(page2 && page2->visible[0].settings_offset==5);
    CHECK(initial->visible[0].settings_offset==0);
    CHECK(editorMenu.change_settings_page(0,-1));
    CHECK(editor.adjust_primary(0,1));
    auto updated=render.next(editorMenu,&editor);
    CHECK(updated && updated->parameters.size()==1);
    CHECK(updated->parameters[0].caption=="Range: 4.25");
    {
        LocaleScope localized;
        const auto localeFrame=render.next(editorMenu,&editor);
        CHECK(localeFrame && localeFrame->parameters.size()==1);
        CHECK(localeFrame->parameters[0].caption=="Range: 4.25");
    }
    CHECK(initial->parameters[0].caption=="Range: 4.00");
    MenuState foreignMenu;
    MenuProfileBridge foreign(foreignMenu);
    const auto beforeWrongOwner=render.sequence();
    CHECK(!render.next(editorMenu,&foreign));
    CHECK(render.sequence()==beforeWrongOwner);
    CHECK(editor.scroll_by(9));
    CHECK(render.next(editorMenu,&editor)->parameters.empty()); // Hidden row.
    CHECK(editor.select(MenuTab::Move));
    CHECK(render.next(editorMenu,&editor)->parameters.empty()); // Wrong tab.
    CHECK(render.detach());


    // The independently adopted native profile must be the one visual
    // authority whenever a profile owner accompanies a render snapshot.
    // Direct MenuState preview/scroll edits can leave its cached UI bits
    // stale; they must never masquerade as an admitted profile value.
    {
        MenuState rawMenu;
        MenuProfileBridge admitted(rawMenu);
        ClientSettings configured=admitted.settings();
        configured.combat.reach_enabled=true;
        configured.combat.auto_clicker_enabled=true;
        CHECK(admitted.adopt(configured));
        CHECK(rawMenu.preview_enabled(2) &&
              !rawMenu.preview_enabled(12)); // Reach remains off-screen.
        CHECK(rawMenu.scroll_by(9)); // Direct preview-model mutation.
        const auto unsynchronized=rawMenu.page();
        CHECK(unsynchronized.size()==8u &&
              unsynchronized[3].catalog_index==12u &&
              !unsynchronized[3].preview_enabled);

        MenuRenderSession ownedFrames;
        CHECK(ownedFrames.attach(1,676,620));
        const auto attachedReach=ownedFrames.next(rawMenu,&admitted);
        CHECK(attachedReach && attachedReach->visible[3].catalog_index==12u &&
              attachedReach->visible[3].preview_enabled);
        const auto rawReach=ownedFrames.next(rawMenu);
        CHECK(rawReach && rawReach->visible[3].catalog_index==12u &&
              !rawReach->visible[3].preview_enabled);
        CHECK(rawMenu.scroll_by(-9));
        CHECK(rawMenu.toggle_preview(0)); // Stale raw GUI-only enable.
        CHECK(rawMenu.preview_enabled(0) && !admitted.enabled(0));
        const auto attachedAim=ownedFrames.next(rawMenu,&admitted);
        const auto detachedAim=ownedFrames.next(rawMenu);
        CHECK(attachedAim && !attachedAim->visible[0].preview_enabled &&
              detachedAim && detachedAim->visible[0].preview_enabled);
        CHECK(admitted.toggle(0)); // One canonical first-party profile bit.
        const auto realAim=ownedFrames.next(rawMenu,&admitted);
        CHECK(realAim && realAim->visible[0].preview_enabled);
        CHECK(admitted.adopt(ClientSettings{}));
        const auto resetAim=ownedFrames.next(rawMenu,&admitted);
        CHECK(resetAim && !resetAim->visible[0].preview_enabled);
        CHECK(attachedReach->visible[3].preview_enabled &&
              attachedAim->visible[0].preview_enabled==false);
        CHECK(ownedFrames.detach());
    }

    // A fully populated local presentation page still creates a bounded,
    // independently owned snapshot. Retained earlier frames stay unchanged.
    MenuState cards;
    CHECK(cards.select(MenuTab::Profiles));
    CHECK(render.attach(6,676,620));
    const auto emptyCards=render.next(cards);
    CHECK(emptyCards && emptyCards->profile_cards.size()==1u);
    for(const char name:std::string_view("ABCDE")) {
        CHECK(cards.focus_profile_name_preview());
        CHECK(cards.append_profile_name_preview(std::string_view(&name,1)));
        CHECK(cards.create_profile_preview());
    }
    const auto fullCards=render.next(cards);
    CHECK(fullCards && fullCards->profile_cards.size()==6u);
    CHECK(fullCards->profile_cards.front().is_default);
    for(std::size_t i=1;i<6u;++i)
        CHECK(fullCards->profile_cards[i].name==std::string(1,"ABCDE"[i-1]));
    CHECK(emptyCards->profile_cards.size()==1u);
    CHECK(fullCards->recovered_text_overrides.capacity()==0u);
    CHECK(render.detach());
    return 0;
}
