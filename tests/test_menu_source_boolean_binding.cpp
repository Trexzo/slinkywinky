#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include <algorithm>
#include <array>
#include <filesystem>
#include <fstream>
#include <stdexcept>
#include <string>
#include <string_view>
#define CHECK(x) do {if(!(x))throw std::runtime_error(    "R156 Boolean GUI binding line "+std::to_string(__LINE__));}while(false)
using namespace slinkywinky;
namespace {
std::size_t find(std::string_view module,std::string_view group,
                 std::string_view label) {
    const auto& source=recovered_widget_catalog();
    for(std::size_t i=0;i<source.size();++i)
        if(std::string_view(source[i].module)==module &&
           std::string_view(source[i].group)==group &&
           std::string_view(source[i].label)==label &&
           source[i].kind==RecoveredWidgetKind::Boolean)return i;
    throw std::runtime_error("source Boolean not found");
}
bool visible(const MenuState& menu,std::size_t module,std::size_t widget) {
    const auto& all=recovered_widget_catalog();
    const auto& catalog=official_module_catalog();
    if(module>=catalog.size() || widget>=all.size())return false;
    std::array<const RecoveredWidget*,5> page{};
    if(!recovered_widget_visible_page(catalog[module].name,
        menu.settings_offset(module),static_cast<int>(menu.aim_preview_mode()),
        static_cast<int>(menu.target_preview_mode()),page))return false;
    for(const auto* candidate:page)
        if(candidate==&all[widget])return true;
    return false;
}
void expose(MenuState& menu,std::size_t module,std::size_t widget) {
    if(!menu.expanded(module))CHECK(menu.toggle_expanded(module));
    for(int i=0;i<15 && !visible(menu,module,widget);++i)
        CHECK(menu.change_settings_page(module,1));
    CHECK(visible(menu,module,widget));
}
}
int main() {
    const auto aim=find("Aim Assist","Conditions","Mouse pressed");
    const auto block=find("Auto Block","Conditions","Damaged");
    const auto reach=find("Reach","Conditions","Sprinting");
    const auto other=find("Auto Clicker","In-game","Randomize");
    MenuState menu;
    MenuProfileBridge profile(menu);
    // Enumerate every immutable source callsite. Sixteen Boolean
    // controls are backed by typed first-party settings; all other
    // recovered fixture switches remain non-authoritative previews.
    const std::array<std::size_t,16> expected{{
        aim,block,reach,
        find("Sprint","Allow while","In inventory"),
        find("Sprint","Allow while","Using item"),
        find("Sprint","Allow while","Backwards"),
        find("Sprint","Allow while","Sideways"),
        find("Safe Walk","Conditions","Looking down"),
        find("Safe Walk","Conditions","Not moving forward"),
        find("Safe Walk","Conditions","Holding blocks"),
        find("Fast Accel","Conditions","Holding weapon"),
        find("Fast Accel","Conditions","Not damaged"),
        find("Strafe","Conditions","Holding weapon"),
        find("Keep Sprint","Main","Allow reducing"),
        find("Keep Sprint","Conditions","On ground"),
        find("No Use Delay","Main","Allow desync abuse")
    }};
    const auto& source=recovered_widget_catalog();
    CHECK(source.size()==385u);
    std::size_t mappedBooleans=0;
    for(std::size_t i=0;i<source.size();++i) {
        const bool shouldMatch=std::find(expected.begin(),expected.end(),i)
                                  !=expected.end();
        const auto actual=profile.recovered_boolean_setting(i);
        CHECK(actual.has_value()==shouldMatch);
        if(actual) {
            CHECK(source[i].kind==RecoveredWidgetKind::Boolean);
            ++mappedBooleans;
        }
    }
    CHECK(mappedBooleans==16u);
    CHECK(!profile.recovered_boolean_setting(source.size()));
    CHECK(!profile.recovered_boolean_setting(source.size()+500u));
    CHECK(!profile.recovered_boolean_setting(other));
    CHECK(profile.recovered_boolean_setting(aim)==false);
    CHECK(profile.recovered_boolean_setting(block)==false);
    CHECK(profile.recovered_boolean_setting(reach)==false);
    CHECK(!profile.toggle_recovered_boolean(0,aim)); // not expanded
    CHECK(!profile.toggle_recovered_boolean(0,recovered_widget_catalog().size()));
    expose(menu,0,aim);
    CHECK(profile.toggle_recovered_boolean(0,aim));
    CHECK(profile.settings().combat.aim_requires_mouse);
    CHECK(menu.recovered_boolean_override(aim)==true);
    CHECK(profile.toggle_recovered_boolean(0,aim));
    CHECK(!profile.settings().combat.aim_requires_mouse);
    CHECK(menu.recovered_boolean_override(aim)==false);
    CHECK(profile.toggle_recovered_boolean(0,aim));
    CHECK(!profile.toggle_recovered_boolean(1,aim)); // wrong module
    CHECK(!profile.toggle_recovered_boolean(1,block)); // not expanded
    expose(menu,1,block);
    CHECK(profile.toggle_recovered_boolean(1,block));
    CHECK(profile.settings().combat.block_requires_damage);
    CHECK(menu.recovered_boolean_override(block)==true);
    MenuRenderSession frames;
    CHECK(frames.attach(157,900,630));
    auto frame=frames.next(menu,&profile);
    CHECK(frame && frame->recovered_boolean_overrides[aim]==true &&
          frame->recovered_boolean_overrides[block]==true);
    // Canonical overlay parity for every Boolean callsite: preserve each
    // unsupported GUI-only preview, but apply all sixteen typed settings.
    for(std::size_t i=0;i<source.size();++i) {
        const auto mapped=profile.recovered_boolean_setting(i);
        if(mapped)CHECK(frame->recovered_boolean_overrides[i]==mapped);
        else CHECK(frame->recovered_boolean_overrides[i]==
                   menu.recovered_boolean_overrides()[i]);
    }
    CHECK(profile.scroll_by(9));
    CHECK(!profile.toggle_recovered_boolean(1,block)); // offscreen
    expose(menu,12,reach);
    CHECK(profile.toggle_recovered_boolean(12,reach));
    CHECK(profile.settings().combat.reach.require_sprint);
    CHECK(menu.recovered_boolean_override(reach)==true);
    CHECK(profile.select(MenuTab::Move));
    CHECK(!profile.toggle_recovered_boolean(12,reach)); // wrong tab
    CHECK(profile.select(MenuTab::Combat));
    CHECK(!profile.toggle_recovered_boolean(12,reach)); // offscreen
    CHECK(profile.scroll_by(9));
    CHECK(profile.toggle_recovered_boolean(12,reach)); // visible again
    CHECK(!profile.settings().combat.reach.require_sprint);
    CHECK(profile.toggle_recovered_boolean(12,reach));
    const auto file=std::filesystem::temp_directory_path()/
        "slinkywinky-r156-native-boolean.ini";
    std::error_code ec;
    std::filesystem::remove(file,ec);
    CHECK(profile.save(file));
    MenuState restoredMenu;
    MenuProfileBridge restored(restoredMenu);
    CHECK(restored.load(file));
    CHECK(restored.recovered_boolean_setting(aim)==true);
    CHECK(restored.recovered_boolean_setting(block)==true);
    CHECK(restored.recovered_boolean_setting(reach)==true);
    MenuRenderSession restoredFrames;
    CHECK(restoredFrames.attach(158,900,630));
    auto restoredFrame=restoredFrames.next(restoredMenu,&restored);
    CHECK(restoredFrame);
    CHECK(restoredFrame->recovered_boolean_overrides[aim]==true);
    CHECK(restoredFrame->recovered_boolean_overrides[block]==true);
    CHECK(restoredFrame->recovered_boolean_overrides[reach]==true);
    expose(restoredMenu,0,aim);
    CHECK(restored.toggle_recovered_boolean(0,aim));
    CHECK(restored.recovered_boolean_setting(aim)==false);
    CHECK(restored.load(file));
    restoredFrame=restoredFrames.next(restoredMenu,&restored);
    CHECK(restoredFrame->recovered_boolean_overrides[aim]==true);
    {std::ofstream broken(file,std::ios::binary|std::ios::trunc);
     broken<<"version=1\naim_requires_mouse=INVALID\n";}
    CHECK(!restored.load(file));
    CHECK(restored.recovered_boolean_setting(aim)==true);

    // The existing source controls for maintained movement/interaction
    // policies now edit a SINGLE typed owner rather than decorative bits.
    {
        MenuState movementMenu;
        MenuProfileBridge movementProfile(movementMenu);
        CHECK(movementProfile.select(MenuTab::Move));
        expose(movementMenu,17,expected[10]); // Fast Accel: weapon
        CHECK(movementProfile.toggle_recovered_boolean(17,expected[10]));
        CHECK(movementProfile.toggle_recovered_boolean(17,expected[11]));
        expose(movementMenu,20,expected[14]); // Keep Sprint: on ground
        CHECK(movementProfile.toggle_recovered_boolean(20,expected[13]));
        CHECK(movementProfile.toggle_recovered_boolean(20,expected[14]));
        expose(movementMenu,24,expected[8]); // Safe Walk: no forward
        CHECK(movementProfile.toggle_recovered_boolean(24,expected[7]));
        CHECK(movementProfile.toggle_recovered_boolean(24,expected[8]));
        CHECK(movementProfile.toggle_recovered_boolean(24,expected[9]));
        CHECK(!movementProfile.toggle_recovered_boolean(26,expected[12]));
        CHECK(movementProfile.scroll_by(2));
        expose(movementMenu,26,expected[12]); // Strafe: weapon
        CHECK(movementProfile.toggle_recovered_boolean(26,expected[12]));
        CHECK(movementProfile.settings().fast_accel.require_weapon &&
              movementProfile.settings().fast_accel.require_not_damaged &&
              movementProfile.settings().keep_sprint_allow_reduce &&
              movementProfile.settings().keep_sprint_require_ground &&
              movementProfile.settings().safe_walk.require_looking_down &&
              movementProfile.settings().safe_walk.require_not_forward &&
              movementProfile.settings().safe_walk.require_holding_blocks &&
              movementProfile.settings().strafe.require_weapon);
        CHECK(movementProfile.select(MenuTab::Utility));
        CHECK(movementProfile.scroll_by(10));
        expose(movementMenu,62,expected[15]);
        CHECK(movementProfile.toggle_recovered_boolean(62,expected[15]));
        CHECK(movementProfile.settings().no_use_delay_allow_desync);
        CHECK(!movementProfile.toggle_recovered_boolean(20,expected[13]));
        // One owner snapshot wins over local preview-only edits on render.
        MenuRenderSession movementFrames;
        CHECK(movementFrames.attach(159,900,630));
        auto nativeFrame=movementFrames.next(movementMenu,&movementProfile);
        CHECK(nativeFrame);
        for(std::size_t n=7;n<expected.size();++n)
            CHECK(nativeFrame->recovered_boolean_overrides[expected[n]]==true);
        CHECK(movementFrames.detach());
        const auto movementFile=std::filesystem::temp_directory_path()/
            "slinkywinky-r156-movement-source-boolean.ini";
        std::error_code cleanup;
        std::filesystem::remove(movementFile,cleanup);
        CHECK(movementProfile.save(movementFile));
        MenuState restoredMovementMenu;
        MenuProfileBridge restoredMovement(restoredMovementMenu);
        CHECK(restoredMovement.load(movementFile));
        for(std::size_t n=7;n<expected.size();++n)
            CHECK(restoredMovement.recovered_boolean_setting(expected[n])==true);
        std::filesystem::remove(movementFile,cleanup);
        std::filesystem::remove(movementFile.string()+".bak",cleanup);
        std::filesystem::remove(movementFile.string()+".tmp",cleanup);
    }
    CHECK(frames.detach() && restoredFrames.detach());
    std::filesystem::remove(file,ec);
    std::filesystem::remove(file.string()+".bak",ec);
    std::filesystem::remove(file.string()+".tmp",ec);
    return 0;
}
