#pragma once
// R456 exact class-specific tick admission; pure, no hooks.
#include <cstring>
namespace slinkywinky {
enum class NativeTickProfile : unsigned char { Unknown, Named189, Obfuscated189 };
inline NativeTickProfile native_tick_profile(const char* signature) noexcept {
    if (!signature) return NativeTickProfile::Unknown;
    if (std::strcmp(signature,"Lnet/minecraft/client/Minecraft;")==0)
        return NativeTickProfile::Named189;
    if (std::strcmp(signature,"Lave;")==0)
        return NativeTickProfile::Obfuscated189;
    return NativeTickProfile::Unknown;
}
inline bool native_tick_method(NativeTickProfile profile,
                               const char* name,const char* desc) noexcept {
    if (!name || !desc || std::strcmp(desc,"()V")!=0) return false;
    switch(profile) {
      case NativeTickProfile::Named189:
        return std::strcmp(name,"runTick")==0 ||
               std::strcmp(name,"func_71407_l")==0;
      case NativeTickProfile::Obfuscated189:
        return std::strcmp(name,"s")==0;
      default: return false;
    }
}
}
