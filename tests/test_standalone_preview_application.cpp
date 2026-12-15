#include "slinkywinky/standalone_preview_application.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include "slinkywinky/session.hpp"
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
#include <iostream>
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
// A deliberately old timestamp makes a rewritten file observable even on
// filesystems with coarse timestamp resolution. Read back the rounded
// timestamp after setting it, to keep Windows/Linux behavior portable.
std::filesystem::file_time_type old_modtime(
        const std::filesystem::path& path) {
    const auto old=std::filesystem::last_write_time(path)-
                   std::chrono::hours(48);
    std::filesystem::last_write_time(path,old);
    return std::filesystem::last_write_time(path);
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
void verify_velocity_gui_packet_owner() {
    // R1288: an actual standalone Velocity GUI selection and its
    // source-matched Chance slider/primary setting must survive a versioned
    // file publication before reaching the existing HostSession packet
    // owner. No native packet bytes or Minecraft fields are touched.
    {
        TempRoot velocityRoot;
        StandalonePreviewApplication app;
        CHECK(app.start(velocityRoot.path,PreviewRenderer::Gl11)==
              PreviewStartResult::ready);
        CHECK(app.profile().select(MenuTab::Combat));
        CHECK(app.profile().scroll_by(9));
        CHECK(app.profile().toggle(15)); // real visible Velocity source row
        CHECK(app.menu().toggle_expanded(15));
        CHECK(app.profile().adjust_primary(15,-1)); // horizontal 0.95
        const auto& widgets=recovered_widget_catalog();
        std::size_t chanceWidget=widgets.size();
        for(std::size_t i=0;i<widgets.size();++i)
            if(std::string_view(widgets[i].module)=="Velocity" &&
               std::string_view(widgets[i].group)=="Main" &&
               std::string_view(widgets[i].label)=="Chance" &&
               widgets[i].kind==RecoveredWidgetKind::Slider)
                chanceWidget=i;
        CHECK(chanceWidget<widgets.size());
        CHECK(app.profile().set_recovered_slider(15,chanceWidget,50.f));
        auto settings=app.profile().settings();
        CHECK(settings.velocity.enabled &&
              std::abs(settings.velocity.horizontal-0.95f)<0.00001f &&
              std::abs(settings.velocity.chance_percent-50.f)<0.00001f);
        settings.velocity.vertical=0.8f;
        CHECK(app.profile().adopt(settings));
        CHECK(!app.committed_profile_snapshot()); // still only GUI state
        CHECK(app.save_profile());
        const auto committed=app.committed_profile_snapshot();
        CHECK(committed && committed->velocity.enabled &&
              std::abs(committed->velocity.vertical-0.8f)<0.00001f);
        HostSession host({1237,1249,1259,1277});
        CHECK(host.attach());
        const auto configured=host.configure(*committed,false,false);
        CHECK(configured && configured->valid && configured->commands.empty());
        CHECK(host.start_world());
        SourcePacketEvent observed{};
        observed.world_valid=observed.player_valid=true;
        observed.direction=SourcePacketDirection::Incoming;
        observed.kind=SourcePacketKind::ServerVelocity;
        observed.velocity_targets_local_player=true;
        observed.local_velocity=Knockback{10.f,5.f,-20.f};
        observed.velocity_unit_random=0.25f;
        observed.generation=host.mailbox().generation();
        observed.sequence=1u;
        auto denied=observed;
        denied.velocity_targets_local_player=false;
        CHECK(!host.evaluate_packet_event(denied));
        const auto decision=host.evaluate_packet_event(observed);
        CHECK(decision && decision->velocity_consulted &&
              decision->proposed_velocity &&
              std::abs(decision->proposed_velocity->x-9.5f)<0.00001f &&
              std::abs(decision->proposed_velocity->y-4.f)<0.00001f &&
              std::abs(decision->proposed_velocity->z+19.f)<0.00001f);
        CHECK(!host.evaluate_packet_event(observed));
        observed.sequence=2u;
        observed.velocity_unit_random=0.9f;
        const auto miss=host.evaluate_packet_event(observed);
        CHECK(miss && miss->velocity_consulted &&
              !miss->proposed_velocity);
        CHECK(app.profile().toggle(15)); // disabled in same owned GUI
        CHECK(app.save_profile());
        const auto disabledSettings=app.committed_profile_snapshot();
        CHECK(disabledSettings && !disabledSettings->velocity.enabled);
        const auto release=host.configure(*disabledSettings,false,false);
        CHECK(release && release->valid && release->emergency_release &&
              release->commands.size()==1u);
        CHECK(!host.evaluate_packet_event(observed));
        CHECK(host.acknowledge_release_applied(release->commands.front()));
        CHECK(host.start_world());
        observed.generation=host.mailbox().generation();
        observed.sequence=1u;
        observed.velocity_unit_random=0.25f;
        const auto inert=host.evaluate_packet_event(observed);
        CHECK(inert && !inert->velocity_consulted &&
              !inert->proposed_velocity);
        const auto shutdown=host.shutdown(false,false);
        CHECK(shutdown.valid && shutdown.commands.size()==1u &&
              host.acknowledge_release_applied(shutdown.commands.front()));
        StandalonePreviewApplication reopened;
        CHECK(reopened.start(velocityRoot.path,PreviewRenderer::Gdi)==
              PreviewStartResult::ready);
        const auto durable=reopened.committed_profile_snapshot();
        CHECK(durable && !durable->velocity.enabled &&
              std::abs(durable->velocity.horizontal-0.95f)<0.00001f &&
              std::abs(durable->velocity.chance_percent-50.f)<0.00001f);
        CHECK(app.shutdown() && reopened.shutdown());
        std::cout<<"R1288_STANDALONE_VELOCITY_GUI_TO_NATIVE_PACKET_PASS "
                 <<"sourceSlider=1 primary=1 savedProfile=1 "
                 <<"samePacketOwner=1 rejectedTarget=1 "
                 <<"chanceMiss=1 exactRelease=1 inactiveAfterRearm=1 "
                 <<"gamePacketWrites=0\n";
    }

}
}
int run_existing_ownership_suite(int argc,char** argv){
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
    // Explicit recovery is a genuine desktop startup transaction, not a
    // helper that silently replaces a damaged profile during start().
    // The operator must authorize it through the frontends. Preserve
    // EVERY malformed original byte and the independently valid backup.
    {
        TempRoot recoveryRoot;
        const auto dir=recoveryRoot.path/"SlinkyWinky";
        CHECK(std::filesystem::create_directories(dir));
        const auto primary=dir/"module-profile-preview.conf";
        const auto backup=std::filesystem::path(primary.string()+".bak");
        const auto damaged=std::filesystem::path(primary.string()+".damaged");
        const auto damaged1=std::filesystem::path(primary.string()+".damaged.1");
        const auto damaged2=std::filesystem::path(primary.string()+".damaged.2");
        const std::string invalid="version=1\\nclicks_per_second=wrong\\n";
        write(primary,invalid);
        StandalonePreviewApplication recovery;
        CHECK(recovery.start(recoveryRoot.path,PreviewRenderer::Gdi)==
              PreviewStartResult::invalid_profile);
        CHECK(!recovery.restore_damaged_profile_from_backup(
            {},PreviewRenderer::Gdi));
        CHECK(!recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi)); // no backup
        write(backup,"version=bad\\n");
        CHECK(!recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gl11));
        CHECK(read(primary)==invalid && !std::filesystem::exists(damaged));
        // A non-regular backup is refused without touching the primary.
        CHECK(std::filesystem::remove(backup));
        CHECK(std::filesystem::create_directory(backup));
        CHECK(!recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi));
        CHECK(std::filesystem::remove(backup));
        ClientSettings good{};
        good.combat.auto_clicker_enabled=true;
        const auto committed=serialize_settings(good);
        write(backup,committed);
        // Fail closed on any other invalid startup document too. A
        // successful profile restore must not leave the window unusable.
        const auto gdiAppearance=dir/"menu-preview.conf";
        const auto glPiercing=dir/"piercing-preview-only.conf";
        write(gdiAppearance,"version=bad\\n");
        CHECK(!recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi));
        CHECK(read(primary)==invalid && !std::filesystem::exists(damaged));
        CHECK(std::filesystem::remove(gdiAppearance));
        write(glPiercing,"version=bad\\n");
        CHECK(!recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gl11));
        CHECK(read(primary)==invalid && !std::filesystem::exists(damaged));
        CHECK(std::filesystem::remove(glPiercing));
        // Existing non-regular archive slots are never replaced.
        CHECK(std::filesystem::create_directory(damaged));
        CHECK(!recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi));
        CHECK(read(primary)==invalid && std::filesystem::is_directory(damaged));
        CHECK(std::filesystem::remove(damaged));
        CHECK(recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi));
        CHECK(read(primary)==committed && read(backup)==committed &&
              read(damaged)==invalid);
        // Existing valid settings are never recoverable/overwritable.
        CHECK(!recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi));
        CHECK(recovery.start(recoveryRoot.path,PreviewRenderer::Gdi)==
              PreviewStartResult::ready);
        CHECK(recovery.profile().settings().combat.auto_clicker_enabled);
        CHECK(!recovery.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi)); // active owner
        CHECK(recovery.shutdown());
        // A second incident must not retire or overwrite the first exact
        // original archive. Both renderers share the same profile.
        const std::string nextInvalid="version=1\\nbacktrack_ms=broken\\n";
        write(primary,nextInvalid);
        StandalonePreviewApplication repeated;
        CHECK(repeated.start(recoveryRoot.path,PreviewRenderer::Gl11)==
              PreviewStartResult::invalid_profile);
        bool foreignRestore=true;
        std::thread foreignRecovery([&]{
            foreignRestore=repeated.restore_damaged_profile_from_backup(
                recoveryRoot.path,PreviewRenderer::Gl11);
        });
        foreignRecovery.join();
        CHECK(!foreignRestore && read(primary)==nextInvalid);
        CHECK(repeated.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gl11));
        CHECK(read(primary)==committed && read(backup)==committed &&
              read(damaged)==invalid && read(damaged1)==nextInvalid);
        CHECK(repeated.start(recoveryRoot.path,PreviewRenderer::Gl11)==
              PreviewStartResult::ready);
        CHECK(repeated.shutdown());
        // A zero-byte primary is a possible interrupted/failed external
        // edit: recovery must preserve its exact EMPTY bytes, not invent
        // a marker or discard it.
        write(primary,"");
        StandalonePreviewApplication emptyOriginal;
        CHECK(emptyOriginal.start(recoveryRoot.path,PreviewRenderer::Gdi)==
              PreviewStartResult::invalid_profile);
        CHECK(emptyOriginal.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi));
        CHECK(read(damaged2).empty() && read(primary)==committed &&
              read(backup)==committed && read(damaged)==invalid);
        CHECK(emptyOriginal.start(recoveryRoot.path,PreviewRenderer::Gdi)==
              PreviewStartResult::ready);
        CHECK(emptyOriginal.shutdown());
        // No recovery of a missing primary: first-run normal startup is
        // distinct from explicit restoration of a malformed document.
        CHECK(std::filesystem::remove(primary));
        StandalonePreviewApplication absent;
        CHECK(!absent.restore_damaged_profile_from_backup(
            recoveryRoot.path,PreviewRenderer::Gdi));
        CHECK(!std::filesystem::exists(primary));
    }
    std::cout<<"R_STANDALONE_EXPLICIT_BACKUP_RECOVERY_PASS\\n";

    TempRoot root;
    StandalonePreviewApplication gl;
    CHECK(!gl.running());
    CHECK(gl.start({},PreviewRenderer::Gl11)==PreviewStartResult::no_storage_root);
    CHECK(gl.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(gl.files().appearance.filename()=="menu-gl-preview.conf");
    CHECK(gl.files().profile.filename()=="module-profile-preview.conf");
    CHECK(gl.files().piercing.filename()=="piercing-preview-only.conf");
    // No direct bridge save can bypass the application CAS on first run.
    CHECK(!gl.profile().save(gl.files().profile));
    CHECK(!std::filesystem::exists(gl.files().profile));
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
    std::string bypassError;
    CHECK(!gl.profile().save(profileFile,&bypassError));
    CHECK(bypassError.find("Application-managed")!=std::string::npos);
    CHECK(!gl.profile().load(profileFile));
    CHECK(read(profileFile)==profileBytes);
    CHECK(!profileBytes.empty() && !appearanceBytes.empty() && !piercingBytes.empty());
    // Repeated Save must not replace any unchanged published file, create
    // profile .bak unnecessarily, or reset the operating system write time.
    // All three still take the existing cross-process revision gate first.
    const auto pristineProfileTime=old_modtime(profileFile);
    const auto pristineAppearanceTime=old_modtime(appearanceFile);
    const auto pristinePiercingTime=old_modtime(piercingFile);
    CHECK(!std::filesystem::exists(profileFile.string()+".bak"));
    CHECK(gl.save_profile() && gl.save_appearance() && gl.save_piercing());
    CHECK(read(profileFile)==profileBytes &&
          read(appearanceFile)==appearanceBytes &&
          read(piercingFile)==piercingBytes);
    CHECK(std::filesystem::last_write_time(profileFile)==pristineProfileTime &&
          std::filesystem::last_write_time(appearanceFile)==pristineAppearanceTime &&
          std::filesystem::last_write_time(piercingFile)==pristinePiercingTime);
    CHECK(!std::filesystem::exists(profileFile.string()+".bak"));
    // An external appearance edit must not be imported through an active
    // local popup while numeric/color/profile input remains modal-owned.
    auto changedAppearance=gl.menu().appearance();
    changedAppearance.accent_rgb=0xE04060u;
    write(appearanceFile,serialize_menu_appearance(changedAppearance));
    CHECK(gl.menu().toggle_expanded(0u));
    CHECK(gl.menu().open_preview_dropdown(MenuDropdownKind::AimMode,0u));
    CHECK(!gl.reload_appearance() && !gl.reload_profile() &&
          !gl.reload_piercing());
    // Saving is also a publication: it must not race an uncommitted
    // modal edit or silently overwrite the independently changed disk.
    CHECK(!gl.save_appearance() && !gl.save_profile() &&
          !gl.save_piercing());
    CHECK(read(profileFile)==profileBytes &&
          read(piercingFile)==piercingBytes);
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
    CHECK(!gl.save_appearance() && !gl.save_profile() &&
          !gl.save_piercing());
    CHECK(read(profileFile)==profileBytes &&
          read(piercingFile)==piercingBytes);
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
    // A second window cannot bypass its stale revision through the
    // public profile bridge. Only the versioned app Save/Reload may write.
    CHECK(!second.profile().save(profileFile));
    CHECK(!second.profile().load(profileFile));
    CHECK(read(profileFile)==newerBytes && read(backupFile)==newerBackup);
    // A real changed save publishes the backup exactly once. An unchanged
    // second save keeps both its current file and the previous backup intact.
    const auto modifiedProfileTime=old_modtime(profileFile);
    const auto modifiedBackupTime=old_modtime(backupFile);
    CHECK(first.save_profile() && !first.profile_conflict());
    CHECK(read(profileFile)==newerBytes && read(backupFile)==newerBackup);
    CHECK(std::filesystem::last_write_time(profileFile)==modifiedProfileTime &&
          std::filesystem::last_write_time(backupFile)==modifiedBackupTime);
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
    // Restoring byte-identical old content cannot bypass the sticky
    // version-conflict gate; only explicit, verified reload clears it.
    CHECK(!second.save_profile() && second.profile_conflict());
    CHECK(read(profileFile)==restoredBytes);
    CHECK(second.reload_profile() && !second.profile_conflict());
    CHECK(second.save_profile() && !second.profile_conflict());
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
    CHECK(!a.save_appearance() && a.appearance_conflict());
    CHECK(read(appearanceShared)==newAppearance);
    CHECK(a.reload_appearance() && !a.appearance_conflict());
    CHECK(a.save_appearance());
    write(piercingShared,"version=bad\n");
    CHECK(!a.save_piercing() && a.piercing_conflict());
    CHECK(!a.reload_piercing() && a.piercing_conflict());
    CHECK(read(piercingShared)=="version=bad\n");
    write(piercingShared,serialize_piercing_preview(changed));
    const auto restoredPiercing=read(piercingShared);
    CHECK(!a.save_piercing() && a.piercing_conflict());
    CHECK(read(piercingShared)==restoredPiercing);
    CHECK(a.reload_piercing() && !a.piercing_conflict());
    CHECK(a.save_piercing());
    CHECK(a.shutdown() && b.shutdown() && gdiIndependent.shutdown());


    // The local editor and the independent HostSession remain separately
    // owned. Only a value COPY of an actually saved, unchanged profile
    // may pass their boundary. No game APIs, JNI or additional dispatcher.
    {
        TempRoot committedRoot;
        StandalonePreviewApplication editor;
        CHECK(editor.start(committedRoot.path,PreviewRenderer::Gl11)==
              PreviewStartResult::ready);
        CHECK(!editor.committed_profile_snapshot()); // first-run, not saved
        CHECK(editor.save_profile());
        const auto initial=editor.committed_profile_snapshot();
        CHECK(initial && !initial->combat.auto_clicker_enabled);
        const auto persisted=editor.files().profile;
        const auto pristine=read(persisted);

        StandalonePreviewApplication secondWindow;
        CHECK(secondWindow.start(committedRoot.path,PreviewRenderer::Gdi)==
              PreviewStartResult::ready);
        CHECK(secondWindow.committed_profile_snapshot());

        HostSession controlled({79,83,89,97});
        CHECK(controlled.attach());
        const auto admitted=controlled.configure(*initial,false,false);
        CHECK(admitted && admitted->valid && !admitted->emergency_release &&
              admitted->commands.empty());
        CHECK(controlled.start_world());
        TickSnapshot observation;
        observation.world_valid=true;
        observation.holding_weapon=true;
        observation.mouse_left=true;
        observation.elapsed_ms=1000u;
        observation.generation=controlled.mailbox().generation();
        CHECK(controlled.tick(observation).valid);

        CHECK(editor.profile().toggle(2));
        CHECK(!editor.committed_profile_snapshot()); // local unsaved edits
        const auto previouslySaved=read(persisted);
        CHECK(previouslySaved==pristine);
        CHECK(editor.save_profile());
        const auto changed=editor.committed_profile_snapshot();
        CHECK(changed && changed->combat.auto_clicker_enabled);
        CHECK(!secondWindow.committed_profile_snapshot() &&
              secondWindow.profile_conflict());
        CHECK(secondWindow.reload_profile() &&
              !secondWindow.profile_conflict());
        CHECK(secondWindow.committed_profile_snapshot());

        const auto oldGeneration=controlled.mailbox().generation();
        const auto changedHost=controlled.configure(*changed,false,false);
        CHECK(changedHost && changedHost->valid &&
              changedHost->emergency_release &&
              changedHost->commands.size()==1u &&
              changedHost->commands.front().kind==CommandKind::release_all &&
              changedHost->commands.front().generation==oldGeneration);
        CHECK(!controlled.start_world()); // host has not confirmed release
        CHECK(!controlled.configure(*changed,false,false));
        auto invalidReceipt=changedHost->commands.front();
        ++invalidReceipt.generation;
        CHECK(!controlled.acknowledge_release_applied(invalidReceipt));
        CHECK(controlled.acknowledge_release_applied(
            changedHost->commands.front()));
        CHECK(!controlled.acknowledge_release_applied(
            changedHost->commands.front()));
        CHECK(controlled.start_world());
        observation.generation=controlled.mailbox().generation();
        observation.elapsed_ms=1u;
        CHECK(controlled.tick(observation).valid);

        CHECK(editor.menu().toggle_expanded(0u));
        CHECK(editor.menu().open_preview_dropdown(
            MenuDropdownKind::AimMode,0u));
        CHECK(!editor.committed_profile_snapshot());
        CHECK(editor.menu().close_preview_dropdown());
        CHECK(editor.committed_profile_snapshot());

        bool foreignExport=true;
        std::thread foreignReader([&]{
            foreignExport=editor.committed_profile_snapshot().has_value();
        });
        foreignReader.join();
        CHECK(!foreignExport && editor.committed_profile_snapshot());

        // External changes are not silently re-exported, even when the
        // typed in-memory values happen to be valid. Reload is explicit.
        const auto saved=read(persisted);
        write(persisted,"version=bad\n");
        CHECK(!editor.committed_profile_snapshot() &&
              editor.profile_conflict());
        CHECK(!editor.reload_profile() && editor.profile_conflict());
        write(persisted,saved);
        CHECK(!editor.committed_profile_snapshot()); // sticky conflict
        CHECK(editor.reload_profile() && !editor.profile_conflict());
        CHECK(editor.committed_profile_snapshot());

        CHECK(std::filesystem::remove(persisted));
        CHECK(!editor.committed_profile_snapshot() &&
              editor.profile_conflict());
        write(persisted,saved);
        CHECK(!editor.committed_profile_snapshot());
        CHECK(editor.reload_profile() && editor.committed_profile_snapshot());

        // A sparse, commented but valid saved document must not be
        // rejected merely because serialize_settings canonicalizes it.
        write(persisted,
              "# externally maintained standalone owner profile\n"
              "version=1\nauto_clicker_enabled=true\n");
        CHECK(!editor.committed_profile_snapshot());
        CHECK(editor.reload_profile());
        const auto sparse=editor.committed_profile_snapshot();
        CHECK(sparse && sparse->combat.auto_clicker_enabled);

        CHECK(controlled.shutdown(false,false).valid);
        CHECK(editor.shutdown() && secondWindow.shutdown());
        CHECK(!editor.committed_profile_snapshot() &&
              !secondWindow.committed_profile_snapshot());
    }

    // End-to-end independent desktop GUI: a real source-dropdown
    // selection must reach the saved exact-byte profile and then the
    // separately owned packet-event HostSession, without JNI/network I/O.
    {
        TempRoot packetRoot;
        StandalonePreviewApplication packetApp;
        CHECK(packetApp.start(packetRoot.path,PreviewRenderer::Gl11)==
              PreviewStartResult::ready);
        const auto& widgets=recovered_widget_catalog();
        std::size_t modeWidget=widgets.size();
        for(std::size_t i=0;i<widgets.size();++i)
            if(std::string_view(widgets[i].module)=="No Item Release" &&
               std::string_view(widgets[i].group)=="Main" &&
               std::string_view(widgets[i].label)=="Mode" &&
               widgets[i].kind==RecoveredWidgetKind::Dropdown)
                modeWidget=i;
        CHECK(modeWidget<widgets.size());
        CHECK(packetApp.profile().select(MenuTab::Utility));
        CHECK(packetApp.profile().scroll_by(10));
        CHECK(packetApp.profile().toggle(61)); // No Item Release
        CHECK(packetApp.profile().toggle(63)); // Ping Fix
        CHECK(packetApp.menu().toggle_expanded(61));
        CHECK(packetApp.menu().open_recovered_choice_preview(61,modeWidget));
        CHECK(packetApp.profile().select_preview_dropdown_option(1));
        CHECK(!packetApp.committed_profile_snapshot()); // still unsaved
        CHECK(packetApp.save_profile());
        const auto savedPacket=packetApp.committed_profile_snapshot();
        CHECK(savedPacket && savedPacket->no_item_release_enabled &&
              savedPacket->ping_fix_enabled &&
              savedPacket->no_item_release_mode==1u);
        HostSession packetOwner({101,103,107,109});
        CHECK(packetOwner.attach());
        const auto configured=packetOwner.configure(*savedPacket,false,false);
        CHECK(configured && configured->valid && configured->commands.empty());
        CHECK(packetOwner.start_world());
        SourcePacketEvent event{};
        event.world_valid=event.player_valid=true;
        event.generation=packetOwner.mailbox().generation();
        event.sequence=1;
        event.kind=SourcePacketKind::ClientUseItem;
        event.stack_present=event.item_present=true;
        event.item_id=260; // non-sword admitted in mode 1
        const auto armed=packetOwner.evaluate_packet_event(event);
        CHECK(armed && armed->release_armed);
        event.sequence=2;
        event.kind=SourcePacketKind::ClientDigging;
        event.stack_present=event.item_present=false;
        event.item_id=-1;event.digging_status=5;
        const auto suppress=packetOwner.evaluate_packet_event(event);
        CHECK(suppress && suppress->suppress_release_proposed &&
              !suppress->release_armed);
        event.sequence=3;event.kind=SourcePacketKind::ClientKeepAlive;
        event.digging_status=0;
        const auto keep=packetOwner.evaluate_packet_event(event);
        CHECK(keep && keep->suppress_keepalive_proposed);
        CHECK(!packetOwner.evaluate_packet_event(event)); // stale
        const auto stop=packetOwner.shutdown(false,false);
        CHECK(stop.valid && stop.commands.size()==1u);
        CHECK(!packetOwner.attach()); // must acknowledge terminal release
        CHECK(packetOwner.acknowledge_release_applied(
            stop.commands.front()));
        CHECK(packetOwner.attach()); // no inherited packet lease
        CHECK(packetOwner.start_world()); // unconfigured legacy session
        event.generation=packetOwner.mailbox().generation();
        event.sequence=1;
        CHECK(!packetOwner.evaluate_packet_event(event));
        const auto finalStop=packetOwner.shutdown(false,false);
        CHECK(finalStop.valid && finalStop.commands.size()==1u);
        CHECK(packetOwner.acknowledge_release_applied(
            finalStop.commands.front()));
        StandalonePreviewApplication packetReloaded;
        CHECK(packetReloaded.start(packetRoot.path,PreviewRenderer::Gdi)==
              PreviewStartResult::ready);
        const auto reopened=packetReloaded.committed_profile_snapshot();
        CHECK(reopened && reopened->no_item_release_enabled &&
              reopened->ping_fix_enabled &&
              reopened->no_item_release_mode==1u);
        CHECK(packetApp.shutdown() && packetReloaded.shutdown());
        std::cout<<"R_STANDALONE_PACKET_GUI_PROFILE_OWNER_PASS\n";
    }

    // R1288 integration is executed as a second CTest invocation of this
    // same test executable, with a separate stack and lifetime boundary.

#ifdef _WIN32
    // Real separate Win32 process updates the common profile. The original
    // long-lived editor then refuses to clobber that newer file.
    StandalonePreviewApplication stale;
    CHECK(stale.start(root.path,PreviewRenderer::Gl11)==PreviewStartResult::ready);
    CHECK(stale.committed_profile_snapshot());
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
    CHECK(!stale.committed_profile_snapshot() && stale.profile_conflict());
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
    return 0;
}


// Keep the long-standing cross-process/document suite and the additional
// GUI-to-native-packet scenario in separate invocations of the SAME test
// executable. MSVC Debug reserves large frames for simultaneous local
// StandalonePreviewApplication fixtures even across disjoint lexical scopes.
// No production allocation or runtime policy is changed by this test split.
int main(int argc,char** argv){
    if(argc==2 && std::string(argv[1])=="--velocity-ownership"){
        verify_velocity_gui_packet_owner();
        return 0;
    }
    return run_existing_ownership_suite(argc,argv);
}
