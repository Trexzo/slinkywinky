// R451: copy-only Java8 owner Effects transport cannot authorize native
// input, new module owner state or any gameplay field writes.
// Always-on C++ source validation independent of Java/JVM or Win32.
#include "slinkywinky/world_effects_readonly_paint.hpp"
#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/menu_navigation.hpp"
#include <iostream>
#include <optional>
#include <stdexcept>
#include <string>
#include <string_view>
#include <utility>

using namespace slinkywinky;
#define CHECK(x) do {if(!(x))throw std::runtime_error(\
    std::string("R451 line ")+std::to_string(__LINE__)+": " #x);}while(false)

int main() {
    ModuleArrayListFeed feed;
    ModuleArrayListSnapshot original;
    original.source_sequence=451u;
    original.world_generation=47u;
    original.world_ready=true;
    for(const auto name:kNativeOwnerProbeNames)
        original.modules.push_back({
            std::string(name),true,true,47u});
    CHECK(feed.publish(original));
    MenuState menu;
    MenuProfileBridge profile(menu);
    MenuNavigation nav(menu,profile);
    CHECK(nav.select_tab(MenuTab::Visual));
    const auto& catalog=official_module_catalog();
    std::size_t module=catalog.size();
    for(std::size_t i=0;i<catalog.size();++i)
        if(std::string_view(catalog[i].name)=="Anti Debuff" &&
           catalog[i].tab==MenuTab::Visual)module=i;
    CHECK(module<catalog.size());
    for(unsigned n=0;n<67u &&
        (!nav.visible_focus() || *nav.visible_focus()!=module);++n)
        CHECK(nav.apply(MenuNavAction::NextRow));
    CHECK(nav.visible_focus() &&
          *nav.visible_focus()==module);
    CHECK(menu.toggle_expanded(module));
    MenuRenderSession frames;
    CHECK(frames.attach(451u,676u,630u));
    const WorldEffectsReadOnlyReceipt effects{
        451u,47u,1u,true,true,false};
    const auto paint=[&](const WorldEffectsReadOnlyReceipt& receipt,
                         const ModuleArrayListFeed& source,
                         std::uint64_t expected)->bool {
        const auto built=frames.next(menu,&profile,&nav);
        if(!built)return false;
        auto frame=*built;
        if(!apply_all_native_owner_paint_receipts(
                frame,source,expected))return false;
        return apply_world_effects_readonly_paint(
            frame,source,receipt,expected);
    };
    auto frame=frames.next(menu,&profile,&nav);
    CHECK(frame && apply_all_native_owner_paint_receipts(
        *frame,feed,451u));
    CHECK(apply_world_effects_readonly_paint(
        *frame,feed,effects,451u));
    CHECK(frame->native_anti_debuff_settings_paint &&
          frame->native_anti_debuff_settings_paint->origin==
              MenuAntiDebuffPaintOrigin::WorldReadOnlyCopy &&
          frame->native_anti_debuff_settings_paint->settings_revision==1u &&
          frame->native_anti_debuff_settings_paint->blindness &&
          !frame->native_anti_debuff_settings_paint->nausea);
    CHECK(!apply_world_effects_readonly_paint(
        *frame,feed,effects,451u)); // no duplicate receipt
    const auto& widgets=recovered_widget_catalog();
    unsigned bound=0;
    for(std::size_t i=0;i<widgets.size();++i) {
        const auto& widget=widgets[i];
        if(std::string_view(widget.module)!="Anti Debuff" ||
           std::string_view(widget.group)!="Effects")continue;
        if(std::string_view(widget.label)=="Blindness") {
            CHECK(frame->recovered_boolean_overrides[i]==
                  std::optional<bool>(true));
            ++bound;
        }else if(std::string_view(widget.label)=="Nausea") {
            CHECK(frame->recovered_boolean_overrides[i]==
                  std::optional<bool>(false));
            ++bound;
        }
    }
    CHECK(bound==2u);
    CHECK(!paint(effects,feed,452u));
    auto stale=effects;stale.source_sequence=450u;
    CHECK(!paint(stale,feed,451u));
    stale=effects;stale.world_generation=46u;
    CHECK(!paint(stale,feed,451u));
    stale=effects;stale.settings_revision=0u;
    CHECK(!paint(stale,feed,451u));
    stale=effects;stale.overridden=false;
    CHECK(!paint(stale,feed,451u));
    auto forgedFeed=original;
    forgedFeed.source_sequence=452u;
    // The source feed's own schema permits a valid but permuted
    // canonical roster; R451 insists on the exact native owner order.
    std::swap(forgedFeed.modules[1],forgedFeed.modules[2]);
    ModuleArrayListFeed bad;
    CHECK(bad.publish(forgedFeed));
    stale=effects;stale.source_sequence=452u;
    CHECK(!paint(stale,bad,452u));
    CHECK(!bad.retired() && bad.latest());
    // Changing source under an otherwise identical effects publication
    // invalidates the prior WGL paint without guessing new settings.
    forgedFeed=original;
    forgedFeed.source_sequence=452u;
    CHECK(feed.publish(forgedFeed));
    CHECK(!paint(effects,feed,452u));
    stale=effects;stale.source_sequence=452u;stale.settings_revision=2u;
    CHECK(paint(stale,feed,452u));
    CHECK(frames.detach());
    feed.retire();
    bad.retire();
    std::cout<<"R451_READONLY_WORLD_EFFECTS_PAINT_SOURCE_NEGATIVES_PASS "
             <<"controls=2 settings_acks=0 game_actions=0\n";
}
