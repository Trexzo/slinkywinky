#pragma once
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include <filesystem>
#include <string>
#include <thread>

namespace slinkywinky {
// Owner of independently running local menu and typed profile state.
// No Minecraft, injector, packet or native game module authority.
enum class PreviewRenderer { Gdi, Gl11 };
enum class PreviewStartResult {
    ready, no_storage_root, invalid_appearance, invalid_profile,
    invalid_piercing, adoption_refused, already_started
};
struct PreviewFileSet {
    std::filesystem::path appearance, profile, piercing;
};
class StandalonePreviewApplication final {
public:
    StandalonePreviewApplication();
    StandalonePreviewApplication(const StandalonePreviewApplication&)=delete;
    StandalonePreviewApplication& operator=(const StandalonePreviewApplication&)=delete;
    PreviewStartResult start(const std::filesystem::path& local_data_root,
                             PreviewRenderer renderer);
    bool save_appearance();
    // Refuse to overwrite a saved profile newer than this window's copy.
    bool save_profile();
    bool reload_profile();
    bool profile_conflict() const noexcept {return profile_conflict_;}
    bool save_piercing();
    bool reload_piercing();
    bool shutdown() noexcept;
    bool running() const noexcept {return ready_ && !closed_;}
    MenuState& menu() noexcept {return menu_;}
    MenuProfileBridge& profile() noexcept {return profile_;}
    MenuNavigation& navigation() noexcept {return navigation_;}
    const PreviewFileSet& files() const noexcept {return files_;}
private:
    bool owned() const noexcept;
    const std::thread::id owner_;
    MenuState menu_;
    MenuProfileBridge profile_;
    MenuNavigation navigation_;
    PreviewFileSet files_;
    std::string profile_baseline_;
    bool profile_was_present_=false;
    bool profile_conflict_=false;
    bool ready_=false,closed_=false;
};
std::filesystem::path preview_local_app_data_root();
const wchar_t* preview_start_error(PreviewStartResult result) noexcept;
} // namespace slinkywinky
