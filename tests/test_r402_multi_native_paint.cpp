// R402: 3 Move + 1 Visual native owner switches share ONE source epoch;
// a source-selected GUI never silently paints local preview flags as native.
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_mouse_gesture.hpp"
#include "slinkywinky/gui_module_control_handoff.hpp"
#include "slinkywinky/menu_visual_geometry.hpp"
#include <algorithm>
#include <cmath>
#include <iostream>
#include <optional>
#include <stdexcept>
#include <string_view>
using namespace slinkywinky;
#define CHECK(x) do {if(!(x))throw std::runtime_error("R402: " #x);}while(false)

static ModuleArrayListSnapshot nativeStates(std::uint64_t sequence) {
    ModuleArrayListSnapshot state;
    state.source_sequence=sequence;
    state.world_generation=0;
    state.world_ready=false;
    state.modules={
        {"No Jump Delay",true,false,0},
        {"No Slow",false,false,0},
        {"Sprint",true,false,0},
        {"Anti Debuff",true,false,0}};
    return state;
}
static std::size_t testTab(
        ModuleArrayListFeed& feed,MenuTab tab,
        std::uint64_t expectedSequence,
        std::size_t expectedCount) {
    MenuState menu;
    menu.set_compact(true);
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(tab));
    if(tab==MenuTab::Move) {
        // Sprint is the ninth Move row; source scroll must reveal it.
        for(int i=0;i<8;i++)CHECK(nav.apply(MenuNavAction::NextRow));
        CHECK(nav.visible_focus() && *nav.visible_focus()==25u);
    }
    MenuRenderSession frames;
    CHECK(frames.attach(1u,676u,630u));
    auto frame=frames.next(menu,&profile,&nav);
    CHECK(frame && frame->tab==tab && frame->native_owner_paint.empty());
    if(tab==MenuTab::Move) {
        ModuleArrayListFeed partial;
        auto missing=nativeStates(expectedSequence);
        missing.modules.erase(missing.modules.begin()+1); // No Slow
        CHECK(partial.publish(missing));
        CHECK(!apply_all_native_owner_paint_receipts(
            *frame,partial,expectedSequence));
        CHECK(frame->native_owner_paint.empty());
    }
    CHECK(!apply_all_native_owner_paint_receipts(
        *frame,feed,expectedSequence-1u));
    CHECK(apply_all_native_owner_paint_receipts(
        *frame,feed,expectedSequence));
    CHECK(frame->native_owner_paint.size()==expectedCount);
    CHECK(!apply_all_native_owner_paint_receipts(
        *frame,feed,expectedSequence)); // no duplicated source records

    const auto panel=menu_panel_geometry(
        676u,630u,false,MenuPanelMode::CompactOverlay);
    CHECK(panel);
    std::size_t hits=0;
    std::optional<MenuHit> focusedRelease;
    for(const auto& record:frame->native_owner_paint) {
        const auto row=std::find_if(
            frame->visible.begin(),frame->visible.end(),
            [&record](const MenuItem& item) {
                return item.catalog_index==record.catalog_index;
            });
        CHECK(row!=frame->visible.end() &&
              !row->preview_enabled &&
              !menu.preview_enabled(record.catalog_index) &&
              record.source_sequence==expectedSequence &&
              record.world_generation==0);
        const auto i=static_cast<std::size_t>(row-frame->visible.begin());
        const auto card=menu_module_card_rect(
            *frame,panel->logical_width(),i);
        CHECK(card.y+card.height<=
              panel->logical_height()-menu_panel_padding);
        const int x=static_cast<int>(std::lround(
            panel->left+panel->scale*(card.x+card.width-
            menu_card_inner_padding-menu_switch_width+20.0f)));
        const int y=static_cast<int>(std::lround(
            panel->top+panel->scale*(card.y+menu_card_inner_padding+10.0f)));
        const auto hit=hit_test_menu(
            *frame,MenuPanelMode::CompactOverlay,x,y);
        CHECK(hit && hit->kind==MenuHitKind::Toggle &&
              hit->catalog_index==record.catalog_index);
        MenuMouseGesture mouse;
        CHECK(mouse.press(*frame,MenuPanelMode::CompactOverlay,x,y,1000u,true));
        const auto release=mouse.release(
            *frame,MenuPanelMode::CompactOverlay,x,y,1050u,true);
        CHECK(release && release->kind==MenuHitKind::Toggle &&
              release->catalog_index==record.catalog_index);
        if(nav.visible_focus() &&
           *nav.visible_focus()==record.catalog_index)
            focusedRelease=*release;
        ++hits;
    }
    CHECK(hits==expectedCount);
    if(tab==MenuTab::Move) {
        CHECK(focusedRelease && focusedRelease->catalog_index==25u);
        GuiModuleControlHandoff handoff;
        auto inconsistent=*frame;
        const auto firstOther=std::find_if(
            inconsistent.native_owner_paint.begin(),
            inconsistent.native_owner_paint.end(),
            [](const MenuNativeOwnerPaint& r){return r.catalog_index!=25u;});
        CHECK(firstOther!=inconsistent.native_owner_paint.end());
        firstOther->requested_enabled=!firstOther->requested_enabled;
        CHECK(!handoff.request_painted_native_toggle(
            menu,nav,feed,inconsistent,*focusedRelease,expectedSequence));
        CHECK(handoff.view().phase==GuiModuleControlPhase::Idle);
        auto duplicated=*frame;
        const auto other=std::find_if(
            duplicated.native_owner_paint.begin(),
            duplicated.native_owner_paint.end(),
            [](const MenuNativeOwnerPaint& r){return r.catalog_index!=25u;});
        CHECK(other!=duplicated.native_owner_paint.end());
        const auto second=std::find_if(
            other+1,duplicated.native_owner_paint.end(),
            [](const MenuNativeOwnerPaint& r){return r.catalog_index!=25u;});
        CHECK(second!=duplicated.native_owner_paint.end());
        *second=*other;
        CHECK(!handoff.request_painted_native_toggle(
            menu,nav,feed,duplicated,*focusedRelease,expectedSequence));
        CHECK(handoff.view().phase==GuiModuleControlPhase::Idle);
        auto missing=*frame;
        missing.native_owner_paint.front().catalog_index=0u;
        CHECK(!handoff.request_painted_native_toggle(
            menu,nav,feed,missing,*focusedRelease,expectedSequence));
        CHECK(handoff.view().phase==GuiModuleControlPhase::Idle);
        CHECK(handoff.request_painted_native_toggle(
            menu,nav,feed,*frame,*focusedRelease,expectedSequence));
        CHECK(handoff.view().phase==GuiModuleControlPhase::Pending);
    }

    auto changed=nativeStates(expectedSequence+1u);
    for(auto& row:changed.modules)row.requested_enabled=false;
    CHECK(feed.publish(changed));
    CHECK(!apply_all_native_owner_paint_receipts(
        *frame,feed,expectedSequence)); // old snapshot no longer admitted
    auto refreshed=frames.next(menu,&profile,&nav);
    CHECK(refreshed && apply_all_native_owner_paint_receipts(
        *refreshed,feed,expectedSequence+1u));
    CHECK(refreshed->native_owner_paint.size()==expectedCount);
    for(const auto& row:refreshed->native_owner_paint)
        CHECK(!row.requested_enabled);
    CHECK(frames.detach());
    return hits;
}

int main() {
    ModuleArrayListFeed move;
    CHECK(move.publish(nativeStates(81u)));
    CHECK(testTab(move,MenuTab::Move,81u,3u)==3u);
    ModuleArrayListFeed visual;
    CHECK(visual.publish(nativeStates(81u)));
    CHECK(testTab(visual,MenuTab::Visual,81u,1u)==1u);
    // Duplicate producer names must permanently retire the feed.
    ModuleArrayListFeed invalid;
    auto bad=nativeStates(81u);
    bad.modules.push_back(bad.modules.front());
    CHECK(!invalid.publish(bad) && invalid.retired());
    std::cout<<"R402_MULTIPLE_NATIVE_SWITCHES_ONE_SOURCE_EPOCH_PASS"
             <<" move=3 visual=1 local_preview=0 stale_epoch_denied=1"
             <<" missing_native_state_denied=1\n";
}
