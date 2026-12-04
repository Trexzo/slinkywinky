#pragma once
#ifdef _WIN32
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_mouse_gesture.hpp"
#include "slinkywinky/menu_keyboard_router.hpp"
#include "slinkywinky/menu_input_handoff_ledger.hpp"
#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/module_arraylist.hpp"
#include "slinkywinky/menu_source_hover_target.hpp"
#include "slinkywinky/windows_menu_overlay_host.hpp"
#include "slinkywinky/original_window_focus_trace.hpp"
#include <array>
#include <cstddef>
#include <cstdint>
#include <optional>
#include <string>
#include <string_view>
#include <thread>

namespace slinkywinky {
// R99: in-game-render-thread-capable, inert menu-state retention.
// R159: the opt-in pointer transaction is a first-party MODEL only;
// there is still NO original Minecraft mouse hook, game input consumption,
// movement, combat, packets, or source-class modification. The model is
// retained across native WGL frames instead of reset each draw.
// First-party pointer events may only be delivered by a separately
// proven, exclusive GUI-input owner. No live original-game hook invokes
// this interface. Cancellation is always allowed for an active owner.
enum class RetainedPointerPhase : unsigned char {
    Down, Move, Up, Cancel
};
class GuiModuleControlHandoff;
class GuiAntiDebuffSettingsHandoff;
class AntiDebuffGuiSettingsFeed;
struct WorldEffectsReadOnlyReceipt;
class WglRetainedMenuPreview final {
public:
    WglRetainedMenuPreview();
    // R405: isolated JNI source-only compact row geometry must be selected
    // BEFORE the first WGL frame, never while a click or render is active.
    // The existing R214 Sprint-preview default remains unchanged.
    bool configure_compact_before_first_draw(bool compact) noexcept;
    // R185: rejected same-owner WGL paints revoke prior hit geometry and
    // cancel held preview gestures. Foreign-thread calls never mutate owner.
    bool draw(HGLRC context,HDC dc,unsigned width,unsigned height);
    // R217: one-pass, render-only Sprint state in verified disposable Forge
    // UI. Never writes to the local menu/profile or hit-test snapshot.
    bool draw(HGLRC context,HDC dc,unsigned width,unsigned height,
              std::optional<bool> acknowledged_sprint);
    // R399: owner-feed paint for any of the four admitted native controls.
    // Only the rendered switch value changes; input geometry stays source.
    bool draw_from_native_feed(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        const ModuleArrayListFeed& feed,std::string_view canonical,
        std::uint64_t expected_source_sequence);
    // R402: apply the same source epoch to all visible native-owner switches.
    bool draw_all_from_native_feed(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        const ModuleArrayListFeed& feed,
        std::uint64_t expected_source_sequence);
    // R447: native-source WGL rendering of the two recovered original
    // Anti Debuff settings. Local preview and click geometry stay inert.
    bool draw_all_from_native_with_anti_debuff_settings(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        const ModuleArrayListFeed& modules,
        const AntiDebuffGuiSettingsFeed& settings,
        std::uint64_t expected_source_sequence);
    // R451: copy-only Java8 world Effects are read-only WGL paint.
    // Cannot enter the R447 native settings request/ACK channel.
    bool draw_world_effects_readonly(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        const ModuleArrayListFeed& modules,
        const WorldEffectsReadOnlyReceipt& receipt,
        std::uint64_t expected_source_sequence);
    bool apply(MenuNavAction action);
    // R210: opt-in source-focused request only, after a separately admitted
    // exclusive GUI gesture; never called by passive original input hooks.
    bool queue_focused_runtime_toggle(GuiModuleControlHandoff& handoff,
        const ModuleArrayListFeed& source,HGLRC context,HDC dc,
        unsigned width,unsigned height,
        std::uint64_t expected_source_sequence=0);
    // R404: paired mouse release has already been accepted against THIS
    // immutable GL11 frame; bind the exact released module identity.
    bool queue_painted_native_hit(
        GuiModuleControlHandoff& handoff,
        const ModuleArrayListFeed& source,HGLRC context,HDC dc,
        unsigned width,unsigned height,const MenuHit& released,
        std::uint64_t expected_source_sequence);
    // R447: an externally authenticated paired Boolean release from the
    // actual WGL-painted source frame may request one native Effects edit.
    // The true module owner still has to revalidate and ACK it.
    bool queue_painted_anti_debuff_setting(
        GuiAntiDebuffSettingsHandoff& handoff,
        const ModuleArrayListFeed& source,
        const AntiDebuffGuiSettingsFeed& settings,
        HGLRC context,HDC dc,unsigned width,unsigned height,
        const MenuHit& released,std::uint64_t expected_source_sequence);
    // R407: physical Minecraft GUI pointer may select a visible native
    // switch directly, but ONLY from the actual source-stamped WGL frame.
    // Focus changes alone preserve hit geometry; no preview or game write.
    bool focus_painted_native_toggle(
        const ModuleArrayListFeed& source,HGLRC context,HDC dc,
        unsigned width,unsigned height,int client_x,int client_y,
        std::uint64_t expected_source_sequence);
    // R200: source-owned compact overlay scroll before color widget hit.
    // Local preview navigation only; no OS wheel or live Minecraft hook.
    bool scroll_visible(int delta,std::size_t visible_limit) noexcept;
    // R191: OFFLINE WGL fixture only. A synthetic R190 handoff ledger can
    // drive the SAME first-party retained GUI's keyboard navigation.
    // These are not hooked into Minecraft's input callback or original
    // LWJGL2 queues. A key action revokes the old painted hit geometry.
    // The router is caller-owned to preserve the retained menu's binary
    // layout. It must be bound to THIS menu's actual navigation instance.
    MenuNavigation& fixture_navigation() noexcept {return navigation_;}
    // R196 read-only disposable fixture receipt: exact WGL-painted source
    // frame. Borrowed pointer expires on redraw, navigation or close.
    // Never exposed to original Minecraft's JNI/event queue.
    const MenuRenderFrame* fixture_painted_frame(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept;
    // R200: read-only exact-WGL-owner observation of the local dialog;
    // no Java/OS key capture or source-graphics mutation.
    std::optional<std::uint32_t> fixture_color_popup_rgb(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept;
    bool fixture_begin_keyboard(std::uint64_t epoch,
        MenuInputHandoffLedger& ledger,MenuKeyboardRouter& router);
    MenuKeyOutcome fixture_keyboard_event(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        std::uint64_t epoch,MenuInputHandoffLedger& ledger,
        MenuKeyboardRouter& router,unsigned lwjgl_key,bool down,
        bool foreground_verified);
    // R228: explicit source event.ch[4] payload for synthetic WGL
    // input. Same ledger/router/WGL checks; no live OS/LWJGL hook.
    MenuKeyOutcome fixture_keyboard_typed_event(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        std::uint64_t epoch,MenuInputHandoffLedger& ledger,
        MenuKeyboardRouter& router,unsigned lwjgl_key,bool down,
        bool foreground_verified,std::string_view typed_chars);
    bool fixture_end_keyboard(MenuInputHandoffLedger& ledger,
                              MenuKeyboardRouter& router);
    // R193: finish a *synthetic* held-key/mouse release after close.
    // No live game or GL context is required; release is quarantined.
    bool fixture_drain_release(MenuInputHandoffLedger& ledger,
        MenuKeyboardRouter& router,InputHandoffDevice device,
        unsigned code) noexcept;
    // External test attestation of both original dispatch restoration and
    // physical release is mandatory. This never restores real handlers.
    bool fixture_finish_restore(MenuInputHandoffLedger& ledger,
        MenuKeyboardRouter& router,bool menu_closed,
        bool all_controls_released,bool original_dispatch_restored) noexcept;
    // R192: test-only *paired* left-button gesture. Must use the same R190
    // ledger and R191 router as native keyboard navigation. No runtime
    // Minecraft input callsite, event injection or vanilla suppression.
    bool fixture_pointer_event(RetainedPointerPhase phase,
        HGLRC context,HDC dc,unsigned width,unsigned height,
        std::uint64_t epoch,MenuInputHandoffLedger& ledger,
        MenuKeyboardRouter& router,int x,int y,
        std::uint64_t monotonic_ms,bool foreground_verified);
    // R159/R184: admitted WGL owner + exact viewport, physical client
    // pixels, monotonic timestamp, attested event exclusivity, foreground
    // AND last successfully painted GL11 hit geometry. Navigation / click
    // invalidation requires another draw. No live original-game input hook.
    bool pointer(RetainedPointerPhase phase,HGLRC context,HDC dc,
                 unsigned width,unsigned height,int x,int y,
                 std::uint64_t monotonic_ms,bool exclusive_dispatch_attested,
                 bool foreground_verified);
    // R448: same certified press/move/release choreography, but a release
    // on native-painted Anti Debuff/Effects must enqueue an exact source-
    // stamped settings request BEFORE its paint snapshot gets retired.
    // No original Minecraft mouse hook is installed by this method.
    bool pointer_with_native_anti_debuff_settings(
        RetainedPointerPhase phase,HGLRC context,HDC dc,
        unsigned width,unsigned height,int x,int y,
        std::uint64_t monotonic_ms,bool exclusive_dispatch_attested,
        bool foreground_verified,
        GuiAntiDebuffSettingsHandoff& handoff,
        const ModuleArrayListFeed& source,
        const AntiDebuffGuiSettingsFeed& settings,
        std::uint64_t expected_source_sequence);
    // R175: actual original-foreground window passive physical cursor to
    // source-validated *visual* hover. NEVER presses, releases or gameplay.
    // R189: production source hover requires all physical mouse buttons
    // sampled RELEASED. Foreground focus remains separately observable.
    // Default preserves disposable synthetic test fixture calls only;
    // original Minecraft always passes the sampled button-state result.
    bool observe_hover(HGLRC context,HDC dc,unsigned width,unsigned height,
                       int x,int y,bool foreground_verified,
                       bool buttons_released=true);
    std::optional<MenuNumericHover> observed_numeric_hover() const noexcept;
    std::optional<std::size_t> observed_bind_hover() const noexcept;
    // R176: counters ONLY. Exact WGL/owner/viewport receipt is the sole
    // source of original-game runtime hover evidence; no raw coordinates,
    // input buttons, game entities, profile data or click permissions.
    std::optional<std::array<std::uint64_t,5>> hover_evidence(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept;
    // R179: one narrowly source-named target, verified against the same
    // native hit_test_menu as the retained GL11 UI. Geometry is read-only,
    // never an event/click input or arbitrary gameplay target.
    std::optional<MenuSourceHoverTarget> source_hover_target(
        HGLRC context,HDC dc,unsigned width,unsigned height);
    // [actual_draws, exact_source_slider_visible_draws,
    //  foreground samples whose cursor hit that exact source slider].
    std::optional<std::array<std::uint64_t,3>> source_hover_evidence(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept;
    // R182: only aggregate render-owner focus-loss/reacquisition sequence
    // counters, plus exact source hits AFTER a verified reacquisition.
    // These never authorize clicks or modify original game input.
    std::optional<std::array<std::uint64_t,3>> focus_cycle_evidence(
        HGLRC context,HDC dc,unsigned width,unsigned height) const noexcept;
    // R183: companion receipt requires a tri-state OS window audit on the
    // same original WGL owner. Invoked after ONE accepted passive hover.
    bool observe_original_window_focus(HGLRC context,HDC dc,
        unsigned width,unsigned height,OriginalWindowFocusState state,
        bool pointer_admitted) noexcept;
    // [OS foreground, OS background, refused, losses, regains, post hits].
    std::optional<std::array<std::uint64_t,6>>
    original_window_focus_evidence(HGLRC context,HDC dc,
        unsigned width,unsigned height) const noexcept;
    bool close() noexcept;
    bool owner_thread() const noexcept;
    bool active() const noexcept {return active_;}
    std::uint64_t drawn_frames() const noexcept {return drawn_frames_;}
    std::uint64_t accepted_actions() const noexcept {return accepted_actions_;}
    std::uint64_t refused_actions() const noexcept {return refused_actions_;}
    MenuTab tab() const noexcept {return menu_.tab();}
    std::size_t scroll() const noexcept {return menu_.scroll();}
    std::optional<std::size_t> focused_row() const;
    // R168: strict source-page read-only receipt. This is local GUI
    // configuration evidence, not a live Minecraft input ownership gate.
    std::optional<std::size_t> settings_page(std::size_t index) const noexcept;
    // R169: read-only isolated GUI mode/popup receipts for owner-thread
    // test acceptance. No Minecraft UI-input or gameplay authority.
    std::optional<unsigned> aim_preview_mode() const noexcept;
    bool preview_dropdown_open() const noexcept;
    bool preview_enabled(std::size_t index) const noexcept;
    // R158: only an active, source-pinned WGL/render owner may inspect the
    // actual typed native profile retained by the in-game GUI.
    // Returns a validated version-1 settings document, never gameplay
    // actions, key states, engine pointers, or user account information.
    std::optional<std::string> profile_snapshot(
        HGLRC context,HDC dc,unsigned width,unsigned height) const;
    WglRetainedMenuPreview(const WglRetainedMenuPreview&)=delete;
    WglRetainedMenuPreview& operator=(const WglRetainedMenuPreview&)=delete;
private:
    bool pointer_impl(RetainedPointerPhase phase,HGLRC context,HDC dc,
        unsigned width,unsigned height,int x,int y,
        std::uint64_t monotonic_ms,bool exclusive_dispatch_attested,
        bool foreground_verified,
        GuiAntiDebuffSettingsHandoff* settings_handoff,
        const ModuleArrayListFeed* authoritative_source,
        const AntiDebuffGuiSettingsFeed* authoritative_settings,
        std::uint64_t expected_source_sequence);
    bool draw_authoritative(
        HGLRC context,HDC dc,unsigned width,unsigned height,
        std::optional<bool> acknowledged_sprint,
        const ModuleArrayListFeed* native_feed,
        std::string_view canonical,std::uint64_t expected_source_sequence,
        const AntiDebuffGuiSettingsFeed* anti_settings=nullptr,
        const WorldEffectsReadOnlyReceipt* world_effects=nullptr);
    MenuState menu_;
    MenuProfileBridge profile_;
    MenuNavigation navigation_;
    MenuMouseGesture pointer_gesture_;
    // R449: pin a Down to the preview-only or native-settings input
    // mode. A different API must not take over its held pointer on Up.
    std::optional<bool> held_native_settings_pointer_mode_{};
    MenuRenderSession pointer_frames_;
    // R180: immutable snapshot of the WGL frame actually painted.
    // Never expose hover geometry from navigation that has not been drawn.
    std::optional<MenuRenderFrame> last_drawn_frame_;
    // R186: an observed post-paint viewport loss cancels model gestures,
    // invalidates old hit rectangles and ends focus chronology. Owner-only.
    void invalidate_painted_input() noexcept;
    std::thread::id owner_;
    HGLRC context_=nullptr;
    HDC dc_=nullptr;
    unsigned width_=0,height_=0;
    std::uint64_t drawn_frames_=0,accepted_actions_=0,refused_actions_=0;
    std::uint64_t hover_samples_=0,hover_foreground_=0,
                  hover_numeric_=0,hover_bind_=0;
    std::uint64_t source_visible_draws_=0,source_exact_hover_hits_=0;
    std::uint64_t foreground_losses_=0,foreground_regains_=0,
                  post_regain_exact_source_hits_=0;
    bool focus_sample_seen_=false,had_foreground_=false,
         previous_foreground_=false,post_regain_epoch_=false;
    // Only invoked after the passive observation has been accepted.
    void note_focus_sample(bool foreground,bool exact_source_hit) noexcept;
    OriginalWindowFocusTrace exact_window_focus_;
    std::uint64_t strict_hover_samples_=0,strict_source_hits_=0;
    bool active_=false;
};
} // namespace slinkywinky
#endif
