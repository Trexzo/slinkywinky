// R448 — disposable Win32 WGL: a REAL paired retained-menu mouse
// release queues native Anti Debuff settings BEFORE its hit frame retires.
// This is a first-party isolated GL11 fixture, NOT an original game hook.
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
// R451.19: Win32 compatibility header defines 'near' and 'far' as
// preprocessor macros, even with NOMINMAX. They corrupt the independent
// first-party source planning headers transitively included below.
// Scope the cleanup to this disposable WGL test translation unit.
// Do NOT rename or modify the recovered algorithms themselves.
#ifdef near
#undef near
#endif
#ifdef far
#undef far
#endif
#include <GL/gl.h>
#include "slinkywinky/windows_retained_menu_preview.hpp"
#include "slinkywinky/gui_anti_debuff_settings_handoff.hpp"
#include "slinkywinky/world_effects_readonly_paint.hpp"
#include "slinkywinky/combined_module_owner_adapter.hpp"
#include "slinkywinky/module_runtime_roster.hpp"
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/menu_hit_test.hpp"
#include "slinkywinky/menu_visual_geometry.hpp"
#include "slinkywinky/menu_setting_layout.hpp"
#include "slinkywinky/sprint_observation_preview.hpp"
#include <array>
#include <cmath>
#include <cstdint>
#include <iostream>
#include <stdexcept>
#include <string>
#include <string_view>
#include <thread>
#include <utility>
using namespace slinkywinky;
using namespace slinkywinky::reference_compat;
#define CHECK(x) do {if(!(x))throw std::runtime_error(\
    std::string("R448 line ")+std::to_string(__LINE__)+": " #x);}while(false)

