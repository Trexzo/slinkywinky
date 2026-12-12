#include "slinkywinky/native_tick_method_mapping.hpp"
#include <cstdio>
int main() {
    using namespace slinkywinky;
    struct Case { const char* sig; const char* name; const char* desc; bool allowed; };
    const Case cases[] = {
        {"Lnet/minecraft/client/Minecraft;","runTick","()V",true},
        {"Lnet/minecraft/client/Minecraft;","func_71407_l","()V",true},
        {"Lave;","s","()V",true},
        {"Lave;","runTick","()V",false},
        {"Lave;","func_71407_l","()V",false},
        {"Lnet/minecraft/client/Minecraft;","s","()V",false},
        {"Lother/client/Minecraft;","runTick","()V",false},
        {"Lother/client/Minecraft;","s","()V",false},
        {"Lave;","s","(I)V",false},
        {"Lave;","s","()Z",false},
        {"Lave;","s","(F)V",false},
        {"Lave;","S","()V",false},
        {"Lave;","t","()V",false},
        {"Lave","s","()V",false},
        {"Lnet/minecraft/client/Minecraft;","runTick","()I",false},
        {"Lnet/minecraft/client/Minecraft;","func_71407_l","(I)V",false},
        {nullptr,"s","()V",false},
        {"Lave;",nullptr,"()V",false},
        {"Lave;","s",nullptr,false},
        {nullptr,nullptr,nullptr,false}
    };
    unsigned checked=0;
    for(const auto& item:cases) {
        if(native_tick_method(native_tick_profile(item.sig),item.name,item.desc)!=item.allowed) {
            std::fprintf(stderr,"R456 native tick mismatch case=%u\n",checked);
            return 1;
        }
        ++checked;
    }
    if(native_tick_profile("Lave;")!=NativeTickProfile::Obfuscated189 ||
       native_tick_profile("Lnet/minecraft/client/Minecraft;")!=NativeTickProfile::Named189 ||
       native_tick_profile("Lother;")!=NativeTickProfile::Unknown) return 2;
    std::printf("R456_NATIVE_TICK_METHOD_MAPPING_PASS cases=%u hooks=0\n",checked);
    return 0;
}
