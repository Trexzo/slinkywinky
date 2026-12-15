#ifdef _WIN32
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include <GL/gl.h>
#include <jni.h>
#include "slinkywinky/windows_retained_menu_preview.hpp"
#include "slinkywinky/world_effects_readonly_paint.hpp"
#include "slinkywinky/gui_anti_debuff_settings_handoff.hpp"
#include "slinkywinky/gui_module_control_handoff.hpp"
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/menu_visual_geometry.hpp"
#include "slinkywinky/menu_hit_test.hpp"
#include "slinkywinky/gui_cell_panel_bounds.hpp"
#include "slinkywinky/module_control_capabilities.hpp"
#include <algorithm>
#include <array>
#include <cmath>
#include <cstdint>
#include <limits>
#include <memory>
#include <optional>
#include <string>
#include <string_view>
#include <thread>

namespace {
using namespace slinkywinky;
// R405 runs ONLY in the disposable Forge 1.8.9 GUI proof, never the
// standalone loader or original game's injected native library.
constexpr std::array<std::size_t,4> kSourceIndices{{21u,22u,25u,27u}};
struct Session {
    const std::thread::id owner=std::this_thread::get_id();
    WglRetainedMenuPreview menu;
    ModuleArrayListFeed feed;
    GuiModuleControlHandoff handoff;
    MenuMouseGesture mouse;
    std::uint64_t source_sequence=1;
    // R419: one read-only actual-world source publication has no mouse
    // or module-action entitlement. The R405 title screen remains gen=0.
    std::uint64_t world_generation=0;
    // R451: independently copied R450 Java owner Effects receipt.
    // Read-only WGL state, never a native settings authorizer.
    std::optional<WorldEffectsReadOnlyReceipt> world_effects;
    bool world_effects_expanded=false; // read-only source UI, no game input
    bool world_read_only=false;
    // R420: the world GL11 session is read-only until its own exact
    // CI-only source-input admission; the old title JNI stays blocked.
    bool world_source_control=false;
    std::uint64_t held_source_sequence=0;
    std::uint64_t held_ms=0;
    std::size_t held_index=67u;
    // R453: sentinel means no original Effects Boolean is held.
    // R420 module toggle ownership remains an independent input kind.
    std::size_t held_effect_control=
        std::numeric_limits<std::size_t>::max();
    MenuTab held_tab=MenuTab::Count;
    HGLRC held_gl=nullptr;
    HDC held_dc=nullptr;
    std::uint64_t pending_id=0;
    std::size_t pending_index=67u;
    bool pending_target=false;
    bool configured=false;
};
thread_local std::unique_ptr<Session> owner_session;
bool owned() noexcept {
    return owner_session &&
        owner_session->owner==std::this_thread::get_id();
}
bool surface(jint width,jint height,HGLRC& gl,HDC& dc) noexcept {
    if(width<676 || width>8192 || height<480 || height>8192)return false;
    gl=wglGetCurrentContext();
    dc=wglGetCurrentDC();
    if(!gl || !dc)return false;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    return viewport[0]==0 && viewport[1]==0 &&
           viewport[2]==width && viewport[3]==height;
}
std::size_t exact_index(JNIEnv* env,jstring canonical) {
    if(!env || !canonical)return 67u;
    const char* text=env->GetStringUTFChars(canonical,nullptr);
    if(!text)return 67u;
    const std::string supplied(text);
    env->ReleaseStringUTFChars(canonical,text);
    for(std::size_t i=0;i<kNativeOwnerProbeNames.size();++i)
        if(supplied==kNativeOwnerProbeNames[i])
            return kSourceIndices[i];
    return 67u;
}
jlongArray tuple(JNIEnv* env,const std::array<jlong,5>& parts) {
    if(!env)return nullptr;
    auto* out=env->NewLongArray(5);
    if(out)env->SetLongArrayRegion(out,0,5,parts.data());
    return out;
}
bool matched(const MenuRenderFrame& frame,int x,int y,
             std::size_t index) noexcept {
    const auto hit=hit_test_menu(frame,MenuPanelMode::CompactOverlay,x,y);
    if(!hit || hit->kind!=MenuHitKind::Toggle ||
       hit->catalog_index!=index ||
       frame.native_owner_paint.empty())return false;
    const auto snap=owner_session->feed.latest();
    if(!snap || snap->source_sequence!=owner_session->source_sequence ||
       !make_module_arraylist_display(*snap))return false;
    const auto& catalog=official_module_catalog();
    if(index>=catalog.size() ||
       module_control_capability(catalog[index].name)!=
           ModuleControlCapability::NativeOwnerProbe)
        return false;
    for(const auto& row:frame.native_owner_paint) {
        if(row.catalog_index==index &&
           row.source_sequence==snap->source_sequence &&
           row.world_generation==snap->world_generation)
            return true;
    }
    return false;
}
void release_held() noexcept {
    if(!owned())return;
    owner_session->mouse.cancel();
    owner_session->held_source_sequence=0;
    owner_session->held_ms=0;
    owner_session->held_index=67u;
    owner_session->held_effect_control=
        std::numeric_limits<std::size_t>::max();
    owner_session->held_tab=MenuTab::Count;
    owner_session->held_gl=nullptr;
    owner_session->held_dc=nullptr;
}
const MenuRenderFrame* painted(HGLRC gl,HDC dc,jint w,jint h) noexcept {
    if(!owned() || !owner_session->configured)return nullptr;
    return owner_session->menu.fixture_painted_frame(
        gl,dc,static_cast<unsigned>(w),static_cast<unsigned>(h));
}
// R453: this is a copy-only source hit receipt, NOT a settings
// capability. The original-game JNI owner validates before changing.
bool read_only_effect_frame(
        const MenuRenderFrame& frame,int x,int y,
        std::size_t* hit_index=nullptr) noexcept {
    if(frame.tab!=MenuTab::Visual ||
       !frame.native_anti_debuff_settings_paint ||
       frame.native_anti_debuff_settings_paint->origin!=
           MenuAntiDebuffPaintOrigin::WorldReadOnlyCopy ||
       !owner_session->world_effects ||
       frame.native_anti_debuff_settings_paint->source_sequence!=
           owner_session->source_sequence ||
       frame.native_anti_debuff_settings_paint->world_generation!=
           owner_session->world_generation ||
       frame.native_anti_debuff_settings_paint->settings_revision!=
           owner_session->world_effects->settings_revision ||
       frame.native_anti_debuff_settings_paint->blindness!=
           owner_session->world_effects->blindness ||
       frame.native_anti_debuff_settings_paint->nausea!=
           owner_session->world_effects->nausea ||
       owner_session->world_effects->source_sequence!=
           owner_session->source_sequence)return false;
    const auto hit=hit_test_menu(
        frame,MenuPanelMode::CompactOverlay,x,y);
    if(!hit || hit->kind!=MenuHitKind::RecoveredBooleanPreview ||
       hit->catalog_index!=27u ||
       !anti_debuff_source_boolean(hit->control_index))
        return false;
    if(hit_index)*hit_index=hit->control_index;
    return true;
}
bool world_masks_valid(
        jlong seq,jlong generation,jint requested,jint active) noexcept {
    return seq>=2 && generation>0 && requested>=0 && requested<=15 &&
        active>=0 && active<=15 && (active&~requested)==0;
}
ModuleArrayListSnapshot world_snapshot(
        std::uint64_t seq,std::uint64_t generation,
        unsigned requested,unsigned active) {
    ModuleArrayListSnapshot copy;
    copy.source_sequence=seq;
    copy.world_generation=generation;
    copy.world_ready=true;
    for(std::size_t i=0;i<kNativeOwnerProbeNames.size();++i)
        copy.modules.push_back({
            std::string(kNativeOwnerProbeNames[i]),
            (requested&(1u<<i))!=0,
            (active&(1u<<i))!=0,
            generation
        });
    return copy;
}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeOpen(
        JNIEnv*,jclass) {
    if(owner_session)return JNI_FALSE;
    try {
        auto s=std::make_unique<Session>();
        if(!s->menu.configure_compact_before_first_draw(true))
            return JNI_FALSE;
        ModuleArrayListSnapshot initial;
        initial.source_sequence=1;
        initial.world_generation=0;
        initial.world_ready=false;
        for(const auto canonical:kNativeOwnerProbeNames)
            initial.modules.push_back({std::string(canonical),false,false,0});
        if(!s->feed.publish(initial))return JNI_FALSE;
        owner_session=std::move(s);
        return JNI_TRUE;
    } catch(...) {return JNI_FALSE;}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativePaint(
        JNIEnv*,jclass,jint width,jint height) {
    if(!owned() || owner_session->world_read_only)return JNI_FALSE;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return JNI_FALSE;
    try {
        if(!owner_session->configured) {
            if(!owner_session->menu.draw(gl,dc,width,height) ||
               !owner_session->menu.apply(MenuNavAction::NextTab))
                return JNI_FALSE;
            owner_session->configured=true;
        }
        // R407: native Move/Visual switches always consume one exact
        // authoritative epoch; other tabs are visual PREVIEW ONLY.
        const auto tab=owner_session->menu.tab();
        if(tab!=MenuTab::Move && tab!=MenuTab::Visual)
            return owner_session->menu.draw(
                gl,dc,width,height) ? JNI_TRUE:JNI_FALSE;
        return owner_session->menu.draw_all_from_native_feed(
            gl,dc,width,height,owner_session->feed,
            owner_session->source_sequence) ? JNI_TRUE:JNI_FALSE;
    } catch(...) {return JNI_FALSE;}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeFocus(
        JNIEnv* env,jclass,jstring canonical,
        jint width,jint height) {
    if(!owned() || owner_session->world_read_only ||
       owner_session->pending_id ||
       owner_session->held_source_sequence)return JNI_FALSE;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return JNI_FALSE;
    const auto index=exact_index(env,canonical);
    if(index==67u || !owner_session->configured)return JNI_FALSE;
    const MenuTab target=official_module_catalog()[index].tab;
    const auto current=owner_session->menu.tab();
    if(current!=target) {
        if(current==MenuTab::Move && target==MenuTab::Visual) {
            if(!owner_session->menu.apply(MenuNavAction::NextTab))
                return JNI_FALSE;
        } else if(current==MenuTab::Visual && target==MenuTab::Move) {
            if(!owner_session->menu.apply(MenuNavAction::PreviousTab))
                return JNI_FALSE;
        } else return JNI_FALSE;
    }
    for(std::size_t k=0;k<official_module_catalog().size();++k) {
        if(owner_session->menu.focused_row() &&
           *owner_session->menu.focused_row()==index)
            return JNI_TRUE;
        if(!owner_session->menu.apply(MenuNavAction::NextRow))
            return JNI_FALSE;
    }
    return JNI_FALSE;
}
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeSourcePoint(
        JNIEnv* env,jclass,jstring canonical,jint width,jint height) {
    if(!owned() || owner_session->world_read_only ||
       owner_session->pending_id ||
       owner_session->held_source_sequence)return nullptr;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return nullptr;
    const auto index=exact_index(env,canonical);
    // A visible, source-verified native switch is a valid physical
    // target without requiring previous keyboard selection.
    if(index==67u)return nullptr;
    const auto* frame=painted(gl,dc,width,height);
    if(!frame)return nullptr;
    const auto panel=menu_panel_geometry(
        width,height,frame->appearance.wide,
        MenuPanelMode::CompactOverlay);
    if(!panel)return nullptr;
    for(std::size_t i=0;i<frame->visible.size();++i) {
        if(frame->visible[i].catalog_index!=index)continue;
        const auto card=menu_module_card_rect(
            *frame,panel->logical_width(),i);
        if(card.y+card.height>
           panel->logical_height()-menu_panel_padding)return nullptr;
        const int px=static_cast<int>(std::lround(
            panel->left+panel->scale*(card.x+card.width-
            menu_card_inner_padding-menu_switch_width+20.0f)));
        const int py=static_cast<int>(std::lround(
            panel->top+panel->scale*(card.y+menu_card_inner_padding+10.0f)));
        if(!matched(*frame,px,py,index))return nullptr;
        const jint values[2]={px,py};
        auto* answer=env->NewIntArray(2);
        if(answer)env->SetIntArrayRegion(answer,0,2,values);
        return answer;
    }
    return nullptr;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseDown(
        JNIEnv*,jclass,jint width,jint height,jint px,jint py,jlong ms) {
    if(!owned() || owner_session->world_read_only ||
       owner_session->pending_id ||
       owner_session->held_source_sequence || ms<=0)return JNI_FALSE;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return JNI_FALSE;
    const auto* frame=painted(gl,dc,width,height);
    const auto hit=frame ? hit_test_menu(
        *frame,MenuPanelMode::CompactOverlay,px,py):std::nullopt;
    if(!hit)return JNI_FALSE;
    const auto source=owner_session->feed.latest();
    if(!source || source->source_sequence!=owner_session->source_sequence ||
       !make_module_arraylist_display(*source))return JNI_FALSE;
    const bool nativeToggle=hit->kind==MenuHitKind::Toggle &&
        matched(*frame,px,py,hit->catalog_index) &&
        owner_session->menu.focus_painted_native_toggle(
            owner_session->feed,gl,dc,width,height,px,py,
            owner_session->source_sequence);
    const bool sourceTab=hit->kind==MenuHitKind::Tab &&
        hit->tab!=MenuTab::Unload && hit->tab!=MenuTab::Count;
    if((!nativeToggle && !sourceTab) ||
       !owner_session->mouse.press(*frame,MenuPanelMode::CompactOverlay,
            px,py,static_cast<std::uint64_t>(ms),true))
        return JNI_FALSE;
    owner_session->held_index=nativeToggle?hit->catalog_index:67u;
    owner_session->held_tab=sourceTab?hit->tab:MenuTab::Count;
    owner_session->held_source_sequence=owner_session->source_sequence;
    owner_session->held_ms=static_cast<std::uint64_t>(ms);
    owner_session->held_gl=gl;
    owner_session->held_dc=dc;
    return JNI_TRUE;
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseUp(
        JNIEnv* env,jclass,jint width,jint height,jint px,jint py,jlong ms) {
    if(!owned() || owner_session->world_read_only ||
       !owner_session->held_source_sequence)return nullptr;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc) || gl!=owner_session->held_gl ||
       dc!=owner_session->held_dc || ms<=0 ||
       static_cast<std::uint64_t>(ms)<=owner_session->held_ms) {
        release_held();return nullptr;
    }
    const auto* frame=painted(gl,dc,width,height);
    const auto index=owner_session->held_index;
    const auto targetTab=owner_session->held_tab;
    if(!frame ||
       owner_session->held_source_sequence!=owner_session->source_sequence ||
       (index!=67u && !matched(*frame,px,py,index))) {
        release_held();return nullptr;
    }
    const auto released=owner_session->mouse.release(
        *frame,MenuPanelMode::CompactOverlay,px,py,
        static_cast<std::uint64_t>(ms),true);
    const auto sourceSeq=owner_session->held_source_sequence;
    release_held();
    if(!released)return nullptr;
    if(index==67u) {
        // Only a paired tab mouse release can change the GUI tab.
        // This NEVER creates a module-owner control request.
        if(released->kind!=MenuHitKind::Tab ||
           released->tab!=targetTab)return nullptr;
        const int from=static_cast<int>(owner_session->menu.tab());
        const int target=static_cast<int>(targetTab);
        if(from<0 || from>=6 || target<0 || target>=6)return nullptr;
        const int forward=(target-from+6)%6;
        const int reverse=(from-target+6)%6;
        const auto action=forward<=reverse?
            MenuNavAction::NextTab:MenuNavAction::PreviousTab;
        for(int i=0;i<std::min(forward,reverse);i++)
            if(!owner_session->menu.apply(action))return nullptr;
        return nullptr;
    }
    if(released->kind!=MenuHitKind::Toggle ||
       released->catalog_index!=index)return nullptr;
    try {
        if(!owner_session->menu.queue_painted_native_hit(
            owner_session->handoff,owner_session->feed,
            gl,dc,width,height,*released,sourceSeq))
            return nullptr;
        const auto request=owner_session->handoff.take_on_module_owner_if_current(owner_session->feed);
        if(!request || request->observed_source_sequence!=sourceSeq ||
           request->world_generation!=0 ||
           request->canonical_name!=official_module_catalog()[index].name)
            return nullptr;
        owner_session->pending_id=request->id;
        owner_session->pending_index=index;
        owner_session->pending_target=request->enable;
        return tuple(env,{
            static_cast<jlong>(request->id),
            request->enable?1L:0L,
            static_cast<jlong>(request->observed_source_sequence),
            0L,
            static_cast<jlong>(index)});
    } catch(...) {return nullptr;}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeAck(
        JNIEnv*,jclass,jlong id,jlong observedSequence,
        jint index,jboolean enabled,jboolean active) {
    if(!owned() || owner_session->world_read_only ||
       id<=0 || observedSequence<=0 ||
       owner_session->pending_id!=static_cast<std::uint64_t>(id) ||
       owner_session->pending_index!=static_cast<std::size_t>(index) ||
       owner_session->pending_target!=(enabled==JNI_TRUE) ||
       active!=JNI_FALSE ||
       static_cast<std::uint64_t>(observedSequence)!=
           owner_session->source_sequence ||
       owner_session->source_sequence==
           std::numeric_limits<std::uint64_t>::max())return JNI_FALSE;
    try {
        const auto old=owner_session->feed.latest();
        if(!old || old->source_sequence!=owner_session->source_sequence ||
           old->modules.size()!=kSourceIndices.size())
            return JNI_FALSE;
        auto next=*old;
        const auto canonical=std::string_view(
            official_module_catalog()[index].name);
        const auto row=std::find_if(
            next.modules.begin(),next.modules.end(),
            [canonical](const ModuleArrayListState& state) {
                return std::string_view(state.canonical_name)==canonical;
            });
        if(row==next.modules.end() ||
           row->requested_enabled==(enabled==JNI_TRUE))
            return JNI_FALSE;
        row->requested_enabled=enabled==JNI_TRUE;
        next.source_sequence++;
        if(!owner_session->handoff.acknowledge_on_module_owner(
            static_cast<std::uint64_t>(id),next,owner_session->feed))
            return JNI_FALSE;
        owner_session->source_sequence=next.source_sequence;
        owner_session->pending_id=0;
        owner_session->pending_index=67u;
        return JNI_TRUE;
    } catch(...) {return JNI_FALSE;}
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeView(
        JNIEnv* env,jclass) {
    if(!owned() || owner_session->world_read_only)return nullptr;
    const auto snap=owner_session->feed.latest();
    if(!snap || snap->source_sequence!=owner_session->source_sequence ||
       snap->modules.size()!=4u)return nullptr;
    std::uint64_t mask=0;
    for(std::size_t i=0;i<snap->modules.size();++i) {
        if(std::string_view(snap->modules[i].canonical_name)!=
           kNativeOwnerProbeNames[i] ||
           snap->modules[i].world_generation!=0 ||
           snap->modules[i].active_in_world)return nullptr;
        if(snap->modules[i].requested_enabled)mask|=(1u<<i);
    }
    return tuple(env,{
        static_cast<jlong>(snap->source_sequence),
        static_cast<jlong>(mask),
        0L,
        static_cast<jlong>(owner_session->menu.drawn_frames()),
        static_cast<jlong>(owner_session->menu.tab())});
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeMouseCancel(
        JNIEnv*,jclass) {
    if(!owned() || owner_session->world_read_only)return JNI_FALSE;
    release_held();
    return JNI_TRUE;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R405NativeFourGl11_nativeClose(
        JNIEnv*,jclass) {
    if(!owned() || owner_session->world_read_only)return JNI_FALSE;
    release_held();
    const bool closed=!owner_session->menu.active() ||
        owner_session->menu.close();
    owner_session->handoff.retire();
    owner_session->feed.retire();
    owner_session.reset();
    return closed?JNI_TRUE:JNI_FALSE;
}
// R419: the in-world GL11 source is a read-only presentation of an
// independently sampled SAME JNI module manager. The ordinary R405 title
// menu remains source-generation 0 and is never silently upgraded.
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeOpenWorld(
        JNIEnv*,jclass,jlong sequence,jlong generation,
        jint requested,jint active) {
    if(owner_session ||
       !world_masks_valid(sequence,generation,requested,active))
        return JNI_FALSE;
    try {
        auto s=std::make_unique<Session>();
        if(!s->menu.configure_compact_before_first_draw(true))
            return JNI_FALSE;
        const auto initial=world_snapshot(
            static_cast<std::uint64_t>(sequence),
            static_cast<std::uint64_t>(generation),
            static_cast<unsigned>(requested),
            static_cast<unsigned>(active));
        if(!s->feed.publish(initial))return JNI_FALSE;
        s->source_sequence=initial.source_sequence;
        s->world_generation=initial.world_generation;
        s->world_read_only=true;
        owner_session=std::move(s);
        return JNI_TRUE;
    } catch(...) {return JNI_FALSE;}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePaintWorld(
        JNIEnv*,jclass,jint width,jint height) {
    if(!owned() || !owner_session->world_read_only)return JNI_FALSE;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return JNI_FALSE;
    try {
        if(!owner_session->configured) {
            // The recovered catalog has Anti Debuff under Visual.
            // First WGL draw establishes a source-owned GL context; then
            // navigate Combat -> Move -> Visual before painting the feed.
            if(!owner_session->menu.draw(gl,dc,width,height) ||
               !owner_session->menu.apply(MenuNavAction::NextTab) ||
               !owner_session->menu.apply(MenuNavAction::NextTab))
                return JNI_FALSE;
            owner_session->configured=true;
        }
        if(owner_session->menu.tab()!=MenuTab::Visual)
            return JNI_FALSE;
        if(owner_session->world_effects &&
           owner_session->world_effects->source_sequence==
               owner_session->source_sequence &&
           owner_session->world_effects->world_generation==
               owner_session->world_generation) {
            // The original Boolean widgets are only visibly painted if
            // Anti Debuff is expanded in the real retained WGL menu.
            // Source-only navigation is allowed here, not gameplay input.
            if(!owner_session->world_effects_expanded) {
                constexpr std::size_t antiIndex=27u;
                for(std::size_t n=0;n<official_module_catalog().size() &&
                    owner_session->menu.focused_row()!=
                        std::optional<std::size_t>(antiIndex);++n)
                    if(!owner_session->menu.apply(
                            MenuNavAction::NextRow))return JNI_FALSE;
                if(owner_session->menu.focused_row()!=
                        std::optional<std::size_t>(antiIndex) ||
                   !owner_session->menu.apply(
                        MenuNavAction::ExpandFocused))return JNI_FALSE;
                owner_session->world_effects_expanded=true;
            }
            return owner_session->menu.draw_world_effects_readonly(
                gl,dc,width,height,owner_session->feed,
                *owner_session->world_effects,
                owner_session->source_sequence) ? JNI_TRUE:JNI_FALSE;
        }
        return owner_session->menu.draw_all_from_native_feed(
            gl,dc,width,height,owner_session->feed,
            owner_session->source_sequence) ? JNI_TRUE:JNI_FALSE;
    } catch(...) {return JNI_FALSE;}
}
// R451: Java R450 atomically read the native module owner plus independent
// Effects options in ONE JNI owner call. This independent R419 GL11 DLL
// receives a COPY and may ONLY paint it. No game field, toggle, JNI owner
// settings or input is changed; mismatched module masks are refused.
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorldEffects(
        JNIEnv*,jclass,jlong sequence,jlong generation,
        jint requested,jint active,jint overrideMask,
        jlong revision,jboolean overridden,jboolean blindness,
        jboolean nausea) {
    if(!owned() || !owner_session->world_read_only ||
       !world_masks_valid(sequence,generation,requested,active) ||
       overrideMask<0 || overrideMask>15 ||
       revision<=0 ||
       (overridden!=JNI_TRUE) != ((overrideMask&8)==0) ||
       overridden!=JNI_TRUE ||
       static_cast<std::uint64_t>(sequence)!=owner_session->source_sequence ||
       static_cast<std::uint64_t>(generation)!=owner_session->world_generation)
        return JNI_FALSE;
    const auto source=owner_session->feed.latest();
    if(!source || !source->world_ready ||
       source->source_sequence!=owner_session->source_sequence ||
       source->world_generation!=owner_session->world_generation ||
       source->modules.size()!=kNativeOwnerProbeNames.size() ||
       !make_module_arraylist_display(*source))return JNI_FALSE;
    unsigned currentRequested=0,currentActive=0;
    for(std::size_t i=0;i<kNativeOwnerProbeNames.size();++i) {
        const auto& row=source->modules[i];
        if(std::string_view(row.canonical_name)!=kNativeOwnerProbeNames[i] ||
           row.world_generation!=source->world_generation ||
           (row.active_in_world && !row.requested_enabled))
            return JNI_FALSE;
        if(row.requested_enabled)currentRequested|=(1u<<i);
        if(row.active_in_world)currentActive|=(1u<<i);
    }
    if(currentRequested!=static_cast<unsigned>(requested) ||
       currentActive!=static_cast<unsigned>(active))return JNI_FALSE;
    WorldEffectsReadOnlyReceipt next{
        static_cast<std::uint64_t>(sequence),
        static_cast<std::uint64_t>(generation),
        static_cast<std::uint64_t>(revision),
        true,blindness==JNI_TRUE,nausea==JNI_TRUE};
    const auto old=owner_session->world_effects;
    if(owner_session->held_source_sequence || owner_session->pending_id) {
        // Original Minecraft draws between physical mouse Down/Up.
        // Permit ONLY an identical read-only repaint. A changed
        // source/settings revision cannot hijack a held native toggle.
        return old &&
               next.source_sequence==old->source_sequence &&
               next.world_generation==old->world_generation &&
               next.settings_revision==old->settings_revision &&
               next.blindness==old->blindness &&
               next.nausea==old->nausea ? JNI_TRUE:JNI_FALSE;
    }
    if(old) {
        if(next.settings_revision==old->settings_revision) {
            // Identical repeat publication is harmless; a different
            // source or option cannot silently reuse the same receipt.
            return next.source_sequence==old->source_sequence &&
                   next.world_generation==old->world_generation &&
                   next.blindness==old->blindness &&
                   next.nausea==old->nausea ? JNI_TRUE:JNI_FALSE;
        }
        if(old->settings_revision==
                std::numeric_limits<std::uint64_t>::max() ||
           next.settings_revision!=old->settings_revision+1u)
            return JNI_FALSE;
    } else if(next.settings_revision!=1u)return JNI_FALSE;
    owner_session->world_effects=next;
    return JNI_TRUE;
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectsView(
        JNIEnv* env,jclass) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_effects)return nullptr;
    const auto& state=*owner_session->world_effects;
    const auto source=owner_session->feed.latest();
    if(!source ||
       state.source_sequence!=source->source_sequence ||
       state.world_generation!=source->world_generation)
        return nullptr;
    if(!env)return nullptr;
    const jlong values[6]{
        static_cast<jlong>(state.source_sequence),
        static_cast<jlong>(state.world_generation),
        static_cast<jlong>(state.settings_revision),
        state.overridden?1L:0L,
        state.blindness?1L:0L,
        state.nausea?1L:0L
    };
    jlongArray out=env->NewLongArray(6);
    if(out)env->SetLongArrayRegion(out,0,6,values);
    return out;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativePublishWorld(
        JNIEnv*,jclass,jlong sequence,jlong generation,
        jint requested,jint active) {
    if(!owned() || !owner_session->world_read_only ||
       owner_session->world_source_control ||
       owner_session->pending_id ||
       owner_session->held_source_sequence ||
       !world_masks_valid(sequence,generation,requested,active) ||
       static_cast<std::uint64_t>(generation)!=owner_session->world_generation ||
       owner_session->source_sequence==
           std::numeric_limits<std::uint64_t>::max() ||
       static_cast<std::uint64_t>(sequence)!=
           owner_session->source_sequence+1)
        return JNI_FALSE;
    try {
        const auto next=world_snapshot(
            static_cast<std::uint64_t>(sequence),
            static_cast<std::uint64_t>(generation),
            static_cast<unsigned>(requested),
            static_cast<unsigned>(active));
        if(!owner_session->feed.publish(next))return JNI_FALSE;
        owner_session->source_sequence=next.source_sequence;
        return JNI_TRUE;
    } catch(...) {return JNI_FALSE;}
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldView(
        JNIEnv* env,jclass) {
    if(!owned() || !owner_session->world_read_only)return nullptr;
    const auto source=owner_session->feed.latest();
    if(!source || !source->world_ready ||
       source->source_sequence!=owner_session->source_sequence ||
       source->world_generation!=owner_session->world_generation ||
       source->modules.size()!=kNativeOwnerProbeNames.size() ||
       !make_module_arraylist_display(*source))
        return nullptr;
    unsigned requested=0,active=0;
    for(std::size_t i=0;i<source->modules.size();++i) {
        const auto& row=source->modules[i];
        if(std::string_view(row.canonical_name)!=
                kNativeOwnerProbeNames[i] ||
           row.world_generation!=source->world_generation ||
           (row.active_in_world && !row.requested_enabled))
            return nullptr;
        if(row.requested_enabled)requested|=(1u<<i);
        if(row.active_in_world)active|=(1u<<i);
    }
    return tuple(env,{
        static_cast<jlong>(source->source_sequence),
        static_cast<jlong>(source->world_generation),
        static_cast<jlong>(requested),
        static_cast<jlong>(active),
        static_cast<jlong>(owner_session->menu.drawn_frames())
    });
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeCloseWorld(
        JNIEnv*,jclass) {
    if(!owned() || !owner_session->world_read_only)return JNI_FALSE;
    release_held();
    const bool closed=!owner_session->menu.active() ||
        owner_session->menu.close();
    owner_session->handoff.retire();
    owner_session->feed.retire();
    owner_session.reset();
    return closed?JNI_TRUE:JNI_FALSE;
}
// R420: the original-style GL11 world menu, NOT a vanilla GuiButton,
// authenticates a paired source-stamped click against its actual WGL paint.
// The receipt remains an untrusted request until the SAME R418 Java/JNI
// module manager separately acknowledges it. No C++ gameplay field writes.
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeEnableWorldSourceInput(
        JNIEnv*,jclass) {
    if(!owned() || !owner_session->world_read_only ||
       owner_session->world_source_control ||
       owner_session->configured || owner_session->pending_id ||
       owner_session->world_generation!=1u ||
       owner_session->held_source_sequence)
        return JNI_FALSE;
    owner_session->world_source_control=true;
    return JNI_TRUE;
}
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldSourcePoint(
        JNIEnv* env,jclass,jint width,jint height) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_source_control ||
       owner_session->pending_id || owner_session->held_source_sequence)
        return nullptr;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return nullptr;
    const auto* frame=painted(gl,dc,width,height);
    if(!frame || frame->tab!=MenuTab::Visual)
        return nullptr;
    const auto panel=menu_panel_geometry(
        width,height,frame->appearance.wide,
        MenuPanelMode::CompactOverlay);
    if(!panel)return nullptr;
    constexpr std::size_t index=27u;
    for(std::size_t i=0;i<frame->visible.size();++i) {
        if(frame->visible[i].catalog_index!=index)continue;
        const auto card=menu_module_card_rect(
            *frame,panel->logical_width(),i);
        if(card.y+card.height>
           panel->logical_height()-menu_panel_padding)return nullptr;
        const int px=static_cast<int>(std::lround(
            panel->left+panel->scale*(card.x+card.width-
            menu_card_inner_padding-menu_switch_width+20.0f)));
        const int py=static_cast<int>(std::lround(
            panel->top+panel->scale*(card.y+menu_card_inner_padding+10.0f)));
        if(!matched(*frame,px,py,index))return nullptr;
        const jint values[2]={px,py};
        auto* output=env->NewIntArray(2);
        if(output)env->SetIntArrayRegion(output,0,2,values);
        return output;
    }
    return nullptr;
}
// R453: synthetic fixture locator only. A value returned by this helper
// is never an input event; the real original Minecraft GuiScreen must still
// provide a physical paired Down/Up before Java can propose an edit.
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectPoint(
        JNIEnv* env,jclass,jint width,jint height,jint kind,
        jint guiWidth,jint guiHeight) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_source_control ||
       owner_session->held_source_sequence || owner_session->pending_id ||
       kind<0 || kind>1 || width>1024 || height>768 ||
       guiWidth<=0 || guiHeight<=0 ||
       guiWidth>width || guiHeight>height)
        return nullptr;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return nullptr;
    const auto* frame=painted(gl,dc,width,height);
    if(!frame)return nullptr;
    // R459: R454's fixed 100/141px search floor omitted valid
    // source-painted checkbox cells when Minecraft rescaled/recentered
    // the compact WGL panel. Derive a bounded cell search from the SAME
    // panel geometry as hit_test_menu; do not broaden hit authorization.
    // All per-cell midpoint calculations use signed 64-bit intermediates.
    const auto panel=menu_panel_geometry(
        static_cast<unsigned>(width),static_cast<unsigned>(height),
        frame->appearance.wide,MenuPanelMode::CompactOverlay);
    if(!panel)return nullptr;
    const auto cells=gui_cells_for_painted_panel(
        width,height,guiWidth,guiHeight,static_cast<int>(panel->left),
        static_cast<int>(panel->top),static_cast<int>(panel->width),
        static_cast<int>(panel->height));
    if(!cells)return nullptr;
    for(int gy=cells->first_y;gy<cells->last_y;++gy) {
        const auto cy=(2LL*gy+1)*height/(2LL*guiHeight);
        for(int gx=cells->first_x;gx<cells->last_x;++gx) {
            const auto cx=(2LL*gx+1)*width/(2LL*guiWidth);
            std::size_t control=0;
            if(!read_only_effect_frame(
                    *frame,static_cast<int>(cx),static_cast<int>(cy),&control))
                continue;
            const auto setting=anti_debuff_source_boolean(control);
            if(!setting || static_cast<int>(*setting)!=kind)continue;
            const jint point[2]{
                static_cast<jint>(cx),static_cast<jint>(cy)};
            jintArray out=env->NewIntArray(2);
            if(out)env->SetIntArrayRegion(out,0,2,point);
            return out;
        }
    }
    return nullptr;
}
// R453: original hit-test is only a request CANDIDATE. This separate
// DLL cannot run the Java8 native module owner's settings setter.
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseDown(
        JNIEnv*,jclass,jint width,jint height,jint x,jint y,jlong ms) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_source_control ||
       owner_session->held_source_sequence || owner_session->pending_id ||
       ms<=0)return JNI_FALSE;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return JNI_FALSE;
    const auto* frame=painted(gl,dc,width,height);
    std::size_t index=0;
    if(!frame || !read_only_effect_frame(*frame,x,y,&index) ||
       !owner_session->mouse.press(*frame,MenuPanelMode::CompactOverlay,
           x,y,static_cast<std::uint64_t>(ms),true))
        return JNI_FALSE;
    owner_session->held_effect_control=index;
    owner_session->held_index=67u;
    owner_session->held_tab=MenuTab::Visual;
    owner_session->held_source_sequence=owner_session->source_sequence;
    owner_session->held_ms=static_cast<std::uint64_t>(ms);
    owner_session->held_gl=gl;
    owner_session->held_dc=dc;
    return JNI_TRUE;
}
// [sourceSeq,worldGen,settingsRevision,option0Blind1Nausea,
//  previousBlindness,previousNausea,desired]. Not an ACK.
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldEffectMouseUp(
        JNIEnv* env,jclass,jint width,jint height,jint x,jint y,jlong ms) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_source_control ||
       !owner_session->held_source_sequence ||
       owner_session->held_effect_control==
           std::numeric_limits<std::size_t>::max() ||
       owner_session->held_tab!=MenuTab::Visual)return nullptr;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc) || gl!=owner_session->held_gl ||
       dc!=owner_session->held_dc || ms<=0 ||
       static_cast<std::uint64_t>(ms)<=owner_session->held_ms) {
        release_held();return nullptr;
    }
    const auto* frame=painted(gl,dc,width,height);
    const auto control=owner_session->held_effect_control;
    if(!frame || owner_session->held_source_sequence!=
            owner_session->source_sequence ||
       !read_only_effect_frame(*frame,x,y) ||
       !owner_session->world_effects) {
        release_held();return nullptr;
    }
    const auto receipt=*owner_session->world_effects;
    const auto hit=owner_session->mouse.release(
        *frame,MenuPanelMode::CompactOverlay,x,y,
        static_cast<std::uint64_t>(ms),true);
    release_held(); // no lingering C++ owner-like permission
    if(!hit || hit->kind!=MenuHitKind::RecoveredBooleanPreview ||
       hit->catalog_index!=27u ||
       hit->control_index!=control ||
       !anti_debuff_source_boolean(control) ||
       receipt.source_sequence!=owner_session->source_sequence ||
       receipt.world_generation!=owner_session->world_generation)
        return nullptr;
    const auto setting=*anti_debuff_source_boolean(control);
    const bool old=setting==AntiDebuffGuiSetting::Blindness ?
        receipt.blindness:receipt.nausea;
    const jlong values[7]{
        static_cast<jlong>(receipt.source_sequence),
        static_cast<jlong>(receipt.world_generation),
        static_cast<jlong>(receipt.settings_revision),
        setting==AntiDebuffGuiSetting::Blindness?0L:1L,
        receipt.blindness?1L:0L,
        receipt.nausea?1L:0L,
        old?0L:1L
    };
    jlongArray out=env->NewLongArray(7);
    if(out)env->SetLongArrayRegion(out,0,7,values);
    return out;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldMouseDown(
        JNIEnv*,jclass,jint width,jint height,jint px,jint py,jlong ms) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_source_control ||
       owner_session->pending_id || owner_session->held_source_sequence ||
       ms<=0)return JNI_FALSE;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc))return JNI_FALSE;
    const auto* frame=painted(gl,dc,width,height);
    if(!frame || frame->tab!=MenuTab::Visual ||
       !matched(*frame,px,py,27u))return JNI_FALSE;
    const auto source=owner_session->feed.latest();
    if(!source || !source->world_ready ||
       source->world_generation!=owner_session->world_generation ||
       source->source_sequence!=owner_session->source_sequence ||
       !make_module_arraylist_display(*source))return JNI_FALSE;
    if(!owner_session->menu.focus_painted_native_toggle(
            owner_session->feed,gl,dc,width,height,px,py,
            owner_session->source_sequence) ||
       !owner_session->mouse.press(
           *frame,MenuPanelMode::CompactOverlay,px,py,
           static_cast<std::uint64_t>(ms),true))
        return JNI_FALSE;
    owner_session->held_index=27u;
    owner_session->held_tab=MenuTab::Visual;
    owner_session->held_source_sequence=owner_session->source_sequence;
    owner_session->held_ms=static_cast<std::uint64_t>(ms);
    owner_session->held_gl=gl;
    owner_session->held_dc=dc;
    return JNI_TRUE;
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldMouseUp(
        JNIEnv* env,jclass,jint width,jint height,jint px,jint py,jlong ms) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_source_control ||
       !owner_session->held_source_sequence ||
       owner_session->held_index!=27u ||
       owner_session->held_tab!=MenuTab::Visual)return nullptr;
    HGLRC gl=nullptr;HDC dc=nullptr;
    if(!surface(width,height,gl,dc) || gl!=owner_session->held_gl ||
       dc!=owner_session->held_dc || ms<=0 ||
       static_cast<std::uint64_t>(ms)<=owner_session->held_ms) {
        release_held();return nullptr;
    }
    const auto* frame=painted(gl,dc,width,height);
    if(!frame || frame->tab!=MenuTab::Visual ||
       owner_session->held_source_sequence!=owner_session->source_sequence ||
       !matched(*frame,px,py,27u)) {
        release_held();return nullptr;
    }
    const auto hit=owner_session->mouse.release(
        *frame,MenuPanelMode::CompactOverlay,px,py,
        static_cast<std::uint64_t>(ms),true);
    const auto sourceSeq=owner_session->held_source_sequence;
    release_held();
    if(!hit || hit->kind!=MenuHitKind::Toggle ||
       hit->catalog_index!=27u)return nullptr;
    try {
        if(!owner_session->menu.queue_painted_native_hit(
                owner_session->handoff,owner_session->feed,
                gl,dc,width,height,*hit,sourceSeq))
            return nullptr;
        const auto requested=owner_session->handoff.take_on_module_owner_if_current(owner_session->feed);
        if(!requested ||
           requested->observed_source_sequence!=sourceSeq ||
           requested->world_generation!=owner_session->world_generation ||
           requested->canonical_name!="Anti Debuff")
            return nullptr;
        owner_session->pending_id=requested->id;
        owner_session->pending_index=27u;
        owner_session->pending_target=requested->enable;
        return tuple(env,{
            static_cast<jlong>(requested->id),
            requested->enable?1L:0L,
            static_cast<jlong>(requested->observed_source_sequence),
            static_cast<jlong>(requested->world_generation),
            27L
        });
    } catch(...) {return nullptr;}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldAck(
        JNIEnv*,jclass,jlong sourceId,jlong sourceSequence,
        jlong generation,jboolean requested,jboolean active) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_source_control ||
       sourceId<=0 || sourceSequence<2 || generation<=0 ||
       owner_session->pending_id!=static_cast<std::uint64_t>(sourceId) ||
       owner_session->pending_index!=27u ||
       owner_session->pending_target!=(requested==JNI_TRUE) ||
       requested!=active ||
       static_cast<std::uint64_t>(sourceSequence)!=
           owner_session->source_sequence ||
       static_cast<std::uint64_t>(generation)!=
           owner_session->world_generation ||
       owner_session->source_sequence==
           std::numeric_limits<std::uint64_t>::max())
        return JNI_FALSE;
    try {
        const auto previous=owner_session->feed.latest();
        if(!previous || !previous->world_ready ||
           previous->source_sequence!=owner_session->source_sequence ||
           previous->world_generation!=owner_session->world_generation ||
           previous->modules.size()!=kNativeOwnerProbeNames.size())
            return JNI_FALSE;
        auto next=*previous;
        const auto slot=std::find_if(
            next.modules.begin(),next.modules.end(),
            [](const ModuleArrayListState& row){
                return row.canonical_name=="Anti Debuff";
            });
        if(slot==next.modules.end() ||
           slot->requested_enabled==(requested==JNI_TRUE))
            return JNI_FALSE;
        slot->requested_enabled=requested==JNI_TRUE;
        slot->active_in_world=active==JNI_TRUE;
        next.source_sequence++;
        if(!owner_session->handoff.acknowledge_on_module_owner(
                static_cast<std::uint64_t>(sourceId),next,
                owner_session->feed))
            return JNI_FALSE;
        owner_session->source_sequence=next.source_sequence;
        owner_session->pending_id=0;
        owner_session->pending_index=67u;
        return JNI_TRUE;
    } catch(...) {return JNI_FALSE;}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_forgegui_R419WorldNativeGl11_nativeWorldCancel(
        JNIEnv*,jclass) {
    if(!owned() || !owner_session->world_read_only ||
       !owner_session->world_source_control ||
       owner_session->pending_id)return JNI_FALSE;
    release_held();
    return JNI_TRUE;
}
#endif