namespace {
constexpr unsigned W=676u,H=630u;
const wchar_t kClass[]=L"SlinkyWinky-R448-Isolated-Effects-WGL";
LRESULT CALLBACK wndproc(HWND h,UINT message,WPARAM w,LPARAM l) {
    return DefWindowProcW(h,message,w,l);
}
struct OwnedWgl {
    HINSTANCE inst=GetModuleHandleW(nullptr);
    HWND window=nullptr;
    HDC dc=nullptr;
    HGLRC gl=nullptr;
    bool registered=false;
    OwnedWgl() {
        WNDCLASSW cls{};
        cls.lpfnWndProc=wndproc;
        cls.style=CS_OWNDC;
        cls.hInstance=inst;
        cls.lpszClassName=kClass;
        registered=RegisterClassW(&cls)!=0;
        CHECK(registered);
        window=CreateWindowW(kClass,L"R448 owned WGL context",
            WS_POPUP,0,0,W,H,nullptr,nullptr,inst,nullptr);
        CHECK(window);
        dc=GetDC(window);
        CHECK(dc);
        PIXELFORMATDESCRIPTOR descriptor{};
        descriptor.nSize=sizeof(descriptor);
        descriptor.nVersion=1;
        descriptor.dwFlags=PFD_DRAW_TO_WINDOW|PFD_SUPPORT_OPENGL|
            PFD_DOUBLEBUFFER;
        descriptor.iPixelType=PFD_TYPE_RGBA;
        descriptor.cColorBits=24;
        descriptor.cDepthBits=16;
        descriptor.iLayerType=PFD_MAIN_PLANE;
        const int chosen=ChoosePixelFormat(dc,&descriptor);
        CHECK(chosen && SetPixelFormat(dc,chosen,&descriptor));
        gl=wglCreateContext(dc);
        CHECK(gl && wglMakeCurrent(dc,gl));
        glViewport(0,0,W,H);
        CHECK(glGetError()==GL_NO_ERROR);
    }
    ~OwnedWgl() {
        wglMakeCurrent(nullptr,nullptr);
        if(gl)wglDeleteContext(gl);
        if(dc && window)ReleaseDC(window,dc);
        if(window)DestroyWindow(window);
        if(registered)UnregisterClassW(kClass,inst);
    }
};
SprintObservedTick observation() {
    SprintObservedTick value{};
    value.observation.generation=50;
    value.observation.time_ms=1000;
    value.observation.flags=3u;
    value.update.player_present=true;
    value.update.player_sprinting=true;
    value.movement.player_present=true;
    value.movement.speed=0.1f;
    value.movement.forward=-0.2f;
    value.movement.strafe=0.1f;
    return value;
}
std::size_t widget(std::string_view label) {
    const auto& catalog=recovered_widget_catalog();
    for(std::size_t i=0;i<catalog.size();++i)
        if(std::string_view(catalog[i].module)=="Anti Debuff" &&
           std::string_view(catalog[i].group)=="Effects" &&
           std::string_view(catalog[i].label)==label &&
           catalog[i].kind==RecoveredWidgetKind::Boolean)return i;
    throw std::runtime_error("R448 missing original settings widget");
}
std::size_t module_index() {
    const auto& catalog=official_module_catalog();
    for(std::size_t i=0;i<catalog.size();++i)
        if(std::string_view(catalog[i].name)=="Anti Debuff" &&
           catalog[i].tab==MenuTab::Visual)return i;
    throw std::runtime_error("R448 missing Anti Debuff Visual module");
}
std::pair<int,int> locate(const MenuRenderFrame& frame,
        std::size_t module,std::size_t control) {
    // R463: R448's full-viewport brute-force scanner made ~64k
    // expensive hit_test_menu calls per checkbox and exceeded the 25s
    // Windows Debug regression deadline. Derive only the exact source
    // geometry from the shared GL11 renderer, then independently verify
    // the actual native hit. No fallback, mouse event or owner mutation.
    const auto panel=menu_panel_geometry(
        frame.viewport_width,frame.viewport_height,frame.appearance.wide,
        MenuPanelMode::CompactOverlay);
    CHECK(panel);
    const auto& catalog=recovered_widget_catalog();
    for(std::size_t i=0;i<frame.visible.size();++i) {
        const auto& card=frame.visible[i];
        if(card.catalog_index!=module || !card.expanded)continue;
        const auto rect=menu_module_card_rect(
            frame,panel->logical_width(),i);
        if(rect.y+rect.height>
           panel->logical_height()-menu_panel_padding)break;
        std::array<const RecoveredWidget*,5> widgets{};
        const auto count=recovered_widget_visible_page(
            card.title.c_str(),card.settings_offset,
            static_cast<int>(frame.aim_preview_mode),
            static_cast<int>(frame.target_preview_mode),widgets);
        if(!count)break;
        const auto column=menu_setting_column(rect.x,rect.width);
        for(std::size_t j=0;j<widgets.size() && widgets[j];++j) {
            const auto* widget=widgets[j];
            if(widget->kind!=RecoveredWidgetKind::Boolean ||
               static_cast<std::size_t>(widget-catalog.data())!=control)
                continue;
            const auto x=menu_setting_switch_x(column)+
                menu_setting_switch_width*0.5f;
            const auto y=rect.y+menu_row_body_height(frame)+
                menu_settings_control_offset(widgets,j)+
                menu_setting_row_height*0.5f;
            const int px=static_cast<int>(std::lround(
                static_cast<double>(panel->left)+panel->scale*x));
            const int py=static_cast<int>(std::lround(
                static_cast<double>(panel->top)+panel->scale*y));
            const auto hit=hit_test_menu(
                frame,MenuPanelMode::CompactOverlay,px,py);
            if(hit && hit->kind==MenuHitKind::RecoveredBooleanPreview &&
               hit->catalog_index==module &&
               hit->control_index==control)
                return {px,py};
            break; // An invalid source hit must fail closed, not search nearby.
        }
    }
    throw std::runtime_error("R463 source Boolean geometry/hit mismatch");
}
void position_visual(WglRetainedMenuPreview& retained) {
    CHECK(retained.apply(MenuNavAction::NextTab));
    CHECK(retained.apply(MenuNavAction::NextTab));
    CHECK(retained.tab()==MenuTab::Visual);
    const auto target=module_index();
    for(unsigned steps=0;steps<67u &&
        retained.focused_row()!=std::optional<std::size_t>(target);++steps)
        CHECK(retained.apply(MenuNavAction::NextRow));
    CHECK(retained.focused_row()==std::optional<std::size_t>(target));
    CHECK(retained.apply(MenuNavAction::ExpandFocused));
}
} // namespace

