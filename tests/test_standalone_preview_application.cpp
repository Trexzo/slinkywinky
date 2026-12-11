#include "slinkywinky/standalone_preview_application.hpp"
#include "slinkywinky/recovered_settings.hpp"
#ifdef _WIN32
#ifndef NOMINMAX
#define NOMINMAX
#endif
#define WIN32_LEAN_AND_MEAN
#include <windows.h>
#endif
#include <chrono>
#include <filesystem>
#include <fstream>
#include <iterator>
#include <stdexcept>
#include <string>
#include <string_view>
#include <thread>
#define CHECK(x) do {if(!(x))throw std::runtime_error("standalone preview application: " #x);}while(false)

using namespace slinkywinky;
namespace {
void write(const std::filesystem::path& path,const std::string& value){
    std::ofstream out(path,std::ios::binary|std::ios::trunc);
    CHECK(static_cast<bool>(out));out<<value;CHECK(static_cast<bool>(out));
}
std::string read(const std::filesystem::path& path){
    std::ifstream in(path,std::ios::binary);
    CHECK(static_cast<bool>(in));
    return std::string(std::istreambuf_iterator<char>(in),
                       std::istreambuf_iterator<char>());
}
struct TempRoot {
    std::filesystem::path path;
    TempRoot() {
        path=std::filesystem::temp_directory_path()/
            ("slinkywinky-preview-test-"+std::to_string(
                std::chrono::steady_clock::now().time_since_epoch().count()));
        CHECK(std::filesystem::create_directory(path));
    }
    ~TempRoot() {
        if(!path.empty()){
            std::error_code ec;
            std::filesystem::remove_all(path,ec); // Our own test directory.
        }
    }
};
}
int main(int argc,char** argv){
#ifdef _WIN32
    if(argc==3 && std::string(argv[1]).find("--child-")==0u) {
        const std::string action=argv[1];
        const auto renderer=action=="--child-piercing"?
            PreviewRenderer::Gl11:PreviewRenderer::Gdi;
        StandalonePreviewApplication child;
        if(child.start(std::filesystem::path(argv[2]),renderer)
               !=PreviewStartResult::ready)return 5;
        bool published=false;
        if(action=="--child-save") {
            published=child.profile().toggle(2) && child.save_profile();
        } else if(action=="--child-appearance") {
            const auto prior=child.menu().appearance().accent_rgb;
            published=child.menu().set_accent(prior==0x779ADBu?
                0xF35D12u:0x779ADBu) && child.save_appearance();
        } else if(action=="--child-piercing") {
            auto setting=child.menu().piercing_preview();
            setting.sort=setting.sort==0u?1u:0u;
            published=child.menu().adopt_piercing_preview(setting) &&
                      child.save_piercing();
        }
        return published && child.shutdown()?0:6;
    }
#else
    (void)argc;(void)argv;
#endif
    TempRoot root;
    StandalonePreviewApplication gl;
    CHECK(!gl.running());
    CHECK(gl.start({},PreviewRenderer::Gl11)==PreviewStartResult::no_storage_root);
    CHECK(gl.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(gl.files().appearance.filename()=="menu-gl-preview.conf");
    CHECK(gl.files().profile.filename()=="module-profile-preview.conf");
    CHECK(gl.files().piercing.filename()=="piercing-preview-only.conf");
    CHECK(gl.profile().toggle(2)); // Local GUI settings, no game action.
    gl.menu().set_compact(true);
    CHECK(gl.menu().set_accent(0x779ADBu));
    CHECK(gl.save_profile() && gl.save_appearance() && gl.save_piercing());
    const auto profileFile=gl.files().profile;
    const auto appearanceFile=gl.files().appearance;
    const auto piercingFile=gl.files().piercing;
    const auto profileBytes=read(profileFile);
    const auto appearanceBytes=read(appearanceFile);
    const auto piercingBytes=read(piercingFile);
    CHECK(!profileBytes.empty() && !appearanceBytes.empty() && !piercingBytes.empty());
    // An external appearance edit must not be imported through an active
    // local popup while numeric/color/profile input remains modal-owned.
    auto changedAppearance=gl.menu().appearance();
    changedAppearance.accent_rgb=0xE04060u;
    write(appearanceFile,serialize_menu_appearance(changedAppearance));
    CHECK(gl.menu().toggle_expanded(0u));
    CHECK(gl.menu().open_preview_dropdown(MenuDropdownKind::AimMode,0u));
    CHECK(!gl.reload_appearance() && !gl.reload_profile() &&
          !gl.reload_piercing());
    CHECK(gl.menu().appearance().accent_rgb==0x779ADBu);
    CHECK(gl.menu().close_preview_dropdown());
    CHECK(gl.reload_appearance() &&
          gl.menu().appearance().accent_rgb==0xE04060u);
    write(appearanceFile,appearanceBytes);
    CHECK(gl.reload_appearance() &&
          gl.menu().appearance().accent_rgb==0x779ADBu);
    CHECK(gl.profile().select(MenuTab::Block));
    CHECK(gl.menu().toggle_expanded(42u));
    const auto& widgets=recovered_widget_catalog();
    std::size_t toolSlider=widgets.size();
    for(std::size_t i=0;i<widgets.size();++i)
        if(std::string_view(widgets[i].module)=="Auto Tool" &&
           widgets[i].kind==RecoveredWidgetKind::Slider)
            {toolSlider=i;break;}
    CHECK(toolSlider<widgets.size());
    CHECK(gl.menu().begin_numeric_drag_preview(42u,toolSlider,0u));
    CHECK(!gl.reload_appearance() && !gl.reload_profile() &&
          !gl.reload_piercing());
    CHECK(gl.menu().cancel_numeric_drag_preview());
    CHECK(gl.profile().select(MenuTab::Combat));
    CHECK(gl.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::already_started);
    bool foreign=false;
    const ClientSettings capturedSettings=gl.profile().settings();
    std::thread worker([&]{
        foreign=gl.save_profile() || gl.save_appearance() ||
                gl.reload_profile() || gl.save_piercing() || gl.shutdown() ||
                gl.profile().toggle(2) || gl.profile().adopt(capturedSettings) ||
                gl.navigation().apply(MenuNavAction::NextRow);
    });
    worker.join();
    CHECK(!foreign && gl.running());
    CHECK(gl.shutdown() && !gl.running() && !gl.save_appearance() &&
          !gl.save_profile() && !gl.reload_profile() && !gl.save_piercing() &&
          !gl.reload_piercing() && !gl.shutdown());
    CHECK(gl.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::already_started);

    StandalonePreviewApplication reopened;
    CHECK(reopened.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(reopened.profile().enabled(2));
    CHECK(reopened.menu().appearance().accent_rgb==0x779ADBu);
    CHECK(reopened.menu().appearance().compact);
    CHECK(reopened.shutdown());
    // Alternate GDI renderer shares the saved profile but not appearance.
    StandalonePreviewApplication gdi;
    CHECK(gdi.start(root.path,PreviewRenderer::Gdi)==PreviewStartResult::ready);
    CHECK(gdi.profile().enabled(2));
    CHECK(gdi.files().piercing.empty());
    CHECK(gdi.files().appearance.filename()=="menu-preview.conf");
    gdi.menu().set_wide(true);
    CHECK(gdi.save_appearance() && !gdi.save_piercing() && !gdi.reload_piercing());
    CHECK(gdi.shutdown());
    CHECK(read(appearanceFile)==appearanceBytes);

    write(profileFile,"version=1\nauto_clicker_enabled=false\nclicks_per_second=oops\n");
    const auto corrupt=read(profileFile);
    StandalonePreviewApplication invalid;
    CHECK(invalid.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::invalid_profile);
    CHECK(!invalid.running() && !invalid.profile().enabled(2) &&
          !invalid.menu().appearance().compact && !invalid.save_profile());
    CHECK(read(profileFile)==corrupt);
    write(profileFile,profileBytes);
    write(appearanceFile,"version=bad\n");
    CHECK(invalid.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::invalid_appearance);
    CHECK(!invalid.running() && !invalid.profile().enabled(2));
    write(appearanceFile,appearanceBytes);
    write(piercingFile,"version=bad\n");
    CHECK(invalid.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::invalid_piercing);
    CHECK(!invalid.running() && !invalid.profile().enabled(2));
    write(piercingFile,piercingBytes);
    CHECK(invalid.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(invalid.profile().enabled(2) && invalid.shutdown());

    // Two separate windows share one persisted profile and MUST reject
    // attempts to overwrite any newer disk generation, preserving .bak.
    StandalonePreviewApplication first,second;
    CHECK(first.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(second.start(root.path,PreviewRenderer::Gdi)==PreviewStartResult::ready);
    CHECK(first.profile().enabled(2) && second.profile().enabled(2));
    CHECK(first.profile().toggle(2));
    CHECK(first.save_profile() && !first.profile_conflict());
    const auto newerBytes=read(profileFile);
    const auto backupFile=std::filesystem::path(profileFile.string()+".bak");
    const auto newerBackup=read(backupFile);
    CHECK(second.profile().toggle(2));
    CHECK(!second.save_profile() && second.profile_conflict());
    CHECK(read(profileFile)==newerBytes && read(backupFile)==newerBackup);
    CHECK(second.reload_profile() && !second.profile_conflict());
    CHECK(!second.profile().enabled(2));
    CHECK(second.profile().toggle(2) && second.save_profile());
    const auto restoredBytes=read(profileFile);
    CHECK(restoredBytes==profileBytes);
    CHECK(!first.save_profile() && first.profile_conflict());
    CHECK(first.reload_profile() && first.profile().enabled(2));
    // A changed but malformed document is never overwritten by a stale UI.
    write(profileFile,"version=bad\n");
    CHECK(!second.save_profile() && second.profile_conflict());
    CHECK(!second.reload_profile() && second.profile_conflict());
    CHECK(read(profileFile)=="version=bad\n");
    // A subsequent I/O failure cannot clear the earlier CAS conflict.
    CHECK(std::filesystem::remove(profileFile));
    CHECK(std::filesystem::create_directory(profileFile));
    CHECK(!second.save_profile() && second.profile_conflict());
    CHECK(std::filesystem::remove(profileFile));
    write(profileFile,restoredBytes);
    CHECK(second.reload_profile());
    CHECK(first.shutdown() && second.shutdown());

    // A pair of first-run windows both observing an absent profile cannot
    // both create the same initial document without an explicit reload.
    TempRoot virgin;
    StandalonePreviewApplication initialA,initialB;
    CHECK(initialA.start(virgin.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(initialB.start(virgin.path,PreviewRenderer::Gdi)==PreviewStartResult::ready);
    CHECK(initialA.save_profile());
    CHECK(!initialB.save_profile() && initialB.profile_conflict());
    CHECK(initialB.reload_profile() && initialB.save_profile());
    CHECK(initialA.shutdown() && initialB.shutdown());

    // Previously two same-renderer desktop windows could silently overwrite
    // each other's appearance, and two GL11 windows could overwrite Piercing.
    TempRoot shared;
    StandalonePreviewApplication a,b,gdiIndependent;
    CHECK(a.start(shared.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(b.start(shared.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(gdiIndependent.start(shared.path,PreviewRenderer::Gdi)==PreviewStartResult::ready);
    a.menu().set_compact(true);
    CHECK(a.save_appearance() && !a.appearance_conflict());
    const auto appearanceShared=a.files().appearance;
    const auto originalAppearance=read(appearanceShared);
    CHECK(b.menu().set_accent(0x779ADBu));
    CHECK(!b.save_appearance() && b.appearance_conflict());
    CHECK(read(appearanceShared)==originalAppearance);
    CHECK(b.reload_appearance() && b.menu().appearance().compact &&
          !b.appearance_conflict());
    CHECK(b.menu().set_accent(0x779ADBu) && b.save_appearance());
    const auto newAppearance=read(appearanceShared);
    CHECK(newAppearance!=originalAppearance);
    CHECK(!a.save_appearance() && a.appearance_conflict());
    CHECK(a.reload_appearance() &&
          a.menu().appearance().accent_rgb==0x779ADBu);
    CHECK(gdiIndependent.save_appearance());
    CHECK(read(appearanceShared)==newAppearance);
    CHECK(gdiIndependent.files().appearance!=appearanceShared);

    PiercingPreview changed=a.menu().piercing_preview();
    changed.sort=1u;
    changed.enabled[0]=true;
    CHECK(a.menu().adopt_piercing_preview(changed));
    CHECK(a.save_piercing() && !a.piercing_conflict());
    const auto piercingShared=a.files().piercing;
    const auto newerPiercing=read(piercingShared);
    CHECK(!b.save_piercing() && b.piercing_conflict());
    CHECK(read(piercingShared)==newerPiercing);
    CHECK(b.reload_piercing() && b.menu().piercing_preview()==changed &&
          !b.piercing_conflict());
    changed.sort=0u;
    CHECK(b.menu().adopt_piercing_preview(changed) && b.save_piercing());
    CHECK(!a.save_piercing() && a.piercing_conflict());
    CHECK(a.reload_piercing() && a.menu().piercing_preview()==changed);

    // External malformed writes are never clobbered even when the editor
    // still has a valid last-loaded version.
    write(appearanceShared,"version=bad\n");
    CHECK(!a.save_appearance() && a.appearance_conflict());
    CHECK(!a.reload_appearance() && a.appearance_conflict());
    CHECK(read(appearanceShared)=="version=bad\n");
    write(appearanceShared,newAppearance);
    CHECK(a.reload_appearance() && !a.appearance_conflict());
    write(piercingShared,"version=bad\n");
    CHECK(!a.save_piercing() && a.piercing_conflict());
    CHECK(!a.reload_piercing() && a.piercing_conflict());
    CHECK(read(piercingShared)=="version=bad\n");
    write(piercingShared,serialize_piercing_preview(changed));
    CHECK(a.reload_piercing() && !a.piercing_conflict());
    CHECK(a.shutdown() && b.shutdown() && gdiIndependent.shutdown());

#ifdef _WIN32
    // Real separate Win32 process updates the common profile. The original
    // long-lived editor then refuses to clobber that newer file.
    StandalonePreviewApplication stale;
    CHECK(stale.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    wchar_t executable[32768]{};
    const DWORD size=GetModuleFileNameW(nullptr,executable,32768u);
    CHECK(size>0u && size<32768u);
    const std::wstring command=std::wstring(L"\"")+executable+
        L"\" --child-save \""+root.path.wstring()+L"\"";
    std::wstring writableCommand=command;
    STARTUPINFOW startup{};startup.cb=sizeof(startup);
    PROCESS_INFORMATION process{};
    CHECK(CreateProcessW(executable,writableCommand.data(),nullptr,nullptr,
                         FALSE,CREATE_NO_WINDOW,nullptr,nullptr,&startup,&process));
    const auto done=WaitForSingleObject(process.hProcess,15000u);
    DWORD code=999u;
    CHECK(done==WAIT_OBJECT_0 && GetExitCodeProcess(process.hProcess,&code) && code==0);
    CloseHandle(process.hThread);
    CloseHandle(process.hProcess);
    const auto childBytes=read(profileFile);
    CHECK(childBytes!=restoredBytes);
    CHECK(!stale.save_profile() && stale.profile_conflict());
    CHECK(read(profileFile)==childBytes);
    CHECK(stale.reload_profile() && !stale.profile().enabled(2));
    CHECK(stale.shutdown());

    // The same protected write owner also works between real Windows
    // processes for the two previously unversioned document types.
    StandalonePreviewApplication oldGdi,oldGl;
    CHECK(oldGdi.start(root.path,PreviewRenderer::Gdi)==PreviewStartResult::ready);
    CHECK(oldGl.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    const auto gdiPath=oldGdi.files().appearance;
    const auto glPiercingPath=oldGl.files().piercing;
    const auto earlierGdi=read(gdiPath);
    const auto earlierPiercing=read(glPiercingPath);
    auto run_writer=[&](const std::wstring& action) {
        const auto command=std::wstring(L"\"")+executable+L"\" "+
            action+L" \""+root.path.wstring()+L"\"";
        std::wstring writable=command;
        STARTUPINFOW init{};init.cb=sizeof(init);
        PROCESS_INFORMATION proc{};
        if(!CreateProcessW(executable,writable.data(),nullptr,nullptr,FALSE,
                           CREATE_NO_WINDOW,nullptr,nullptr,&init,&proc))
            return false;
        const DWORD done=WaitForSingleObject(proc.hProcess,15000u);
        DWORD exitCode=999u;
        const bool ok=done==WAIT_OBJECT_0 &&
            GetExitCodeProcess(proc.hProcess,&exitCode) && exitCode==0u;
        CloseHandle(proc.hThread);
        CloseHandle(proc.hProcess);
        return ok;
    };
    CHECK(run_writer(L"--child-appearance"));
    CHECK(read(gdiPath)!=earlierGdi);
    CHECK(!oldGdi.save_appearance() && oldGdi.appearance_conflict());
    CHECK(oldGdi.reload_appearance() && !oldGdi.appearance_conflict());
    CHECK(run_writer(L"--child-piercing"));
    CHECK(read(glPiercingPath)!=earlierPiercing);
    CHECK(!oldGl.save_piercing() && oldGl.piercing_conflict());
    CHECK(oldGl.reload_piercing() && !oldGl.piercing_conflict());
    CHECK(oldGdi.shutdown() && oldGl.shutdown());
#endif
}
