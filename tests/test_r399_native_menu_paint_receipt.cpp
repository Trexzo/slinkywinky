// R399: the immutable GL11 frame receives an actual source-fed requested
// state only at the exact canonical painted row. No game/GUI preview writes.
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include <iostream>
#include <stdexcept>
#include <algorithm>
#include <string_view>
using namespace slinkywinky;
#define CHECK(x) do{if(!(x))throw std::runtime_error("R399: " #x);}while(false)

static void roundtrip(std::string_view name,MenuTab tab) {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(tab));
    const auto& catalog=official_module_catalog();
    const auto p=std::find_if(catalog.begin(),catalog.end(),
        [name](const MenuModule& row){return name==row.name;});
    CHECK(p!=catalog.end() && p->tab==tab);
    const auto index=static_cast<std::size_t>(p-catalog.begin());
    for(std::size_t n=0;n<catalog.size() &&
        (!nav.visible_focus() || *nav.visible_focus()!=index);++n)
        CHECK(nav.apply(MenuNavAction::NextRow));
    CHECK(nav.visible_focus() && *nav.visible_focus()==index);
    MenuRenderSession session;
    CHECK(session.attach(1u,676u,630u));
    auto frame=session.next(menu,&profile,&nav);
    CHECK(frame && frame->tab==tab && frame->visible.size()>0);
    const auto painted=std::find_if(frame->visible.begin(),
        frame->visible.end(),[index](const MenuItem& row){
            return row.catalog_index==index;});
    CHECK(painted!=frame->visible.end() &&
          std::string_view(painted->title)==name);
    CHECK(!menu.preview_enabled(index));

    ModuleArrayListFeed feed;
    ModuleArrayListSnapshot native;
    native.source_sequence=123u;
    native.world_generation=0u;
    native.world_ready=false;
    native.modules={{std::string(name),true,false,0u}};
    CHECK(feed.publish(native));
    // R399: stale feed, fake names and absent source all refuse.
    CHECK(!apply_native_owner_paint_receipt(*frame,feed,name,122u));
    CHECK(!apply_native_owner_paint_receipt(*frame,feed,"Ghost Hand",123u));
    CHECK(!apply_native_owner_paint_receipt(*frame,feed,"Chest Stealer",123u));
    CHECK(!apply_native_owner_paint_receipt(*frame,feed,name,124u));
    CHECK(!menu.preview_enabled(index));
    CHECK(apply_native_owner_paint_receipt(*frame,feed,name,123u));
    const auto changed=std::find_if(frame->visible.begin(),
        frame->visible.end(),[index](const MenuItem& row){
            return row.catalog_index==index;});
    CHECK(changed!=frame->visible.end() && changed->preview_enabled);
    CHECK(!menu.preview_enabled(index)); // original MenuState untouched
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());

    native.source_sequence=124u;
    native.modules.front().requested_enabled=false;
    CHECK(feed.publish(native));
    CHECK(!apply_native_owner_paint_receipt(*frame,feed,name,123u));
    CHECK(apply_native_owner_paint_receipt(*frame,feed,name,124u));
    const auto off=std::find_if(frame->visible.begin(),
        frame->visible.end(),[index](const MenuItem& row){
            return row.catalog_index==index;});
    CHECK(off!=frame->visible.end() && !off->preview_enabled);
    CHECK(!menu.preview_enabled(index));
    CHECK(session.detach());

    MenuState wrong;
    MenuProfileBridge wrongProfile(wrong);
    MenuNavigation wrongNav(wrong,wrongProfile);
    CHECK(wrongNav.select_tab(tab==MenuTab::Move?
                              MenuTab::Visual:MenuTab::Move));
    MenuRenderSession wrongSession;
    CHECK(wrongSession.attach(1u,676u,630u));
    auto other=wrongSession.next(wrong,&wrongProfile,&wrongNav);
    CHECK(other);
    CHECK(!apply_native_owner_paint_receipt(*other,feed,name,124u));
    CHECK(wrongSession.detach());
}

int main() {
    for(const auto name:kNativeOwnerProbeNames) {
        const auto& cat=official_module_catalog();
        const auto entry=std::find_if(cat.begin(),cat.end(),
            [name](const MenuModule& row){return name==row.name;});
        CHECK(entry!=cat.end());
        roundtrip(name,entry->tab);
    }
    std::cout<<"R399_FOUR_NATIVE_SWITCH_SOURCE_PAINT_RECEIPT_PASS"
             <<" requested_not_active=1 stale_denied=1"
             <<" preview_unchanged=1 source_focus=1\n";
}
