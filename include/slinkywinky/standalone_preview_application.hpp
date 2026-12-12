#pragma once
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include <filesystem>
#include <optional>
#include <string>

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
    // Explicit, owner-thread recovery of a malformed saved profile from
    // its independently validated .bak. A byte-exact .damaged[.N] copy of
    // the original is atomically published before the canonical profile
    // is replaced. Never invoked by start(): the desktop operator must
    // approve recovery. No gameplay or runtime activation.
    bool restore_damaged_profile_from_backup(
        const std::filesystem::path& local_data_root,
        PreviewRenderer renderer);
    // All three local documents use exact-byte optimistic versions.
    // A conflicting save retains unsaved in-memory edits; reload is explicit.
    bool save_appearance();
    bool reload_appearance();
    bool appearance_conflict() const noexcept {return appearance_rev_.conflict;}
    bool save_profile();
    bool reload_profile();
    bool profile_conflict() const noexcept {return profile_rev_.conflict;}
    // Point-in-time, value-only export of the last committed profile.
    // Requires an owned, running application, a fully saved local editor,
    // a regular disk file still matching its exact loaded bytes, and no
    // transient modal/drag input. Missing, stale, unsaved and conflicting
    // profiles are refused. This does NOT configure a runtime or execute
    // any game action; the caller must independently admit the value.
    std::optional<ClientSettings> committed_profile_snapshot();
    bool save_piercing();
    bool reload_piercing();
    bool piercing_conflict() const noexcept {return piercing_rev_.conflict;}
    bool shutdown() noexcept;
    bool running() const noexcept {return ready_ && !closed_;}
    MenuState& menu() noexcept {return menu_;}
    MenuProfileBridge& profile() noexcept {return profile_;}
    MenuNavigation& navigation() noexcept {return navigation_;}
    const PreviewFileSet& files() const noexcept {return files_;}
private:
    enum class DocumentKind { Appearance, Profile, Piercing };
    struct Revision {
        std::string bytes;
        bool present=false;
        bool conflict=false;
    };
    bool save_document(DocumentKind kind);
    bool reload_document(DocumentKind kind);
    bool owned() const noexcept;
    MenuState menu_;
    MenuProfileBridge profile_;
    MenuNavigation navigation_;
    PreviewFileSet files_;
    Revision appearance_rev_,profile_rev_,piercing_rev_;
    bool ready_=false,closed_=false;
};
std::filesystem::path preview_local_app_data_root();
const wchar_t* preview_start_error(PreviewStartResult result) noexcept;
} // namespace slinkywinky
