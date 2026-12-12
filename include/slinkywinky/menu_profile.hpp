#pragma once
#include "slinkywinky/menu.hpp"
#include "slinkywinky/settings.hpp"
#include <array>
#include <cstddef>
#include <filesystem>
#include <optional>
#include <string>
#include <thread>

namespace slinkywinky {

// First-party configuration binding for modules already modeled by the C++
// engine. This is NOT a gameplay/injection bridge and does not send input.
bool module_has_profile_setting(std::size_t catalog_index) noexcept;

// One bounded, first-party numeric tuning control for each implemented
// module. Values are local profile data, not live gameplay commands.
struct MenuPrimaryParameter {
    const char* name;
    float value;
    float minimum;
    float maximum;
    float step;
    bool integral;
};

// Owner-thread menu controller: only selected, visible, implemented settings
// may change. Unsupported catalog entries remain off and cannot be enabled.
// The resulting ClientSettings are saved for later, separately admitted
// runtime integration; this controller does not activate any game module.
class MenuProfileBridge {
public:
    // Preserve the established standalone bridge constructor ABI.
    explicit MenuProfileBridge(MenuState& menu);
    bool select(MenuTab tab);
    bool scroll_by(int delta);
    bool scroll_by_visible(int delta,std::size_t visible_limit);
    bool toggle(std::size_t catalog_index);
    bool enabled(std::size_t catalog_index) const noexcept;
    // Source-matched numeric controls persist to the existing native
    // ClientSettings, including bounded movement percent/fraction fields.
    // Unmapped recovered controls remain GUI-only.
    // These settings do NOT execute in Minecraft until runtime admission.
    bool set_recovered_slider(std::size_t catalog_index,
                              std::size_t widget_index,float value);
    std::optional<float> recovered_slider_setting(
                              std::size_t widget_index) const noexcept;
    // Source-matched Boolean controls share the canonical typed owner.
    bool toggle_recovered_boolean(std::size_t catalog_index,
                                  std::size_t widget_index);
    std::optional<bool> recovered_boolean_setting(
                              std::size_t widget_index) const noexcept;
    // Canonical existing-popup commit. Unmapped choices retain their
    // original inert preview behavior; the source-identified No Item
    // Release Mode and No Hit Delay Mode dropdowns commit validated local
    // profile settings.
    bool select_preview_dropdown_option(unsigned option);
    // Only profile-backed immutable frames override source-matched native
    // dropdowns; direct MenuState previews cannot replace the owner.
    bool overlay_recovered_choice_settings(
        std::array<std::optional<unsigned>,385>& choices) const noexcept;
    // Canonical render overlay for source-matched typed sliders/booleans.
    // Preserve all unrelated previews without full-catalog getter scans.
    // No original-client or game action authority.
    bool overlay_recovered_widget_settings(
        std::array<std::optional<bool>,385>& booleans,
        std::array<std::optional<float>,385>& sliders) const noexcept;
    std::optional<MenuPrimaryParameter> primary(std::size_t catalog_index) const noexcept;
    // Only the currently visible, expanded module may be adjusted by one step.
    bool adjust_primary(std::size_t catalog_index, int direction);
    bool adopt(const ClientSettings& settings);
    bool load(const std::filesystem::path& path);
    bool save(const std::filesystem::path& path, std::string* error=nullptr) const;
    // The returned model reference must be inspected on the owner thread.
    // All profile mutations and renderer ownership checks reject elsewhere.
    const ClientSettings& settings() const noexcept { return settings_; }
    bool owner_thread() const noexcept {
        return owner_==std::this_thread::get_id();
    }
    bool owns(const MenuState& menu) const noexcept {
        return owner_thread() && &menu_==&menu;
    }
private:
    // Only the canonical application may opt into managed persistence.
    // This does not claim that arbitrary external file utilities obey CAS.
    friend class StandalonePreviewApplication;
    MenuProfileBridge(MenuState& menu,bool application_managed_storage);
    bool* flag(std::size_t catalog_index) noexcept;
    const bool* flag(std::size_t catalog_index) const noexcept;
    void synchronize_visible();
    MenuState& menu_;
    const std::thread::id owner_;
    const bool application_managed_storage_;
    ClientSettings settings_{};
};
} // namespace slinkywinky
