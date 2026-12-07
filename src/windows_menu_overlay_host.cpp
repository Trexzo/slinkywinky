#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include "slinkywinky/windows_menu_overlay_host.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/gui_anti_debuff_settings_handoff.hpp"
#include "slinkywinky/world_effects_readonly_paint.hpp"
#include <GL/gl.h>
#include <limits>

namespace slinkywinky {
bool WglMenuOverlayHost::current() const noexcept {
    return session_.attached() && owner_==std::this_thread::get_id() &&
           context_!=nullptr && dc_!=nullptr &&
           wglGetCurrentContext()==context_ && wglGetCurrentDC()==dc_;
}
bool WglMenuOverlayHost::open(HGLRC ctx,HDC dc,unsigned w,unsigned h) noexcept {
    if(session_.attached() || ctx==nullptr || dc==nullptr ||
       wglGetCurrentContext()!=ctx || wglGetCurrentDC()!=dc ||
       last_epoch_==std::numeric_limits<std::uint64_t>::max())
        return false;
    // Do not mutate any GL state or increment the epoch on a failed admit.
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(w) ||
       viewport[3]!=static_cast<GLint>(h))
        return false;
    const auto next=last_epoch_+1;
    if(!session_.attach(next,w,h))return false;
    context_=ctx;
    dc_=dc;
    owner_=std::this_thread::get_id();
    width_=w;
    height_=h;
    last_epoch_=next;
    return true;
}
bool WglMenuOverlayHost::resize(unsigned w,unsigned h) noexcept {
    if(!current())return false;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(w) ||
       viewport[3]!=static_cast<GLint>(h))
        return false;
    if(!session_.resize(w,h))return false;
    width_=w;
    height_=h;
    return true;
}
bool WglMenuOverlayHost::draw(const MenuState& menu,
                              const MenuProfileBridge* profile) {
    return draw(menu,profile,MenuGL11Mode::BoundedOverlay);
}
bool WglMenuOverlayHost::draw(const MenuState& menu,
                              const MenuProfileBridge* profile,MenuGL11Mode mode) {
    return draw(menu,profile,mode,nullptr);
}
bool WglMenuOverlayHost::draw(const MenuState& menu,
                              const MenuProfileBridge* profile,MenuGL11Mode mode,
                              const MenuNavigation* navigation) {
    return draw(menu,profile,mode,navigation,std::nullopt);
}
bool WglMenuOverlayHost::draw(const MenuState& menu,
                              const MenuProfileBridge* profile,MenuGL11Mode mode,
                              const MenuNavigation* navigation,
                              std::optional<bool> acknowledged_sprint) {
    if(!current())return false;
    // R70: refuse desynchronized host viewports BEFORE taking a numbered
    // frame snapshot. Context/size mismatches must not consume sequences.
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(width_) ||
       viewport[3]!=static_cast<GLint>(height_))
        return false;
    auto frame=session_.next(menu,profile,navigation);
    if(!frame)return false;
    // R217: the exact same first-party GL11 renderer receives a value-only
    // owner-acknowledged presentation override BEFORE its single draw.
    // Never mutate MenuState, MenuProfileBridge, input geometry or gameplay.
    // Refuse a mismatched tab/row instead of painting a forged module flag.
    if(acknowledged_sprint) {
        if(mode!=MenuGL11Mode::CompactOverlay ||
           frame->tab!=MenuTab::Move)return false;
        bool found=false;
        for(auto& item:frame->visible) {
            if(item.catalog_index==25u && item.title=="Sprint") {
                item.preview_enabled=*acknowledged_sprint;
                found=true;
            }
        }
        if(!found)return false;
    }
    // R96 focus is captured as an immutable scalar at this owner-thread
    // draw boundary; it never changes MenuRenderFrame's published layout.
    const auto focus=navigation?navigation->visible_focus():
                              std::optional<std::size_t>{};
    const auto picker=menu.color_popup_model();
    return draw_menu_gl11(*frame,context_,dc_,mode,focus,
                          picker?&*picker:nullptr);
}

