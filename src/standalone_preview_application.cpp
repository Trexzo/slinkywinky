#include "slinkywinky/standalone_preview_application.hpp"
#include "prefs_file_io.hpp"
#include <mutex>
#include <system_error>
#include <utility>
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
// Cooperating Windows preview PROCESSES serialize all document read/CAS/save.
// Named mutex release on crash preserves recovery. This is not a security
// boundary against unrelated writers or hostile filesystem directories.
struct DocumentWriteGate {
#ifdef _WIN32
    HANDLE handle=nullptr;
    bool acquired=false;
    DocumentWriteGate() noexcept {
        // Keep the historical name so older profile writers remain
        // serialized with updated windows in the same Windows session.
        handle=CreateMutexW(nullptr,FALSE,
            L"Local\\SlinkyWinky-Standalone-Preview-Profile-v1");
        if(handle){
            const auto code=WaitForSingleObject(handle,2000u);
            acquired=(code==WAIT_OBJECT_0 || code==WAIT_ABANDONED);
        }
    }
    ~DocumentWriteGate() noexcept {
        if(acquired)ReleaseMutex(handle);
        if(handle)CloseHandle(handle);
    }
#else
    static std::mutex in_process;
    std::unique_lock<std::mutex> guard;
    DocumentWriteGate():guard(in_process){}
    bool acquired=true;
#endif
    DocumentWriteGate(const DocumentWriteGate&)=delete;
    DocumentWriteGate& operator=(const DocumentWriteGate&)=delete;
};
#ifndef _WIN32
std::mutex DocumentWriteGate::in_process;
#endif
// Store EXACT original file bytes, including formatting. This detects a
// changed document even if the typed profile happens to parse identically.
bool document_snapshot(const std::filesystem::path& path,
                       std::size_t maxBytes,
                       std::string& contents,bool& present) {
    contents.clear();
    const auto state=probe(path);
    if(state==DiskState::invalid)return false;
    present=(state==DiskState::readable);
    if(!present)return true;
    return prefs_file_io::read(path,maxBytes,contents);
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
    :menu_(),profile_(menu_),navigation_(menu_,profile_) {}
bool StandalonePreviewApplication::owned() const noexcept {
    // Local file publication, navigation and profile all borrow one
    // canonical thread identity rather than independently pinning three.
    return profile_.owns(menu_);
}
PreviewStartResult StandalonePreviewApplication::start(
        const std::filesystem::path& root,PreviewRenderer renderer) {
    if(!owned() || ready_ || closed_)return PreviewStartResult::already_started;
    // Refuse startup while a transient UI editor would reject publication.
    if(!menu_.appearance_edit_admitted())return PreviewStartResult::adoption_refused;
    if(root.empty())return PreviewStartResult::no_storage_root;
    try {
        const auto candidate=paths(root,renderer);
        MenuAppearance appearance=menu_.appearance();
        ClientSettings settings=profile_.settings();
        PiercingPreview piercing=menu_.piercing_preview();
        // Keep file bytes and typed values from the same read. Serializing
        // cooperating writers across all three documents makes startup a
        // coherent snapshot rather than three independently racing loads.
        DocumentWriteGate gate;
        if(!gate.acquired)return PreviewStartResult::no_storage_root;
        std::string appearanceBytes,profileBytes,piercingBytes;
        bool appearancePresent=false,profilePresent=false,piercingPresent=false;
        if(!document_snapshot(candidate.appearance,4096u,
                              appearanceBytes,appearancePresent) ||
           (appearancePresent &&
            !parse_menu_appearance(appearanceBytes,appearance)))
            return PreviewStartResult::invalid_appearance;
        if(!document_snapshot(candidate.profile,65536u,
                              profileBytes,profilePresent))
            return PreviewStartResult::invalid_profile;
        if(profilePresent){
            const auto checked=parse_settings(profileBytes);
            if(!checked.valid)return PreviewStartResult::invalid_profile;
            settings=checked.settings;
        }
        if(!candidate.piercing.empty() &&
           (!document_snapshot(candidate.piercing,512u,
                               piercingBytes,piercingPresent) ||
            (piercingPresent &&
             !parse_piercing_preview(piercingBytes,piercing))))
            return PreviewStartResult::invalid_piercing;
        if(!profile_.adopt(settings) || !menu_.adopt_piercing_preview(piercing))
            return PreviewStartResult::adoption_refused;
        menu_.set_appearance(appearance);
        files_=candidate;
        appearance_rev_={std::move(appearanceBytes),appearancePresent,false};
        profile_rev_={std::move(profileBytes),profilePresent,false};
        piercing_rev_={std::move(piercingBytes),piercingPresent,false};
        ready_=true;
        return PreviewStartResult::ready;
    } catch(...) {return PreviewStartResult::no_storage_root;}
}
bool StandalonePreviewApplication::save_document(DocumentKind kind) {
    // All three persistent documents share the same active editor fence
    // as reload/start/committed-profile export. Never persist an
    // in-progress modal or numeric-drag interaction.
    if(!owned() || !running() ||
       !menu_.appearance_edit_admitted())return false;
    try {
    const std::filesystem::path* path=nullptr;
    Revision* revision=nullptr;
    std::size_t maxBytes=0;
    std::string intended;
    switch(kind) {
        case DocumentKind::Appearance:
            path=&files_.appearance;
            revision=&appearance_rev_;
            maxBytes=4096u;
            intended=serialize_menu_appearance(menu_.appearance());
            break;
        case DocumentKind::Profile:
            path=&files_.profile;
            revision=&profile_rev_;
            maxBytes=65536u;
            intended=serialize_settings(profile_.settings());
            break;
        case DocumentKind::Piercing:
            path=&files_.piercing;
            revision=&piercing_rev_;
            maxBytes=512u;
            intended=serialize_piercing_preview(menu_.piercing_preview());
            break;
    }
    if(!path || path->empty() || !revision || revision->conflict)
        return false;
    // A detected external version conflict is sticky until an explicit
    // successful reload. Merely restoring the earlier file bytes must not
    // authorize a stale owner to publish without re-admission.
    if(intended.empty() || intended.size()>maxBytes)return false;
    DocumentWriteGate gate;
    if(!gate.acquired)return false;
    std::string existing;
    bool present=false;
    if(!document_snapshot(*path,maxBytes,existing,present))return false;
    if(present!=revision->present || existing!=revision->bytes) {
        revision->conflict=true;
        return false;
    }
    // A repeat Save with no changed document is already durable on disk.
    // Avoid creating two scratch publications and rewriting the profile
    // backup (or an appearance/Piercing document) when the bytes are
    // identical. Keep this AFTER the serialized cross-process revision
    // check: an external edit, including an ABA restoration after a
    // detected conflict, must never be treated as a successful no-op.
    if(present && existing==intended)return true;
    bool written=false;
    switch(kind) {
        case DocumentKind::Appearance:
            written=save_menu_appearance(*path,menu_.appearance());
            break;
        case DocumentKind::Profile:
            // Preserve the existing validated .bak profile publication.
            written=profile_.save(*path);
            break;
        case DocumentKind::Piercing:
            written=save_piercing_preview(*path,menu_.piercing_preview());
            break;
    }
    if(!written)return false;
    std::string published;
    if(!document_snapshot(*path,maxBytes,published,present) ||
       !present || published!=intended)return false;
    *revision={std::move(published),true,false};
    return true;
    } catch(...) {return false;} // A filesystem/serialization failure is not a UI crash.
}
bool StandalonePreviewApplication::reload_document(DocumentKind kind) {
    // All three documents respect the same active editor/modal fence.
    // Appearance otherwise bypasses the setter-level modal admission.
    if(!owned() || !running() ||
       !menu_.appearance_edit_admitted())return false;
    try {
    const std::filesystem::path* path=nullptr;
    Revision* revision=nullptr;
    std::size_t maxBytes=0;
    switch(kind) {
        case DocumentKind::Appearance:
            path=&files_.appearance;revision=&appearance_rev_;
            maxBytes=4096u;break;
        case DocumentKind::Profile:
            path=&files_.profile;revision=&profile_rev_;
            maxBytes=65536u;break;
        case DocumentKind::Piercing:
            path=&files_.piercing;revision=&piercing_rev_;
            maxBytes=512u;break;
    }
    if(!path || path->empty() || !revision)return false;
    DocumentWriteGate gate;
    if(!gate.acquired)return false;
    std::string contents;
    bool present=false;
    if(!document_snapshot(*path,maxBytes,contents,present) || !present)
        return false;
    switch(kind) {
        case DocumentKind::Appearance: {
            MenuAppearance parsed{};
            if(!parse_menu_appearance(contents,parsed))return false;
            menu_.set_appearance(parsed);
            break;
        }
        case DocumentKind::Profile: {
            const auto checked=parse_settings(contents);
            if(!checked.valid || !profile_.adopt(checked.settings))return false;
            break;
        }
        case DocumentKind::Piercing: {
            PiercingPreview parsed{};
            if(!parse_piercing_preview(contents,parsed) ||
               !menu_.adopt_piercing_preview(parsed))return false;
            break;
        }
    }
    *revision={std::move(contents),true,false};
    return true;
    } catch(...) {return false;} // Retain the last admitted in-memory model.
}
bool StandalonePreviewApplication::save_appearance() {
    return save_document(DocumentKind::Appearance);
}
bool StandalonePreviewApplication::reload_appearance() {
    return reload_document(DocumentKind::Appearance);
}
bool StandalonePreviewApplication::save_profile() {
    return save_document(DocumentKind::Profile);
}
bool StandalonePreviewApplication::reload_profile() {
    return reload_document(DocumentKind::Profile);
}
std::optional<ClientSettings>
StandalonePreviewApplication::committed_profile_snapshot() {
    if(!owned() || !running() ||
       !menu_.appearance_edit_admitted() ||
       !profile_rev_.present || profile_rev_.conflict)
        return std::nullopt;
    try {
        // This is the SAME cooperating-process transaction boundary used
        // by Start, Reload and Save. No new profile publisher or writer.
        DocumentWriteGate gate;
        if(!gate.acquired)return std::nullopt;
        std::string bytes;
        bool present=false;
        if(!document_snapshot(files_.profile,65536u,bytes,present))
            return std::nullopt;
        if(!present || bytes!=profile_rev_.bytes) {
            profile_rev_.conflict=true;
            return std::nullopt;
        }
        // An unchanged disk file does not prove that the local editor is
        // unchanged. Compare typed canonical settings so a valid file
        // with comments or sparse defaults is still exportable.
        const auto stored=parse_settings(bytes);
        if(!stored.valid)return std::nullopt;
        const auto& working=profile_.settings(); // checked owner above
        if(serialize_settings(stored.settings)!=serialize_settings(working))
            return std::nullopt;
        return working; // independent copy, no lifetime or file lease
    } catch(...) {
        return std::nullopt; // no change to the editor or disk on error
    }
}
bool StandalonePreviewApplication::save_piercing() {
    return save_document(DocumentKind::Piercing);
}
bool StandalonePreviewApplication::reload_piercing() {
    return reload_document(DocumentKind::Piercing);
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