int main() {
    try {
        OwnedWgl gl;
        SprintObservationPreview native;
        RecoveredSourcePolicyOwner policy;
        CombinedModuleOwnerAdapter combined;
        ModuleArrayListFeed source;
        AntiDebuffGuiSettingsFeed settings;
        CHECK(native.observe(observation()).admitted);
        CHECK(native.configure_anti_debuff(true,true));
        CHECK(policy.transition(50,true));
        CHECK(combined.publish_expanded_on_owner(
            native,policy,source,100u,true));
        CHECK(settings.publish_on_owner(native,source,1u));
        CHECK(settings.latest() && settings.latest()->overridden &&
              settings.latest()->blindness &&
              settings.latest()->nausea);
        WglRetainedMenuPreview retained;
        CHECK(retained.draw(gl.gl,gl.dc,W,H));
        position_visual(retained);
        MenuState mirror;
        MenuProfileBridge mirrorProfile(mirror);
        MenuNavigation mirrorNav(mirror,mirrorProfile);
        CHECK(mirrorNav.select_tab(MenuTab::Visual));
        const auto module=module_index();
        for(unsigned steps=0;steps<67u &&
            mirrorNav.visible_focus()!=std::optional<std::size_t>(module);++steps)
            CHECK(mirrorNav.apply(MenuNavAction::NextRow));
        CHECK(mirrorNav.visible_focus()==std::optional<std::size_t>(module));
        CHECK(mirrorNav.apply(MenuNavAction::ExpandFocused));
        MenuRenderSession geometry;
        CHECK(geometry.attach(448u,W,H));
        auto frame=geometry.next(mirror,&mirrorProfile,&mirrorNav);
        CHECK(frame);
        CHECK(apply_all_native_owner_paint_receipts(*frame,source,100u));
        CHECK(apply_anti_debuff_settings_paint_receipt(
            *frame,source,settings,100u));
        const auto blindness=widget("Blindness");
        const auto nausea=widget("Nausea");
        const auto blindPt=locate(*frame,module,blindness);
        const auto nauseaPt=locate(*frame,module,nausea);
        CHECK(blindPt!=nauseaPt);
        CHECK(retained.draw_all_from_native_with_anti_debuff_settings(
            gl.gl,gl.dc,W,H,source,settings,100u));
        auto painted=retained.fixture_painted_frame(gl.gl,gl.dc,W,H);
        CHECK(painted && painted->native_anti_debuff_settings_paint &&
              painted->native_anti_debuff_settings_paint->settings_revision==1u &&
              painted->recovered_boolean_overrides[blindness]==
                  std::optional<bool>(true) &&
              painted->recovered_boolean_overrides[nausea]==
                  std::optional<bool>(true));
        std::uint64_t clock=1000;
        // The old preview-only pointer MUST NOT convert an authoritative
        // Effects press into a local Boolean preview edit.
        CHECK(retained.pointer(RetainedPointerPhase::Down,
            gl.gl,gl.dc,W,H,blindPt.first,blindPt.second,
            clock++,true,true));
        CHECK(!retained.pointer(RetainedPointerPhase::Up,
            gl.gl,gl.dc,W,H,blindPt.first,blindPt.second,
            clock++,true,true));
        CHECK(native.anti_debuff_settings()->blindness &&
              native.anti_debuff_settings()->nausea);
        CHECK(!retained.fixture_painted_frame(gl.gl,gl.dc,W,H));
        std::cout<<"R448_AUTH_NATIVE_EFFECT_ORDINARY_PREVIEW_CLICK_REFUSED_PASS\n";
        // An explicitly admitted physical-pair owner now routes the SAME
        // native-painted settings source geometry BEFORE frame invalidation.
        // The real GUI keeps one request channel across successive
        // settings changes, so do not allocate a disposable handoff
        // for every click. IDs and owner thread remain persistent.
        GuiAntiDebuffSettingsHandoff request;
        // R449: a physical Down admitted by the authoritative input
        // method cannot finish in the older preview-only mouse Up path.
        CHECK(retained.draw_all_from_native_with_anti_debuff_settings(
            gl.gl,gl.dc,W,H,source,settings,100u));
        clock+=601;
        CHECK(retained.pointer_with_native_anti_debuff_settings(
            RetainedPointerPhase::Down,gl.gl,gl.dc,W,H,
            blindPt.first,blindPt.second,clock++,true,true,
            request,source,settings,100u));
        CHECK(!retained.pointer(RetainedPointerPhase::Up,
            gl.gl,gl.dc,W,H,blindPt.first,blindPt.second,
            clock++,true,true));
        CHECK(request.phase()==GuiModuleControlPhase::Idle);
        CHECK(!retained.fixture_painted_frame(gl.gl,gl.dc,W,H));
        // The inverse transition is equally forbidden: a preview-only
        // Down cannot be promoted into an authoritative request on Up.
        CHECK(retained.draw_all_from_native_with_anti_debuff_settings(
            gl.gl,gl.dc,W,H,source,settings,100u));
        clock+=601;
        CHECK(retained.pointer(RetainedPointerPhase::Down,
            gl.gl,gl.dc,W,H,nauseaPt.first,nauseaPt.second,
            clock++,true,true));
        CHECK(!retained.pointer_with_native_anti_debuff_settings(
            RetainedPointerPhase::Up,gl.gl,gl.dc,W,H,
            nauseaPt.first,nauseaPt.second,clock++,true,true,
            request,source,settings,100u));
        CHECK(request.phase()==GuiModuleControlPhase::Idle);
        CHECK(native.anti_debuff_settings()->blindness &&
              native.anti_debuff_settings()->nausea);
        CHECK(settings.latest() && settings.latest()->revision==1u);
        CHECK(!retained.fixture_painted_frame(gl.gl,gl.dc,W,H));
        std::cout<<"R449_WGL_MIXED_NATIVE_PREVIEW_HELD_GESTURE_REFUSED_PASS\n";
        auto toggle=[&](const std::pair<int,int>& pt,
                        std::uint64_t before_revision,bool blindness_expected,
                        bool nausea_expected) {
            CHECK(retained.draw_all_from_native_with_anti_debuff_settings(
                gl.gl,gl.dc,W,H,source,settings,100u));
            const auto current=retained.fixture_painted_frame(gl.gl,gl.dc,W,H);
            CHECK(current && current->native_anti_debuff_settings_paint &&
                  current->native_anti_debuff_settings_paint->settings_revision==
                      before_revision);
            clock+=601;
            CHECK(retained.pointer_with_native_anti_debuff_settings(
                RetainedPointerPhase::Down,gl.gl,gl.dc,W,H,
                pt.first,pt.second,clock++,true,true,
                request,source,settings,100u));
            CHECK(retained.pointer_with_native_anti_debuff_settings(
                RetainedPointerPhase::Up,gl.gl,gl.dc,W,H,
                pt.first,pt.second,clock++,true,true,
                request,source,settings,100u));
            CHECK(request.phase()==GuiModuleControlPhase::Pending);
            bool foreignAck=false;
            std::thread outsider([&]{
                foreignAck=request.acknowledge_on_owner(
                    0u,source,settings);
            });
            outsider.join();
            CHECK(!foreignAck &&
                  request.phase()==GuiModuleControlPhase::Pending);
            CHECK(!retained.fixture_painted_frame(gl.gl,gl.dc,W,H));
            CHECK(apply_gui_anti_debuff_settings_on_owner(
                native,request,source,settings,before_revision+1u));
            CHECK(request.phase()==GuiModuleControlPhase::Acknowledged);
            const auto flags=settings.latest();
            const auto owner=native.anti_debuff_settings();
            CHECK(flags && owner && flags->revision==before_revision+1u &&
                  flags->blindness==blindness_expected &&
                  flags->nausea==nausea_expected &&
                  owner->blindness==flags->blindness &&
                  owner->nausea==flags->nausea);
            CHECK(source.latest() && source.latest()->source_sequence==100u);
        };
        toggle(blindPt,1u,false,true);
        toggle(nauseaPt,2u,false,false);
        toggle(blindPt,3u,true,false);
        toggle(nauseaPt,4u,true,true);
        CHECK(retained.draw_all_from_native_with_anti_debuff_settings(
            gl.gl,gl.dc,W,H,source,settings,100u));
        painted=retained.fixture_painted_frame(gl.gl,gl.dc,W,H);
        CHECK(painted && painted->native_anti_debuff_settings_paint &&
              painted->native_anti_debuff_settings_paint->settings_revision==5u &&
              painted->recovered_boolean_overrides[blindness]==
                  std::optional<bool>(true) &&
              painted->recovered_boolean_overrides[nausea]==
                  std::optional<bool>(true));
        // R448: changing the authoritative module publication between
        // physical Down and Up rejects the native request. The old
        // painting cannot be re-used, and a refreshed receipt recovers.
        GuiAntiDebuffSettingsHandoff staleSource;
        clock+=601;
        CHECK(retained.pointer_with_native_anti_debuff_settings(
            RetainedPointerPhase::Down,gl.gl,gl.dc,W,H,
            blindPt.first,blindPt.second,clock++,true,true,
            staleSource,source,settings,100u));
        auto advanced=*source.latest();
        advanced.source_sequence=101u;
        CHECK(source.publish(advanced));
        CHECK(!retained.pointer_with_native_anti_debuff_settings(
            RetainedPointerPhase::Up,gl.gl,gl.dc,W,H,
            blindPt.first,blindPt.second,clock++,true,true,
            staleSource,source,settings,100u));
        CHECK(staleSource.phase()==GuiModuleControlPhase::Idle);
        CHECK(native.anti_debuff_settings()->blindness &&
              native.anti_debuff_settings()->nausea);
        CHECK(!retained.draw_all_from_native_with_anti_debuff_settings(
            gl.gl,gl.dc,W,H,source,settings,100u));
        CHECK(settings.publish_on_owner(native,source,6u));
        CHECK(retained.draw_all_from_native_with_anti_debuff_settings(
            gl.gl,gl.dc,W,H,source,settings,101u));
        painted=retained.fixture_painted_frame(gl.gl,gl.dc,W,H);
        CHECK(painted && painted->native_anti_debuff_settings_paint &&
              painted->native_anti_debuff_settings_paint->settings_revision==6u);
        // Same immutable module source but newer native settings revision
        // between Down and Up must also fail before any local preview
        // write or new owner request is acknowledged.
        GuiAntiDebuffSettingsHandoff staleSettings;
        clock+=601;
        CHECK(retained.pointer_with_native_anti_debuff_settings(
            RetainedPointerPhase::Down,gl.gl,gl.dc,W,H,
            nauseaPt.first,nauseaPt.second,clock++,true,true,
            staleSettings,source,settings,101u));
        CHECK(settings.publish_on_owner(native,source,7u));
        CHECK(!retained.pointer_with_native_anti_debuff_settings(
            RetainedPointerPhase::Up,gl.gl,gl.dc,W,H,
            nauseaPt.first,nauseaPt.second,clock++,true,true,
            staleSettings,source,settings,101u));
        CHECK(staleSettings.phase()==GuiModuleControlPhase::Idle);
        CHECK(native.anti_debuff_settings()->blindness &&
              native.anti_debuff_settings()->nausea);
        CHECK(retained.draw_all_from_native_with_anti_debuff_settings(
            gl.gl,gl.dc,W,H,source,settings,101u));
        painted=retained.fixture_painted_frame(gl.gl,gl.dc,W,H);
        CHECK(painted && painted->native_anti_debuff_settings_paint &&
              painted->native_anti_debuff_settings_paint->settings_revision==7u);
        CHECK(retained.close());
        // R451: a different Java8/Forge JNI DLL can only carry a
        // COPY of the exact R450 native owner Effects state. Verify its
        // real GL11 source presentation separately from the native
        // settings request/ACK integration exercised above.
        const auto liveSource=source.latest();
        CHECK(liveSource && liveSource->world_ready);
        ModuleArrayListSnapshot worldCopy;
        worldCopy.source_sequence=451u;
        worldCopy.world_generation=liveSource->world_generation;
        worldCopy.world_ready=true;
        for(const auto canonical:kNativeOwnerProbeNames) {
            const auto selected=std::find_if(
                liveSource->modules.begin(),liveSource->modules.end(),
                [canonical](const ModuleArrayListState& row){
                    return std::string_view(row.canonical_name)==canonical;
                });
            CHECK(selected!=liveSource->modules.end());
            worldCopy.modules.push_back(*selected);
        }
        ModuleArrayListFeed worldFeed;
        CHECK(worldFeed.publish(worldCopy));
        WglRetainedMenuPreview worldVisual;
        CHECK(worldVisual.draw(gl.gl,gl.dc,W,H));
        position_visual(worldVisual);
        const WorldEffectsReadOnlyReceipt transported{
            451u,worldCopy.world_generation,1u,true,false,true};
        CHECK(worldVisual.draw_world_effects_readonly(
            gl.gl,gl.dc,W,H,worldFeed,transported,451u));
        const auto shown=worldVisual.fixture_painted_frame(
            gl.gl,gl.dc,W,H);
        CHECK(shown && shown->native_anti_debuff_settings_paint &&
              shown->native_anti_debuff_settings_paint->settings_revision==1u &&
              shown->recovered_boolean_overrides[blindness]==
                  std::optional<bool>(false) &&
              shown->recovered_boolean_overrides[nausea]==
                  std::optional<bool>(true));
        const auto copyPoint=locate(*shown,module,nausea);
        clock+=601;
        CHECK(worldVisual.pointer(RetainedPointerPhase::Down,
            gl.gl,gl.dc,W,H,copyPoint.first,copyPoint.second,
            clock++,true,true));
        CHECK(!worldVisual.pointer(RetainedPointerPhase::Up,
            gl.gl,gl.dc,W,H,copyPoint.first,copyPoint.second,
            clock++,true,true));
        CHECK(!worldVisual.fixture_painted_frame(gl.gl,gl.dc,W,H));
        CHECK(!worldVisual.draw_world_effects_readonly(
            gl.gl,gl.dc,W,H,worldFeed,transported,452u));
        auto newer=worldCopy;
        newer.source_sequence=452u;
        CHECK(worldFeed.publish(newer));
        const WorldEffectsReadOnlyReceipt newerCopy{
            452u,worldCopy.world_generation,2u,true,true,false};
        CHECK(worldVisual.draw_world_effects_readonly(
            gl.gl,gl.dc,W,H,worldFeed,newerCopy,452u));
        const auto latestShown=worldVisual.fixture_painted_frame(
            gl.gl,gl.dc,W,H);
        CHECK(latestShown && latestShown->native_anti_debuff_settings_paint &&
              latestShown->native_anti_debuff_settings_paint->
                  settings_revision==2u &&
              latestShown->recovered_boolean_overrides[blindness]==
                  std::optional<bool>(true) &&
              latestShown->recovered_boolean_overrides[nausea]==
                  std::optional<bool>(false));
        // R452: even if a copied world Effects display carries every
        // exact source and settings bit of the REAL native module owner,
        // it must NOT become an R447 settings-request authorization.
        // Match native source sequence, generation, revision, BOTH
        // values, original recovered hit identity and WGL context here.
        const auto liveFlags=settings.latest();
        CHECK(liveFlags && liveFlags->overridden);
        // R447's combined owner publishes four native + three offline
        // source rows, whereas R451's independently copied JNI renderer
        // requires exactly the four native rows. Filter by the already
        // verified canonical source order, WITHOUT altering the original
        // native owner or its settings publication.
        auto exactNativeCopy=worldCopy;
        exactNativeCopy.source_sequence=liveFlags->source_sequence;
        ModuleArrayListFeed exactNativeFeed;
        CHECK(exactNativeFeed.publish(exactNativeCopy));
        const WorldEffectsReadOnlyReceipt identicalButUnprivileged{
            liveFlags->source_sequence,liveFlags->world_generation,
            liveFlags->revision,true,liveFlags->blindness,liveFlags->nausea};
        CHECK(worldVisual.draw_world_effects_readonly(
            gl.gl,gl.dc,W,H,exactNativeFeed,identicalButUnprivileged,
            liveFlags->source_sequence));
        const auto* copyOnlyFrame=worldVisual.fixture_painted_frame(
            gl.gl,gl.dc,W,H);
        CHECK(copyOnlyFrame && copyOnlyFrame->native_anti_debuff_settings_paint &&
              copyOnlyFrame->native_anti_debuff_settings_paint->origin==
                  MenuAntiDebuffPaintOrigin::WorldReadOnlyCopy);
        const auto forbiddenPoint=locate(*copyOnlyFrame,module,blindness);
        const auto forbiddenHit=hit_test_menu(*copyOnlyFrame,
            MenuPanelMode::CompactOverlay,
            forbiddenPoint.first,forbiddenPoint.second);
        CHECK(forbiddenHit &&
              forbiddenHit->kind==MenuHitKind::RecoveredBooleanPreview &&
              forbiddenHit->control_index==blindness);
        GuiAntiDebuffSettingsHandoff forbiddenOwnerRequest;
        CHECK(!worldVisual.queue_painted_anti_debuff_setting(
            forbiddenOwnerRequest,exactNativeFeed,settings,gl.gl,gl.dc,W,H,
            *forbiddenHit,liveFlags->source_sequence));
        CHECK(forbiddenOwnerRequest.phase()==GuiModuleControlPhase::Idle);
        CHECK(native.anti_debuff_settings()->blindness==
                  liveFlags->blindness &&
              native.anti_debuff_settings()->nausea==liveFlags->nausea);
        std::cout<<"R452_MATCHING_WORLD_COPY_CANNOT_AUTHORIZE_NATIVE_EFFECTS_PASS\\n";
        CHECK(worldVisual.close());
        exactNativeFeed.retire();
        worldFeed.retire();
        std::cout<<"R451_REAL_WGL_COPY_ONLY_JAVA8_EFFECTS_READBACK_PASS "
                 <<"native_settings_mutations=0 original_hook=UNVERIFIED\\n";
        CHECK(geometry.detach());
        CHECK(settings.retire_on_owner());
        CHECK(combined.retire_on_owner(source));
        CHECK(native.shutdown() && policy.retire());
        CHECK(glGetError()==GL_NO_ERROR);
        std::cout<<"R448_REAL_WGL_PAIRED_EFFECT_GUI_TO_CPP_NATIVE_OWNER_PASS "
                 <<"effects=2 receipt_revisions=5 preview_writes=0 "
                 <<"original_hook=UNVERIFIED\n";
    }catch(const std::exception& e) {
        std::cerr<<e.what()<<'\n';
        return 1;
    }
}