// R511: build read-only row geometry from the EXACT successfully drawn
// bounded GL11 frame (never a separate, guessed or future frame).
bool WglMenuOverlayHost::draw_bounded_preview_rows(
        const MenuState& menu,const MenuProfileBridge* profile,
        BoundedPaintedRowReceipt& result) {
    result=BoundedPaintedRowReceipt{};
    if(!current())return false;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(width_) ||
       viewport[3]!=static_cast<GLint>(height_))return false;
    auto frame=session_.next(menu,profile);
    if(!frame || !frame->native_owner_paint.empty())return false;
    if(!draw_menu_gl11(*frame,context_,dc_,
                       MenuGL11Mode::BoundedOverlay))return false;
    BoundedPaintedRowReceipt copy{};
    if(!bounded_painted_rows_from_frame(*frame,copy))return false;
    result=copy;
    return true;
}

// R515: a read-only real original Sprint owner is displayed at exactly
// the source catalog row. Never insert MenuNativeOwnerPaint, which is a
// separate GUI request/ACK authority model.
bool WglMenuOverlayHost::draw_bounded_readonly_sprint_rows(
        const MenuState& menu,const MenuProfileBridge* profile,
        const MenuNativeReadOnlySprintPaint& source,
        BoundedPaintedRowReceipt& result) {
    result=BoundedPaintedRowReceipt{};
    if(!current() || menu.tab()!=MenuTab::Move ||
       source.catalog_index!=25u ||
       source.source_sequence==0 || source.world_generation==0 ||
       source.requested_enabled || source.active_in_world)
        return false;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(width_) ||
       viewport[3]!=static_cast<GLint>(height_))return false;
    auto frame=session_.next(menu,profile);
    if(!frame || !frame->native_owner_paint.empty() ||
       frame->original_sprint_readonly_paint)return false;
    frame->original_sprint_readonly_paint=source;
    BoundedPaintedRowReceipt paintRows{};
    // Fail BEFORE issuing any GL commands if Sprint is clipped or
    // absent from the source-backed Move page.
    if(!bounded_readonly_sprint_rows_from_frame(
           *frame,source.source_sequence,source.world_generation,
           paintRows))
        return false;
    if(!draw_menu_gl11(*frame,context_,dc_,
                       MenuGL11Mode::BoundedOverlay))return false;
    // The returned identity belongs to this exact frame, not another
    // render session or an inferred interactive GUI owner.
    result=paintRows;
    return true;
}

// R399: the exact same GL11 renderer consumes an immutable owner-feed
// acknowledgement, not MenuState::preview_enabled nor a GUI-local checkbox.
bool WglMenuOverlayHost::draw(
        const MenuState& menu,const MenuProfileBridge* profile,
        MenuGL11Mode mode,const MenuNavigation* navigation,
        const ModuleArrayListFeed& feed,std::string_view canonical,
        std::uint64_t expected_source_sequence) {
    if(!current() || mode!=MenuGL11Mode::CompactOverlay)return false;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(width_) ||
       viewport[3]!=static_cast<GLint>(height_))return false;
    // R399: read source before consuming a numbered render sequence;
    // fail-closed on missing, stale or unregistered module state.
    const auto source=feed.latest();
    if(!source || source->source_sequence!=expected_source_sequence ||
       !make_module_arraylist_display(*source))return false;
    auto frame=session_.next(menu,profile,navigation);
    if(!frame)return false;
    const bool source_painted=canonical.empty() ?
        apply_all_native_owner_paint_receipts(
            *frame,feed,expected_source_sequence) :
        apply_native_owner_paint_receipt(
            *frame,feed,canonical,expected_source_sequence);
    if(!source_painted)return false;
    const auto focus=navigation?navigation->visible_focus():
                              std::optional<std::size_t>{};
    const auto picker=menu.color_popup_model();
    return draw_menu_gl11(*frame,context_,dc_,mode,focus,
                          picker?&*picker:nullptr);
}

// R402: source epoch is identical for all visible native-owned switches.
bool WglMenuOverlayHost::draw(
        const MenuState& menu,const MenuProfileBridge* profile,
        MenuGL11Mode mode,const MenuNavigation* navigation,
        const ModuleArrayListFeed& feed,
        std::uint64_t expected_source_sequence) {
    return draw(menu,profile,mode,navigation,feed,std::string_view{},
                expected_source_sequence);
}

