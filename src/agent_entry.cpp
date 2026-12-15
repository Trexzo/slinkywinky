#include "slinkywinky/bridge.h"
#include "slinkywinky/native_tick_method_mapping.hpp"
#include "slinkywinky/native_tick_probe_status.hpp"
#include "slinkywinky/native_tick_attach_lease.hpp"
#include <jni.h>
#include <jvmti.h>
#include <cstdio>
#include <cstring>
#include <cstdint>
#include <atomic>

namespace {
bool known_minecraft_class(const char* signature) {
    return slinkywinky::native_tick_profile(signature) !=
           slinkywinky::NativeTickProfile::Unknown;
}
bool inspect_vm(JavaVM* vm, jvmtiEnv* ti, bool require_game) {
    // R464: reuse the caller-owned JVMTI environment. Every GetEnv for
    // JVMTI creates a separate connection with separate capabilities.
    if (!ti) return false;
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return false;
    jint count = 0;
    jclass* classes = nullptr;
    if (ti->GetLoadedClasses(&count, &classes) != JVMTI_ERROR_NONE) return false;
    bool found_game = false;
    for (jint i = 0; i < count; ++i) {
        char* signature = nullptr;
        char* generic = nullptr;
        if (ti->GetClassSignature(classes[i], &signature, &generic) == JVMTI_ERROR_NONE) {
            found_game = found_game || known_minecraft_class(signature);
        }
        if (signature) ti->Deallocate(reinterpret_cast<unsigned char*>(signature));
        if (generic) ti->Deallocate(reinterpret_cast<unsigned char*>(generic));
    }
    if (classes) {
        // JVMTI deallocates the array storage, not its JNI local references.
        for (jint i = 0; i < count; ++i)
            if (classes[i]) env->DeleteLocalRef(classes[i]);
        ti->Deallocate(reinterpret_cast<unsigned char*>(classes));
    }
    std::printf("[SlinkyWinkyAgent] loadedClasses=%d minecraftClass=%d\n",
                static_cast<int>(count), found_game ? 1 : 0);
    return !require_game || found_game;
}
// Opt-in diagnostic only. JVMTI breakpoint runs on the target's actual game
// thread and is automatically cleared after 20 callbacks. No game mutations.
std::atomic<int> g_tick_count{0};
std::atomic<bool> g_tick_enabled{false};
// 0 = no first callback result, 1 = native engine passed, -1 = rejected.
std::atomic<int> g_first_engine_result{0};
std::atomic<bool> g_tick_completion_reported{false};
// Process-wide reservation: a JVMTI install is irreversible until JVM exit
// without a separately verified callback-drain and teardown handshake.
slinkywinky::NativeTickAttachLease g_tick_attach_lease;
jmethodID g_tick_method = nullptr;
jlocation g_tick_location = 0;
void JNICALL on_breakpoint(jvmtiEnv* ti, JNIEnv*, jthread,
                           jmethodID method, jlocation location) {
    if (!g_tick_enabled.load() || method != g_tick_method || location != g_tick_location)
        return;
    const int n = g_tick_count.fetch_add(1) + 1;
    if (n == 1) {
        // Test the C++ engine on the exact admitted callback thread, with zero actions.
        constexpr std::uint32_t seed[4] = {1, 2, 3, 4};
        SWContext* context = nullptr;
        bool good = sw_create(seed, &context) == 0 && context;
        if (good) {
            SWFrame frame{}; frame.abi_version = SW_ABI_VERSION;
            frame.time_ms = 1000; frame.generation = 1; frame.world_valid = 1;
            SWSettings settings{}; settings.abi_version = SW_ABI_VERSION;
            SWOutput output{};
            good = sw_step(context, &frame, &settings, &output) == 0 &&
                   output.abi_version == SW_ABI_VERSION &&
                   !output.attempt_attack && !output.has_rotation &&
                   !output.has_reach && !output.left_held && !output.right_held;
            sw_destroy(&context);
        }
        g_first_engine_result.store(good ? 1 : -1, std::memory_order_release);
        std::printf("[SlinkyWinkyAgent] GAME_THREAD_NATIVE_PROBE_%s\n",
                    good ? "PASS" : "FAIL");
        std::fflush(stdout);
    }
    if (n >= 20 && !g_tick_completion_reported.exchange(true)) {
        // Never print PASS simply because 20 callbacks arrived: the first
        // engine sample AND both JVMTI teardown operations must succeed.
        // The atomic receipt prevents concurrent callback double-finalization.
        g_tick_enabled.store(false);
        const jvmtiError disableError=ti->SetEventNotificationMode(
            JVMTI_DISABLE, JVMTI_EVENT_BREAKPOINT, nullptr);
        const jvmtiError clearError=ti->ClearBreakpoint(
            g_tick_method, g_tick_location);
        const int engine=g_first_engine_result.load(std::memory_order_acquire);
        const bool passed=slinkywinky::native_tick_probe_complete(
            n,engine,disableError==JVMTI_ERROR_NONE,
            clearError==JVMTI_ERROR_NONE);
        std::printf("[SlinkyWinkyAgent] GAME_THREAD_TICK_PROBE_%s ticks=%d "
                    "engine=%d disable_err=%d clear_err=%d\n",
                    passed ? "PASS" : "FAIL",n,engine,
                    static_cast<int>(disableError),static_cast<int>(clearError));
        std::fflush(stdout);
    }
}
// Requesting a breakpoint in a dynamically attached Java 8 HotSpot VM can
// fail with JVMTI_ERROR_NOT_AVAILABLE (98). This is an environment boundary,
// not a method-map failure. No hooks are installed during this preflight.
bool prepare_tick_capability(jvmtiEnv* ti) {
    if (!ti) return false;
    jvmtiCapabilities current{}, possible{};
    jvmtiPhase phase = JVMTI_PHASE_LIVE;
    const jvmtiError phaseError = ti->GetPhase(&phase);
    const jvmtiError currentError = ti->GetCapabilities(&current);
    const jvmtiError possibleError = ti->GetPotentialCapabilities(&possible);
    if (phaseError != JVMTI_ERROR_NONE || currentError != JVMTI_ERROR_NONE ||
        possibleError != JVMTI_ERROR_NONE) {
        std::fprintf(stderr,
            "[SlinkyWinkyAgent] R464_JVMTI_CAPABILITY_QUERY_FAILED phase_err=%d current_err=%d possible_err=%d\n",
            static_cast<int>(phaseError),static_cast<int>(currentError),
            static_cast<int>(possibleError));
        return false;
    }
    if (!current.can_generate_breakpoint_events &&
        !possible.can_generate_breakpoint_events) {
        std::fprintf(stderr,
            "[SlinkyWinkyAgent] R464_JVMTI_BREAKPOINT_UNAVAILABLE phase=%d current=0 potential=0\n",
            static_cast<int>(phase));
        std::fflush(stderr);
        return false;
    }
    if (!current.can_generate_breakpoint_events) {
        jvmtiCapabilities requested{};
        requested.can_generate_breakpoint_events = 1;
        const jvmtiError addError = ti->AddCapabilities(&requested);
        if (addError != JVMTI_ERROR_NONE) {
            std::fprintf(stderr,
                "[SlinkyWinkyAgent] R464_JVMTI_CAPABILITY_ADD_FAILED phase=%d err=%d\n",
                static_cast<int>(phase), static_cast<int>(addError));
            return false;
        }
        jvmtiCapabilities after{};
        if (ti->GetCapabilities(&after) != JVMTI_ERROR_NONE ||
            !after.can_generate_breakpoint_events) {
            std::fprintf(stderr,
                "[SlinkyWinkyAgent] R464_JVMTI_CAPABILITY_VERIFY_FAILED\n");
            return false;
        }
    }
    return true;
}
bool install_tick_probe(JavaVM* vm, jvmtiEnv* ti) {
    // GetLoadedClasses creates JNI local refs; require a JNI environment
    // before acquiring them so they can be released on every exit path.
    JNIEnv* env = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&env), JNI_VERSION_1_6) != JNI_OK || !env)
        return false;
    // The JVMTI capability was acquired during reversible preflight
    // on this exact environment, before committing the one-shot lease.
    jint count = 0; jclass* classes = nullptr;
    if (ti->GetLoadedClasses(&count, &classes) != JVMTI_ERROR_NONE) return false;
    jmethodID tick = nullptr;
    jlocation start = 0;
    for (jint i = 0; i < count && !tick; ++i) {
        char* signature = nullptr; char* generic = nullptr;
        const bool gotSignature =
            ti->GetClassSignature(classes[i], &signature, &generic) == JVMTI_ERROR_NONE;
        const auto profile = gotSignature ?
            slinkywinky::native_tick_profile(signature) :
            slinkywinky::NativeTickProfile::Unknown;
        const bool minecraft = profile != slinkywinky::NativeTickProfile::Unknown;
        if (signature) ti->Deallocate(reinterpret_cast<unsigned char*>(signature));
        if (generic) ti->Deallocate(reinterpret_cast<unsigned char*>(generic));
        if (!minecraft) continue;
        std::fprintf(stderr, "[SlinkyWinkyAgent] inspect Minecraft method list\n");
        jint methodCount = 0; jmethodID* methods = nullptr;
        const jvmtiError methodError = ti->GetClassMethods(classes[i], &methodCount, &methods);
        if (methodError != JVMTI_ERROR_NONE) {
            std::fprintf(stderr, "[SlinkyWinkyAgent] GetClassMethods failed err=%d\n",
                         static_cast<int>(methodError));
            break;
        }
        for (jint m = 0; m < methodCount && !tick; ++m) {
            char* name = nullptr; char* desc = nullptr; char* gen = nullptr;
            if (ti->GetMethodName(methods[m], &name, &desc, &gen) == JVMTI_ERROR_NONE &&
                slinkywinky::native_tick_method(profile,name,desc)) {
                jlocation end = 0;
                if (ti->GetMethodLocation(methods[m], &start, &end) == JVMTI_ERROR_NONE)
                    tick = methods[m];
            }
            if (name) ti->Deallocate(reinterpret_cast<unsigned char*>(name));
            if (desc) ti->Deallocate(reinterpret_cast<unsigned char*>(desc));
            if (gen) ti->Deallocate(reinterpret_cast<unsigned char*>(gen));
        }
        if (methods) ti->Deallocate(reinterpret_cast<unsigned char*>(methods));
    }
    if (classes) {
        // JVMTI deallocates the array storage, not its JNI local references.
        for (jint i = 0; i < count; ++i)
            if (classes[i]) env->DeleteLocalRef(classes[i]);
        ti->Deallocate(reinterpret_cast<unsigned char*>(classes));
    }
    if (!tick) {
        std::fprintf(stderr, "[SlinkyWinkyAgent] runTick method not mapped; no hook installed\n");
        return false; // Do not guess obfuscated method IDs.
    }
    jvmtiEventCallbacks callbacks{};
    callbacks.Breakpoint = &on_breakpoint;
    const jvmtiError callbackError = ti->SetEventCallbacks(&callbacks, sizeof(callbacks));
    if (callbackError != JVMTI_ERROR_NONE) {
        std::fprintf(stderr, "[SlinkyWinkyAgent] SetEventCallbacks failed err=%d\n",
                     static_cast<int>(callbackError));
        return false;
    }
    g_tick_method = tick; g_tick_location = start;
    g_tick_count.store(0);
    g_first_engine_result.store(0);
    g_tick_completion_reported.store(false);
    g_tick_enabled.store(true);
    const jvmtiError bpError = ti->SetBreakpoint(tick, start);
    const jvmtiError eventError = bpError == JVMTI_ERROR_NONE ?
        ti->SetEventNotificationMode(JVMTI_ENABLE, JVMTI_EVENT_BREAKPOINT, nullptr) : bpError;
    if (bpError != JVMTI_ERROR_NONE || eventError != JVMTI_ERROR_NONE) {
        std::fprintf(stderr, "[SlinkyWinkyAgent] SetBreakpoint/Event failed err=%d,%d\n",
                     static_cast<int>(bpError), static_cast<int>(eventError));
        g_tick_enabled.store(false);
        if (bpError==JVMTI_ERROR_NONE) {
            // If notification admission failed after installing the breakpoint,
            // explicitly attempt both reversals before rejecting attachment.
            const auto disabled=ti->SetEventNotificationMode(
                JVMTI_DISABLE,JVMTI_EVENT_BREAKPOINT,nullptr);
            const auto cleared=ti->ClearBreakpoint(tick,start);
            std::fprintf(stderr,
                "[SlinkyWinkyAgent] failed-install teardown disable=%d clear=%d\n",
                static_cast<int>(disabled),static_cast<int>(cleared));
        }
        return false;
    }
    std::printf("[SlinkyWinkyAgent] read-only game tick probe installed\n");
    std::fflush(stdout);
    return true;
}
bool engine_probe() {
    constexpr std::uint32_t seed[4] = {1, 2, 3, 4};
    SWContext* context = nullptr;
    if (sw_create(seed, &context) != 0 || !context) return false;
    SWFrame frame{};
    frame.abi_version = SW_ABI_VERSION;
    frame.time_ms = 1000;
    frame.generation = 1;
    frame.world_valid = 1;
    SWSettings settings{};
    settings.abi_version = SW_ABI_VERSION;
    SWOutput output{};
    const bool good = sw_step(context, &frame, &settings, &output) == 0 &&
                      output.abi_version == SW_ABI_VERSION &&
                      !output.left_held && !output.right_held &&
                      !output.attempt_attack && !output.has_rotation && !output.has_reach;
    sw_destroy(&context);
    return good;
}
}

