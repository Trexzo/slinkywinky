#pragma once
#include "slinkywinky/menu.hpp"
#include <cstddef>
#include <optional>

namespace slinkywinky {

class MenuProfileBridge;

// R96: commands are first-party *preview model* inputs, not OS keys or
// Minecraft actions. A separately admitted host may map them later.
enum class MenuNavAction : unsigned char {
    NextTab, PreviousTab, NextRow, PreviousRow,
    ExpandFocused, ToggleFocusedPreview, IncreaseSetting, DecreaseSetting,
    NextSettingsPage, PreviousSettingsPage,
    NextAimPreviewMode, NextTargetPreviewMode,
    NextPiercingControl, PreviousPiercingControl,
    ActivatePiercingControl
};

// Navigation borrows the canonical owner thread from its profile bridge,
// so construction on another thread cannot accidentally assume authority.
// Its only mutations are in inert local configuration.
class MenuNavigation final {
public:
    MenuNavigation(MenuState& menu, MenuProfileBridge& profile);
    bool owns(const MenuState& menu,const MenuProfileBridge& profile) const noexcept;
    // R210: prevent cross-menu identity spoofing in module-control requests.
    bool owns_menu(const MenuState& menu) const noexcept;
    bool owner_thread() const noexcept;
    // R201 modal input fence: keyboard arrows/tab/escape cannot bypass
    // color-only mouse hit routing in the preview session.
    bool color_modal_open() const noexcept;
    bool apply(MenuNavAction action);
    // Standalone preview mouse/tab controls also need to synchronize focus.
    bool select_tab(MenuTab tab);
    bool focus_visible_row(std::size_t catalog_index);
    // Called by a real standalone window on WM_KILLFOCUS. Retires a
    // pending row selection without touching the model or profile; the
    // next keyboard arrow must reselect a visible row before editing.
    bool clear_focus() noexcept;
    // Focus is reported only for an actual visible row. Never leak an old
    // row selection into a different tab or scrolled page.
    std::optional<std::size_t> visible_focus() const;
private:
    bool switch_tab(int direction);
    bool move_row(int direction);
    bool focused_visible(std::size_t* index) const;
    MenuState& menu_;
    MenuProfileBridge& profile_;
    std::optional<std::size_t> focused_;
};

} // namespace slinkywinky
