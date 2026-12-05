#include <initializer_list>
#include "slinkywinky/native_tick_probe_status.hpp"
#include <cstdio>
int main() {
    unsigned cases=0;
    for(int count: {0,1,19,20,21,100}) {
        for(int engine: {-1,0,1}) {
            for(int disabled=0;disabled<=1;++disabled)
                for(int cleared=0;cleared<=1;++cleared) {
                    const bool expected=count>=20 && engine==1 &&
                        disabled==1 && cleared==1;
                    const bool actual=slinkywinky::native_tick_probe_complete(
                        count,engine,disabled==1,cleared==1);
                    if(actual!=expected) {
                        std::fprintf(stderr,"R457 completion mismatch case %u\n",cases);
                        return 1;
                    }
                    ++cases;
                }
        }
    }
    std::printf("R457_NATIVE_TICK_PROBE_ADMISSION_PASS cases=%u hooks=0\n",cases);
    return 0;
}
