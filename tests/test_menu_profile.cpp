#include "slinkywinky/menu_profile.hpp"
#include <cmath>
#include <filesystem>
#include <fstream>
#include <stdexcept>
#include <string>
#include <thread>
#define CHECK(x) do {if(!(x))throw std::runtime_error("R86 profile binding: " #x);}while(false)

using namespace slinkywinky;

int main() {
    MenuState menu;
    MenuProfileBridge profile(menu);
    for(std::size_t i=0;i<official_module_catalog().size();++i) {
        const bool expected=(i==0||i==1||i==2||i==4||i==6||i==12||
                             i==15||i==17||i==18||i==20||i==23||
                             i==24||i==25||i==26||
                             i==22||i==59||i==60||i==61||
                             i==62||i==63);
        CHECK(module_has_profile_setting(i)==expected);
        CHECK(!profile.enabled(i));
    }
    CHECK(!module_has_profile_setting(65));
    CHECK(!profile.toggle(65));
    CHECK(!profile.toggle(3)); // Auto Weapon is catalog-only.
    CHECK(!profile.toggle(15)); // Initially outside the visible page.
    CHECK(!profile.toggle(17)); // Wrong tab even though the index exists.
    CHECK(profile.toggle(0));
    CHECK(profile.toggle(1));
    CHECK(profile.toggle(2));
    CHECK(profile.toggle(4));
    CHECK(profile.toggle(6));
    CHECK(profile.settings().combat.aim_enabled);
    CHECK(profile.settings().combat.auto_block_enabled);
    CHECK(profile.settings().combat.auto_clicker_enabled);
    CHECK(profile.settings().backtrack_enabled);
    CHECK(profile.settings().combat.hit_select_enabled);
    CHECK(menu.page()[0].preview_enabled);
    CHECK(!menu.page()[3].preview_enabled);
    CHECK(profile.toggle(0) && !profile.enabled(0));
    CHECK(!menu.page()[0].preview_enabled);
    CHECK(profile.scroll_by(9));
    CHECK(menu.scroll()==9 && menu.page().size()==8);
    CHECK(!profile.toggle(6)); // Stale off-screen row is refused.
    CHECK(profile.toggle(12));
    CHECK(profile.toggle(15));
    CHECK(profile.settings().combat.reach_enabled);
    CHECK(profile.settings().velocity.enabled);
    CHECK(menu.page()[3].preview_enabled); // Reach: catalog index 12.
    CHECK(menu.page()[6].preview_enabled); // Velocity: catalog index 15.
    CHECK(!profile.scroll_by(20));
    CHECK(profile.select(MenuTab::Move));
    CHECK(profile.toggle(17)); // First-party Fast Accel profile-only.
    CHECK(profile.enabled(17) && menu.page()[0].preview_enabled);
    CHECK(profile.toggle(18)); // First-party Instant Stop profile only.
    CHECK(!profile.toggle(19)); // Inv Walk remains unsupported.
    CHECK(profile.toggle(22)); // No Slow source-profile only.
    CHECK(profile.select(MenuTab::Utility));
    CHECK(!profile.toggle(59)); // Not in the first visible Utility page.
    CHECK(profile.scroll_by(10));
    CHECK(profile.toggle(59)); // Item Use Fix
    CHECK(profile.toggle(60)); // No Hit Delay
    CHECK(profile.toggle(62)); // No Use Delay
    CHECK(profile.toggle(61)); // First-party packet observation only.
    CHECK(profile.toggle(63)); // Ping Fix proposal only.
    // The independently owned numeric primary is editable only while the
    // real source row is expanded, then transactionally saved as v1 mode.
    CHECK(profile.primary(61) && profile.primary(61)->value==0.f);
    CHECK(!profile.adjust_primary(61,1)); // collapsed row
    CHECK(menu.toggle_expanded(61));
    CHECK(profile.adjust_primary(61,1));
    CHECK(profile.adjust_primary(61,1));
    CHECK(!profile.adjust_primary(61,1)); // bounded upper mode
    CHECK(profile.settings().no_item_release_mode==2u);
    CHECK(menu.toggle_expanded(61));
    CHECK(profile.select(MenuTab::Combat));
    CHECK(profile.scroll_by(9));
    CHECK(menu.page()[3].preview_enabled && menu.page()[6].preview_enabled);

    const auto file=std::filesystem::temp_directory_path()/
        "slinkywinky-r86-settings-profile.ini";
    std::error_code ignored;
    std::filesystem::remove(file,ignored);
    std::filesystem::remove(std::filesystem::path(file.string()+".bak"),ignored);
    std::filesystem::remove(std::filesystem::path(file.string()+".tmp"),ignored);
    CHECK(profile.save(file));
    const auto saved=load_settings(file);
    CHECK(saved.valid && saved.settings.combat.auto_clicker_enabled);
    CHECK(saved.settings.velocity.enabled && saved.settings.combat.reach_enabled);
    CHECK(saved.settings.fast_accel_enabled);
    CHECK(saved.settings.no_slow_enabled && saved.settings.item_use_fix_enabled &&
          saved.settings.no_hit_delay_enabled && saved.settings.no_use_delay_enabled &&
          saved.settings.no_item_release_enabled && saved.settings.ping_fix_enabled &&
          saved.settings.no_item_release_mode==2u);
    CHECK(saved.settings.combat.aim_enabled==false);

    MenuState freshMenu;
    freshMenu.set_compact(true); // Appearance independent of game profile.
    MenuProfileBridge fresh(freshMenu);
    CHECK(fresh.load(file));
    CHECK(fresh.enabled(2));
    CHECK(!fresh.enabled(0));
    CHECK(freshMenu.page()[2].preview_enabled);
    CHECK(freshMenu.appearance().compact);
    CHECK(fresh.settings().fast_accel_enabled);
    CHECK(fresh.settings().no_slow_enabled && fresh.settings().item_use_fix_enabled &&
          fresh.settings().no_hit_delay_enabled && fresh.settings().no_use_delay_enabled);
    CHECK(fresh.scroll_by(9));
    CHECK(freshMenu.page()[3].preview_enabled);
    CHECK(freshMenu.page()[6].preview_enabled);

    // A corrupted load must never partially apply its available keys.
    {
        std::ofstream broken(file,std::ios::binary|std::ios::trunc);
        broken<<"version=1\nauto_clicker_enabled=false\nclicks_per_second=oops\n";
    }
    CHECK(!fresh.load(file));
    CHECK(fresh.enabled(2) && fresh.enabled(12) && fresh.enabled(15));
    CHECK(freshMenu.page()[3].preview_enabled);
    ClientSettings invalid=fresh.settings();
    invalid.combat.clicks_per_second=9999.f;
    CHECK(!fresh.adopt(invalid));
    CHECK(fresh.enabled(2) && fresh.enabled(12));

    // R87: primary numeric controls are source-backed settings, never
    // preview-only counters or Minecraft input. Enforce focus and visibility.
    MenuState editorMenu;
    MenuProfileBridge editor(editorMenu);
    CHECK(!editor.primary(3).has_value());
    CHECK(!editor.primary(65).has_value());
    CHECK(!editor.adjust_primary(3,1));
    CHECK(!editor.adjust_primary(65,1));
    CHECK(!editor.adjust_primary(0,1)); // Must expand before editing.
    CHECK(editorMenu.toggle_expanded(0));
    CHECK(!editor.adjust_primary(0,0));
    CHECK(!editor.adjust_primary(0,2));
    CHECK(editor.adjust_primary(0,1));
    CHECK(std::fabs(editor.settings().combat.aim_range-4.25f)<0.0001f);
    CHECK(editorMenu.toggle_expanded(1));
    CHECK(editor.adjust_primary(1,1));
    CHECK(std::fabs(editor.settings().combat.block_range-3.35f)<0.0001f);
    CHECK(editorMenu.toggle_expanded(2));
    CHECK(editor.adjust_primary(2,1));
    CHECK(std::fabs(editor.settings().combat.clicks_per_second-12.5f)<0.0001f);
    CHECK(editorMenu.toggle_expanded(4));
    CHECK(editor.adjust_primary(4,1));
    CHECK(editor.settings().backtrack_ms==125u);
    CHECK(editorMenu.toggle_expanded(6));
    CHECK(editor.adjust_primary(6,1));
    CHECK(editor.settings().combat.hit_select_min_hurt==1);
    CHECK(editorMenu.toggle_expanded(15)); // Off-screen expansion alone is insufficient.
    CHECK(!editor.adjust_primary(15,-1));
    CHECK(editor.scroll_by(9));
    CHECK(!editor.adjust_primary(6,-1)); // Expanded, but off-screen.
    CHECK(editorMenu.toggle_expanded(12));
    CHECK(editor.adjust_primary(12,1));
    CHECK(editor.adjust_primary(15,-1));
    CHECK(std::fabs(editor.settings().velocity.horizontal-0.95f)<0.0001f);
    CHECK(editor.primary(15)->name!=nullptr);
    CHECK(editor.primary(4)->integral);
    CHECK(!editor.primary(12)->integral);
    CHECK(editor.select(MenuTab::Move));
    CHECK(!editor.adjust_primary(15,-1)); // Expanded but wrong tab.
    CHECK(editor.select(MenuTab::Combat));
    CHECK(editor.scroll_by(9));
    CHECK(editor.adjust_primary(15,1));
    CHECK(!editor.adjust_primary(15,1)); // Max 1.0 reached.
    CHECK(editor.adjust_primary(15,-1));
    // The profile bridge is the canonical owner for *every* mutating
    // route, including direct application calls bypassing MenuNavigation.
    // A non-owner must fail before reading or editing the mutable menu.
    const auto ownerProfile=editor.settings();
    const auto ownerPage=editorMenu.page();
    const auto foreignOutput=std::filesystem::temp_directory_path()/
        "slinkywinky-r87-foreign-profile-refused.ini";
    std::filesystem::remove(foreignOutput,ignored);
    bool foreignRefused=false;
    std::thread foreign([&]{
        foreignRefused=!editor.owner_thread() &&
            !editor.owns(editorMenu) &&
            !editor.select(MenuTab::Move) &&
            !editor.scroll_by(1) &&
            !editor.scroll_by_visible(1,4) &&
            !editor.toggle(2) &&
            !editor.toggle_recovered_boolean(0,0) &&
            !editor.set_recovered_slider(2,0,13.f) &&
            !editor.adjust_primary(2,1) &&
            !editor.adopt(ownerProfile) &&
            !editor.load(foreignOutput) &&
            !editor.save(foreignOutput) &&
            !editor.enabled(2) &&
            !editor.primary(2) &&
            !editor.recovered_boolean_setting(0) &&
            !editor.recovered_slider_setting(0);
    });
    foreign.join();
    CHECK(foreignRefused && editor.owner_thread() &&
          editor.owns(editorMenu));
    CHECK(!std::filesystem::exists(foreignOutput));
    CHECK(editor.settings().combat.clicks_per_second==
          ownerProfile.combat.clicks_per_second);
    const auto unchangedPage=editorMenu.page();
    CHECK(unchangedPage.size()==ownerPage.size());
    CHECK(editorMenu.tab()==MenuTab::Combat);
    const auto primaryFile=std::filesystem::temp_directory_path()/
        "slinkywinky-r87-primary-settings.ini";
    std::filesystem::remove(primaryFile,ignored);
    CHECK(editor.save(primaryFile));
    MenuState loadedMenu;
    MenuProfileBridge loadedEditor(loadedMenu);
    CHECK(loadedEditor.load(primaryFile));
    CHECK(std::fabs(loadedEditor.settings().combat.aim_range-4.25f)<0.0001f);
    CHECK(loadedEditor.settings().backtrack_ms==125u);
    CHECK(loadedEditor.settings().combat.hit_select_min_hurt==1);
    CHECK(std::fabs(loadedEditor.settings().velocity.horizontal-0.95f)<0.0001f);
    std::filesystem::remove(primaryFile,ignored);
    std::filesystem::remove(std::filesystem::path(primaryFile.string()+".bak"),ignored);

    // Exported settings are native models only; no Minecraft actions.
    const std::string serialized=serialize_settings(fresh.settings());
    CHECK(serialized.find("auto_clicker_enabled=true")!=std::string::npos);
    CHECK(serialized.find("reach_enabled=true")!=std::string::npos);
    CHECK(serialized.find("velocity_enabled=true")!=std::string::npos);
    CHECK(serialized.find("net.minecraft")==std::string::npos);
    std::filesystem::remove(file,ignored);
    std::filesystem::remove(std::filesystem::path(file.string()+".bak"),ignored);
    std::filesystem::remove(std::filesystem::path(file.string()+".tmp"),ignored);
    return 0;
}
