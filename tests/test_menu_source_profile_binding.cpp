#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include "slinkywinky/menu_numeric_quantization.hpp"
#include <cmath>
#include <filesystem>
#include <fstream>
#include <limits>
#include <stdexcept>
#include <string>
#include <string_view>
#include <thread>
#define CHECK(x) do {if(!(x))throw std::runtime_error(    "R155 source-native GUI binding line "+std::to_string(__LINE__));}while(false)
using namespace slinkywinky;
namespace {
std::size_t find(std::string_view mod,std::string_view group,
                 std::string_view label) {
    const auto& all=recovered_widget_catalog();
    for(std::size_t i=0;i<all.size();++i)
        if(std::string_view(all[i].module)==mod &&
           std::string_view(all[i].group)==group &&
           std::string_view(all[i].label)==label &&
           all[i].kind==RecoveredWidgetKind::Slider)return i;
    throw std::runtime_error("source fixture callsite missing");
}
bool close(float a,float b) {return std::fabs(a-b)<0.0002f;}
}
int main() {
    // All offline numeric paths share exact half-up quantization,
    // boundary admission and non-finite rejection.
    CHECK(menu_quantize_source_value(1.0f,1.0f,30.0f,0.5f)==1.0f);
    CHECK(menu_quantize_source_value(1.24f,1.0f,30.0f,0.5f)==1.0f);
    CHECK(menu_quantize_source_value(1.25f,1.0f,30.0f,0.5f)==1.5f);
    CHECK(menu_quantize_source_value(29.99f,1.0f,30.0f,0.5f)==30.0f);
    CHECK(!menu_quantize_source_value(-1.0f,1.0f,30.0f,0.5f));
    CHECK(!menu_quantize_source_value(10.0f,30.0f,1.0f,0.5f));
    CHECK(!menu_quantize_source_value(10.0f,1.0f,30.0f,0.0f));
    CHECK(!menu_quantize_source_value(
        std::numeric_limits<float>::quiet_NaN(),1.0f,30.0f,0.5f));
    CHECK(!menu_quantize_source_value(
        10.0f,1.0f,30.0f,std::numeric_limits<float>::infinity()));
    const auto cps=find("Auto Clicker","In-game","Target CPS");
    const auto back=find("Backtrack","Main","Maximum delay");
    const auto reach=find("Reach","Main","Distance");
    const auto chance=find("Velocity","Main","Chance");
    const auto block=find("Auto Block","Main","Range");
    const auto predict=find("Aim Assist","Aim","Predict");
    const auto safeMotion=find("Safe Walk","Main","Motion");
    const auto boost=find("Fast Accel","Main","Boost");
    const auto strafeAir=find("Strafe","Strength","Air");
    const auto strafeJump=find("Strafe","Strength","Jump");
    const auto strafeGround=find("Strafe","Strength","Ground");
    const auto strafeHurt=find("Strafe","Conditions","Maximum hurt time");
    MenuState menu;
    MenuProfileBridge profile(menu);
    // The full fixed 385-callsite binding index must remain exact:
    // eleven first-party typed settings, never a similarly named fixture
    // slider. The profile read path is also the renderer's lookup path.
    const auto& source=recovered_widget_catalog();
    CHECK(source.size()==385u);
    std::size_t mappedSliders=0;
    for(std::size_t i=0;i<source.size();++i) {
        const bool expected=i==cps || i==back || i==reach ||
                            i==chance || i==block || i==safeMotion ||
                            i==boost || i==strafeAir || i==strafeJump ||
                            i==strafeGround || i==strafeHurt;
        const auto actual=profile.recovered_slider_setting(i);
        CHECK(actual.has_value()==expected);
        if(actual) {
            CHECK(source[i].kind==RecoveredWidgetKind::Slider);
            ++mappedSliders;
        }
    }
    CHECK(mappedSliders==11u);
    CHECK(!profile.recovered_slider_setting(source.size()));
    CHECK(!profile.recovered_slider_setting(
        std::numeric_limits<std::size_t>::max()));
    CHECK(!profile.recovered_slider_setting(predict));
    CHECK(profile.recovered_slider_setting(cps)==12.0f);
    CHECK(profile.recovered_slider_setting(back)==100.0f);
    CHECK(close(*profile.recovered_slider_setting(block),3.1f));
    CHECK(!profile.set_recovered_slider(12,reach,4.0f)); // not visible
    CHECK(!profile.set_recovered_slider(2,predict,12.f)); // wrong module
    CHECK(!profile.set_recovered_slider(2,cps,-1.f));
    CHECK(!profile.set_recovered_slider(2,cps,21.f));
    CHECK(menu.toggle_expanded(2));
    CHECK(profile.set_recovered_slider(2,cps,13.27f));
    CHECK(close(profile.settings().combat.clicks_per_second,13.3f));
    CHECK(close(*menu.recovered_slider_override(cps),13.3f));
    CHECK(!profile.set_recovered_slider(2,cps,30.f));
    CHECK(close(profile.settings().combat.clicks_per_second,13.3f));
    CHECK(menu.toggle_expanded(1));
    CHECK(!profile.set_recovered_slider(1,block,7.f));
    CHECK(!menu.recovered_slider_override(block));
    CHECK(close(profile.settings().combat.block_range,3.1f));
    CHECK(profile.set_recovered_slider(1,block,5.1f));
    CHECK(close(profile.settings().combat.block_range,5.1f));
    CHECK(menu.toggle_expanded(4));
    CHECK(profile.set_recovered_slider(4,back,235.f));
    CHECK(profile.settings().backtrack_ms==240u);
    MenuRenderSession frames;
    CHECK(frames.attach(155,900,630));
    auto frame=frames.next(menu,&profile);
    CHECK(frame);
    CHECK(close(*frame->recovered_slider_overrides[cps],13.3f));
    CHECK(close(*frame->recovered_slider_overrides[block],5.1f));
    CHECK(close(*frame->recovered_slider_overrides[back],240.0f));
    // Full-array parity for the canonical indexed overlay: all five mapped
    // values win, while every unsupported source slider preserves its
    // unchanged preview value. The renderer must not classify 385 slots.
    for(std::size_t i=0;i<source.size();++i) {
        const auto mapped=profile.recovered_slider_setting(i);
        if(mapped)CHECK(frame->recovered_slider_overrides[i]==mapped);
        else CHECK(frame->recovered_slider_overrides[i]==
                   menu.recovered_slider_overrides()[i]);
    }
    CHECK(menu.toggle_expanded(0));
    const auto before=serialize_settings(profile.settings());
    CHECK(profile.set_recovered_slider(0,predict,17.0f));
    CHECK(profile.settings().combat.aim_range==4.f);
    CHECK(serialize_settings(profile.settings())==before);
    CHECK(menu.recovered_slider_override(predict)==17.f);
    CHECK(profile.scroll_by(9));
    CHECK(!profile.set_recovered_slider(2,cps,15.f)); // off-page
    CHECK(!profile.set_recovered_slider(12,reach,3.678f)); // collapsed
    CHECK(menu.toggle_expanded(12));
    CHECK(profile.set_recovered_slider(12,reach,3.678f));
    CHECK(close(profile.settings().combat.reach.distance,3.68f));
    CHECK(menu.toggle_expanded(15));
    CHECK(profile.set_recovered_slider(15,chance,65.1f));
    CHECK(close(profile.settings().velocity.chance_percent,65.f));
    CHECK(!profile.set_recovered_slider(15,chance,101.f));
    CHECK(profile.select(MenuTab::Move));
    CHECK(!profile.set_recovered_slider(15,chance,30.f)); // wrong tab
    CHECK(!profile.set_recovered_slider(12,reach,4.f));
    const auto file=std::filesystem::temp_directory_path()/
        "slinkywinky-r155-native-binding.ini";
    std::error_code error;
    std::filesystem::remove(file,error);
    CHECK(profile.save(file));
    MenuState restoredMenu;
    MenuProfileBridge restored(restoredMenu);
    CHECK(restored.load(file));
    CHECK(close(*restored.recovered_slider_setting(cps),13.3f));
    CHECK(close(*restored.recovered_slider_setting(block),5.1f));
    CHECK(restored.recovered_slider_setting(back)==240.f);
    CHECK(close(*restored.recovered_slider_setting(reach),3.68f));
    CHECK(restored.recovered_slider_setting(chance)==65.f);
    MenuRenderSession restoredFrames;
    CHECK(restoredFrames.attach(156,900,630));
    auto restoredFrame=restoredFrames.next(restoredMenu,&restored);
    CHECK(restoredFrame);
    CHECK(close(*restoredFrame->recovered_slider_overrides[cps],13.3f));
    CHECK(!restoredFrame->recovered_slider_overrides[predict]);
    CHECK(restoredMenu.toggle_expanded(2));
    CHECK(restored.set_recovered_slider(2,cps,14.f));
    CHECK(restored.load(file)); // persisted settings win over stale GUI
    restoredFrame=restoredFrames.next(restoredMenu,&restored);
    CHECK(restoredFrame);
    CHECK(close(*restoredFrame->recovered_slider_overrides[cps],13.3f));
    {std::ofstream damaged(file,std::ios::binary|std::ios::trunc);
     damaged<<"version=1\nclicks_per_second=oops\n";}
    CHECK(!restored.load(file));
    CHECK(close(*restored.recovered_slider_setting(cps),13.3f));
    // One source-matched recovered dropdown is now owned by the typed
    // profile rather than being an unrelated preview-only selection.
    std::size_t noItemMode=source.size();
    for(std::size_t i=0;i<source.size();++i)
        if(std::string_view(source[i].module)=="No Item Release" &&
           std::string_view(source[i].group)=="Main" &&
           std::string_view(source[i].label)=="Mode" &&
           source[i].kind==RecoveredWidgetKind::Dropdown)
            noItemMode=i;
    CHECK(noItemMode<source.size());
    MenuState packetMenu;
    MenuProfileBridge packetProfile(packetMenu);
    CHECK(packetProfile.select(MenuTab::Utility));
    CHECK(packetProfile.scroll_by(10));
    CHECK(packetMenu.toggle_expanded(61));
    CHECK(!packetProfile.select_preview_dropdown_option(1)); // no popup
    CHECK(packetMenu.open_recovered_choice_preview(61,noItemMode));
    CHECK(!packetProfile.select_preview_dropdown_option(3)); // out of range
    CHECK(packetMenu.dropdown_preview());
    CHECK(packetProfile.select_preview_dropdown_option(1));
    CHECK(!packetMenu.dropdown_preview());
    CHECK(packetProfile.settings().no_item_release_mode==1u);
    CHECK(packetMenu.recovered_choice_overrides()[noItemMode]==1u);
    CHECK(packetMenu.open_recovered_choice_preview(61,noItemMode));
    bool otherThreadAccepted=true;
    std::thread foreignChoice([&]{
        otherThreadAccepted=packetProfile.select_preview_dropdown_option(2);
    });
    foreignChoice.join();
    CHECK(!otherThreadAccepted && packetMenu.dropdown_preview());
    CHECK(packetProfile.select_preview_dropdown_option(2));
    CHECK(packetProfile.settings().no_item_release_mode==2u);
    // Direct preview-only MenuState mutations are deliberately not
    // sufficient to override the admitted typed settings owner.
    CHECK(packetMenu.open_recovered_choice_preview(61,noItemMode));
    CHECK(packetMenu.select_preview_dropdown_option(0));
    CHECK(packetMenu.recovered_choice_overrides()[noItemMode]==0u);
    CHECK(packetProfile.settings().no_item_release_mode==2u);
    MenuRenderSession packetFrames;
    CHECK(packetFrames.attach(157u,900u,630u));
    const auto packetFrame=packetFrames.next(packetMenu,&packetProfile);
    CHECK(packetFrame &&
          packetFrame->recovered_choice_overrides[noItemMode]==2u);
    const auto detachedPacketFrame=packetFrames.next(packetMenu);
    CHECK(detachedPacketFrame &&
          detachedPacketFrame->recovered_choice_overrides[noItemMode]==0u);
    CHECK(packetProfile.toggle(61)); // default off -> enabled
    CHECK(packetProfile.enabled(61));
    const auto packetFile=std::filesystem::temp_directory_path()/
        "slinkywinky-r155-native-noitem-choice.ini";
    std::filesystem::remove(packetFile,error);
    CHECK(packetProfile.save(packetFile));
    MenuState packetRestoredMenu;
    MenuProfileBridge packetRestored(packetRestoredMenu);
    CHECK(packetRestored.load(packetFile));
    CHECK(packetRestored.settings().no_item_release_mode==2u &&
          packetRestored.enabled(61));
    MenuRenderSession packetRestoredFrames;
    CHECK(packetRestoredFrames.attach(158u,900u,630u));
    const auto restoredChoice=packetRestoredFrames.next(
        packetRestoredMenu,&packetRestored);
    CHECK(restoredChoice &&
          restoredChoice->recovered_choice_overrides[noItemMode]==2u);
    CHECK(packetFrames.detach() && packetRestoredFrames.detach());
    std::filesystem::remove(packetFile,error);
    std::filesystem::remove(packetFile.string()+".bak",error);
    std::filesystem::remove(packetFile.string()+".tmp",error);

    // Six recovered movement sliders now commit to the pre-existing
    // first-party typed movement settings, with explicit percent/fraction
    // transformations and no separate module owner or game writes.
    {
        MenuState motionMenu;
        MenuProfileBridge motionProfile(motionMenu);
        CHECK(motionProfile.select(MenuTab::Move));
        CHECK(motionMenu.toggle_expanded(17));
        CHECK(motionProfile.set_recovered_slider(17,boost,73.f));
        CHECK(close(motionProfile.settings().fast_accel.acceleration,0.73f));
        CHECK(motionProfile.recovered_slider_setting(boost)==73.f);
        CHECK(!motionProfile.set_recovered_slider(17,boost,101.f));
        CHECK(motionMenu.toggle_expanded(24));
        CHECK(motionProfile.set_recovered_slider(24,safeMotion,0.63f));
        CHECK(close(motionProfile.settings().safe_walk.motion_multiplier,0.63f));
        CHECK(!motionProfile.set_recovered_slider(24,safeMotion,-0.01f));
        CHECK(!motionProfile.set_recovered_slider(26,strafeAir,67.f));
        CHECK(motionProfile.scroll_by(2));
        CHECK(motionMenu.toggle_expanded(26));
        CHECK(motionProfile.set_recovered_slider(26,strafeAir,67.f));
        CHECK(motionProfile.set_recovered_slider(26,strafeJump,48.f));
        CHECK(motionProfile.set_recovered_slider(26,strafeGround,32.f));
        CHECK(motionProfile.set_recovered_slider(26,strafeHurt,125.f));
        CHECK(close(static_cast<float>(
              motionProfile.settings().strafe.strength_air),0.67f));
        CHECK(close(static_cast<float>(
              motionProfile.settings().strafe.strength_jump),0.48f));
        CHECK(close(static_cast<float>(
              motionProfile.settings().strafe.strength_ground),0.32f));
        // Source max-hurt step is 10, so 125 snaps to 130.
        CHECK(close(static_cast<float>(
              motionProfile.settings().strafe.max_hurt_time),130.f));
        CHECK(!motionProfile.set_recovered_slider(26,strafeHurt,510.f));
        MenuRenderSession motionFrames;
        CHECK(motionFrames.attach(160,900,630));
        const auto current=motionFrames.next(motionMenu,&motionProfile);
        CHECK(current &&
              current->recovered_slider_overrides[boost]==73.f &&
              current->recovered_slider_overrides[safeMotion]==0.63f &&
              current->recovered_slider_overrides[strafeAir]==67.f &&
              current->recovered_slider_overrides[strafeJump]==48.f &&
              current->recovered_slider_overrides[strafeGround]==32.f &&
              current->recovered_slider_overrides[strafeHurt]==130.f);
        CHECK(motionFrames.detach());
        const auto motionFile=std::filesystem::temp_directory_path()/
            "slinkywinky-r155-native-movement-widgets.ini";
        std::error_code cleanup;
        std::filesystem::remove(motionFile,cleanup);
        CHECK(motionProfile.save(motionFile));
        MenuState restoredMotionMenu;
        MenuProfileBridge restoredMotion(restoredMotionMenu);
        CHECK(restoredMotion.load(motionFile));
        CHECK(close(*restoredMotion.recovered_slider_setting(boost),73.f) &&
              close(*restoredMotion.recovered_slider_setting(safeMotion),0.63f) &&
              close(*restoredMotion.recovered_slider_setting(strafeAir),67.f) &&
              close(*restoredMotion.recovered_slider_setting(strafeJump),48.f) &&
              close(*restoredMotion.recovered_slider_setting(strafeGround),32.f) &&
              close(*restoredMotion.recovered_slider_setting(strafeHurt),130.f));
        std::filesystem::remove(motionFile,cleanup);
        std::filesystem::remove(motionFile.string()+".bak",cleanup);
        std::filesystem::remove(motionFile.string()+".tmp",cleanup);
    }
    // No Hit Delay has the second source-matched native mode dropdown.
    // The local GUI mode, typed settings, immutable frame and persistence
    // must agree after exact visible popup selection.
    {
        const auto& all=recovered_widget_catalog();
        std::size_t hitMode=all.size();
        for(std::size_t i=0;i<all.size();++i)
            if(std::string_view(all[i].module)=="No Hit Delay" &&
               std::string_view(all[i].group)=="Main" &&
               std::string_view(all[i].label)=="Mode" &&
               all[i].kind==RecoveredWidgetKind::Dropdown)
                hitMode=i;
        CHECK(hitMode<all.size());
        MenuState hitMenu;
        MenuProfileBridge hitProfile(hitMenu);
        CHECK(hitProfile.select(MenuTab::Utility));
        CHECK(hitProfile.scroll_by(10));
        CHECK(hitMenu.toggle_expanded(60));
        CHECK(hitMenu.open_recovered_choice_preview(60,hitMode));
        CHECK(!hitProfile.select_preview_dropdown_option(2));
        CHECK(hitMenu.dropdown_preview());
        CHECK(hitProfile.select_preview_dropdown_option(1));
        CHECK(hitProfile.settings().no_hit_delay_mode==1u);
        CHECK(hitMenu.recovered_choice_overrides()[hitMode]==1u);
        MenuRenderSession hitFrames;
        CHECK(hitFrames.attach(161,900,630));
        const auto hitFrame=hitFrames.next(hitMenu,&hitProfile);
        CHECK(hitFrame && hitFrame->recovered_choice_overrides[hitMode]==1u);
        CHECK(hitMenu.open_recovered_choice_preview(60,hitMode));
        CHECK(hitMenu.select_preview_dropdown_option(0)); // inert preview only
        const auto stillOwned=hitFrames.next(hitMenu,&hitProfile);
        CHECK(stillOwned && stillOwned->recovered_choice_overrides[hitMode]==1u);
        CHECK(hitFrames.detach());
        CHECK(parse_settings(serialize_settings(hitProfile.settings())).settings
              .no_hit_delay_mode==1u);
    }

    CHECK(frames.detach() && restoredFrames.detach());
    std::filesystem::remove(file,error);
    std::filesystem::remove(file.string()+".bak",error);
    std::filesystem::remove(file.string()+".tmp",error);
    return 0;
}
