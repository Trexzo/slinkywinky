#pragma once
#include <algorithm>
#include <cmath>
#include <optional>

namespace slinkywinky {

// One source-identified, locale-independent half-up snap rule for offline
// numeric previews. The caller still owns visibility and input admission.
// No gameplay state or native-client field is modified by this helper.
inline std::optional<float> menu_quantize_source_value(
        float requested,float minimum,float maximum,float step) noexcept {
    if(!std::isfinite(requested) || !std::isfinite(minimum) ||
       !std::isfinite(maximum) || !std::isfinite(step) ||
       maximum<=minimum || step<=0.0f ||
       requested<minimum || requested>maximum)
        return std::nullopt;
    const double lo=minimum, hi=maximum, increment=step;
    const double units=std::floor(
        (static_cast<double>(requested)-lo)/increment+0.5);
    const double snapped=std::clamp(lo+units*increment,lo,hi);
    if(!std::isfinite(snapped))return std::nullopt;
    return static_cast<float>(snapped);
}
} // namespace slinkywinky
