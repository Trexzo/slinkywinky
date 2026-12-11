#include "slinkywinky/standalone_preview_application.hpp"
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
    if(argc==3 && std::string(argv[1])=="--child-save") {
        StandalonePreviewApplication child;
        if(child.start(std::filesystem::path(argv[2]),PreviewRenderer::Gdi)
               !=PreviewStartResult::ready)return 5;
        if(!child.profile().toggle(2) || !child.save_profile() ||
           !child.shutdown())return 6;
        return 0;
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
    CHECK(gl.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::already_started);
    bool foreign=false;
    std::thread worker([&]{
        foreign=gl.save_profile() || gl.save_appearance() ||
                gl.reload_profile() || gl.save_piercing() || gl.shutdown();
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
#endif
}
