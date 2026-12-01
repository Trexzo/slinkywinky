#pragma once
// R399: one authentic owner-published module state may override the GL11
// presentation value of the exact source-painted card. The modal/input
// geometry, MenuState preview flags and gameplay owner are NEVER changed.
#include "slinkywinky/menu_render.hpp"
#include "slinkywinky/module_control_capabilities.hpp"
#include "slinkywinky/module_arraylist.hpp"
#include <cstdint>
#include <string_view>
#include <utility>
#include <vector>

namespace slinkywinky {

// Caller supplies its already-admitted render-owner frame by value. Source
// sequence must match the independent JNI/native owner receipt for THIS draw.
// No synthetic preview checkbox or screen click can create an ACK.
inline bool apply_native_owner_paint_receipt(
        MenuRenderFrame& frame,const ModuleArrayListFeed& feed,
        std::string_view canonical_name,
        std::uint64_t expected_source_sequence) {
    if(expected_source_sequence==0 || frame.is_placeholder ||
       frame.tab==MenuTab::Count || frame.tab==MenuTab::Unload ||
       module_control_capability(canonical_name)!=
           ModuleControlCapability::NativeOwnerProbe)
        return false;
    const auto source=feed.latest();
    if(!source || source->source_sequence!=expected_source_sequence ||
       !make_module_arraylist_display(*source))return false;
    const auto& catalog=official_module_catalog();
    std::size_t matched=0;
    bool requested=false;
    for(const auto& row:source->modules) {
        if(std::string_view(row.canonical_name)==canonical_name) {
            if(row.world_generation!=source->world_generation ||
               (row.active_in_world && (!row.requested_enabled ||
                                        !source->world_ready)))
                return false;
            requested=row.requested_enabled;
            ++matched;
        }
    }
    if(matched!=1)return false;
    MenuItem* painted=nullptr;
    for(auto& row:frame.visible) {
        if(std::string_view(row.title)!=canonical_name)continue;
        if(row.catalog_index>=catalog.size() ||
           std::string_view(catalog[row.catalog_index].name)!=canonical_name ||
           catalog[row.catalog_index].tab!=frame.tab || painted)
            return false;
        painted=&row;
    }
    if(!painted || frame.native_owner_paint.size()>=4u)return false;
    for(const auto& earlier:frame.native_owner_paint)
        if(earlier.catalog_index==painted->catalog_index ||
           earlier.source_sequence!=expected_source_sequence ||
           earlier.world_generation!=source->world_generation)
            return false;
    // No alteration of MenuState, profile flags, local GUI previews, or
    // unrelated rows. Native paint receipts are separate from previews.
    // Requested and active are deliberately not conflated.
    frame.native_owner_paint.push_back(
        {painted->catalog_index,expected_source_sequence,
         source->world_generation,requested});
    return true;
}

// R402: apply a COMPLETE read-only owner-publication epoch to every
// visible source-backed native control on the current tab. The feed may
// contain four native states while the Move tab paints only three and
// the Visual tab paints Anti Debuff. Never blend world/source generations
// or infer state from local profile preview flags.
inline bool apply_all_native_owner_paint_receipts(
        MenuRenderFrame& frame,const ModuleArrayListFeed& feed,
        std::uint64_t expected_source_sequence) {
    if(expected_source_sequence==0 || !frame.native_owner_paint.empty() ||
       frame.is_placeholder || frame.visible.size()>8u ||
       frame.tab==MenuTab::Count || frame.tab==MenuTab::Unload)
        return false;
    const auto source=feed.latest();
    if(!source || source->source_sequence!=expected_source_sequence ||
       !make_module_arraylist_display(*source))return false;
    const auto& catalog=official_module_catalog();
    std::vector<MenuNativeOwnerPaint> staged;
    staged.reserve(kNativeOwnerProbeNames.size());
    for(const auto& item:frame.visible) {
        if(item.catalog_index>=catalog.size() ||
           item.title!=catalog[item.catalog_index].name ||
           catalog[item.catalog_index].tab!=frame.tab)
            return false;
        if(module_control_capability(item.title)!=
           ModuleControlCapability::NativeOwnerProbe)
            continue;
        const ModuleArrayListState* selected=nullptr;
        for(const auto& state:source->modules) {
            if(std::string_view(state.canonical_name)==item.title) {
                if(selected)return false;
                selected=&state;
            }
        }
        // R402.1: opted-in whole-owner paint requires a state for every
        // visible native capability. Otherwise a legacy profile-preview
        // switch could appear interactive without any owner receipt.
        if(!selected)return false;
        if(selected->world_generation!=source->world_generation ||
           (selected->active_in_world &&
            (!selected->requested_enabled || !source->world_ready)))
            return false;
        staged.push_back({
            item.catalog_index,expected_source_sequence,
            source->world_generation,selected->requested_enabled});
    }
    if(staged.empty() || staged.size()>kNativeOwnerProbeNames.size())
        return false;
    frame.native_owner_paint=std::move(staged);
    return true;
}

} // namespace slinkywinky
