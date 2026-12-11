#pragma once
#ifdef _WIN32
#define WIN32_LEAN_AND_MEAN
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include <windows.h>
#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/menu_bounded_painted_row_receipt.hpp"
#include "slinkywinky/windows_menu_gl11.hpp"
#include "slinkywinky/module_arraylist.hpp"
#include <string_view>
#include <cstdint>
#include <thread>

namespace slinkywinky {
/**
 * R70: bounded, graphics-owner admission bridge for a *future* verified
 * render callback. Contexts are supplied by the caller: no hooks, no JVM,
 * no Minecraft name guesses, no ownership or replacement of WGL resources.
 *
 * A session must be explicitly closed by the original owner before a
 * changed HGLRC/HDC can be accepted; stale tokens never reopen it.
 */
class MenuNavigation;
class AntiDebuffGuiSettingsFeed;
struct WorldEffectsReadOnlyReceipt;
class WglMenuOverlayHost {
public:
    bool open(HGLRC context,HDC dc,unsigned width,unsigned height) noexcept;
    bool resize(unsigned width,unsigned height) noexcept;
    bool draw(const MenuState& menu,
              const MenuProfileBridge* profile=nullptr); // preserved R70/R76 ABI
    bool draw(const MenuState& menu,const MenuProfileBridge* profile,
              MenuGL11Mode mode); // R93 ABI retained
    bool draw(const MenuState& menu,const MenuProfileBridge* profile,
              MenuGL11Mode mode,const MenuNavigation* navigation); // R96 focus
    // R511: same-frame bounded GL11 paint + immutable read-only rows.
    // No original game mouse owner or native module activation.
    bool draw_bounded_preview_rows(const MenuState& menu,
        const MenuProfileBridge* profile,
        BoundedPaintedRowReceipt& result);
    // R515: native observation is REAL but explicitly read-only.
    // Paint exactly one disabled Sprint row on the original Move tab,
    // with no MenuNativeOwnerPaint and no module request permissions.
    bool draw_bounded_readonly_sprint_rows(
        const MenuState& menu,const MenuProfileBridge* profile,
        const MenuNativeReadOnlySprintPaint& source,
        BoundedPaintedRowReceipt& result);
    // R217: presentation-only acknowledged Sprint switch override.
    // Caller must validate the source; no profile or gameplay write.
    // The input-owner retained frame remains preview-only.
    bool draw(const MenuState& menu,const MenuProfileBridge* profile,
              MenuGL11Mode mode,const MenuNavigation* navigation,
              std::optional<bool> acknowledged_sprint);
    // R399: owner-published, exact-source-sequence GL11 switch state.
    // The local GUI preview and source hit geometry never change.
    bool draw(const MenuState& menu,const MenuProfileBridge* profile,
              MenuGL11Mode mode,const MenuNavigation* navigation,
              const ModuleArrayListFeed& source,std::string_view canonical,
              std::uint64_t expected_source_sequence);
    // R402: single native publication epoch renders up to four requested
    // switches across the actual visible tab, without local preview writes.
    bool draw(const MenuState& menu,const MenuProfileBridge* profile,
              MenuGL11Mode mode,const MenuNavigation* navigation,
              const ModuleArrayListFeed& source,
              std::uint64_t expected_source_sequence);
    // R447: both original Anti Debuff source settings are painted from
    // the same retained native owner, not from inert widget previews.
    bool draw_with_native_anti_debuff_settings(
        const MenuState& menu,const MenuProfileBridge* profile,
        MenuGL11Mode mode,const MenuNavigation* navigation,
        const ModuleArrayListFeed& source,
        const AntiDebuffGuiSettingsFeed& settings,
        std::uint64_t expected_source_sequence);
    // R451: a different DLL receives R450 JNI values as COPY-ONLY data.
    // This source-stamped paint cannot authorize settings or game input.
    bool draw_with_world_effects_readonly(
        const MenuState& menu,const MenuProfileBridge* profile,
        MenuGL11Mode mode,const MenuNavigation* navigation,
        const ModuleArrayListFeed& source,
        const WorldEffectsReadOnlyReceipt& receipt,
        std::uint64_t expected_source_sequence);
    // R208: render ONLY a validated owner-published module-state feed.
    // No ClickGUI preview flags and no synthetic active toggles.
    bool draw_active_modules(const ModuleArrayListFeed& feed);
    bool close() noexcept;            // allowed after current context loss
    bool active() const noexcept {return session_.attached();}
    std::uint64_t last_sequence() const noexcept {return session_.sequence();}
    WglMenuOverlayHost()=default;
    WglMenuOverlayHost(const WglMenuOverlayHost&)=delete;
    WglMenuOverlayHost& operator=(const WglMenuOverlayHost&)=delete;
private:
    bool current() const noexcept;
    // One graphics-owner viewport preflight for every rendering operation.
    // Rejected calls do not consume frame sequences or change GL state.
    bool matches_viewport(unsigned width,unsigned height) const noexcept;
    bool admitted_viewport() const noexcept;
    MenuRenderSession session_;
    std::thread::id owner_{};
    HGLRC context_=nullptr;
    HDC dc_=nullptr;
    unsigned width_=0;
    unsigned height_=0;
    std::uint64_t last_epoch_=0;
};
} // namespace slinkywinky
#endif