extern "C" JNIEXPORT jint JNICALL Agent_OnAttach(JavaVM* vm, char* options, void*) {
    // Public JDK8 Attach API; no Win32 remote-thread injection, stealth hooks or Forge.
    const bool test = options && std::strcmp(options, "probe") == 0;
    const bool game = options && std::strcmp(options, "minecraft") == 0;
    const bool ticks = options && std::strcmp(options, "minecraft-ticks") == 0;
    if (!vm || (!test && !game && !ticks)) {
        std::fprintf(stderr, "[SlinkyWinkyAgent] invalid attach mode\n");
        return JNI_ERR;
    }
    // A second minecraft-ticks attachment must not replace the first
    // session's global jmethodID, callback table or breakpoint location.
    if (ticks && !g_tick_attach_lease.begin_preflight()) {
        std::fprintf(stderr, "[SlinkyWinkyAgent] native tick attachment already reserved/installed\n");
        return JNI_ERR;
    }
    JNIEnv* jni = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&jni), JNI_VERSION_1_6) != JNI_OK || !jni) {
        if (ticks) g_tick_attach_lease.release_uninstalled_preflight();
        std::fprintf(stderr, "[SlinkyWinkyAgent] JNI environment unavailable\n");
        return JNI_ERR;
    }
    // One GetEnv creates one unique JVMTI environment. Share it across
    // admission, capability acquisition and callbacks; never request a
    // second connection whose capability set would be empty again.
    jvmtiEnv* ti = nullptr;
    if (vm->GetEnv(reinterpret_cast<void**>(&ti), JVMTI_VERSION_1_0) != JNI_OK || !ti) {
        if (ticks) g_tick_attach_lease.release_uninstalled_preflight();
        std::fprintf(stderr, "[SlinkyWinkyAgent] JVMTI environment unavailable\n");
        return JNI_ERR;
    }
    if (!inspect_vm(vm,ti,game || ticks) || !engine_probe()) {
        if (ticks) g_tick_attach_lease.release_uninstalled_preflight();
        ti->DisposeEnvironment();
        std::fprintf(stderr, "[SlinkyWinkyAgent] rejected JVM or native core admission\n");
        return JNI_ERR;
    }
    if (ticks) {
        // Unsupported capabilities are a reversible preflight rejection:
        // no callback table or breakpoint has been touched yet.
        if (!prepare_tick_capability(ti)) {
            g_tick_attach_lease.release_uninstalled_preflight();
            ti->DisposeEnvironment();
            std::fprintf(stderr,
                "[SlinkyWinkyAgent] R464_TICK_PREFLIGHT_REFUSED_NO_HOOK retry_allowed=1\n");
            std::fflush(stderr);
            return JNI_ERR;
        }
        // Once installation is attempted, keep this environment alive and
        // latch the lease until JVM exit if teardown cannot be proven.
        if (!g_tick_attach_lease.commit_installation()) {
            g_tick_attach_lease.release_uninstalled_preflight();
            ti->DisposeEnvironment();
            return JNI_ERR;
        }
        if (!install_tick_probe(vm,ti)) {
            std::fprintf(stderr, "[SlinkyWinkyAgent] native tick install refused; "
                                 "retry blocked until JVM exit\n");
            return JNI_ERR;
        }
    } else {
        // Read-only probe modes do not retain callbacks or an agent lease.
        ti->DisposeEnvironment();
    }
    std::printf("[SlinkyWinkyAgent] ATTACH_PROBE_PASS mode=%s (diagnostic-only; gameplay mutations=0)\n",
                ticks ? "minecraft-ticks" : (game ? "minecraft" : "probe"));
    std::fflush(stdout);
    return JNI_OK;
}
