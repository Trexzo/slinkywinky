#pragma once
// R457.2: admission rule for the finite native JVMTI breakpoint diagnostic.
// Pure and toolchain-independent; no JVM, game, hook or side effects.
namespace slinkywinky {
inline bool native_tick_probe_complete(int callbacks,int first_engine_result,
                                       bool notification_disabled,
                                       bool breakpoint_cleared) noexcept {
    return callbacks>=20 && first_engine_result==1 &&
           notification_disabled && breakpoint_cleared;
}
}
