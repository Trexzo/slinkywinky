#include "slinkywinky/menu_profile.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include "slinkywinky/menu_numeric_quantization.hpp"
#include <algorithm>
#include <array>
#include <cmath>
#include <string_view>
#include <utility>

namespace slinkywinky {
namespace {
// Public module-catalog index, not an original Slinky implementation ID.
// Eight first-party model flags, not eight live Minecraft modules.
template <typename ProfileSettings>
auto setting(ProfileSettings& settings, std::size_t index) noexcept
    -> decltype(&settings.combat.aim_enabled) {
    switch(index) {
        case 0: return &settings.combat.aim_enabled;
        case 1: return &settings.combat.auto_block_enabled;
        case 2: return &settings.combat.auto_clicker_enabled;
        case 4: return &settings.backtrack_enabled;
        case 6: return &settings.combat.hit_select_enabled;
        case 12: return &settings.combat.reach_enabled;
        case 15: return &settings.velocity.enabled;
        case 25: return &settings.sprint.enabled;
        case 17: return &settings.fast_accel_enabled;
        case 18: return &settings.instant_stop_enabled;
        case 20: return &settings.keep_sprint_enabled;
        case 23: return &settings.null_move_enabled;
        case 24: return &settings.safe_walk_enabled;
        case 26: return &settings.strafe_enabled;
        case 22: return &settings.no_slow_enabled;
        case 59: return &settings.item_use_fix_enabled;
        case 60: return &settings.no_hit_delay_enabled;
        case 62: return &settings.no_use_delay_enabled;
        case 61: return &settings.no_item_release_enabled;
        case 63: return &settings.ping_fix_enabled;
        default: return nullptr;
    }
}
// Numeric binding is intentionally based on source module+group+label+kind,
 // never only on a user-editable caption or a position on a filtered page.
enum class NativeSlider : unsigned char {
    None,ClickerCps,BacktrackDelay,ReachDistance,VelocityChance,BlockRange,
    SafeWalkMotion,FastAccelBoost,StrafeAir,StrafeJump,StrafeGround,
    StrafeHurtLimit
};
enum class NativeBoolean : unsigned char {
    None,AimMousePressed,BlockDamaged,ReachSprinting,
    SprintInventory,SprintUsingItem,SprintBackwards,SprintSideways,
    SafeWalkLookingDown,SafeWalkNoForward,SafeWalkHoldingBlocks,
    FastAccelWeapon,FastAccelUndamaged,StrafeWeapon,
    KeepSprintAllowReducing,KeepSprintOnGround,NoUseDelayDesync
};
enum class NativeChoice : unsigned char { None,NoItemReleaseMode,NoHitDelayMode };
struct NativeBinding {
    NativeSlider slider;
    NativeBoolean boolean;
    NativeChoice choice;
    constexpr NativeBinding(NativeSlider s=NativeSlider::None,
                            NativeBoolean b=NativeBoolean::None,
                            NativeChoice c=NativeChoice::None) noexcept
        :slider(s),boolean(b),choice(c){}
};
// The recovered 385-entry source catalog is immutable. Classify each
// source module+group+label+kind exactly once instead of performing 770
// source-string comparisons on every profile-backed render frame.
// This is the existing first-party binding authority, not a second
// settings source or a match on editable GUI captions.
NativeBinding classify_native_binding(const RecoveredWidget& w) noexcept {
    const std::string_view module=w.module,group=w.group,label=w.label;
    if(w.kind==RecoveredWidgetKind::Slider) {
        if(module=="Auto Clicker" && group=="In-game" &&
           label=="Target CPS")return {NativeSlider::ClickerCps,NativeBoolean::None};
        if(module=="Backtrack" && group=="Main" &&
           label=="Maximum delay")return {NativeSlider::BacktrackDelay,NativeBoolean::None};
        if(module=="Reach" && group=="Main" &&
           label=="Distance")return {NativeSlider::ReachDistance,NativeBoolean::None};
        if(module=="Velocity" && group=="Main" &&
           label=="Chance")return {NativeSlider::VelocityChance,NativeBoolean::None};
        if(module=="Auto Block" && group=="Main" &&
           label=="Range")return {NativeSlider::BlockRange,NativeBoolean::None};
        if(module=="Safe Walk" && group=="Main" &&
           label=="Motion")return {NativeSlider::SafeWalkMotion};
        if(module=="Fast Accel" && group=="Main" &&
           label=="Boost")return {NativeSlider::FastAccelBoost};
        if(module=="Strafe" && group=="Strength") {
            if(label=="Air")return {NativeSlider::StrafeAir};
            if(label=="Jump")return {NativeSlider::StrafeJump};
            if(label=="Ground")return {NativeSlider::StrafeGround};
        }
        if(module=="Strafe" && group=="Conditions" &&
           label=="Maximum hurt time")return {NativeSlider::StrafeHurtLimit};
    } else if(w.kind==RecoveredWidgetKind::Boolean) {
        if(module=="Aim Assist" && group=="Conditions" &&
           label=="Mouse pressed")return {NativeSlider::None,NativeBoolean::AimMousePressed};
        if(module=="Auto Block" && group=="Conditions" &&
           label=="Damaged")return {NativeSlider::None,NativeBoolean::BlockDamaged};
        if(module=="Reach" && group=="Conditions" &&
           label=="Sprinting")return {NativeSlider::None,NativeBoolean::ReachSprinting};
        if(module=="Sprint" && group=="Allow while") {
            if(label=="In inventory")return {NativeSlider::None,NativeBoolean::SprintInventory};
            if(label=="Using item")return {NativeSlider::None,NativeBoolean::SprintUsingItem};
            if(label=="Backwards")return {NativeSlider::None,NativeBoolean::SprintBackwards};
            if(label=="Sideways")return {NativeSlider::None,NativeBoolean::SprintSideways};
        }
        if(module=="Safe Walk" && group=="Conditions") {
            if(label=="Looking down")return {NativeSlider::None,NativeBoolean::SafeWalkLookingDown};
            if(label=="Not moving forward")return {NativeSlider::None,NativeBoolean::SafeWalkNoForward};
            if(label=="Holding blocks")return {NativeSlider::None,NativeBoolean::SafeWalkHoldingBlocks};
        }
        if(module=="Fast Accel" && group=="Conditions") {
            if(label=="Holding weapon")return {NativeSlider::None,NativeBoolean::FastAccelWeapon};
            if(label=="Not damaged")return {NativeSlider::None,NativeBoolean::FastAccelUndamaged};
        }
        if(module=="Strafe" && group=="Conditions" &&
           label=="Holding weapon")return {NativeSlider::None,NativeBoolean::StrafeWeapon};
        if(module=="Keep Sprint") {
            if(group=="Main" && label=="Allow reducing")
                return {NativeSlider::None,NativeBoolean::KeepSprintAllowReducing};
            if(group=="Conditions" && label=="On ground")
                return {NativeSlider::None,NativeBoolean::KeepSprintOnGround};
        }
        if(module=="No Use Delay" && group=="Main" &&
           label=="Allow desync abuse")
            return {NativeSlider::None,NativeBoolean::NoUseDelayDesync};
    } else if(w.kind==RecoveredWidgetKind::Dropdown) {
        if(module=="No Item Release" && group=="Main" &&
           label=="Mode" && std::string_view(w.options)=="Sword|Consumable|All")
            return {NativeSlider::None,NativeBoolean::None,
                    NativeChoice::NoItemReleaseMode};
        if(module=="No Hit Delay" && group=="Main" &&
           label=="Mode" && std::string_view(w.options)=="Regular|Legit")
            return {NativeSlider::None,NativeBoolean::None,
                    NativeChoice::NoHitDelayMode};
    }
    return {};
}
struct NativeBindingIndex {
    std::array<NativeBinding,385> by_widget{};
    // Only matched source callsites participate in a profile-backed
    // immutable render frame. Capacity follows the immutable catalog,
    // not the current twelve native mappings: new matches cannot overflow
    // or silently disappear if a later authorized source update adds one.
    std::array<std::size_t,385> mapped_indices{};
    std::size_t mapped_count=0;
};
const NativeBindingIndex& native_binding_index() noexcept {
    // One canonical, immutable classification for read/edit/render paths.
    // C++11 thread-safe initialization; fixed storage and no allocation.
    static const NativeBindingIndex indexed=[]() noexcept {
        NativeBindingIndex values{};
        const auto& catalog=recovered_widget_catalog();
        for(std::size_t i=0;i<catalog.size();++i) {
            const auto mapped=classify_native_binding(catalog[i]);
            values.by_widget[i]=mapped;
            if(mapped.slider!=NativeSlider::None ||
               mapped.boolean!=NativeBoolean::None ||
               mapped.choice!=NativeChoice::None)
                values.mapped_indices[values.mapped_count++]=i;
        }
        return values;
    }();
    return indexed;
}
NativeSlider bound_slider(std::size_t index) noexcept {
    const auto& bindings=native_binding_index().by_widget;
    return index<bindings.size()?bindings[index].slider:NativeSlider::None;
}
NativeBoolean bound_boolean(std::size_t index) noexcept {
    const auto& bindings=native_binding_index().by_widget;
    return index<bindings.size()?bindings[index].boolean:NativeBoolean::None;
}
NativeChoice bound_choice(std::size_t index) noexcept {
    const auto& bindings=native_binding_index().by_widget;
    return index<bindings.size()?bindings[index].choice:NativeChoice::None;
}
} // namespace

bool module_has_profile_setting(std::size_t index) noexcept {
    return index==0 || index==1 || index==2 || index==4 ||
           index==6 || index==12 || index==15 || index==25 ||
           index==17 || index==18 || index==20 ||
           index==23 || index==24 || index==26 ||
           index==22 || index==59 || index==60 ||
           index==61 || index==62 || index==63;
}

MenuProfileBridge::MenuProfileBridge(MenuState& menu)
    : MenuProfileBridge(menu,false) {}
MenuProfileBridge::MenuProfileBridge(MenuState& menu,
                                     bool application_managed_storage)
    : menu_(menu),owner_(std::this_thread::get_id()),
      application_managed_storage_(application_managed_storage) {
    synchronize_visible();
}
bool* MenuProfileBridge::flag(std::size_t index) noexcept {
    return setting(settings_,index);
}
const bool* MenuProfileBridge::flag(std::size_t index) const noexcept {
    return setting(settings_,index);
}
void MenuProfileBridge::synchronize_visible() {
    if(!owner_thread())return; // Never read a foreign thread's mutable page.
    // All page writes are preview flags. In particular nothing executes an
    // attack, changes client inputs or mutates any injected Minecraft state.
    for(const auto& item:menu_.page()) {
        const bool* stored=flag(item.catalog_index);
        const bool intended=stored!=nullptr && *stored;
        if(menu_.preview_enabled(item.catalog_index)!=intended)
            menu_.toggle_preview(item.catalog_index);
    }
}
bool MenuProfileBridge::select(MenuTab tab) {
    if(!owner_thread() || !menu_.select(tab))return false;
    synchronize_visible();
    return true;
}
bool MenuProfileBridge::scroll_by(int delta) {
    if(!owner_thread() || !menu_.scroll_by(delta))return false;
    synchronize_visible();
    return true;
}
bool MenuProfileBridge::scroll_by_visible(
        int delta,std::size_t visible_limit) {
    if(!owner_thread() ||
       !menu_.scroll_by_visible(delta,visible_limit))return false;
    synchronize_visible();
    return true;
}
bool MenuProfileBridge::enabled(std::size_t index) const noexcept {
    if(!owner_thread())return false;
    const bool* stored=flag(index);
    return stored!=nullptr && *stored;
}
bool MenuProfileBridge::toggle(std::size_t index) {
    if(!owner_thread() || menu_.modal_input_owned())return false;
    bool* stored=flag(index);
    if(stored==nullptr || official_module_catalog()[index].tab!=menu_.tab())
        return false;
    // Off-screen indices must not be changed by stale hit-testing coordinates.
    const auto page=menu_.page();
    if(std::none_of(page.begin(),page.end(),
                    [index](const MenuItem& row){return row.catalog_index==index;}))
        return false;
    const bool next=!*stored;
    if(menu_.preview_enabled(index)!=next && !menu_.toggle_preview(index))
        return false;
    *stored=next;
    return true;
}
std::optional<bool> MenuProfileBridge::recovered_boolean_setting(
        std::size_t index) const noexcept {
    if(!owner_thread())return std::nullopt;
    switch(bound_boolean(index)) {
        case NativeBoolean::AimMousePressed:
            return settings_.combat.aim_requires_mouse;
        case NativeBoolean::BlockDamaged:
            return settings_.combat.block_requires_damage;
        case NativeBoolean::ReachSprinting:
            return settings_.combat.reach.require_sprint;
        case NativeBoolean::SprintInventory:
            return settings_.sprint.allow_inventory;
        case NativeBoolean::SprintUsingItem:
            return settings_.sprint.allow_using_item;
        case NativeBoolean::SprintBackwards:
            return settings_.sprint.allow_backwards;
        case NativeBoolean::SprintSideways:
            return settings_.sprint.allow_sideways;
        case NativeBoolean::SafeWalkLookingDown:
            return settings_.safe_walk.require_looking_down;
        case NativeBoolean::SafeWalkNoForward:
            return settings_.safe_walk.require_not_forward;
        case NativeBoolean::SafeWalkHoldingBlocks:
            return settings_.safe_walk.require_holding_blocks;
        case NativeBoolean::FastAccelWeapon:
            return settings_.fast_accel.require_weapon;
        case NativeBoolean::FastAccelUndamaged:
            return settings_.fast_accel.require_not_damaged;
        case NativeBoolean::StrafeWeapon:
            return settings_.strafe.require_weapon;
        case NativeBoolean::KeepSprintAllowReducing:
            return settings_.keep_sprint_allow_reduce;
        case NativeBoolean::KeepSprintOnGround:
            return settings_.keep_sprint_require_ground;
        case NativeBoolean::NoUseDelayDesync:
            return settings_.no_use_delay_allow_desync;
        default:return std::nullopt;
    }
}
bool MenuProfileBridge::toggle_recovered_boolean(
        std::size_t catalog_index,std::size_t index) {
    if(!owner_thread())return false;
    const auto field=bound_boolean(index);
    if(field==NativeBoolean::None)
        return menu_.toggle_recovered_boolean_preview(catalog_index,index);
    const auto& catalog=official_module_catalog();
    const auto& source=recovered_widget_catalog();
    if(catalog_index>=catalog.size() || index>=source.size() ||
       std::string_view(source[index].module)!=catalog[catalog_index].name)
        return false;
    ClientSettings updated=settings_;
    bool desired=false;
    switch(field) {
        case NativeBoolean::AimMousePressed:
            desired=!settings_.combat.aim_requires_mouse;
            updated.combat.aim_requires_mouse=desired;break;
        case NativeBoolean::BlockDamaged:
            desired=!settings_.combat.block_requires_damage;
            updated.combat.block_requires_damage=desired;break;
        case NativeBoolean::ReachSprinting:
            desired=!settings_.combat.reach.require_sprint;
            updated.combat.reach.require_sprint=desired;break;
        case NativeBoolean::SprintInventory:
            desired=!settings_.sprint.allow_inventory;
            updated.sprint.allow_inventory=desired;break;
        case NativeBoolean::SprintUsingItem:
            desired=!settings_.sprint.allow_using_item;
            updated.sprint.allow_using_item=desired;break;
        case NativeBoolean::SprintBackwards:
            desired=!settings_.sprint.allow_backwards;
            updated.sprint.allow_backwards=desired;break;
        case NativeBoolean::SprintSideways:
            desired=!settings_.sprint.allow_sideways;
            updated.sprint.allow_sideways=desired;break;
        case NativeBoolean::SafeWalkLookingDown:
            desired=!settings_.safe_walk.require_looking_down;
            updated.safe_walk.require_looking_down=desired;break;
        case NativeBoolean::SafeWalkNoForward:
            desired=!settings_.safe_walk.require_not_forward;
            updated.safe_walk.require_not_forward=desired;break;
        case NativeBoolean::SafeWalkHoldingBlocks:
            desired=!settings_.safe_walk.require_holding_blocks;
            updated.safe_walk.require_holding_blocks=desired;break;
        case NativeBoolean::FastAccelWeapon:
            desired=!settings_.fast_accel.require_weapon;
            updated.fast_accel.require_weapon=desired;break;
        case NativeBoolean::FastAccelUndamaged:
            desired=!settings_.fast_accel.require_not_damaged;
            updated.fast_accel.require_not_damaged=desired;break;
        case NativeBoolean::StrafeWeapon:
            desired=!settings_.strafe.require_weapon;
            updated.strafe.require_weapon=desired;break;
        case NativeBoolean::KeepSprintAllowReducing:
            desired=!settings_.keep_sprint_allow_reduce;
            updated.keep_sprint_allow_reduce=desired;break;
        case NativeBoolean::KeepSprintOnGround:
            desired=!settings_.keep_sprint_require_ground;
            updated.keep_sprint_require_ground=desired;break;
        case NativeBoolean::NoUseDelayDesync:
            desired=!settings_.no_use_delay_allow_desync;
            updated.no_use_delay_allow_desync=desired;break;
        default:return false;
    }
    const auto checked=parse_settings(serialize_settings(updated));
    if(!checked.valid)return false;
    // Visible page and source widget checks are owned by MenuState.
    if(!menu_.set_recovered_boolean_preview(catalog_index,index,desired))
        return false;
    settings_=checked.settings;
    synchronize_visible();
    return true;
}
std::optional<float> MenuProfileBridge::recovered_slider_setting(
        std::size_t index) const noexcept {
    if(!owner_thread())return std::nullopt;
    switch(bound_slider(index)) {
        case NativeSlider::ClickerCps: return settings_.combat.clicks_per_second;
        case NativeSlider::BacktrackDelay: return static_cast<float>(settings_.backtrack_ms);
        case NativeSlider::ReachDistance: return settings_.combat.reach.distance;
        case NativeSlider::VelocityChance: return settings_.velocity.chance_percent;
        case NativeSlider::BlockRange: return settings_.combat.block_range;
        case NativeSlider::SafeWalkMotion:
            return settings_.safe_walk.motion_multiplier;
        case NativeSlider::FastAccelBoost:
            return settings_.fast_accel.acceleration*100.f;
        case NativeSlider::StrafeAir:
            return static_cast<float>(settings_.strafe.strength_air*100.);
        case NativeSlider::StrafeJump:
            return static_cast<float>(settings_.strafe.strength_jump*100.);
        case NativeSlider::StrafeGround:
            return static_cast<float>(settings_.strafe.strength_ground*100.);
        case NativeSlider::StrafeHurtLimit:
            return static_cast<float>(settings_.strafe.max_hurt_time);
        default: return std::nullopt;
    }
}
bool MenuProfileBridge::set_recovered_slider(
        std::size_t catalog_index,std::size_t index,float value) {
    if(!owner_thread())return false;
    // All unsupported sliders preserve the existing read-only local
    // preview semantics and never touch the native settings.
    const auto field=bound_slider(index);
    if(field==NativeSlider::None)
        return menu_.set_recovered_slider_preview(catalog_index,index,value);
    const auto& catalog=official_module_catalog();
    const auto& source=recovered_widget_catalog();
    if(catalog_index>=catalog.size() || index>=source.size() ||
       !std::isfinite(value) ||
       std::string_view(source[index].module)!=catalog[catalog_index].name)
        return false;
    // Use exactly the same half-up quantization as MenuState's
    // source-indexed slider setter before validating the engine profile.
    const auto& widget=source[index];
    const auto snapped=menu_quantize_source_value(
        value,widget.min_value,widget.max_value,widget.step);
    if(!snapped)return false;
    ClientSettings updated=settings_;
    switch(field) {
        case NativeSlider::ClickerCps:
            updated.combat.clicks_per_second=*snapped; break;
        case NativeSlider::BacktrackDelay:
            updated.backtrack_ms=static_cast<unsigned>(*snapped); break;
        case NativeSlider::ReachDistance:
            updated.combat.reach.distance=*snapped; break;
        case NativeSlider::VelocityChance:
            updated.velocity.chance_percent=*snapped; break;
        case NativeSlider::BlockRange:
            updated.combat.block_range=*snapped; break;
        case NativeSlider::SafeWalkMotion:
            updated.safe_walk.motion_multiplier=*snapped;break;
        case NativeSlider::FastAccelBoost:
            updated.fast_accel.acceleration=*snapped/100.f;break;
        case NativeSlider::StrafeAir:
            updated.strafe.strength_air=static_cast<double>(*snapped)/100.;break;
        case NativeSlider::StrafeJump:
            updated.strafe.strength_jump=static_cast<double>(*snapped)/100.;break;
        case NativeSlider::StrafeGround:
            updated.strafe.strength_ground=static_cast<double>(*snapped)/100.;break;
        case NativeSlider::StrafeHurtLimit:
            updated.strafe.max_hurt_time=static_cast<double>(*snapped);break;
        default:return false;
    }
    // Validate before changing either profile or GUI. A fixture value
    // beyond an admitted engine range (e.g. Block Range 7) is rejected.
    const auto checked=parse_settings(serialize_settings(updated));
    if(!checked.valid)return false;
    // This also verifies current tab, visible expanded row, exact
    // source callsite, and current five-widget page.
    if(!menu_.set_recovered_slider_preview(catalog_index,index,*snapped))
        return false;
    settings_=checked.settings;
    synchronize_visible();
    return true;
}
bool MenuProfileBridge::select_preview_dropdown_option(unsigned option) {
    if(!owner_thread())return false;
    const auto popup=menu_.dropdown_preview();
    if(!popup)return false;
    if(popup->kind!=MenuDropdownKind::RecoveredChoice)
        return menu_.select_preview_dropdown_option(option);
    const auto binding=bound_choice(popup->widget_index);
    if(binding==NativeChoice::None)
        return menu_.select_preview_dropdown_option(option);
    // The existing source popup still decides visibility, expansion,
    // settings-page validity and option admission. The complete profile
    // is validated BEFORE any widget state is committed.
    ClientSettings updated=settings_;
    switch(binding) {
        case NativeChoice::NoItemReleaseMode:
            if(popup->catalog_index!=61u || option>2u)return false;
            updated.no_item_release_mode=option;
            break;
        case NativeChoice::NoHitDelayMode:
            if(popup->catalog_index!=60u || option>1u)return false;
            updated.no_hit_delay_mode=option;
            break;
        default:return false;
    }
    const auto checked=parse_settings(serialize_settings(updated));
    if(!checked.valid ||
       !menu_.select_preview_dropdown_option(option))return false;
    // The popup is now committed and closed, with no possible owner-thread
    // reentrancy. Publish the exact same validated mode to one authority.
    settings_=checked.settings;
    return true;
}
bool MenuProfileBridge::overlay_recovered_choice_settings(
    std::array<std::optional<unsigned>,385>& choices) const noexcept {
    if(!owner_thread())return false;
    const auto& lookup=native_binding_index();
    for(std::size_t n=0;n<lookup.mapped_count;++n) {
        const auto index=lookup.mapped_indices[n];
        switch(lookup.by_widget[index].choice) {
            case NativeChoice::NoItemReleaseMode:
                choices[index]=settings_.no_item_release_mode;break;
            case NativeChoice::NoHitDelayMode:
                choices[index]=settings_.no_hit_delay_mode;break;
            default:break;
        }
    }
    return true;
}
bool MenuProfileBridge::overlay_recovered_widget_settings(
    std::array<std::optional<bool>,385>& booleans,
    std::array<std::optional<float>,385>& sliders) const noexcept {
    if(!owner_thread())return false;
    const auto& lookup=native_binding_index();
    for(std::size_t n=0;n<lookup.mapped_count;++n) {
        const auto index=lookup.mapped_indices[n];
        const auto& binding=lookup.by_widget[index];
        // Reuse the same canonical getter as the editing/read APIs.
        // Never overwrite unrelated fixture/preview values.
        if(binding.slider!=NativeSlider::None)
            sliders[index]=recovered_slider_setting(index);
        else if(binding.boolean!=NativeBoolean::None)
            booleans[index]=recovered_boolean_setting(index);
    }
    return true;
}
std::optional<MenuPrimaryParameter> MenuProfileBridge::primary(
    std::size_t index) const noexcept {
    if(!owner_thread())return std::nullopt;
    // Keep one intentionally limited, documented parameter per supported
    // module. This must remain a native profile editor, not a game action.
    const auto& c=settings_.combat;
    switch(index) {
        case 0: return MenuPrimaryParameter{"Range",c.aim_range,0.f,6.f,0.25f,false};
        case 1: return MenuPrimaryParameter{"Range",c.block_range,0.f,6.f,0.25f,false};
        case 2: return MenuPrimaryParameter{"Target CPS",c.clicks_per_second,1.f,30.f,0.5f,false};
        case 4: return MenuPrimaryParameter{"Maximum delay",static_cast<float>(settings_.backtrack_ms),0.f,1000.f,25.f,true};
        case 6: return MenuPrimaryParameter{"Min hurt",static_cast<float>(c.hit_select_min_hurt),0.f,10.f,1.f,true};
        case 12: return MenuPrimaryParameter{"Distance",c.reach.distance,0.f,6.f,0.1f,false};
        case 15: return MenuPrimaryParameter{"Velocity H",settings_.velocity.horizontal,0.f,1.f,0.05f,false};
        case 17: return MenuPrimaryParameter{"Boost",settings_.fast_accel.acceleration,0.f,1.f,0.05f,false};
        case 20: return MenuPrimaryParameter{"Motion multiplier",settings_.keep_sprint_multiplier,0.f,2.f,0.05f,false};
        case 24: return MenuPrimaryParameter{"Movement multiplier",settings_.safe_walk.motion_multiplier,0.f,1.f,0.05f,false};
        case 26: return MenuPrimaryParameter{"Ground strength",static_cast<float>(settings_.strafe.strength_ground),0.f,1.f,0.05f,false};
        case 22: return MenuPrimaryParameter{"Bow multiplier",settings_.no_slow.bow_multiplier,0.f,2.f,0.05f,false};
        case 60: return MenuPrimaryParameter{"Delay mode",static_cast<float>(settings_.no_hit_delay_mode),0.f,1.f,1.f,true};
        case 61: return MenuPrimaryParameter{"Release mode",static_cast<float>(settings_.no_item_release_mode),0.f,2.f,1.f,true};
        default: return std::nullopt;
    }
}
bool MenuProfileBridge::adjust_primary(std::size_t index,int direction) {
    if(!owner_thread() || menu_.modal_input_owned() ||
       (direction!=1 && direction!=-1))
        return false;
    const auto parameter=primary(index);
    if(!parameter || menu_.tab()!=official_module_catalog()[index].tab ||
       !menu_.expanded(index))return false;
    const auto page=menu_.page();
    if(std::none_of(page.begin(),page.end(),
                    [index](const MenuItem& row){return row.catalog_index==index;}))
        return false;
    // Round to hundredths for stable UI steps (1/2, 1/4, 1/10, 1/20)
    // rather than accumulating floating-point drift in saved profiles.
    const float next=std::round((parameter->value+
        static_cast<float>(direction)*parameter->step)*100.f)/100.f;
    if(next<parameter->minimum || next>parameter->maximum ||
       std::fabs(next-parameter->value)<0.0001f)return false;
    ClientSettings updated=settings_;
    switch(index) {
        case 0: updated.combat.aim_range=next;break;
        case 1: updated.combat.block_range=next;break;
        case 2: updated.combat.clicks_per_second=next;break;
        case 4: updated.backtrack_ms=static_cast<unsigned>(next);break;
        case 6: updated.combat.hit_select_min_hurt=static_cast<int>(next);break;
        case 12: updated.combat.reach.distance=next;break;
        case 15: updated.velocity.horizontal=next;break;
        case 17: updated.fast_accel.acceleration=next;break;
        case 20: updated.keep_sprint_multiplier=next;break;
        case 24: updated.safe_walk.motion_multiplier=next;break;
        case 26: updated.strafe.strength_ground=next;break;
        case 22: updated.no_slow.bow_multiplier=next;break;
        case 60: updated.no_hit_delay_mode=static_cast<unsigned>(next);break;
        case 61: updated.no_item_release_mode=static_cast<unsigned>(next);break;
        default:return false;
    }
    // Transactional strict schema validation, no partial UI or profile edit.
    return adopt(updated);
}
bool MenuProfileBridge::adopt(const ClientSettings& settings) {
    if(!owner_thread() || menu_.modal_input_owned())return false;
    // Roundtrip through the existing strict parser; no partial import.
    const auto checked=parse_settings(serialize_settings(settings));
    if(!checked.valid)return false;
    settings_=checked.settings;
    synchronize_visible();
    return true;
}
bool MenuProfileBridge::load(const std::filesystem::path& path) {
    // The application owns its CAS revision: direct loads bypass Reload.
    if(!owner_thread() || application_managed_storage_)return false; // Do not even begin foreign-thread I/O.
    const auto loaded=load_settings(path);
    return loaded.valid && adopt(loaded.settings);
}
bool MenuProfileBridge::save(const std::filesystem::path& path,
                             std::string* error) const {
    if(!owner_thread() || application_managed_storage_) {
        if(error)*error=application_managed_storage_?
            "Application-managed profile must be saved through its versioned owner.":
            "Profile save refused outside the application owner thread.";
        return false;
    }
    return save_settings(path,settings_,error);
}
} // namespace slinkywinky
