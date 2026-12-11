#include "slinkywinky/menu_navigation.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include <atomic>
#include <cmath>
#include <stdexcept>
#include <thread>
#include <iostream>
#define CHECK(x) do {if(!(x))throw std::runtime_error("R117 line "+std::to_string(__LINE__)+": " #x);}while(false)

using namespace slinkywinky;
int main() {
    try {
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation input(menu,profile);
    CHECK(input.owns(menu,profile));
    CHECK(input.visible_focus() && *input.visible_focus()==0);
    CHECK(!input.apply(MenuNavAction::PreviousRow)); // No wrap.
    CHECK(!input.select_tab(MenuTab::Unload));
    CHECK(!input.select_tab(MenuTab::Count));
    CHECK(!input.focus_visible_row(64));
    // A real GDI window now releases its selected numeric owner on blur.
    CHECK(input.clear_focus() && !input.visible_focus());
    CHECK(input.apply(MenuNavAction::NextRow));
    CHECK(input.visible_focus() && *input.visible_focus()==0u);
    CHECK(input.apply(MenuNavAction::NextRow));
    CHECK(*input.visible_focus()==1);
    CHECK(input.focus_visible_row(0));
    CHECK(*input.visible_focus()==0);
    CHECK(input.focus_visible_row(1));
    const auto initial=profile.primary(1);
    CHECK(initial.has_value());
    CHECK(!input.apply(MenuNavAction::IncreaseSetting)); // Not expanded.
    CHECK(input.apply(MenuNavAction::ExpandFocused));
    CHECK(menu.expanded(1));
    CHECK(input.apply(MenuNavAction::IncreaseSetting));
    CHECK(std::fabs(profile.primary(1)->value -
                    (initial->value+initial->step))<0.001f);
    CHECK(input.apply(MenuNavAction::ToggleFocusedPreview));
    CHECK(profile.enabled(1) && menu.preview_enabled(1));
    // A second toggle is only local profile state; no JVM is available.
    CHECK(input.apply(MenuNavAction::ToggleFocusedPreview));
    CHECK(!profile.enabled(1));
    CHECK(input.apply(MenuNavAction::NextRow));
    CHECK(*input.visible_focus()==2);
    CHECK(input.apply(MenuNavAction::NextRow));
    CHECK(*input.visible_focus()==3);
    CHECK(!input.apply(MenuNavAction::ToggleFocusedPreview));
    CHECK(input.apply(MenuNavAction::ExpandFocused)); // read-only source controls
    CHECK(!input.apply(MenuNavAction::IncreaseSetting));
    CHECK(!menu.preview_enabled(3) && menu.expanded(3));

    // All 17 combat rows are navigable; the eight-row viewport auto-scrolls.
    for(std::size_t i=4;i<=16;i++) {
        CHECK(input.apply(MenuNavAction::NextRow));
        CHECK(input.visible_focus() && *input.visible_focus()==i);
    }
    CHECK(menu.scroll()==9);
    CHECK(!input.apply(MenuNavAction::NextRow)); // Never past final row.
    CHECK(!input.apply(MenuNavAction::ToggleFocusedPreview)); // Weapons unsupported.
    CHECK(input.apply(MenuNavAction::PreviousRow));
    CHECK(*input.visible_focus()==15);
    for(std::size_t i=14;i<=14;i--) {
        CHECK(input.apply(MenuNavAction::PreviousRow));
        CHECK(*input.visible_focus()==i);
        if(i==0)break;
    }
    CHECK(menu.scroll()==0);
    CHECK(!input.apply(MenuNavAction::PreviousRow));

    // Mouse-wheel scrolling invalidates an old keyboard focus. The next
    // arrow selects the current visible edge instead of jumping to row 0.
    MenuState scrolledMenu;
    MenuProfileBridge scrolledProfile(scrolledMenu);
    MenuNavigation scrolledNav(scrolledMenu,scrolledProfile);
    CHECK(scrolledProfile.scroll_by(9));
    CHECK(scrolledMenu.scroll()==9 && !scrolledNav.visible_focus());
    CHECK(scrolledNav.apply(MenuNavAction::NextRow));
    CHECK(scrolledNav.visible_focus() && *scrolledNav.visible_focus()==9);
    CHECK(scrolledMenu.scroll()==9);
    CHECK(scrolledNav.clear_focus());
    CHECK(scrolledNav.apply(MenuNavAction::PreviousRow));
    CHECK(scrolledNav.visible_focus() && *scrolledNav.visible_focus()==16);
    CHECK(!scrolledNav.apply(MenuNavAction::NextRow));
    CHECK(scrolledProfile.scroll_by(-3));
    CHECK(scrolledMenu.scroll()==6 && !scrolledNav.visible_focus());
    CHECK(scrolledNav.apply(MenuNavAction::NextRow));
    CHECK(scrolledNav.visible_focus() && *scrolledNav.visible_focus()==6);
    CHECK(scrolledMenu.scroll()==6);
    CHECK(scrolledNav.focus_visible_row(9));
    CHECK(scrolledNav.apply(MenuNavAction::NextRow));
    CHECK(scrolledNav.visible_focus() && *scrolledNav.visible_focus()==10);

    CHECK(input.apply(MenuNavAction::NextTab));
    CHECK(menu.tab()==MenuTab::Move && menu.scroll()==0);
    CHECK(input.visible_focus() && *input.visible_focus()==17);
    CHECK(input.apply(MenuNavAction::ToggleFocusedPreview));
    CHECK(profile.enabled(17)); // First-party offline Fast Accel profile.
    CHECK(input.apply(MenuNavAction::NextTab));
    CHECK(menu.tab()==MenuTab::Visual && *input.visible_focus()==27);
    CHECK(input.apply(MenuNavAction::NextTab));
    CHECK(menu.tab()==MenuTab::Block && *input.visible_focus()==42);
    CHECK(input.apply(MenuNavAction::NextTab));
    CHECK(menu.tab()==MenuTab::Utility && *input.visible_focus()==49);
    CHECK(input.apply(MenuNavAction::NextTab));
    CHECK(menu.tab()==MenuTab::Profiles && !input.visible_focus());
    CHECK(!input.apply(MenuNavAction::ToggleFocusedPreview));
    CHECK(!input.apply(MenuNavAction::NextRow));
    CHECK(input.apply(MenuNavAction::NextTab));
    CHECK(menu.tab()==MenuTab::Combat && *input.visible_focus()==0);
    CHECK(input.apply(MenuNavAction::PreviousTab));
    CHECK(menu.tab()==MenuTab::Profiles && !input.visible_focus());
    CHECK(input.apply(MenuNavAction::PreviousTab));
    CHECK(menu.tab()==MenuTab::Utility && *input.visible_focus()==49);

    // R96 immutable render snapshots can express current focus without
    // granting gameplay activation or touching native Minecraft memory.
    CHECK(input.apply(MenuNavAction::NextTab));
    CHECK(menu.tab()==MenuTab::Profiles);
    CHECK(input.apply(MenuNavAction::NextTab));
    CHECK(menu.tab()==MenuTab::Combat);
    MenuRenderSession frameSource;
    CHECK(frameSource.attach(50,676,630));
    const auto frame0=frameSource.next(menu,&profile,&input);
    const auto focus0=input.visible_focus();
    CHECK(frame0 && focus0==0);
    CHECK(input.apply(MenuNavAction::NextRow));
    const auto frame1=frameSource.next(menu,&profile,&input);
    const auto focus1=input.visible_focus();
    CHECK(frame1 && focus1==1);
    CHECK(focus0==0); // Value snapshot predates cursor move.
    const auto unbound=frameSource.next(menu,&profile);
    CHECK(unbound); // Original MenuRenderFrame ABI has no focus field.

    MenuState foreignMenu;
    MenuProfileBridge foreignProfile(foreignMenu);
    MenuNavigation foreignInput(foreignMenu,foreignProfile);
    const auto sequence=frameSource.sequence();
    CHECK(!frameSource.next(menu,&profile,&foreignInput));
    CHECK(!frameSource.next(menu,nullptr,&input));
    CHECK(!frameSource.next(menu,&foreignProfile,&input));
    CHECK(frameSource.sequence()==sequence);
    CHECK(!input.owns(menu,foreignProfile));
    // Constructing another navigator on a foreign thread cannot mint a
    // second owner merely by recording that thread as its constructor.
    std::atomic<bool> foreignNavigatorRefused{false};
    std::thread foreignConstruct([&]{
        MenuNavigation outsider(menu,profile);
        foreignNavigatorRefused=!outsider.owner_thread() &&
            !outsider.owns(menu,profile) &&
            !outsider.visible_focus() &&
            !outsider.focus_visible_row(0u) &&
            !outsider.apply(MenuNavAction::NextRow) &&
            !outsider.select_tab(MenuTab::Move);
    });
    foreignConstruct.join();
    CHECK(foreignNavigatorRefused && input.owner_thread());

    std::atomic<bool> refused{false};
    std::thread notOwner([&]{
        const auto before=menu.scroll();
        refused=!input.owner_thread() &&
            !input.clear_focus() &&
            !input.focus_visible_row(0u) &&
            !input.select_tab(MenuTab::Move) &&
            !input.apply(MenuNavAction::NextRow) &&
            !input.visible_focus() && menu.scroll()==before;
    });
    notOwner.join();
    CHECK(refused);
    CHECK(input.visible_focus() && *input.visible_focus()==1);
    CHECK(frameSource.detach());
    // R117: keyboard-independent, owner-scoped pagination of all source
    // controls. Changes are preview-only and never enable gameplay.
    CHECK(input.select_tab(MenuTab::Combat));
    CHECK(input.focus_visible_row(0));
    CHECK(!input.apply(MenuNavAction::NextSettingsPage)); // collapsed
    CHECK(input.apply(MenuNavAction::ExpandFocused));
    CHECK(menu.expanded(0) && menu.settings_offset(0)==0);
    const auto count=recovered_widget_visible_count(
        "Aim Assist",static_cast<int>(menu.aim_preview_mode()),
        static_cast<int>(menu.target_preview_mode()));
    CHECK(count>10);
    std::size_t pages=1;
    while(input.apply(MenuNavAction::NextSettingsPage)) {
        CHECK(menu.settings_offset(0)==pages*5u);
        ++pages;
        CHECK(pages<=((count+4u)/5u));
    }
    CHECK(pages==(count+4u)/5u);
    CHECK(menu.settings_offset(0)==((count-1u)/5u)*5u);
    CHECK(!input.apply(MenuNavAction::NextSettingsPage));
    while(input.apply(MenuNavAction::PreviousSettingsPage))
        CHECK(menu.settings_offset(0)%5u==0u);
    CHECK(menu.settings_offset(0)==0);
    CHECK(!input.apply(MenuNavAction::PreviousSettingsPage));
    CHECK(input.apply(MenuNavAction::NextSettingsPage));
    CHECK(input.apply(MenuNavAction::ExpandFocused)); // collapse resets page
    CHECK(!menu.expanded(0) && menu.settings_offset(0)==0);
    CHECK(!input.apply(MenuNavAction::NextSettingsPage));
    CHECK(input.focus_visible_row(5));
    CHECK(input.apply(MenuNavAction::ExpandFocused)); // inert source-only
    CHECK(input.apply(MenuNavAction::NextSettingsPage));
    CHECK(!input.apply(MenuNavAction::ToggleFocusedPreview));
    CHECK(!menu.preview_enabled(5));
    CHECK(input.apply(MenuNavAction::ExpandFocused));
    CHECK(menu.settings_offset(5)==0);
    CHECK(!menu.change_settings_page(67,1));
    CHECK(!menu.change_settings_page(0,0));
    CHECK(!menu.change_settings_page(0,2));
    // R123: preview enums require focused, expanded Aim Assist and
    // never update game settings. A mode switch resets pagination.
    CHECK(input.focus_visible_row(0));
    CHECK(!input.apply(MenuNavAction::NextAimPreviewMode));
    CHECK(input.apply(MenuNavAction::ExpandFocused));
    CHECK(input.apply(MenuNavAction::NextSettingsPage));
    CHECK(menu.settings_offset(0)==5);
    CHECK(input.apply(MenuNavAction::NextAimPreviewMode));
    CHECK(menu.aim_preview_mode()==1 && menu.settings_offset(0)==0);
    CHECK(input.apply(MenuNavAction::NextAimPreviewMode));
    CHECK(menu.aim_preview_mode()==2);
    CHECK(recovered_widget_visible_count(
        "Aim Assist",2,0)==17);
    CHECK(input.apply(MenuNavAction::NextAimPreviewMode));
    CHECK(menu.aim_preview_mode()==3);
    CHECK(recovered_widget_visible_count(
        "Aim Assist",3,0)==19);
    CHECK(input.apply(MenuNavAction::NextAimPreviewMode));
    CHECK(menu.aim_preview_mode()==0);
    CHECK(input.apply(MenuNavAction::NextSettingsPage));
    CHECK(input.apply(MenuNavAction::NextTargetPreviewMode));
    CHECK(menu.target_preview_mode()==1 && menu.settings_offset(0)==0);
    CHECK(input.apply(MenuNavAction::NextTargetPreviewMode));
    CHECK(menu.target_preview_mode()==0);
    CHECK(!menu.set_aim_preview_mode(4));
    CHECK(!menu.set_target_preview_mode(2));
    CHECK(!menu.set_aim_preview_mode(0)); // no redundant mutation
    CHECK(input.focus_visible_row(1));
    CHECK(!input.apply(MenuNavAction::NextAimPreviewMode));
    CHECK(!input.apply(MenuNavAction::NextTargetPreviewMode));
    CHECK(input.focus_visible_row(0));
    CHECK(input.apply(MenuNavAction::ExpandFocused));
    CHECK(!menu.expanded(0) && menu.settings_offset(0)==0);
    CHECK(input.select_tab(MenuTab::Move));
    CHECK(!menu.change_settings_page(3,1)); // different module category
    CHECK(!menu.set_aim_preview_mode(1)); // wrong tab denied
    CHECK(!menu.set_target_preview_mode(1));

    // R229: this is a separate specialized Aim dropdown, not the
    // searchable Slot 1 modal. It must hold the same exclusive
    // navigation fence, even through direct model/profile methods.
    MenuState modal;
    MenuProfileBridge modalProfile(modal);
    MenuNavigation modalNav(modal,modalProfile);
    CHECK(modalNav.focus_visible_row(0u));
    CHECK(modalNav.apply(MenuNavAction::ExpandFocused));
    CHECK(modal.open_preview_dropdown(MenuDropdownKind::AimMode,0u));
    const auto originalPopup=modal.dropdown_preview();
    const auto originalFocus=modalNav.visible_focus();
    const auto originalScroll=modal.scroll();
    const auto originalPage=modal.settings_offset(0u);
    const auto originalAim=modal.aim_preview_mode();
    const auto originalSetting=modalProfile.primary(0u);
    CHECK(originalPopup && originalSetting);
    CHECK(!modal.select(MenuTab::Move));
    CHECK(!modalProfile.select(MenuTab::Move));
    CHECK(!modal.scroll_by(1));
    CHECK(!modalProfile.scroll_by(1));
    CHECK(!modal.scroll_by_visible(1,4u));
    CHECK(!modalProfile.scroll_by_visible(1,4u));
    CHECK(!modalNav.select_tab(MenuTab::Move));
    CHECK(!modalNav.focus_visible_row(1u));
    CHECK(!modalNav.apply(MenuNavAction::NextRow));
    CHECK(!modalNav.apply(MenuNavAction::NextTab));
    CHECK(!modal.toggle_expanded(0u));
    CHECK(!modal.change_settings_page(0u,1));
    CHECK(!modal.set_aim_preview_mode(1u));
    CHECK(!modal.toggle_preview(0u));
    CHECK(!modalProfile.adjust_primary(0u,1));
    CHECK(!modal.open_unload_confirmation_preview());
    CHECK(modal.dropdown_preview()==originalPopup &&
          modalNav.visible_focus()==originalFocus &&
          modal.scroll()==originalScroll &&
          modal.settings_offset(0u)==originalPage &&
          modal.aim_preview_mode()==originalAim &&
          modalProfile.primary(0u)->value==originalSetting->value);
    CHECK(modal.close_preview_dropdown());
    CHECK(modalNav.apply(MenuNavAction::NextTab));
    CHECK(modal.tab()==MenuTab::Move);

    // No game/OS keyboard input is ever used by this test.
    return 0;
    } catch(const std::exception& e) {
        std::cerr<<e.what()<<'\n';
        return 1;
    }
}