// R447: single real WGL frame with native-authoritative module switches
// AND source-matched original Anti Debuff effect options. The native feed
// and settings publication must share the same source generation/sequence.
bool WglMenuOverlayHost::draw_with_native_anti_debuff_settings(
        const MenuState& menu,const MenuProfileBridge* profile,
        MenuGL11Mode mode,const MenuNavigation* navigation,
        const ModuleArrayListFeed& feed,
        const AntiDebuffGuiSettingsFeed& settings,
        std::uint64_t expected_source_sequence) {
    if(!current() || mode!=MenuGL11Mode::CompactOverlay ||
       expected_source_sequence==0)return false;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(width_) ||
       viewport[3]!=static_cast<GLint>(height_))return false;
    const auto source=feed.latest();
    if(!source || source->source_sequence!=expected_source_sequence ||
       !make_module_arraylist_display(*source))return false;
    const auto flags=settings.latest();
    if(!flags || !flags->overridden ||
       flags->source_sequence!=expected_source_sequence ||
       flags->world_generation!=source->world_generation)return false;
    auto frame=session_.next(menu,profile,navigation);
    if(!frame ||
       !apply_all_native_owner_paint_receipts(
           *frame,feed,expected_source_sequence) ||
       !apply_anti_debuff_settings_paint_receipt(
           *frame,feed,settings,expected_source_sequence))return false;
    const auto focus=navigation?navigation->visible_focus():
                              std::optional<std::size_t>{};
    const auto picker=menu.color_popup_model();
    return draw_menu_gl11(*frame,context_,dc_,mode,focus,
                          picker?&*picker:nullptr);
}

// R451: distinct read-only renderer for a COPY of the R450 Java8 owner
// snapshot crossing into the isolated R419 WGL proof DLL. Never expose
// this receipt through the R447 native settings request/ACK interface.
bool WglMenuOverlayHost::draw_with_world_effects_readonly(
        const MenuState& menu,const MenuProfileBridge* profile,
        MenuGL11Mode mode,const MenuNavigation* navigation,
        const ModuleArrayListFeed& feed,
        const WorldEffectsReadOnlyReceipt& receipt,
        std::uint64_t expected_source_sequence) {
    if(!current() || mode!=MenuGL11Mode::CompactOverlay ||
       expected_source_sequence==0)return false;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(width_) ||
       viewport[3]!=static_cast<GLint>(height_))return false;
    const auto source=feed.latest();
    if(!source || source->source_sequence!=expected_source_sequence ||
       !make_module_arraylist_display(*source))return false;
    auto frame=session_.next(menu,profile,navigation);
    if(!frame ||
       !apply_all_native_owner_paint_receipts(
           *frame,feed,expected_source_sequence) ||
       !apply_world_effects_readonly_paint(
           *frame,feed,receipt,expected_source_sequence))
        return false;
    const auto focus=navigation?navigation->visible_focus():
                              std::optional<std::size_t>{};
    const auto picker=menu.color_popup_model();
    return draw_menu_gl11(*frame,context_,dc_,mode,focus,
                          picker?&*picker:nullptr);
}

bool WglMenuOverlayHost::draw_active_modules(const ModuleArrayListFeed& feed) {
    if(!current())return false;
    // Match the same graphics-owner/viewport admission used by the menu.
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=static_cast<GLint>(width_) ||
       viewport[3]!=static_cast<GLint>(height_))
        return false;
    const auto current_snapshot=feed.latest();
    if(!current_snapshot)return false;
    return draw_module_arraylist_gl11(
        *current_snapshot,context_,dc_,width_,height_);
}

bool WglMenuOverlayHost::close() noexcept {
    // No WGL or OpenGL calls here: allows shutdown if the context was
    // revoked by its owner. Only the admitted render thread may close.
    if(!session_.attached() || owner_!=std::this_thread::get_id())
        return false;
    if(!session_.detach())return false;
    context_=nullptr;
    dc_=nullptr;
    width_=height_=0;
    owner_=std::thread::id{};
    return true;
}
} // namespace slinkywinky
