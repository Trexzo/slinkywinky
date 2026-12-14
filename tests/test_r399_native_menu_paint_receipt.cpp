// R399: the immutable GL11 frame receives an actual source-fed requested
// state only at the exact canonical painted row. No game/GUI preview writes.
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/menu_mouse_gesture.hpp"
#include "slinkywinky/menu_visual_geometry.hpp"
#include "slinkywinky/gui_module_control_handoff.hpp"
#include <iostream>
#include <stdexcept>
#include <algorithm>
#include <cmath>
#include <thread>
#include <string_view>
using namespace slinkywinky;
#define CHECK(x) do{if(!(x))throw std::runtime_error("R399: " #x);}while(false)

static void roundtrip(std::string_view name,MenuTab tab) {
    MenuState menu;
    // R400: the owned R399 click is an actual COMPACT GL11 surface.
    // The preexisting default wide-card appearance has 68px bodies and
    // clips the eighth focused Move module in a 420px compact viewport.
    // A clipped source card correctly returns no hit; don't fabricate
    // acceptance from a geometry-insensitive test fixture.
    menu.set_compact(true);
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
    CHECK(changed!=frame->visible.end() && !changed->preview_enabled);
    CHECK(frame->native_owner_paint.size()==1u &&
          frame->native_owner_paint.front().catalog_index==index &&
          frame->native_owner_paint.front().source_sequence==123u &&
          frame->native_owner_paint.front().requested_enabled);
    CHECK(!apply_native_owner_paint_receipt(*frame,feed,name,123u));
    CHECK(!menu.preview_enabled(index)); // original MenuState untouched
    CHECK(make_module_arraylist_display(*feed.latest())->active_names.empty());

    // R399.2 source-shaped paired mouse click; no OS/LWJGL hook exists.
    // The target may be a non-profile-backed native module only because
    // this frame contains the independently authenticated paint receipt.
    const auto panel=menu_panel_geometry(
        676u,630u,false,MenuPanelMode::CompactOverlay);
    CHECK(panel);
    const auto visibleIndex=static_cast<std::size_t>(
        changed-frame->visible.begin());
    const auto card=menu_module_card_rect(
        *frame,panel->logical_width(),visibleIndex);
    const int px=static_cast<int>(std::lround(panel->left+
        panel->scale*(card.x+card.width-menu_card_inner_padding-
                      menu_switch_width+20.0f)));
    const int py=static_cast<int>(std::lround(panel->top+
        panel->scale*(card.y+menu_card_inner_padding+10.0f)));
    const auto nativeHit=hit_test_menu(
        *frame,MenuPanelMode::CompactOverlay,px,py);
    if(!nativeHit || nativeHit->kind!=MenuHitKind::Toggle ||
       nativeHit->catalog_index!=index)
        throw std::runtime_error(
            "R400 compact native toggle not source-hittable: "+
            std::string(name)+" row="+std::to_string(visibleIndex)+
            " y="+std::to_string(py)+
            " kind="+std::to_string(nativeHit?
                static_cast<int>(nativeHit->kind):-1));
    MenuMouseGesture mouse;
    CHECK(mouse.press(*frame,MenuPanelMode::CompactOverlay,
                      px,py,1000u,true));
    const auto release=mouse.release(
        *frame,MenuPanelMode::CompactOverlay,px,py,1030u,true);
    CHECK(release && release->kind==MenuHitKind::Toggle &&
          release->catalog_index==index);

    // R404: a real source-shaped release must match its exact painted
    // canonical native owner and the still-current authoritative epoch.
    GuiModuleControlHandoff handoff;
    auto noReceipt=*frame;
    noReceipt.native_owner_paint.clear();
    CHECK(!handoff.request_painted_native_toggle(
        menu,nav,feed,noReceipt,*release,123u));
    auto forged=*release;
    forged.catalog_index=(index+1u)%official_module_catalog().size();
    CHECK(!handoff.request_painted_native_toggle(
        menu,nav,feed,*frame,forged,123u));
    CHECK(!handoff.request_painted_native_toggle(
        menu,nav,feed,*frame,*release,122u));
    auto fakeWorld=*frame;
    fakeWorld.native_owner_paint.front().world_generation=9u;
    CHECK(!handoff.request_painted_native_toggle(
        menu,nav,feed,fakeWorld,*release,123u));
    CHECK(handoff.request_painted_native_toggle(
        menu,nav,feed,*frame,*release,123u));
    CHECK(handoff.view().request &&
          handoff.view().request->canonical_name==name &&
          !handoff.view().request->enable);
    native.source_sequence=124u;
    native.modules.front().requested_enabled=false;
    bool acked=false;
    std::thread owner([&]{
        const auto request=handoff.take_on_module_owner();
        if(request && request->id==1u &&
           request->canonical_name==name && !request->enable)
            acked=handoff.acknowledge_on_module_owner(
                request->id,native,feed);
    });
    owner.join();
    CHECK(acked && handoff.view().phase==
          GuiModuleControlPhase::Acknowledged);
    CHECK(!apply_native_owner_paint_receipt(*frame,feed,name,123u));
    // A changed authoritative source state requires a NEW paint frame.
    auto refreshed=session.next(menu,&profile,&nav);
    CHECK(refreshed);
    CHECK(!apply_native_owner_paint_receipt(*refreshed,feed,name,123u));
    CHECK(apply_native_owner_paint_receipt(*refreshed,feed,name,124u));
    CHECK(refreshed->native_owner_paint.size()==1u &&
          refreshed->native_owner_paint.front().source_sequence==124u &&
          !refreshed->native_owner_paint.front().requested_enabled);
    CHECK(!menu.preview_enabled(index));
    // A verified mouse release against an old painted epoch must never
    // enqueue a newer authoritative request behind the caller's back.
    GuiModuleControlHandoff stalePaint;
    CHECK(!stalePaint.request_painted_native_toggle(
        menu,nav,feed,*frame,*release,123u));
    CHECK(stalePaint.view().phase==GuiModuleControlPhase::Idle &&
          !stalePaint.view().request);
    // The newly painted epoch is independently admissible. A subsequent
    // source publication makes the pending copy stale only at OWNER dequeue;
    // it must not poison the newer authoritative feed or execute an action.
    MenuMouseGesture refreshedMouse;
    CHECK(refreshedMouse.press(*refreshed,MenuPanelMode::CompactOverlay,
                               px,py,3000u,true));
    const auto refreshedRelease=refreshedMouse.release(
        *refreshed,MenuPanelMode::CompactOverlay,px,py,3030u,true);
    CHECK(refreshedRelease && refreshedRelease->kind==MenuHitKind::Toggle &&
          refreshedRelease->catalog_index==index);
    GuiModuleControlHandoff copiedPaint;
    CHECK(copiedPaint.request_painted_native_toggle(
        menu,nav,feed,*refreshed,*refreshedRelease,124u));
    const auto queued=copiedPaint.view();
    CHECK(queued.phase==GuiModuleControlPhase::Pending &&
          queued.request &&
          queued.request->canonical_name==name &&
          queued.request->observed_source_sequence==124u &&
          queued.request->world_generation==0u &&
          queued.request->enable);
    auto newer=native;
    newer.source_sequence=125u;
    CHECK(feed.publish(newer));
    bool admittedStale=true;
    std::thread staleOwner([&]{
        admittedStale=copiedPaint.take_on_module_owner_if_current(feed)
                          .has_value();
    });
    staleOwner.join();
    CHECK(!admittedStale &&
          copiedPaint.view().phase==GuiModuleControlPhase::Denied &&
          !copiedPaint.view().request);
    CHECK(!feed.retired() && feed.latest() &&
          feed.latest()->source_sequence==125u);

    // Repaint against the healthy NEW source epoch. The same GUI
    // handoff must accept a fresh, actual paired mouse gesture and
    // acknowledge only its original native row, not replay the stale
    // request. This is a local GUI/owner transaction, not gameplay.
    auto repainted=session.next(menu,&profile,&nav);
    CHECK(repainted);
    CHECK(apply_native_owner_paint_receipt(*repainted,feed,name,125u));
    MenuMouseGesture retryMouse;
    CHECK(retryMouse.press(*repainted,MenuPanelMode::CompactOverlay,
                           px,py,4000u,true));
    const auto retryRelease=retryMouse.release(
        *repainted,MenuPanelMode::CompactOverlay,px,py,4030u,true);
    CHECK(retryRelease && retryRelease->kind==MenuHitKind::Toggle &&
          retryRelease->catalog_index==index);
    CHECK(copiedPaint.request_painted_native_toggle(
        menu,nav,feed,*repainted,*retryRelease,125u));
    CHECK(copiedPaint.view().request &&
          copiedPaint.view().request->id==2u &&
          copiedPaint.view().request->enable);
    auto recovered=native;
    recovered.source_sequence=126u;
    recovered.modules[0].requested_enabled=true;
    bool acceptedRetry=false;
    std::thread retryOwner([&]{
        const auto request=copiedPaint.take_on_module_owner_if_current(feed);
        if(request && request->id==2u && request->enable)
            acceptedRetry=copiedPaint.acknowledge_on_module_owner(
                request->id,recovered,feed);
    });
    retryOwner.join();
    CHECK(acceptedRetry &&
          copiedPaint.view().phase==GuiModuleControlPhase::Acknowledged &&
          copiedPaint.view().last_confirmed_source_sequence==126u &&
          feed.latest() && feed.latest()->source_sequence==126u &&
          feed.latest()->modules[0].requested_enabled);
    std::cout<<"R1284_GUI_NATIVE_PAINT_STALE_RETRY_PASS\\n";
    MenuMouseGesture stale;
    CHECK(stale.press(*frame,MenuPanelMode::CompactOverlay,
                      px,py,2000u,true));
    CHECK(!stale.release(*refreshed,MenuPanelMode::CompactOverlay,
                         px,py,2030u,true));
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
             <<" preview_unchanged=1 source_focus=1"
             <<" source_paired_mouse=1 owner_ack=1 stale_click_denied=1\n";
}
