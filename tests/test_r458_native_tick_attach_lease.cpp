#include "slinkywinky/native_tick_attach_lease.hpp"
#include <atomic>
#include <cstdio>
#include <thread>
#include <vector>
int main() {
    using slinkywinky::NativeTickAttachLease;
    NativeTickAttachLease lease;
    if(lease.phase()!=0 || lease.commit_installation() ||
       lease.release_uninstalled_preflight())return 1;
    if(!lease.begin_preflight() || lease.phase()!=1 ||
       lease.begin_preflight())return 2;
    if(!lease.release_uninstalled_preflight() || lease.phase()!=0 ||
       lease.release_uninstalled_preflight())return 3;
    if(!lease.begin_preflight() || !lease.commit_installation() ||
       lease.phase()!=2 || lease.begin_preflight() ||
       lease.release_uninstalled_preflight() ||
       lease.commit_installation())return 4;
    // Concurrent contenders: precisely one wins before installation.
    for(int repeat=0;repeat<32;++repeat) {
        NativeTickAttachLease concurrent;
        std::atomic<int> ready{0}, winners{0};
        std::atomic<bool> go{false};
        std::vector<std::thread> contenders;
        for(int i=0;i<8;++i) {
            contenders.emplace_back([&]{
                ready.fetch_add(1,std::memory_order_acq_rel);
                while(!go.load(std::memory_order_acquire))std::this_thread::yield();
                if(concurrent.begin_preflight())winners.fetch_add(1);
            });
        }
        while(ready.load(std::memory_order_acquire)!=8)std::this_thread::yield();
        go.store(true,std::memory_order_release);
        for(auto& thread:contenders)thread.join();
        if(winners.load()!=1 || concurrent.phase()!=1 ||
           !concurrent.commit_installation() ||
           concurrent.begin_preflight())return 5;
    }
    std::printf("R458_NATIVE_ATTACH_SINGLE_OWNER_PASS races=32 contenders=8 hooks=0\n");
    return 0;
}
