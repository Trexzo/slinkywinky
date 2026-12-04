#pragma once
// R451: copy-only settings presentation transport for the isolated R419
// Forge WorldClient/WGL proof. The data originates from Java8's R450
// same-owner JNI snapshot, NOT this DLL's native gameplay owner.
// This grants read-only paint only: no module actions or settings ACK.
#include "slinkywinky/menu_module_paint_receipt.hpp"
#include "slinkywinky/recovered_settings.hpp"
#include <cstddef>
#include <cstdint>
#include <string_view>

namespace slinkywinky {
struct WorldEffectsReadOnlyReceipt {
    std::uint64_t source_sequence=0;
    std::uint64_t world_generation=0;
    std::uint64_t settings_revision=0;
    bool overridden=false;
    bool blindness=false;
    bool nausea=false;
};
// Requires the exact same four-module feed/source epoch used to paint
// its WGL switch and the recovered Anti Debuff/Effects source catalog.
// No use of local preview flags, no input handoff, no game-state mutation.
inline bool apply_world_effects_readonly_paint(
        MenuRenderFrame& frame,const ModuleArrayListFeed& feed,
        const WorldEffectsReadOnlyReceipt& receipt,
        std::uint64_t expected_source_sequence) {
    if(receipt.source_sequence==0 ||
       receipt.source_sequence!=expected_source_sequence ||
       receipt.world_generation==0 || receipt.settings_revision==0 ||
       !receipt.overridden || frame.is_placeholder ||
       frame.tab!=MenuTab::Visual ||
       frame.native_anti_debuff_settings_paint)
        return false;
    const auto source=feed.latest();
    if(!source || !source->world_ready ||
       source->source_sequence!=receipt.source_sequence ||
       source->world_generation!=receipt.world_generation ||
       source->modules.size()!=kNativeOwnerProbeNames.size() ||
       !make_module_arraylist_display(*source))return false;
    for(std::size_t i=0;i<kNativeOwnerProbeNames.size();++i) {
        const auto& module=source->modules[i];
        if(std::string_view(module.canonical_name)!=
                kNativeOwnerProbeNames[i] ||
           module.world_generation!=receipt.world_generation ||
           (module.active_in_world && !module.requested_enabled))
            return false;
    }
    const auto& catalog=official_module_catalog();
    std::size_t nativeIndex=catalog.size();
    unsigned paintedRows=0;
    for(const auto& row:frame.visible) {
        if(row.title!="Anti Debuff")continue;
        if(row.catalog_index>=catalog.size() ||
           std::string_view(catalog[row.catalog_index].name)!="Anti Debuff" ||
           catalog[row.catalog_index].tab!=MenuTab::Visual ||
           !row.expanded ||
           ++paintedRows!=1)return false;
        nativeIndex=row.catalog_index;
    }
    if(paintedRows!=1)return false;
    bool sourcePainted=false;
    for(const auto& row:frame.native_owner_paint) {
        if(row.catalog_index!=nativeIndex)continue;
        if(sourcePainted ||
           row.source_sequence!=receipt.source_sequence ||
           row.world_generation!=receipt.world_generation)
            return false;
        sourcePainted=true;
    }
    if(!sourcePainted)return false;
    unsigned widgets=0;
    const auto& recovered=recovered_widget_catalog();
    for(std::size_t i=0;i<recovered.size();++i) {
        const auto& widget=recovered[i];
        if(std::string_view(widget.module)!="Anti Debuff" ||
           std::string_view(widget.group)!="Effects")continue;
        if(widget.kind!=RecoveredWidgetKind::Boolean)return false;
        const std::string_view label(widget.label);
        if(label=="Blindness") {
            if(widgets&1u)return false;
            frame.recovered_boolean_overrides[i]=receipt.blindness;
            widgets|=1u;
        } else if(label=="Nausea") {
            if(widgets&2u)return false;
            frame.recovered_boolean_overrides[i]=receipt.nausea;
            widgets|=2u;
        } else return false;
    }
    if(widgets!=3u)return false;
    frame.native_anti_debuff_settings_paint=MenuNativeAntiDebuffSettingsPaint{
        receipt.source_sequence,receipt.world_generation,
        receipt.settings_revision,receipt.blindness,receipt.nausea,
        MenuAntiDebuffPaintOrigin::WorldReadOnlyCopy};
    return true;
}
} // namespace slinkywinky
