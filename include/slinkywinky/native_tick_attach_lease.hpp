#pragma once
// R458: one JVM-native tick diagnostic installation per agent lifetime.
// A failed preflight may release its reservation; any attempted JVMTI
// installation leaves the process latched until exit. No callback drainage
// or safe reattach capability is claimed.
#include <atomic>
namespace slinkywinky {
class NativeTickAttachLease final {
public:
    bool begin_preflight() noexcept {
        unsigned expected=0;
        return phase_.compare_exchange_strong(
            expected,1u,std::memory_order_acq_rel,std::memory_order_acquire);
    }
    bool release_uninstalled_preflight() noexcept {
        unsigned expected=1;
        return phase_.compare_exchange_strong(
            expected,0u,std::memory_order_acq_rel,std::memory_order_acquire);
    }
    bool commit_installation() noexcept {
        unsigned expected=1;
        return phase_.compare_exchange_strong(
            expected,2u,std::memory_order_acq_rel,std::memory_order_acquire);
    }
    unsigned phase() const noexcept {
        return phase_.load(std::memory_order_acquire);
    }
private:
    // 0=idle, 1=preflight reservation, 2=install attempted (latched).
    std::atomic<unsigned> phase_{0};
};
}
