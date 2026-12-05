#ifndef NOMINMAX
#define NOMINMAX
#endif
#include "slinkywinky/windows_retained_menu_preview.hpp"
#include "slinkywinky/gui_module_control_handoff.hpp"
#include "slinkywinky/gui_anti_debuff_settings_handoff.hpp"
#include "slinkywinky/world_effects_readonly_paint.hpp"
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/menu_numeric_geometry.hpp"
#include "slinkywinky/menu_dropdown_geometry.hpp"
#include "slinkywinky/menu_color_modal_geometry.hpp"
#include "slinkywinky/menu_text_geometry.hpp"
#include <GL/gl.h>
#include <array>
#include <cmath>
#include <limits>
#include <utility>

namespace slinkywinky {
namespace {
// R186: post-paint GL viewport continuity, not merely the expected
// width/height parameters supplied by a caller. No GL state changes.
bool exact_current_viewport(unsigned width,unsigned height) noexcept {
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    return viewport[0]==0 && viewport[1]==0 &&
           viewport[2]==static_cast<GLint>(width) &&
           viewport[3]==static_cast<GLint>(height);
}
// R231: source keybind and text-entry modes route through the same
// owner-verified synthetic LWJGL key ledger.
// Original keybind capture handles an independent key code (rather
// than the profile name text characters). These are exact LWJGL2
// codes mapped to the preexisting preview Win32 VK whitelist.
// Unsupported codes do not clear or mutate a pending capture.
std::optional<std::uint16_t> profile_vk_from_lwjgl(
        unsigned key) noexcept {
    switch(key) {
        case 1u:return 0u;   // Escape: clear existing binding
        case 14u:return 0x08u;
        case 15u:return 0x09u;
        case 28u:return 0x0du;
        // Preserve source distinctions between physical sides when
        // the preview VK whitelist has an independent label for each.
        case 42u:return 0xa0u; case 54u:return 0xa1u;
        case 29u:return 0xa2u; case 157u:return 0xa3u;
        case 56u:return 0xa4u; case 184u:return 0xa5u;
        // LWJGL2 punctuation scan codes, not translated text bytes.
        case 12u:return 0xbdu; // minus
        case 13u:return 0xbbu; // equals / plus
        case 26u:return 0xdbu; // [
        case 27u:return 0xddu; // ]
        case 39u:return 0xbau; // semicolon
        case 40u:return 0xdeu; // apostrophe
        case 41u:return 0xc0u; // grave
        case 43u:return 0xdcu; // backslash
        case 51u:return 0xbcu; // comma
        case 52u:return 0xbeu; // period
        case 53u:return 0xbfu; // slash
        case 57u:return 0x20u;
        case 201u:return 0x21u;
        case 209u:return 0x22u;
        case 207u:return 0x23u;
        case 199u:return 0x24u;
        case 203u:return 0x25u;
        case 200u:return 0x26u;
        case 205u:return 0x27u;
        case 208u:return 0x28u;
        case 210u:return 0x2du;
        case 211u:return 0x2eu;
        case 2u:return 0x31u;case 3u:return 0x32u;
        case 4u:return 0x33u;case 5u:return 0x34u;
        case 6u:return 0x35u;case 7u:return 0x36u;
        case 8u:return 0x37u;case 9u:return 0x38u;
        case 10u:return 0x39u;case 11u:return 0x30u;
        case 16u:return 0x51u;case 17u:return 0x57u;
        case 18u:return 0x45u;case 19u:return 0x52u;
        case 20u:return 0x54u;case 21u:return 0x59u;
        case 22u:return 0x55u;case 23u:return 0x49u;
        case 24u:return 0x4fu;case 25u:return 0x50u;
        case 30u:return 0x41u;case 31u:return 0x53u;
        case 32u:return 0x44u;case 33u:return 0x46u;
        case 34u:return 0x47u;case 35u:return 0x48u;
        case 36u:return 0x4au;case 37u:return 0x4bu;
        case 38u:return 0x4cu;case 44u:return 0x5au;
        case 45u:return 0x58u;case 46u:return 0x43u;
        case 47u:return 0x56u;case 48u:return 0x42u;
        case 49u:return 0x4eu;case 50u:return 0x4du;
        case 59u:case 60u:case 61u:case 62u:case 63u:
        case 64u:case 65u:case 66u:case 67u:case 68u:
            return static_cast<std::uint16_t>(
                0x70u+key-59u); // F1..F10
        case 87u:return 0x7au; // F11
        case 88u:return 0x7bu; // F12
        default:return std::nullopt;
    }
}
// R201: identical logical-position conversion for HSL held-move and
// release. Only hit_test_menu can authorize the actual source modal track.
std::optional<float> color_hsl_ratio_at(
        const MenuRenderFrame& frame,MenuPanelMode mode,
        unsigned width,unsigned height,std::size_t channel,int x) noexcept {
    if(channel>2u)return std::nullopt;
    const auto panel=menu_panel_geometry(
        width,height,frame.appearance.wide,mode);
    if(!panel || panel->scale<=0.0f)return std::nullopt;
    const auto modal=menu_color_modal_geometry(
        panel->logical_width(),panel->logical_height());
    if(!modal)return std::nullopt;
    const auto& bar=modal->hsl[channel];
    if(bar.width<=0.0f)return std::nullopt;
    const float logicalX=(static_cast<float>(x)-panel->left)/
                         panel->scale;
    return std::clamp((logicalX-bar.x)/bar.width,0.0f,1.0f);
}
}
WglRetainedMenuPreview::WglRetainedMenuPreview()
    : profile_(menu_),navigation_(menu_,profile_),
      owner_(std::this_thread::get_id()) {}
bool WglRetainedMenuPreview::configure_compact_before_first_draw(
        bool compact) noexcept {
    if(!owner_thread() || active_ || drawn_frames_!=0 ||
       menu_.modal_input_owned())return false;
    menu_.set_compact(compact);
    return true;
}
bool WglRetainedMenuPreview::owner_thread() const noexcept {
    return owner_==std::this_thread::get_id();
}
void WglRetainedMenuPreview::invalidate_painted_input() noexcept {
    // Caller must already own the pinned render thread. A foreign thread
    // cannot revoke this instance's legitimate painted snapshot.
    pointer_gesture_.cancel();
    held_native_settings_pointer_mode_.reset();
    menu_.cancel_numeric_drag_preview();
    last_drawn_frame_.reset();
    menu_.set_numeric_hover(std::nullopt);
    menu_.set_bind_hover_row(std::nullopt);
    focus_sample_seen_=false;
    had_foreground_=false;
    previous_foreground_=false;
    post_regain_epoch_=false;
    exact_window_focus_.break_sequence();
}
// R182: sequence provenance, not a permission grant. Counters cannot
// overflow because each increment is bounded by the admitted sample count.
void WglRetainedMenuPreview::note_focus_sample(
        bool foreground,bool exact_source_hit) noexcept {
    if(focus_sample_seen_) {
        if(previous_foreground_ && !foreground) {
            ++foreground_losses_;
            post_regain_epoch_=false;
        } else if(!previous_foreground_ && foreground && had_foreground_) {
            ++foreground_regains_;
            post_regain_epoch_=true;
        }
    }
    if(foreground)had_foreground_=true;
    if(foreground && exact_source_hit && post_regain_epoch_)
        ++post_regain_exact_source_hits_;
    previous_foreground_=foreground;
    focus_sample_seen_=true;
}
bool WglRetainedMenuPreview::draw(
    HGLRC context,HDC dc,unsigned width,unsigned height) {
    return draw(context,dc,width,height,std::nullopt);
}
bool WglRetainedMenuPreview::draw(
    HGLRC context,HDC dc,unsigned width,unsigned height,
    std::optional<bool> acknowledged_sprint) {
    return draw_authoritative(context,dc,width,height,
        acknowledged_sprint,nullptr,{},0);
}
bool WglRetainedMenuPreview::draw_from_native_feed(
    HGLRC context,HDC dc,unsigned width,unsigned height,
    const ModuleArrayListFeed& feed,std::string_view canonical,
    std::uint64_t expected_source_sequence) {
    if(expected_source_sequence==0 || canonical.empty())return false;
    return draw_authoritative(context,dc,width,height,
        std::nullopt,&feed,canonical,expected_source_sequence);
}
bool WglRetainedMenuPreview::draw_all_from_native_feed(
    HGLRC context,HDC dc,unsigned width,unsigned height,
    const ModuleArrayListFeed& feed,
    std::uint64_t expected_source_sequence) {
    if(expected_source_sequence==0)return false;
    return draw_authoritative(context,dc,width,height,
        std::nullopt,&feed,{},expected_source_sequence);
}
bool WglRetainedMenuPreview::draw_all_from_native_with_anti_debuff_settings(
    HGLRC context,HDC dc,unsigned width,unsigned height,
    const ModuleArrayListFeed& source,
    const AntiDebuffGuiSettingsFeed& settings,
    std::uint64_t expected_source_sequence) {
    if(expected_source_sequence==0)return false;
    return draw_authoritative(context,dc,width,height,std::nullopt,
        &source,{},expected_source_sequence,&settings);
}
bool WglRetainedMenuPreview::draw_world_effects_readonly(
    HGLRC context,HDC dc,unsigned width,unsigned height,
    const ModuleArrayListFeed& source,
    const WorldEffectsReadOnlyReceipt& receipt,
    std::uint64_t expected_source_sequence) {
    if(expected_source_sequence==0 || !receipt.overridden)return false;
    return draw_authoritative(context,dc,width,height,std::nullopt,
        &source,{},expected_source_sequence,nullptr,&receipt);
}
bool WglRetainedMenuPreview::draw_authoritative(
    HGLRC context,HDC dc,unsigned width,unsigned height,
    std::optional<bool> acknowledged_sprint,
    const ModuleArrayListFeed* native_feed,
    std::string_view canonical,std::uint64_t expected_source_sequence,
    const AntiDebuffGuiSettingsFeed* anti_settings,
    const WorldEffectsReadOnlyReceipt* world_effects) {
    // R185: foreign render callers must never mutate the pinned owner.
    if(!owner_thread())return false;
    // A refusal on the correct thread invalidates both the prior painted
    // hit surface AND any held preview press. Restoring the old WGL context
    // cannot resurrect it: another successful draw is required.
    const auto refuse_paint=[this]() noexcept {
        // R185/R186: a rejected paint never preserves old input geometry
        // or bridges read-only original-window focus chronology.
        invalidate_painted_input();
        return false;
    };
    if((anti_settings && world_effects) ||
       (world_effects && !native_feed))return refuse_paint();
    if(!context || !dc ||
       width<320 || width>8192 || height<240 || height>8192 ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       drawn_frames_==std::numeric_limits<std::uint64_t>::max())
        return refuse_paint();
    if(active_ && (context_!=context || dc_!=dc ||
                   width_!=width || height_!=height))return refuse_paint();
    const bool was_active=active_;
    // Failed paint attempts must not retain previously certified input geometry.
    last_drawn_frame_.reset();
    // First observed frame pins a single original OpenGL render epoch.
    // A changed GL context/viewport requires an explicit new session.
    WglMenuOverlayHost host;
    if(!host.open(context,dc,width,height))return refuse_paint();
    bool rendered=false;
    try {
        if(native_feed) {
            // R447: settings are painted on the identical verified WGL
            // frame as the native module-owner controls, never a later
            // local preview or a separate unpaired GL pass.
            rendered=world_effects ?
                host.draw_with_world_effects_readonly(
                    menu_,&profile_,MenuGL11Mode::CompactOverlay,
                    &navigation_,*native_feed,*world_effects,
                    expected_source_sequence) :
                anti_settings ?
                host.draw_with_native_anti_debuff_settings(
                    menu_,&profile_,MenuGL11Mode::CompactOverlay,
                    &navigation_,*native_feed,*anti_settings,
                    expected_source_sequence) :
                canonical.empty() ?
                    host.draw(menu_,&profile_,MenuGL11Mode::CompactOverlay,
                        &navigation_,*native_feed,expected_source_sequence) :
                    host.draw(menu_,&profile_,MenuGL11Mode::CompactOverlay,
                        &navigation_,*native_feed,canonical,expected_source_sequence);
        } else {
            rendered=host.draw(menu_,&profile_,MenuGL11Mode::CompactOverlay,
                               &navigation_,acknowledged_sprint);
        }
    } catch(...) {rendered=false;}
    const bool closed=host.close(); // same admitted graphics owner
    if(!rendered || !closed)return refuse_paint();
    if(!active_) {
        // Separate source-identified pointer snapshots from WGL paint
        // frames. Both are owner-thread local and pinned to one viewport.
        if(!pointer_frames_.attach(1u,width,height))return refuse_paint();
        context_=context;
        dc_=dc;
        width_=width;
        height_=height;
        active_=true;
    }
    // R180: snapshot ONLY after a successful real GL11 frame. A newly
    // navigated (but not yet drawn) menu cannot expose a source hover target.
    auto rendered_frame=pointer_frames_.next(
        menu_,&profile_,&navigation_);
    if(!rendered_frame)return refuse_paint();
    if(native_feed) {
        const bool admitted=canonical.empty() ?
            apply_all_native_owner_paint_receipts(
                *rendered_frame,*native_feed,expected_source_sequence) :
            apply_native_owner_paint_receipt(
                *rendered_frame,*native_feed,canonical,expected_source_sequence);
        if(!admitted)return refuse_paint();
        if(anti_settings &&
           !apply_anti_debuff_settings_paint_receipt(
               *rendered_frame,*native_feed,*anti_settings,
               expected_source_sequence))return refuse_paint();
        if(world_effects &&
           !apply_world_effects_readonly_paint(
               *rendered_frame,*native_feed,*world_effects,
               expected_source_sequence))return refuse_paint();
    }
    // R399.2: only AFTER a successful matching GL11 paint, the exact
    // authoritative source receipt is copied into the input hit snapshot.
    // A native preview checkbox or stale source frame cannot authorize a
    // physical mouse target. Gesture equality cancels on owner-state drift.
    if(was_active) {
        if(source_visible_draws_==
           std::numeric_limits<std::uint64_t>::max())return refuse_paint();
        if(menu_original_auto_block_range_target(
            *rendered_frame,width,height))++source_visible_draws_;
    }
    last_drawn_frame_=std::move(*rendered_frame);
    drawn_frames_++;
    return true;
}
bool WglRetainedMenuPreview::queue_focused_runtime_toggle(
        GuiModuleControlHandoff& handoff,
        const ModuleArrayListFeed& source,HGLRC context,HDC dc,
        unsigned width,unsigned height,
        std::uint64_t expected_source_sequence) {
    if(!owner_thread() || !active_ || !last_drawn_frame_ ||
       menu_.modal_input_owned() || pointer_gesture_.pending() ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       !exact_current_viewport(width,height))return false;
    // This method only queues a source-backed request. It cannot mutate
    // preview flags, activate game modules, or acknowledge itself.
    return handoff.request_focused_toggle(
        menu_,navigation_,source,expected_source_sequence);
}
// R404: the preexisting navigation-only queue is retained for legacy
// isolated trials; this stricter path binds a real paired mouse release
// to the actual retained GL11 source state before entering the owner queue.
bool WglRetainedMenuPreview::queue_painted_native_hit(
        GuiModuleControlHandoff& handoff,
        const ModuleArrayListFeed& source,HGLRC context,HDC dc,
        unsigned width,unsigned height,const MenuHit& released,
        std::uint64_t expected_source_sequence) {
    if(!owner_thread() || !active_ || !last_drawn_frame_ ||
       expected_source_sequence==0 ||
       menu_.modal_input_owned() || pointer_gesture_.pending() ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       !exact_current_viewport(width,height))
        return false;
    return handoff.request_painted_native_toggle(
        menu_,navigation_,source,*last_drawn_frame_,released,
        expected_source_sequence);
}
// R447: only the externally attested paired GUI-release hit in the exact
// last source-painted WGL frame may become a native settings request.
bool WglRetainedMenuPreview::queue_painted_anti_debuff_setting(
        GuiAntiDebuffSettingsHandoff& handoff,
        const ModuleArrayListFeed& source,
        const AntiDebuffGuiSettingsFeed& settings,
        HGLRC context,HDC dc,unsigned width,unsigned height,
        const MenuHit& released,std::uint64_t expected_source_sequence) {
    if(!owner_thread() || !active_ || !last_drawn_frame_ ||
       expected_source_sequence==0 ||
       menu_.modal_input_owned() || pointer_gesture_.pending() ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       !exact_current_viewport(width,height))return false;
    return handoff.request_painted_boolean_toggle(
        menu_,navigation_,*last_drawn_frame_,released,source,settings,
        expected_source_sequence);
}
// R407: native pointer source determines focus, not the pre-click keyboard
// selection. A visible, immutable, source-owned switch may be selected on
// physical Down; all other source rows and UI controls remain unaffected.
// This doesn't dispatch a toggle: the paired Up still needs R404 admission.
bool WglRetainedMenuPreview::focus_painted_native_toggle(
        const ModuleArrayListFeed& source,HGLRC context,HDC dc,
        unsigned width,unsigned height,int client_x,int client_y,
        std::uint64_t expected_source_sequence) {
    if(!owner_thread() || !active_ || !last_drawn_frame_ ||
       expected_source_sequence==0 ||
       menu_.modal_input_owned() || pointer_gesture_.pending() ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       !exact_current_viewport(width,height))
        return false;
    const auto hit=hit_test_menu(
        *last_drawn_frame_,MenuPanelMode::CompactOverlay,
        client_x,client_y);
    if(!hit || hit->kind!=MenuHitKind::Toggle ||
       hit->tab!=menu_.tab())return false;
    const auto& catalog=official_module_catalog();
    if(hit->catalog_index>=catalog.size() ||
       module_control_capability(
           catalog[hit->catalog_index].name)!=
           ModuleControlCapability::NativeOwnerProbe)
        return false;
    const auto latest=source.latest();
    if(!latest ||
       latest->source_sequence!=expected_source_sequence ||
       !make_module_arraylist_display(*latest))return false;
    const MenuNativeOwnerPaint* receipt=nullptr;
    for(const auto& row:last_drawn_frame_->native_owner_paint) {
        if(row.source_sequence!=expected_source_sequence ||
           row.world_generation!=latest->world_generation)return false;
        if(row.catalog_index==hit->catalog_index) {
            if(receipt)return false;
            receipt=&row;
        }
    }
    if(!receipt)return false;
    const auto matching=std::find_if(
        latest->modules.begin(),latest->modules.end(),
        [&catalog,&hit](const ModuleArrayListState& state) {
            return state.canonical_name==
                catalog[hit->catalog_index].name;
        });
    if(matching==latest->modules.end() ||
       matching->requested_enabled!=receipt->requested_enabled ||
       matching->world_generation!=receipt->world_generation)
        return false;
    // Focus is a scalar, not a layout mutation. The MenuMouseGesture still
    // independently requires identical press/release source frames.
    return navigation_.focus_visible_row(hit->catalog_index) &&
        navigation_.visible_focus()==
            std::optional<std::size_t>(hit->catalog_index);
}
bool WglRetainedMenuPreview::apply(MenuNavAction action) {
    // Refuse while a popup owns input, before discarding painted hit
    // geometry. A rejected background command cannot poison popup clicks.
    if(!active_ || !owner_thread() || menu_.modal_input_owned() ||
       accepted_actions_==std::numeric_limits<std::uint64_t>::max() ||
       refused_actions_==std::numeric_limits<std::uint64_t>::max())
        return false;
    // Navigation invalidates held gestures AND the last-painted hit surface.
    pointer_gesture_.cancel();
    held_native_settings_pointer_mode_.reset();
    menu_.cancel_numeric_drag_preview();
    last_drawn_frame_.reset();
    if(!navigation_.apply(action)) {
        refused_actions_++;
        return false;
    }
    accepted_actions_++;
    return true;
}
bool WglRetainedMenuPreview::scroll_visible(
        int delta,std::size_t visible_limit) noexcept {
    if(!owner_thread() || !active_ || menu_.modal_input_owned() ||
       visible_limit==0u || visible_limit>8u)return false;
    if(wglGetCurrentContext()!=context_ || wglGetCurrentDC()!=dc_ ||
       !exact_current_viewport(width_,height_)) {
        invalidate_painted_input();
        return false;
    }
    if(!profile_.scroll_by_visible(delta,visible_limit))return false;
    invalidate_painted_input();
    return true;
}
bool WglRetainedMenuPreview::fixture_begin_keyboard(
        std::uint64_t epoch,MenuInputHandoffLedger& ledger,
        MenuKeyboardRouter& router) {
    // R191: native retained-GUI integration of OFFLINE first-party models.
    // Caller owns router so WglRetainedMenuPreview ABI/layout is unchanged.
    if(!owner_thread() || !active_ || !last_drawn_frame_ ||
       pointer_gesture_.pending() || epoch==0 ||
       !router.fixture_routes(navigation_) ||
       ledger.phase()!=InputHandoffPhase::MenuFixture ||
       ledger.epoch()!=epoch)
        return false;
    if(wglGetCurrentContext()!=context_ || wglGetCurrentDC()!=dc_ ||
       !exact_current_viewport(width_,height_)) {
        ledger.abort();
        invalidate_painted_input();
        return false;
    }
    return router.begin(epoch,true,true);
}

MenuKeyOutcome WglRetainedMenuPreview::fixture_keyboard_event(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        std::uint64_t epoch,MenuInputHandoffLedger& ledger,
        MenuKeyboardRouter& router,
        unsigned lwjgl_key,bool down,bool foreground_verified) {
    return fixture_keyboard_typed_event(
        context,dc,width,height,epoch,ledger,router,
        lwjgl_key,down,foreground_verified,{});
}
MenuKeyOutcome WglRetainedMenuPreview::fixture_keyboard_typed_event(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        std::uint64_t epoch,MenuInputHandoffLedger& ledger,
        MenuKeyboardRouter& router,
        unsigned lwjgl_key,bool down,bool foreground_verified,
        std::string_view typed_chars) {
    constexpr MenuKeyOutcome denied{
        MenuKeyDelivery::Quarantined,false,false};
    if(!owner_thread() || !active_ || epoch==0 ||
       !router.fixture_routes(navigation_) ||
       router.epoch()!=epoch || ledger.epoch()!=epoch)
        return denied;
    const bool exact_wgl=context && dc && context==context_ && dc==dc_ &&
       width==width_ && height==height_ &&
       wglGetCurrentContext()==context && wglGetCurrentDC()==dc;
    if(!exact_wgl || !exact_current_viewport(width,height)) {
        ledger.abort();
        router.event(lwjgl_key,down,false,false,true);
        invalidate_painted_input();
        return denied;
    }
    const bool draining=ledger.phase()==InputHandoffPhase::Draining;
    if(ledger.phase()!=InputHandoffPhase::MenuFixture && !draining)
        return denied;
    if(!draining && (pointer_gesture_.pending() ||
                     (down && !last_drawn_frame_))) {
        // Never accept simultaneous fixture keyboard and held mouse.
        ledger.abort();
        router.event(lwjgl_key,down,false,false,true);
        invalidate_painted_input();
        return denied;
    }
    // R201: the synthetic menu owner can edit color hex using paired
    // rising LWJGL keys, without forwarding any event to Minecraft.
    const bool rising=down &&
        !ledger.tracked_down(InputHandoffDevice::Keyboard,lwjgl_key);
    const bool profileNameEditing=menu_.profile_name_focused();
    const bool profileBindCapturing=
        menu_.profile_bind_capture_index().has_value();
    const bool moduleBindCapturing=
        menu_.bind_capture_index().has_value();
    const bool recoveredTextEditing=
        menu_.focused_text_widget().has_value();
    const bool colorModal=menu_.color_popup_owner().has_value();
    const bool searchModal=menu_.dropdown_preview() &&
        menu_.dropdown_preview()->kind==MenuDropdownKind::RecoveredChoice &&
        menu_source_large_optional_choice(
            menu_.dropdown_preview()->widget_index);
    const auto route=ledger.simulate(
        {InputHandoffDevice::Keyboard,lwjgl_key,down},
        true,foreground_verified,!draining,true);
    if(draining) {
        router.event(lwjgl_key,down,foreground_verified,true,false);
        return denied;
    }
    if(route!=InputHandoffRoute::MenuFixtureOnly) {
        router.event(lwjgl_key,down,false,false,true);
        invalidate_painted_input();
        return denied;
    }
    const auto outcome=router.event(
        lwjgl_key,down,foreground_verified,true,true);
    if(outcome.delivery!=MenuKeyDelivery::MenuExclusive) {
        ledger.abort();
        invalidate_painted_input();
        return denied;
    }
    if(profileNameEditing && rising) {
        bool changed=false;
        if(lwjgl_key==1u) {
            changed=menu_.blur_profile_name_preview();
        } else if(lwjgl_key==14u) {
            changed=menu_.erase_profile_name_preview();
        } else if(lwjgl_key==28u) {
            // Source text-edit confirmation: create only a bounded,
            // in-memory profile. No file or original runtime action.
            changed=menu_.create_profile_preview();
        } else if(!typed_chars.empty() && typed_chars.size()<=4u) {
            // Source InEv.ch[4] is the only source of printable text.
            // Zero terminates the input event. A keycode alone does NOT
            // synthesize text (e.g., Ctrl+A must not append an "A").
            // Never append bytes after NUL, and never decode a
            // punctuation keycode as an arbitrary visible character.
            for(const char c:typed_chars) {
                if(c=='\0')break;
                const std::string_view one(&c,1u);
                if(menu_.append_profile_name_preview(one))
                    changed=true;
            }
        }
        if(changed)invalidate_painted_input();
        return {MenuKeyDelivery::MenuExclusive,false,changed};
    }
    if(profileBindCapturing && rising) {
        const auto code=profile_vk_from_lwjgl(lwjgl_key);
        const bool changed=code &&
            menu_.commit_profile_bind_capture(*code);
        if(changed)invalidate_painted_input();
        return {MenuKeyDelivery::MenuExclusive,false,changed};
    }
    // R234: source-key capture for module rows uses the same
    // whitelisted LWJGL->VK mapping as Profiles, but commits ONLY
    // to the inert module bind preview (not Minecraft keybinds).
    if(moduleBindCapturing && rising) {
        const auto code=profile_vk_from_lwjgl(lwjgl_key);
        const bool changed=code && menu_.commit_bind_capture(*code);
        if(changed)invalidate_painted_input();
        return {MenuKeyDelivery::MenuExclusive,false,changed};
    }
    if(recoveredTextEditing && rising) {
        bool changed=false;
        if(lwjgl_key==1u || lwjgl_key==28u) {
            // Escape/Enter release the source text owner, without
            // changing tabs, closing the GUI, or touching gameplay.
            changed=menu_.blur_recovered_text_preview();
        } else if(lwjgl_key==14u) {
            changed=menu_.erase_recovered_text_preview();
        } else if(!typed_chars.empty()) {
            // R235: validate and commit the entire bounded source event
            // together, including the 128-byte limit. Never append a
            // partial prefix after invalid UTF-8 or at field capacity.
            changed=menu_.append_recovered_text_event_preview(typed_chars);
        }
        if(changed)invalidate_painted_input();
        return {MenuKeyDelivery::MenuExclusive,false,changed};
    }
    if(colorModal && rising) {
        // Original color picker remains isolated from game input.
        const bool handled=menu_.color_popup_key(lwjgl_key);
        if(handled)invalidate_painted_input();
        return {MenuKeyDelivery::MenuExclusive,false,handled};
    }
    if(searchModal && rising) {
        // Original source delivers up to four UTF-8/ASCII bytes in an
        // independently verified typed payload. Explicit characters
        // suppress US-only keycode fallback even if source rejects them.
        const bool handled=
            (lwjgl_key==1u || lwjgl_key==14u)?
            menu_.search_preview_popup_key(lwjgl_key):
            (!typed_chars.empty()?
             menu_.append_search_preview_popup_text(typed_chars):
             menu_.search_preview_popup_key(lwjgl_key));
        if(handled)invalidate_painted_input();
        return {MenuKeyDelivery::MenuExclusive,false,handled};
    }
    if(outcome.action_applied)
        invalidate_painted_input();
    return outcome;
}

const MenuRenderFrame* WglRetainedMenuPreview::fixture_painted_frame(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept {
    if(!owner_thread() || !active_ || !last_drawn_frame_ ||
       !context || !dc || context_!=context || dc_!=dc ||
       width_!=width || height_!=height ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       !exact_current_viewport(width,height))return nullptr;
    return &*last_drawn_frame_;
}
std::optional<std::uint32_t>
WglRetainedMenuPreview::fixture_color_popup_rgb(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept {
    if(!fixture_painted_frame(context,dc,width,height))
        return std::nullopt;
    const auto picker=menu_.color_popup_model();
    return picker?picker->current():std::nullopt;
}
bool WglRetainedMenuPreview::fixture_end_keyboard(
        MenuInputHandoffLedger& ledger,MenuKeyboardRouter& router) {
    if(!owner_thread() || !active_ ||
       !router.fixture_routes(navigation_) ||
       ledger.phase()!=InputHandoffPhase::MenuFixture ||
       ledger.epoch()!=router.epoch() ||
       !router.end())return false;
    invalidate_painted_input();
    return ledger.close(true);
}
bool WglRetainedMenuPreview::fixture_drain_release(
        MenuInputHandoffLedger& ledger,MenuKeyboardRouter& router,
        InputHandoffDevice device,unsigned code) noexcept {
    // R193: a late synthetic release after closing the WGL menu is
    // quarantined. Do not require a current GL context, window focus or
    // even active_ here: the disposable preview may already be closed.
    if(!owner_thread() || !router.fixture_routes(navigation_) ||
       ledger.phase()!=InputHandoffPhase::Draining ||
       ledger.epoch()==0 || router.epoch()!=ledger.epoch() ||
       !ledger.tracked_down(device,code))
        return false;
    const auto result=ledger.simulate(
        {device,code,false},false,false,false,false);
    if(result!=InputHandoffRoute::Quarantined ||
       ledger.phase()!=InputHandoffPhase::Draining)
        return false;
    if(device==InputHandoffDevice::Keyboard) {
        const auto routed=router.event(
            code,false,false,false,false);
        return routed.delivery==MenuKeyDelivery::Quarantined &&
               !routed.action_applied && !routed.request_close;
    }
    // The preview's synthetic mouse gesture was canceled on close.
    // Never call pointer(), hit-test, or update the native profile here.
    pointer_gesture_.cancel();
    held_native_settings_pointer_mode_.reset();
    return true;
}

bool WglRetainedMenuPreview::fixture_finish_restore(
        MenuInputHandoffLedger& ledger,MenuKeyboardRouter& router,
        bool menu_closed,bool all_controls_released,
        bool original_dispatch_restored) noexcept {
    if(!owner_thread() || !router.fixture_routes(navigation_) ||
       ledger.epoch()==0 || router.epoch()!=ledger.epoch() ||
       (ledger.phase()!=InputHandoffPhase::Draining &&
        ledger.phase()!=InputHandoffPhase::Revoked) ||
       !menu_closed || !all_controls_released ||
       !original_dispatch_restored ||
       (ledger.phase()==InputHandoffPhase::Draining &&
        !ledger.tracked_released()))
        return false;
    // A revoke can leave the separate synthetic keyboard model active.
    // Explicitly revoke it before letting the separately attested host
    // restoration reset both models; no original handler is called.
    if(router.active())
        router.event(0,false,false,false,true);
    if(!router.fixture_idle() &&
       !router.release_after_abort(
           menu_closed,all_controls_released,original_dispatch_restored))
        return false;
    return ledger.restore(
        menu_closed,all_controls_released,original_dispatch_restored);
}

bool WglRetainedMenuPreview::fixture_pointer_event(
        RetainedPointerPhase phase,HGLRC context,HDC dc,
        unsigned width,unsigned height,std::uint64_t epoch,
        MenuInputHandoffLedger& ledger,MenuKeyboardRouter& router,
        int x,int y,std::uint64_t monotonic_ms,
        bool foreground_verified) {
    // R192: synthetic model integration ONLY. This is deliberately absent
    // from original Minecraft JNI and Java agent input dispatch.
    if(!owner_thread() || !active_ || !router.fixture_routes(navigation_) ||
       !epoch || router.epoch()!=epoch || ledger.epoch()!=epoch)
        return false;
    const auto reject=[&]() {
        ledger.abort();
        pointer_gesture_.cancel();
        invalidate_painted_input();
        return false;
    };
    if(ledger.phase()!=InputHandoffPhase::MenuFixture ||
       !router.active())return reject();
    if(phase==RetainedPointerPhase::Cancel)return reject();
    if(!context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       !exact_current_viewport(width,height) ||
       !foreground_verified || !monotonic_ms)return reject();
    const bool is_down=phase==RetainedPointerPhase::Down;
    const bool is_up=phase==RetainedPointerPhase::Up;
    const bool is_move=phase==RetainedPointerPhase::Move;
    if(!is_down && !is_up && !is_move)return reject();
    // Only a fresh left mouse Down with EVERY key/button released may
    // start. Duplicate Down and orphan Up (or Move) fail closed.
    const bool held=ledger.tracked_down(InputHandoffDevice::Mouse,0);
    if(is_down ? (!ledger.tracked_released() || pointer_gesture_.pending() ||
                  !last_drawn_frame_) : !held)
        return reject();
    if((is_up || is_move) && !pointer_gesture_.pending())
        return reject();
    // Ledger attests a synthetic button edge BEFORE mutating preview.
    if(!is_move) {
        const auto route=ledger.simulate(
            {InputHandoffDevice::Mouse,0,is_down},
            true,true,true,true);
        if(route!=InputHandoffRoute::MenuFixtureOnly)
            return reject();
    }
    if(!pointer(phase,context,dc,width,height,x,y,monotonic_ms,true,true))
        return reject();
    return true;
}

bool WglRetainedMenuPreview::pointer(
        RetainedPointerPhase phase,HGLRC context,HDC dc,
        unsigned width,unsigned height,int x,int y,
        std::uint64_t monotonic_ms,bool exclusive_dispatch_attested,
        bool foreground_verified) {
    return pointer_impl(phase,context,dc,width,height,x,y,
        monotonic_ms,exclusive_dispatch_attested,foreground_verified,
        nullptr,nullptr,nullptr,0);
}
bool WglRetainedMenuPreview::pointer_with_native_anti_debuff_settings(
        RetainedPointerPhase phase,HGLRC context,HDC dc,
        unsigned width,unsigned height,int x,int y,
        std::uint64_t monotonic_ms,bool exclusive_dispatch_attested,
        bool foreground_verified,
        GuiAntiDebuffSettingsHandoff& handoff,
        const ModuleArrayListFeed& source,
        const AntiDebuffGuiSettingsFeed& settings,
        std::uint64_t expected_source_sequence) {
    if(!expected_source_sequence)return false;
    return pointer_impl(phase,context,dc,width,height,x,y,
        monotonic_ms,exclusive_dispatch_attested,foreground_verified,
        &handoff,&source,&settings,expected_source_sequence);
}
bool WglRetainedMenuPreview::pointer_impl(
        RetainedPointerPhase phase,HGLRC context,HDC dc,
        unsigned width,unsigned height,int x,int y,
        std::uint64_t monotonic_ms,bool exclusive_dispatch_attested,
        bool foreground_verified,
        GuiAntiDebuffSettingsHandoff* settings_handoff,
        const ModuleArrayListFeed* authoritative_source,
        const AntiDebuffGuiSettingsFeed* authoritative_settings,
        std::uint64_t expected_source_sequence) {
    if(!owner_thread() || !active_ || drawn_frames_==0)
        return false;
    if(!context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc) {
        invalidate_painted_input(); // Wrong owner/viewport: revoke geometry.
        return false;
    }
    if(phase==RetainedPointerPhase::Cancel) {
        held_native_settings_pointer_mode_.reset();
        menu_.cancel_numeric_drag_preview();
        return pointer_gesture_.cancel();
    }
    // R186: the caller's stale dimensions are insufficient. A game render
    // can change GL_VIEWPORT between valid paints without changing WGL
    // context/DC. Revoke the old painted geometry and held gesture.
    if(!exact_current_viewport(width,height)) {
        invalidate_painted_input();
        return false;
    }
    // R184: even a separately attested test gesture may only target an
    // actually painted frame. Local navigation or a completed click must
    // repaint before another gesture; never synthesize future hit geometry.
    if(!exclusive_dispatch_attested || !foreground_verified ||
       !monotonic_ms || !pointer_frames_.attached() || !last_drawn_frame_) {
        pointer_gesture_.cancel(); // Fail closed on lost ownership/focus.
        held_native_settings_pointer_mode_.reset();
        menu_.cancel_numeric_drag_preview();
        return false;
    }
    if(phase!=RetainedPointerPhase::Down &&
       phase!=RetainedPointerPhase::Move &&
       phase!=RetainedPointerPhase::Up) {
        pointer_gesture_.cancel();
        held_native_settings_pointer_mode_.reset();
        menu_.cancel_numeric_drag_preview();
        return false;
    }
    // R449: an input edge may not be transferred from preview-only to
    // native settings, nor vice versa, after the physical button is down.
    // The WGL frame and gesture are revoked on any mixed-mode release.
    if(phase!=RetainedPointerPhase::Down &&
       held_native_settings_pointer_mode_ &&
       *held_native_settings_pointer_mode_!=(settings_handoff!=nullptr)) {
        invalidate_painted_input();
        return false;
    }
    const auto& frame=*last_drawn_frame_;
    constexpr auto mode=MenuPanelMode::CompactOverlay;
    // R225: the original draw_slider_track evaluates mouse position on
    // the same frame that activates a track, before the first Move.
    // Reuse this source geometry for both Down and subsequent Move; only
    // the temporary GUI render sidecar changes until verified mouse Up.
    const auto update_held_numeric=[&]() -> bool {
        const auto drag=menu_.numeric_drag_preview();
        if(!drag)return true; // non-numeric input has no numeric sidecar
        const auto panel=menu_panel_geometry(
            width,height,frame.appearance.wide,mode);
        const auto& all=recovered_widget_catalog();
        if(!panel || panel->scale<=0.0f ||
           drag->widget_index>=all.size())return false;
        const auto track=menu_numeric_track_geometry(
            frame,panel->logical_width(),panel->logical_height(),
            drag->catalog_index,drag->widget_index);
        const auto value=track?menu_numeric_value_at_x(
            all[drag->widget_index],*track,
            (static_cast<float>(x)-panel->left)/panel->scale):
            std::nullopt;
        if(!value)return false;
        // An unchanged/quantized step is not a failed input event.
        menu_.move_numeric_drag_preview(*value);
        return true;
    };
    if(phase==RetainedPointerPhase::Down) {
        held_native_settings_pointer_mode_.reset();
        if(!pointer_gesture_.press(frame,mode,x,y,monotonic_ms,true)) {
            menu_.cancel_numeric_drag_preview();
            return false;
        }
        held_native_settings_pointer_mode_=settings_handoff!=nullptr;
        // R224: establish a render-only preview for the source-identified
        // numeric widget. The actual profile and module state remain
        // unchanged until a verified Up.
        const auto hit=hit_test_menu(frame,mode,x,y);
        if(hit && (hit->kind==MenuHitKind::RecoveredSliderPreview ||
                   hit->kind==MenuHitKind::RecoveredRangePreview)) {
            if(!menu_.begin_numeric_drag_preview(
                    hit->catalog_index,hit->control_index,
                    hit->kind==MenuHitKind::RecoveredRangePreview?
                        hit->sub_index:0u) || !update_held_numeric()) {
                invalidate_painted_input();
                return false;
            }
        }
        return true;
    }
    if(phase==RetainedPointerPhase::Move) {
        if(!pointer_gesture_.move(frame,mode,x,y,true)) {
            menu_.cancel_numeric_drag_preview();
            return false;
        }
        // R225: use the same source position mapper as initial Down.
        // A successful Move may repaint repeatedly without persisting.
        if(!update_held_numeric()) {
            invalidate_painted_input();
            return false;
        }
        // R201: while a color HSL track remains the same verified modal
        // hit, update its independent preview HSL on every held move.
        // Other controls remain release-only and side effects are local.
        const auto current=hit_test_menu(frame,mode,x,y);
        if(current && current->kind==MenuHitKind::ColorPopupHsl) {
            const auto ratio=color_hsl_ratio_at(
                frame,mode,width,height,current->control_index,x);
            return ratio &&
                menu_.set_color_popup_hsl_channel(
                    static_cast<unsigned>(current->control_index),*ratio);
        }
        return true;
    }
    const auto hit=pointer_gesture_.release(
        frame,mode,x,y,monotonic_ms,true);
    held_native_settings_pointer_mode_.reset();
    if(!hit) {
        menu_.cancel_numeric_drag_preview();
        return false;
    }
    // R184: slider commit still reads the EXACT painted frame below.
    // Keep the snapshot alive until the entire dispatch returns, then
    // invalidate it even if the local-only profile mutation is refused.
    struct InvalidatePaintOnReturn final {
        std::optional<MenuRenderFrame>& frame;
        MenuState& menu;
        ~InvalidatePaintOnReturn() {
            menu.cancel_numeric_drag_preview();
            frame.reset();
        }
    } invalidate_paint{last_drawn_frame_,menu_};
    // The precise source hit was certified at mouse-down and mouse-up.
    // No arbitrary module values or gameplay input are dispatched.
    switch(hit->kind) {
        // R230: original source-recognized Unload/profile controls were
        // rendered and hit-tested but not wired to the retained WGL
        // dispatcher. The actions below edit *only* the local preview.
        // They do not unload Minecraft, read/write profile files or
        // send a game input event.
        case MenuHitKind::UnloadTab:
            return menu_.open_unload_confirmation_preview();
        case MenuHitKind::ModalClose:
        case MenuHitKind::ModalContinue:
            return menu_.close_unload_confirmation_preview();
        case MenuHitKind::ProfileAction:
            if(hit->control_index>3u)return false;
            return menu_.begin_profile_action_preview(
                hit->catalog_index,
                static_cast<MenuProfileAction>(hit->control_index));
        case MenuHitKind::ProfileModalClose:
            return menu_.cancel_profile_action_preview();
        case MenuHitKind::ProfileModalContinue:
            return menu_.confirm_profile_action_preview();
        // R231: source-painted Profiles controls already have shared
        // renderer/hit geometry; connect them to local preview owners.
        case MenuHitKind::ProfileNameField:
            return menu_.focus_profile_name_preview();
        case MenuHitKind::ProfileCreate:
            return menu_.create_profile_preview();
        case MenuHitKind::ProfileBindChip:
            return menu_.begin_profile_bind_capture(hit->catalog_index);
        case MenuHitKind::Tab:
            return navigation_.select_tab(hit->tab);
        case MenuHitKind::RowBody:
            return navigation_.focus_visible_row(hit->catalog_index);
        case MenuHitKind::Expand:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.toggle_expanded(hit->catalog_index);
        case MenuHitKind::Toggle:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   profile_.toggle(hit->catalog_index);
        // R169: restore already source-validated dropdown hit dispatch.
        // This edits LOCAL preview selection only, never an in-game module.
        case MenuHitKind::AimModeControl:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.open_preview_dropdown(
                       MenuDropdownKind::AimMode,hit->control_index);
        case MenuHitKind::TargetModeControl:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.open_preview_dropdown(
                       MenuDropdownKind::TargetMode,hit->control_index);
        // R233: restore R125's source-targeted Piercing mouse edit path
        // in the real retained WGL dispatcher. Exact painted hit and
        // mouse-up have already been certified by MenuMouseGesture.
        // Only the eight bounded local preview controls are mutable.
        case MenuHitKind::PiercingControl:
            return hit->catalog_index==11u &&
                   hit->control_index<=7u &&
                   navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.select_piercing_control(hit->control_index) &&
                   navigation_.apply(
                       MenuNavAction::ActivatePiercingControl);
        case MenuHitKind::RecoveredChoiceControl:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.open_recovered_choice_preview(
                       hit->catalog_index,hit->control_index);
        case MenuHitKind::RecoveredChoiceClear:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.clear_recovered_choice_preview(
                       hit->catalog_index,hit->control_index);
        // R196: source-backed multiselect was rendered and hit-tested,
        // but the retained WGL dispatch omitted its local popup action.
        // R134's existing MenuState enforces source widget, current
        // settings page, option count and inert preview-only selection.
        case MenuHitKind::RecoveredMultiControl:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.open_recovered_multi_preview(
                       hit->catalog_index,hit->control_index);
        case MenuHitKind::SearchPopupField:
            return menu_.dropdown_preview() &&
                   menu_source_large_optional_choice(
                       menu_.dropdown_preview()->widget_index);
        case MenuHitKind::SearchPopupClose:
            return menu_.close_preview_dropdown();
        case MenuHitKind::SearchPopupOption:
            if(hit->control_index>
                static_cast<std::size_t>(
                    std::numeric_limits<unsigned>::max()))return false;
            return menu_.select_preview_dropdown_option(
                static_cast<unsigned>(hit->control_index));
        case MenuHitKind::DropdownOption:
            if(hit->control_index>
               static_cast<std::size_t>(
                   std::numeric_limits<unsigned>::max()))return false;
            return menu_.select_preview_dropdown_option(
                static_cast<unsigned>(hit->control_index));
        // R197: the original reconstructed WGL menu already draws and
        // hit-tests bound key chips and source-indexed text fields. Route
        // their clicks into the existing INERT first-party preview model.
        // This does not register a bind with Minecraft or capture OS keys.
        case MenuHitKind::BindChip:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.begin_bind_capture(hit->catalog_index);
        case MenuHitKind::BindHold:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.toggle_bind_hold(hit->catalog_index);
        case MenuHitKind::RecoveredTextField:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.focus_recovered_text_preview(
                       hit->catalog_index,hit->control_index);
        // R200: source-pinned GL11 swatches now open the real first-party
        // preview dialog. Modal hits are derived from the painted frame;
        // no OS color chooser, Minecraft key or global profile is touched.
        case MenuHitKind::RecoveredColorSwatch:
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   menu_.open_recovered_color_popup(
                       hit->catalog_index,hit->control_index);
        case MenuHitKind::ColorPopupHexField:
            return menu_.begin_color_popup_hex_edit();
        case MenuHitKind::ColorPopupHsl: {
            const auto ratio=color_hsl_ratio_at(
                frame,mode,width,height,hit->control_index,x);
            return ratio && menu_.set_color_popup_hsl_channel(
                static_cast<unsigned>(hit->control_index),*ratio);
        }
        case MenuHitKind::ColorPopupRecent:
            return hit->control_index<8u &&
                menu_.select_color_popup_recent(
                    static_cast<unsigned>(hit->control_index));
        // R202: source gui_popups.cpp close cross calls
        // set_popup_open(gui,true); only the local preview is committed.
        case MenuHitKind::ColorPopupClose:
            return menu_.close_color_popup(true);
        case MenuHitKind::RecoveredBooleanPreview:
            // R448: an actual paired mouse Up against an owner-painted
            // Anti Debuff effect must NEVER commit a local preview shadow.
            // Queue the native request while the original painted frame is
            // still alive, then the release scope retires hit geometry.
            if(frame.native_anti_debuff_settings_paint &&
               anti_debuff_source_boolean(hit->control_index)) {
                if(!settings_handoff || !authoritative_source ||
                   !authoritative_settings ||
                   expected_source_sequence==0 ||
                   frame.native_anti_debuff_settings_paint->source_sequence!=
                       expected_source_sequence)
                    return false;
                return navigation_.focus_visible_row(hit->catalog_index) &&
                    settings_handoff->request_painted_boolean_toggle(
                        menu_,navigation_,frame,*hit,*authoritative_source,
                        *authoritative_settings,expected_source_sequence);
            }
            return navigation_.focus_visible_row(hit->catalog_index) &&
                   profile_.toggle_recovered_boolean(
                       hit->catalog_index,hit->control_index);
        case MenuHitKind::RecoveredRangePreview: {
            // R196: preserve the handle selected at mouse DOWN, even
            // when dragging over the opposite endpoint. The R133 model
            // quantizes/clamps without changing gameplay or profile data.
            const auto panel=menu_panel_geometry(
                width,height,frame.appearance.wide,mode);
            if(!panel || panel->scale<=0.0f)return false;
            const auto track=menu_numeric_track_geometry(
                frame,panel->logical_width(),panel->logical_height(),
                hit->catalog_index,hit->control_index);
            const auto& catalog=recovered_widget_catalog();
            if(!track || hit->control_index>=catalog.size() ||
               hit->sub_index>1u)return false;
            const float position=
                (static_cast<float>(x)-panel->left)/panel->scale;
            const auto value=menu_numeric_value_at_x(
                catalog[hit->control_index],*track,position);
            return value &&
                navigation_.focus_visible_row(hit->catalog_index) &&
                menu_.set_recovered_range_preview(
                    hit->catalog_index,hit->control_index,
                    hit->sub_index,*value);
        }
        case MenuHitKind::RecoveredSliderPreview: {
            const auto panel=menu_panel_geometry(
                width,height,frame.appearance.wide,mode);
            if(!panel || panel->scale<=0.0f)return false;
            const auto track=menu_numeric_track_geometry(
                frame,panel->logical_width(),panel->logical_height(),
                hit->catalog_index,hit->control_index);
            const auto& catalog=recovered_widget_catalog();
            if(!track || hit->control_index>=catalog.size())return false;
            const float position=
                (static_cast<float>(x)-panel->left)/panel->scale;
            const auto value=menu_slider_value_at_x(
                catalog[hit->control_index],*track,position);
            return value &&
                navigation_.focus_visible_row(hit->catalog_index) &&
                profile_.set_recovered_slider(hit->catalog_index,
                                             hit->control_index,*value);
        }
        default:return false;
    }
}
bool WglRetainedMenuPreview::observe_hover(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        int x,int y,bool foreground_verified,bool buttons_released) {
    // A read-only visual hint, not input ownership. A pending synthetic
    // gesture cannot have its immutable input frame altered by hover.
    if(!owner_thread() || !active_ || !drawn_frames_)return false;
    // R187: reject missing/moved actual WGL ownership before checking
    // pending gestures. A subsequent same-context rebind cannot revive
    // the hit rectangles or a held synthetic press without a new draw.
    if(!context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc) {
        invalidate_painted_input();
        return false;
    }
    // R187: check viewport continuity BEFORE pending(), otherwise a
    // passive read during a held press could silently hide a GL resize.
    if(!exact_current_viewport(width,height)) {
        invalidate_painted_input();
        return false;
    }
    if(pointer_gesture_.pending() ||
       hover_samples_==std::numeric_limits<std::uint64_t>::max() ||
       hover_foreground_==std::numeric_limits<std::uint64_t>::max() ||
       hover_numeric_==std::numeric_limits<std::uint64_t>::max() ||
       hover_bind_==std::numeric_limits<std::uint64_t>::max())return false;
    if(!last_drawn_frame_) {
        // R180: the old image is invalidated by navigation. Count this
        // original WGL observation as EMPTY (preserves 63-frame telemetry)
        // but never hit-test a control that has not yet been painted.
        menu_.set_numeric_hover(std::nullopt);
        menu_.set_bind_hover_row(std::nullopt);
        ++hover_samples_;
        if(foreground_verified)++hover_foreground_;
        note_focus_sample(foreground_verified,false);
        return true;
    }
    std::optional<MenuNumericHover> numeric;
    std::optional<std::size_t> bind;
    bool exactSourceHit=false;
    // R189: a pressed mouse button is possible vanilla GUI/game input.
    // Record actual foreground separately, but do not count a numeric,
    // bind or exact-source hover hit until every sampled button is up.
    if(foreground_verified && buttons_released && x>=0 && y>=0 &&
       static_cast<unsigned>(x)<width &&
       static_cast<unsigned>(y)<height) {
        const auto& frame=*last_drawn_frame_;
        const auto hit=hit_test_menu(
            frame,MenuPanelMode::CompactOverlay,x,y);
        if(hit) {
            if(hit->kind==MenuHitKind::RecoveredSliderPreview ||
               hit->kind==MenuHitKind::RecoveredRangePreview)
                numeric=MenuNumericHover{
                    hit->catalog_index,hit->control_index};
            else if(hit->kind==MenuHitKind::BindChip ||
                    hit->kind==MenuHitKind::BindHold)
                bind=hit->catalog_index;
            if(numeric) {
                const auto source=menu_original_auto_block_range_target(
                    frame,width,height);
                exactSourceHit=source &&
                    source->catalog_index==numeric->catalog_index &&
                    source->widget_index==numeric->widget_index &&
                    source->contains(x,y);
            }
        }
    }
    // The source-typed MenuState validates even these ephemeral hints.
    // Unchanged empty hover is valid observation, not a failed mutation.
    if(numeric && menu_.numeric_hover()!=numeric &&
       !menu_.set_numeric_hover(numeric))return false;
    if(!numeric)menu_.set_numeric_hover(std::nullopt);
    if(bind && menu_.bind_hover_row()!=bind &&
       !menu_.set_bind_hover_row(bind))return false;
    if(!bind)menu_.set_bind_hover_row(std::nullopt);
    ++hover_samples_;
    // A foreground observation may be outside the original game client.
    // Only actual source hit-tests can set numeric/bind hover counters.
    if(foreground_verified)++hover_foreground_;
    if(numeric)++hover_numeric_;
    if(bind)++hover_bind_;
    if(exactSourceHit) {
        if(source_exact_hover_hits_==
           std::numeric_limits<std::uint64_t>::max())return false;
        ++source_exact_hover_hits_;
    }
    note_focus_sample(foreground_verified,exactSourceHit);
    return true;
}
std::optional<MenuSourceHoverTarget>
WglRetainedMenuPreview::source_hover_target(
        HGLRC context,HDC dc,unsigned width,unsigned height) {
    if(!owner_thread() || !active_ || !drawn_frames_)
        return std::nullopt;
    // R187: source read on a lost/moved render owner revokes old hit
    // rectangles. Rebinding identical WGL handles does not revalidate.
    if(!context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       !exact_current_viewport(width,height)) {
        invalidate_painted_input();
        return std::nullopt;
    }
    return last_drawn_frame_?
        menu_original_auto_block_range_target(
            *last_drawn_frame_,width,height):std::nullopt;
}
std::optional<std::array<std::uint64_t,3>>
WglRetainedMenuPreview::source_hover_evidence(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept {
    if(!owner_thread() || !active_ || !drawn_frames_ ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       source_visible_draws_>drawn_frames_ ||
       source_exact_hover_hits_>hover_foreground_ ||
       source_exact_hover_hits_>hover_numeric_)
        return std::nullopt;
    return std::array<std::uint64_t,3>{
        drawn_frames_,source_visible_draws_,source_exact_hover_hits_
    };
}
bool WglRetainedMenuPreview::observe_original_window_focus(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        OriginalWindowFocusState state,bool pointer_admitted) noexcept {
    // One companion OS status per already-admitted passive hover. A
    // missing/repeated sample cannot be used to forge a focus transition.
    if(!owner_thread() || !active_ || !drawn_frames_)return false;
    // R187: no OS focus status may pair with an earlier hover after a
    // genuine WGL binding/DC change or viewport drift. A loss is NOT a
    // sampled OS-background state, so preserve the receipt counters.
    if(!context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       !exact_current_viewport(width,height)) {
        invalidate_painted_input();
        return false;
    }
    if(hover_samples_!=strict_hover_samples_+1 ||
       source_exact_hover_hits_<strict_source_hits_ ||
       source_exact_hover_hits_-strict_source_hits_>1)
        return false;
    const bool hit=source_exact_hover_hits_>strict_source_hits_;
    if(!exact_window_focus_.observe(state,pointer_admitted,hit))
        return false;
    strict_hover_samples_=hover_samples_;
    strict_source_hits_=source_exact_hover_hits_;
    return true;
}
std::optional<std::array<std::uint64_t,6>>
WglRetainedMenuPreview::original_window_focus_evidence(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept {
    if(!owner_thread() || !active_ || !drawn_frames_ ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       strict_hover_samples_!=hover_samples_ ||
       exact_window_focus_.samples()!=hover_samples_)
        return std::nullopt;
    const auto counts=exact_window_focus_.counters();
    if(counts[0]+counts[1]+counts[2]!=hover_samples_ ||
       counts[0]>hover_foreground_ ||
       counts[4]>counts[3] || counts[5]>source_exact_hover_hits_)
        return std::nullopt;
    return counts;
}
std::optional<std::array<std::uint64_t,3>>
WglRetainedMenuPreview::focus_cycle_evidence(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept {
    if(!owner_thread() || !active_ || !drawn_frames_ ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       foreground_losses_>hover_samples_ ||
       foreground_regains_>foreground_losses_ ||
       post_regain_exact_source_hits_>source_exact_hover_hits_ ||
       (foreground_regains_==0 && post_regain_exact_source_hits_!=0))
        return std::nullopt;
    return std::array<std::uint64_t,3>{
        foreground_losses_,foreground_regains_,
        post_regain_exact_source_hits_
    };
}
std::optional<std::array<std::uint64_t,5>>
WglRetainedMenuPreview::hover_evidence(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept {
    if(!owner_thread() || !active_ || !drawn_frames_ ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc ||
       hover_foreground_>hover_samples_ ||
       hover_numeric_>hover_foreground_ ||
       hover_bind_>hover_foreground_ ||
       hover_numeric_+hover_bind_<hover_numeric_ ||
       hover_numeric_+hover_bind_>hover_foreground_)
        return std::nullopt;
    return std::array<std::uint64_t,5>{
        drawn_frames_,hover_samples_,hover_foreground_,
        hover_numeric_,hover_bind_
    };
}
std::optional<MenuNumericHover>
WglRetainedMenuPreview::observed_numeric_hover() const noexcept {
    return owner_thread() && active_?menu_.numeric_hover():std::nullopt;
}
std::optional<std::size_t>
WglRetainedMenuPreview::observed_bind_hover() const noexcept {
    return owner_thread() && active_?menu_.bind_hover_row():std::nullopt;
}
std::optional<std::string> WglRetainedMenuPreview::profile_snapshot(
        HGLRC context,HDC dc,unsigned width,unsigned height) const {
    if(!active_ || !owner_thread() || drawn_frames_==0 ||
       !context || !dc || context!=context_ || dc!=dc_ ||
       width!=width_ || height!=height_ ||
       wglGetCurrentContext()!=context ||
       wglGetCurrentDC()!=dc)
        return std::nullopt;
    const std::string data=serialize_settings(profile_.settings());
    // This strict roundtrip ensures no invalid settings can cross the
    // JNI evidence boundary; no runtime receives or executes this data.
    const auto validated=parse_settings(data);
    if(!validated.valid || data.empty() || data.size()>4096u)
        return std::nullopt;
    return data;
}
bool WglRetainedMenuPreview::close() noexcept {
    if(!owner_thread() || !active_)return false;
    // Every frame uses a stack-local WGL host that is already closed.
    // Drop all held input and the owner-bound snapshot epoch.
    pointer_gesture_.cancel();
    held_native_settings_pointer_mode_.reset();
    menu_.cancel_numeric_drag_preview();
    last_drawn_frame_.reset();
    if(!pointer_frames_.detach())return false;
    context_=nullptr;
    dc_=nullptr;
    width_=height_=0;
    active_=false;
    return true;
}
std::optional<std::size_t> WglRetainedMenuPreview::focused_row() const {
    return owner_thread() && active_?navigation_.visible_focus():std::nullopt;
}
std::optional<std::size_t> WglRetainedMenuPreview::settings_page(
        std::size_t index) const noexcept {
    if(!owner_thread() || !active_ || index>=official_module_catalog().size() ||
       official_module_catalog()[index].tab!=menu_.tab() ||
       !menu_.expanded(index))return std::nullopt;
    return menu_.settings_offset(index);
}
std::optional<unsigned> WglRetainedMenuPreview::aim_preview_mode() const noexcept {
    if(!owner_thread() || !active_)return std::nullopt;
    return menu_.aim_preview_mode();
}
bool WglRetainedMenuPreview::preview_dropdown_open() const noexcept {
    return owner_thread() && active_ &&
           menu_.dropdown_preview().has_value();
}
bool WglRetainedMenuPreview::preview_enabled(std::size_t index) const noexcept {
    return owner_thread() && active_ && profile_.enabled(index);
}
} // namespace slinkywinky
