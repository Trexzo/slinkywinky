#pragma once
// R450: one owner-call, value-only four-module + Anti Debuff settings
// snapshot. It is the authoritative C++ source for the Java8 JNI transport,
// rather than five independently timed JNI reads or GUI preview flags.
// No event registration, game memory writes, packet input or injector.
#include "slinkywinky/module_control_capabilities.hpp"
#include <cstddef>
#include <cstdint>
#include <optional>
#include <string_view>

namespace slinkywinky {
struct NativeExpandedOwnerEffectsSnapshot {
    std::uint64_t world_generation=0;
    unsigned requested_mask=0;
    unsigned active_mask=0;
    unsigned settings_override_mask=0;
    bool anti_debuff_overridden=false;
    bool blindness=false;
    bool nausea=false;
};
// All reads run through the same first-party SprintObservationPreview owner
// and fail together on retired/foreign threads or inconsistent generations.
// No caller-supplied module strings, GUI state or source ticks are trusted.
template<class NativeOwner>
std::optional<NativeExpandedOwnerEffectsSnapshot>
native_expanded_owner_effects_snapshot(const NativeOwner& native) {
    const auto modules=native.expanded_control_states();
    const auto effects=native.anti_debuff_settings();
    const std::uint64_t generation=native.generation();
    if(!modules || modules->size()!=kNativeOwnerProbeNames.size() ||
       !effects || effects->world_generation!=generation)
        return std::nullopt;
    NativeExpandedOwnerEffectsSnapshot result;
    result.world_generation=generation;
    result.anti_debuff_overridden=effects->overridden;
    result.blindness=effects->blindness;
    result.nausea=effects->nausea;
    for(std::size_t i=0;i<kNativeOwnerProbeNames.size();++i) {
        const auto& module=(*modules)[i];
        if(std::string_view(module.canonical_name)!=
                kNativeOwnerProbeNames[i] ||
           module.world_generation!=generation ||
           (module.active_in_world && !module.requested_enabled))
            return std::nullopt;
        const unsigned bit=1u<<static_cast<unsigned>(i);
        if(module.requested_enabled)result.requested_mask|=bit;
        if(module.active_in_world)result.active_mask|=bit;
        if(module.settings_override)result.settings_override_mask|=bit;
    }
    const bool moduleOverridden=
        (result.settings_override_mask & (1u<<3u))!=0;
    if(moduleOverridden!=result.anti_debuff_overridden ||
       (!result.anti_debuff_overridden &&
        (result.blindness || result.nausea)))
        return std::nullopt;
    return result;
}
} // namespace slinkywinky
