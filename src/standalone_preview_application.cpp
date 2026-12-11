#include "slinkywinky/standalone_preview_application.hpp"
#include <system_error>
#ifdef _WIN32
#ifndef NOMINMAX
#define NOMINMAX
#endif
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#endif

namespace slinkywinky {
namespace {
enum class DiskState { missing, readable, invalid };
// Only owned regular documents; symlinks and special files are not admitted.
// This does not claim safety against a hostile parent directory.
DiskState probe(const std::filesystem::path& path) {
    std::error_code ec;
    const auto status=std::filesystem::symlink_status(path,ec);
    if(ec==std::errc::no_such_file_or_directory ||
       (!ec && status.type()==std::filesystem::file_type::not_found))
        return DiskState::missing;
    if(ec || !std::filesystem::is_regular_file(status))
        return DiskState::invalid;
    return DiskState::readable;
}
PreviewFileSet paths(const std::filesystem::path& root,PreviewRenderer renderer) {
    const auto dir=root/"SlinkyWinky";
    PreviewFileSet files;
    files.appearance=dir/(renderer==PreviewRenderer::Gl11?
        "menu-gl-preview.conf":"menu-preview.conf");
    files.profile=dir/"module-profile-preview.conf";
    if(renderer==PreviewRenderer::Gl11)
        files.piercing=dir/"piercing-preview-only.conf";
    return files;
}
}
StandalonePreviewApplication::StandalonePreviewApplication()
    :owner_(std::this_thread::get_id()),menu_(),profile_(menu_),
     navigation_(menu_,profile_) {}
bool StandalonePreviewApplication::owned() const noexcept {
    return owner_==std::this_thread::get_id();
}
PreviewStartResult StandalonePreviewApplication::start(
        const std::filesystem::path& root,PreviewRenderer renderer) {
    if(!owned() || ready_ || closed_)return PreviewStartResult::already_started;
    if(root.empty())return PreviewStartResult::no_storage_root;
    try {
        const auto candidate=paths(root,renderer);
        MenuAppearance appearance=menu_.appearance();
        ClientSettings settings=profile_.settings();
        PiercingPreview piercing=menu_.piercing_preview();
        // Validate ALL existing files before adopting any setting. A corrupt
        // profile must never be silently discarded and later overwritten.
        const auto appearanceDisk=probe(candidate.appearance);
        if(appearanceDisk==DiskState::invalid ||
           (appearanceDisk==DiskState::readable &&
            !load_menu_appearance(candidate.appearance,appearance)))
            return PreviewStartResult::invalid_appearance;
        const auto profileDisk=probe(candidate.profile);
        if(profileDisk==DiskState::invalid)
            return PreviewStartResult::invalid_profile;
        if(profileDisk==DiskState::readable){
            const auto loaded=load_settings(candidate.profile);
            if(!loaded.valid)return PreviewStartResult::invalid_profile;
            settings=loaded.settings;
        }
        if(!candidate.piercing.empty()){
            const auto piercingDisk=probe(candidate.piercing);
            if(piercingDisk==DiskState::invalid ||
               (piercingDisk==DiskState::readable &&
                !load_piercing_preview(candidate.piercing,piercing)))
                return PreviewStartResult::invalid_piercing;
        }
        if(!profile_.adopt(settings) || !menu_.adopt_piercing_preview(piercing))
            return PreviewStartResult::adoption_refused;
        menu_.set_appearance(appearance);
        files_=candidate;
        ready_=true;
        return PreviewStartResult::ready;
    } catch(...) {return PreviewStartResult::no_storage_root;}
}
bool StandalonePreviewApplication::save_appearance() {
    return owned() && running() && !files_.appearance.empty() &&
           save_menu_appearance(files_.appearance,menu_.appearance());
}
bool StandalonePreviewApplication::save_profile() {
    return owned() && running() && !files_.profile.empty() &&
           profile_.save(files_.profile);
}
bool StandalonePreviewApplication::reload_profile() {
    return owned() && running() && !files_.profile.empty() &&
           profile_.load(files_.profile);
}
bool StandalonePreviewApplication::save_piercing() {
    return owned() && running() && !files_.piercing.empty() &&
           save_piercing_preview(files_.piercing,menu_.piercing_preview());
}
bool StandalonePreviewApplication::reload_piercing() {
    if(!owned() || !running() || files_.piercing.empty())return false;
    PiercingPreview candidate{};
    return load_piercing_preview(files_.piercing,candidate) &&
           menu_.adopt_piercing_preview(candidate);
}
bool StandalonePreviewApplication::shutdown() noexcept {
    if(!owned() || !running())return false;
    ready_=false;
    closed_=true; // One UI-thread window lifetime, never implicit restart.
    return true;
}
std::filesystem::path preview_local_app_data_root() {
#ifdef _WIN32
    wchar_t result[32768]{};
    const DWORD n=GetEnvironmentVariableW(L"LOCALAPPDATA",result,32768u);
    if(!n || n>=32768u)return {};
    return std::filesystem::path(result);
#else
    return {}; // No implicit working-directory writes on other platforms.
#endif
}
const wchar_t* preview_start_error(PreviewStartResult status) noexcept {
    switch(status){
        case PreviewStartResult::ready:
            return L"Standalone preview configuration loaded.";
        case PreviewStartResult::no_storage_root:
            return L"Local application data directory is unavailable. Files were not changed.";
        case PreviewStartResult::invalid_appearance:
            return L"Saved appearance is invalid or unreadable. Files were preserved. Repair its document before starting.";
        case PreviewStartResult::invalid_profile:
            return L"Saved standalone profile is invalid or unreadable. Files were preserved. Repair its document before starting.";
        case PreviewStartResult::invalid_piercing:
            return L"Saved Piercing preview is invalid or unreadable. Files were preserved. Repair its document before starting.";
        case PreviewStartResult::adoption_refused:
            return L"Standalone settings admission failed. Files were not changed.";
        case PreviewStartResult::already_started:
            return L"Standalone window initialization was refused by its lifecycle owner.";
    }
    return L"Unknown standalone preview startup error.";
}
} // namespace slinkywinky
