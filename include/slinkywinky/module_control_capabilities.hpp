#pragma once
// R263: authoritative *availability* metadata for the candidate 67-name GUI.
// A name in the native 66-module registration roster is NOT proof that a
// gameplay module or an injectable native owner exists. Availability is a
// distinct, fail-closed admission boundary for reconstructed GUI requests.
#include "slinkywinky/menu.hpp"
#include "slinkywinky/module_arraylist.hpp"
#include <array>
#include <cstddef>
#include <cstdint>
#include <string_view>

namespace slinkywinky {

// No level in this enum means the original Minecraft gameplay is functional.
enum class ModuleControlCapability : std::uint8_t {
    Unknown = 0,          // not in the authenticated candidate GUI roster
    DescriptorOnly = 1,   // candidate descriptor but no native registration
    PreviewOnly = 2,      // registered, but no GUI owner request implementation
    OfflinePolicy = 3,    // R254, independent offline-only owner model
    NativeOwnerProbe = 4  // R397 four native owner/JNI decision probes
};

// R397: four native owner controls verified by real SprintObservationProbe
// JNI snapshots. This is NOT a claim of original in-game module parity.
inline constexpr std::array<std::string_view,4> kNativeOwnerProbeNames{{
    "No Jump Delay", "No Slow", "Sprint", "Anti Debuff"
}};
// R398: the existing R211/R246 native state ABI returns EXACTLY three
// ordered states. Never index that vector using the expanded GUI catalogue.
// This is a separate immutable legacy wire contract, not a feature flag.
inline constexpr std::array<std::string_view,3> kLegacyThreeOwnerNames{{
    "No Jump Delay", "No Slow", "Sprint"
}};
inline constexpr std::array<std::string_view,3> kOfflinePolicyNames{{
    "No Hit Delay", "Safe Walk", "Fast Place"
}};
template<std::size_t N>
inline bool module_control_name_in(
        std::string_view name,
        const std::array<std::string_view,N>& group) noexcept {
    for(const auto candidate : group)
        if(name == candidate) return true;
    return false;
}

inline ModuleControlCapability module_control_capability(
        std::string_view canonical_name) noexcept {
    if(canonical_name == "Chest Stealer")
        return ModuleControlCapability::DescriptorOnly;
    // Critically distinguish native registration from implemented controls.
    // Unknown names, including invented aliases, must not become requests.
    if(!candidate_native_manager_registered(canonical_name))
        return ModuleControlCapability::Unknown;
    if(module_control_name_in(canonical_name,kNativeOwnerProbeNames))
        return ModuleControlCapability::NativeOwnerProbe;
    if(module_control_name_in(canonical_name,kOfflinePolicyNames))
        return ModuleControlCapability::OfflinePolicy;
    return ModuleControlCapability::PreviewOnly;
}

inline bool module_control_request_supported(
        ModuleControlCapability capability) noexcept {
    return capability == ModuleControlCapability::NativeOwnerProbe ||
           capability == ModuleControlCapability::OfflinePolicy;
}

struct ModuleControlCatalogRow {
    std::string_view canonical_name;
    MenuTab tab = MenuTab::Combat;
    ModuleControlCapability capability = ModuleControlCapability::Unknown;
    bool native_registered = false;
};

// Source order and category come from the same 67-item native GUI catalog
// used by menu navigation. No owner state, requested bit or active flag is
// inferred from these rows. An actual runtime snapshot is separately needed.
inline std::array<ModuleControlCatalogRow,67>
module_control_catalog_capabilities() noexcept {
    std::array<ModuleControlCatalogRow,67> rows{};
    const auto& catalog = official_module_catalog();
    for(std::size_t i=0;i<rows.size();++i) {
        const std::string_view name = catalog[i].name;
        rows[i] = {name,catalog[i].tab,
                   module_control_capability(name),
                   candidate_native_manager_registered(name)};
    }
    return rows;
}

} // namespace slinkywinky
