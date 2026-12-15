#include "slinkywinky/bridge.h"
#include "slinkywinky/observation.hpp"
#include "slinkywinky/original_sprint_source_receipt.hpp"
#include "slinkywinky/original_sprint_disabled_owner_bridge.hpp"
#include "slinkywinky/original_sprint_painted_input_lease.hpp"
#include "slinkywinky/original_sprint_owner_request_gate.hpp"
#include "slinkywinky/original_sprint_read_only_inputs.hpp"
#include "slinkywinky/original_sprint_source_control_join.hpp"
#include "slinkywinky/original_two_module_owner_gate.hpp"
#include "slinkywinky/hud_snapshot.hpp"
#ifdef _WIN32
#ifndef NOMINMAX
#define NOMINMAX
#endif
#include "slinkywinky/windows_hud_ipc.hpp"
#include "slinkywinky/windows_stop_gate.hpp"
#include "slinkywinky/windows_insert_edge.hpp"
#include "slinkywinky/windows_visibility_hotkey.hpp"
#include "slinkywinky/windows_menu_overlay_host.hpp"
#include "slinkywinky/windows_retained_menu_preview.hpp"
#include "slinkywinky/windows_menu_operator_events.hpp"
#include "slinkywinky/windows_game_window_gate.hpp"
#include "slinkywinky/windows_original_pointer_audit.hpp"
#include "slinkywinky/windows_original_pointer_edge_trace.hpp"
#include "slinkywinky/menu_profile.hpp"
#include <windows.h>
#include <GL/gl.h>
#include <cstdlib>
#include <cstring>
#endif
#include <jni.h>
#include <array>
#include <optional>
#include <cstdint>
#include <cmath>
#include <limits>
#include <atomic>
#include <mutex>
#include <unordered_map>
#include <memory>
#include <thread>
#include <vector>
#include <string>
#include <utility>
#include <cstdio>
#include <cstring>

namespace {
void error(JNIEnv* env,const char* cls,const char* message) {
    jclass e=env->FindClass(cls);
    if (e) env->ThrowNew(e,message);
}
SWContext* ptr(jlong value) {return reinterpret_cast<SWContext*>(static_cast<std::uintptr_t>(value));}
}
extern "C" JNIEXPORT jint JNICALL Java_dev_slinkywinky_NativeEngine_nativeVersion(
    JNIEnv*, jclass) {return static_cast<jint>(SW_ABI_VERSION);}
extern "C" JNIEXPORT jlong JNICALL Java_dev_slinkywinky_NativeEngine_nativeCreate(
    JNIEnv* env, jclass, jintArray values) {
    if(!values || env->GetArrayLength(values)!=4) {
        error(env,"java/lang/IllegalArgumentException","Four seed words required");return 0;
    }
    jint seed[4];env->GetIntArrayRegion(values,0,4,seed);
    const std::uint32_t words[4]={static_cast<std::uint32_t>(seed[0]),
        static_cast<std::uint32_t>(seed[1]),static_cast<std::uint32_t>(seed[2]),
        static_cast<std::uint32_t>(seed[3])};
    SWContext* context=nullptr;
    if(sw_create(words,&context)!=0){error(env,"java/lang/IllegalStateException","Native initialization rejected");return 0;}
    return static_cast<jlong>(reinterpret_cast<std::uintptr_t>(context));
}
extern "C" JNIEXPORT jfloatArray JNICALL Java_dev_slinkywinky_NativeEngine_nativeStep(
    JNIEnv* env,jclass,jlong handle,jlong time,jlong generation,jboolean world,
    jboolean gui,jboolean mouse,jboolean weapon,jfloat yaw,jfloat pitch,
    jdoubleArray eye,jdoubleArray target,jfloatArray config) {
    if(!eye || !config || env->GetArrayLength(eye)!=3 ||
       (target && env->GetArrayLength(target)!=3) || env->GetArrayLength(config)!=7) {
        error(env,"java/lang/IllegalArgumentException","Incorrect snapshot array size");return nullptr;
    }
    jdouble p[3],t[3]={0,0,0};jfloat c[7];
    env->GetDoubleArrayRegion(eye,0,3,p);
    if(target) env->GetDoubleArrayRegion(target,0,3,t);
    env->GetFloatArrayRegion(config,0,7,c);
    SWFrame frame{};frame.abi_version=SW_ABI_VERSION;
    frame.time_ms=static_cast<std::uint64_t>(time);
    frame.generation=static_cast<std::uint64_t>(generation);
    frame.world_valid=world;frame.gui_open=gui;frame.mouse_left=mouse;frame.weapon=weapon;
    frame.eye_x=p[0];frame.eye_y=p[1];frame.eye_z=p[2];
    frame.target_present=target!=nullptr;frame.target_alive=target!=nullptr;
    frame.target_visible=target!=nullptr;
    frame.target_x=t[0];frame.target_y=t[1];frame.target_z=t[2];
    frame.yaw=yaw;frame.pitch=pitch;
    SWSettings settings{};settings.abi_version=SW_ABI_VERSION;
    settings.clicker=c[0]>0;settings.cps=c[1];
    settings.aim=c[2]>0;settings.aim_range=c[3];
    settings.aim_hspeed=c[4];settings.aim_vspeed=c[5];settings.aim_fov=c[6];
    SWOutput out{};
    const int status=sw_step(ptr(handle),&frame,&settings,&out);
    if(status!=0){error(env,"java/lang/IllegalStateException","Native tick rejected");return nullptr;}
    const jfloat result[5]={static_cast<float>(out.attempt_attack),
        static_cast<float>(out.left_held),static_cast<float>(out.has_rotation),out.yaw,out.pitch};
    jfloatArray array=env->NewFloatArray(5);
    if(array) env->SetFloatArrayRegion(array,0,5,result);
    return array;
}
extern "C" JNIEXPORT void JNICALL Java_dev_slinkywinky_NativeEngine_nativeClose(
    JNIEnv* env,jclass,jlong handle) {
    SWContext* context=ptr(handle);
    if(sw_destroy(&context)!=0)
        error(env,"java/lang/IllegalStateException","Native close rejected");
}

namespace {
jfloatArray write_detailed(JNIEnv* env,const SWOutput& out) {
    const jfloat values[10]={static_cast<jfloat>(out.left_edge),
        static_cast<jfloat>(out.right_edge), static_cast<jfloat>(out.left_held),
        static_cast<jfloat>(out.right_held),static_cast<jfloat>(out.attempt_attack),
        static_cast<jfloat>(out.has_rotation),out.yaw,out.pitch,
        static_cast<jfloat>(out.has_reach),out.reach_distance};
    jfloatArray result=env->NewFloatArray(10);
    if(result) env->SetFloatArrayRegion(result,0,10,values);
    return result;
}
}
extern "C" JNIEXPORT jfloatArray JNICALL Java_dev_slinkywinky_NativeEngine_nativeStepDetailed(
    JNIEnv* env, jclass, jlong handle, jlongArray clocks, jintArray flags,
    jdoubleArray coords, jfloatArray angles, jfloatArray cfg) {
    if(!clocks || !flags || !coords || !angles || !cfg ||
       env->GetArrayLength(clocks)!=2 || env->GetArrayLength(flags)!=12 ||
       env->GetArrayLength(coords)!=6 || env->GetArrayLength(angles)!=2 ||
       env->GetArrayLength(cfg)!=19) {
        error(env,"java/lang/IllegalArgumentException","Incorrect detailed frame shape");return nullptr;
    }
    jlong time[2];jint f[12];jdouble p[6];jfloat a[2],c[19];
    env->GetLongArrayRegion(clocks,0,2,time);
    env->GetIntArrayRegion(flags,0,12,f);
    env->GetDoubleArrayRegion(coords,0,6,p);
    env->GetFloatArrayRegion(angles,0,2,a);
    env->GetFloatArrayRegion(cfg,0,19,c);
    if(env->ExceptionCheck()) return nullptr;
    if(time[0]<0 || time[1]<=0 || !std::isfinite(c[18]) ||
       c[18]<static_cast<jfloat>(std::numeric_limits<std::int32_t>::min()) ||
       static_cast<double>(c[18])>=2147483648.0) {
        error(env,"java/lang/IllegalArgumentException","Invalid detailed frame clock or hit-select value");return nullptr;
    }
    for(jdouble value:p) if(!std::isfinite(value)) {
        error(env,"java/lang/IllegalArgumentException","Invalid coordinates");return nullptr;
    }
    for(jfloat value:a) if(!std::isfinite(value)) {
        error(env,"java/lang/IllegalArgumentException","Invalid rotation");return nullptr;
    }
    for(jfloat value:c) if(!std::isfinite(value)) {
        error(env,"java/lang/IllegalArgumentException","Invalid settings");return nullptr;
    }
    SWFrame frame{};
    frame.abi_version=SW_ABI_VERSION;
    frame.time_ms=static_cast<std::uint64_t>(time[0]);
    frame.generation=static_cast<std::uint64_t>(time[1]);
    frame.world_valid=f[0];frame.gui_open=f[1];frame.mouse_left=f[2];
    frame.mouse_right=f[3];frame.weapon=f[4];frame.sprinting=f[5];
    frame.hurt_time=f[6];frame.last_attacker_time=f[7];
    frame.target_present=f[8];frame.target_visible=f[9];frame.target_alive=f[10];
    frame.target_id=f[11];
    frame.eye_x=p[0];frame.eye_y=p[1];frame.eye_z=p[2];
    frame.target_x=p[3];frame.target_y=p[4];frame.target_z=p[5];
    frame.yaw=a[0];frame.pitch=a[1];
    SWSettings settings{};
    settings.abi_version=SW_ABI_VERSION;
    settings.clicker=c[0]>0;settings.require_mouse=c[1]>0;
    settings.cps=c[2];settings.aim=c[3]>0;settings.aim_require_mouse=c[4]>0;
    settings.aim_range=c[5];settings.aim_hspeed=c[6];
    settings.aim_vspeed=c[7];settings.aim_fov=c[8];
    settings.auto_block=c[9]>0;settings.block_require_damage=c[10]>0;
    settings.block_range=c[11];settings.block_max_hurt=c[12];
    settings.reach=c[13]>0;settings.reach_distance=c[14];
    settings.reach_activation_ticks=c[15];settings.reach_require_sprint=c[16]>0;
    settings.hit_select=c[17]>0;settings.hit_select_min_hurt=static_cast<int>(c[18]);
    SWOutput output{};
    const int status=sw_step(ptr(handle),&frame,&settings,&output);
    if(status!=0) {error(env,"java/lang/IllegalStateException","Detailed native tick rejected");return nullptr;}
    return write_detailed(env,output);
}
extern "C" JNIEXPORT jfloatArray JNICALL Java_dev_slinkywinky_NativeEngine_nativeDisable(
    JNIEnv* env,jclass,jlong handle,jboolean manualLeft,jboolean manualRight) {
    SWOutput out{};
    if(sw_disable(ptr(handle),manualLeft,manualRight,&out)!=0) {
        error(env,"java/lang/IllegalStateException","Native disable rejected");return nullptr;
    }
    return write_detailed(env,out);
}

/** Read-only native decision proof, dispatched on the exact Java callback thread. */
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeZeroActionTick(JNIEnv*,jclass) {
    const std::uint32_t seed[4] = {1u, 2u, 3u, 4u};
    SWContext* context = nullptr;
    if (sw_create(seed, &context) != 0 || !context) return 0;
    SWFrame frame{};
    frame.abi_version = SW_ABI_VERSION;
    frame.world_valid = 1;
    frame.generation = 1;
    frame.time_ms = 1000;
    SWSettings settings{};
    settings.abi_version = SW_ABI_VERSION;
    SWOutput output{};
    const int status = sw_step(context, &frame, &settings, &output);
    const int released = sw_destroy(&context);
    return status == 0 && released == 0 && output.abi_version == SW_ABI_VERSION &&
        !output.attempt_attack && !output.left_held && !output.right_held &&
        !output.has_rotation && !output.has_reach &&
        output.left_edge == 0 && output.right_edge == 0 ? 1 : 0;
}

namespace {
// Opaque monotonically increasing handles avoid raw pointers crossing the Java API.
// The registry is bounded and guards each C++ decision against concurrent close.
// sw_step/sw_destroy still independently enforce the creator-thread contract.
struct ObservationRuntime {
    SWContext* engine = nullptr;
    slinkywinky::ObservationLedger ledger;
    slinkywinky::OriginalSprintSourceLedger original_sprint;
    slinkywinky::OriginalSprintDisabledOwnerBridge disabled_sprint_owner;
    // R516: one read-only actual GL11-painted Sprint mouse-intent lease.
    // Separate from the native module manager and its action state.
    slinkywinky::OriginalSprintPaintedInputLease sprint_input_lease;
    // R517 keeps request-review authority in the SAME original owner
    // context, never in Java GUI state or a synthetic feed.
    slinkywinky::OriginalSprintOwnerRequestGate sprint_request_gate;
    // R521: same real owner, source-tick checked, read-only input triple.
    slinkywinky::OriginalSprintReadOnlyInputLedger sprint_input_sources;
    slinkywinky::HudSnapshotMailbox mailbox;
#ifdef _WIN32
    slinkywinky::HudIpcPublisher hud_ipc;
    bool hud_ipc_enabled = false;
    HANDLE stop_event = nullptr;
    const std::thread::id owner_thread = std::this_thread::get_id();

    bool enable_stop_signal() noexcept {
        if(stop_event || std::this_thread::get_id()!=owner_thread)return false;
        auto name=slinkywinky::continuous_stop_event_name(GetCurrentProcessId());
        HANDLE created=CreateEventW(nullptr,TRUE,FALSE,name.c_str());
        if(!created)return false;
        if(GetLastError()==ERROR_ALREADY_EXISTS){CloseHandle(created);return false;}
        stop_event=created;
        return true;
    }
    int poll_stop_signal() const noexcept {
        if(!stop_event || std::this_thread::get_id()!=owner_thread)return -1;
        DWORD state=WaitForSingleObject(stop_event,0); // No game-thread wait.
        return state==WAIT_OBJECT_0?1:(state==WAIT_TIMEOUT?0:-1);
    }
    ~ObservationRuntime() noexcept {
        if(stop_event)CloseHandle(stop_event);
    }
#endif
    explicit ObservationRuntime(SWContext* context) : engine(context) {}
};
std::mutex observationMutex;
std::unordered_map<jlong, std::unique_ptr<ObservationRuntime>> observationContexts;
std::atomic<std::uint64_t> observationNextId{1};
constexpr std::size_t maxObservationContexts = 4;
}
/** R61: a separate Win32 event can only ask the original client thread to stop.
 * Never require a second Java Attach operation while a game tick hook is active. */
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeEnableStopSignal(
    JNIEnv*,jclass,jlong handle) {
#ifdef _WIN32
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end())return 0;
    return found->second->enable_stop_signal()?1:0;
#else
    (void)handle;
    return 0;
#endif
}
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativePollStopSignal(
    JNIEnv*,jclass,jlong handle) {
#ifdef _WIN32
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end())return -1;
    return found->second->poll_stop_signal();
#else
    (void)handle;
    return -1;
#endif
}
/** R41-R45: real, read-only client observations; all gameplay settings remain OFF. */
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeObserveFrameWithGuiSource(
    JNIEnv* env,jclass,jlong handle,jlong time,jlong generation,jint flags,
    jdoubleArray xyz,jfloatArray angles,jboolean sprint_known,jboolean sprinting,
    jint gui_screen_state) {
    if(!xyz || !angles || env->GetArrayLength(xyz)!=6 ||
       env->GetArrayLength(angles)!=2 || time<0 || generation<=0 ||
       (sprint_known!=JNI_FALSE && sprint_known!=JNI_TRUE) ||
       (sprinting!=JNI_FALSE && sprinting!=JNI_TRUE) ||
       (gui_screen_state<-1 || gui_screen_state>1) ||
       (sprinting==JNI_TRUE && sprint_known!=JNI_TRUE) ||
       (sprint_known==JNI_TRUE && (flags&3)!=3) ||
       (flags&~7)!=0 || ((flags&2) && !(flags&1)) ||
       ((flags&4) && ((flags&3)!=3))) return 0;
    jdouble points[6];jfloat camera[2];
    env->GetDoubleArrayRegion(xyz,0,6,points);
    env->GetFloatArrayRegion(angles,0,2,camera);
    if(env->ExceptionCheck()) return 0;
    for(double value:points) if(!std::isfinite(value)) return 0;
    for(float value:camera) if(!std::isfinite(value)) return 0;
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end()) return 0;
    ObservationRuntime& session=*found->second;
    slinkywinky::ObservationFrame sample{};
    sample.time_ms=static_cast<std::uint64_t>(time);
    sample.generation=static_cast<std::uint64_t>(generation);
    sample.flags=static_cast<std::uint32_t>(flags);
    for(std::size_t i=0;i<6;++i) sample.xyz[i]=points[i];
    sample.angles={camera[0],camera[1]};
    if(!session.ledger.can_accept(sample)) return 0;
    SWContext* context=session.engine;
    SWFrame frame{};
    frame.abi_version=SW_ABI_VERSION;
    frame.time_ms=static_cast<std::uint64_t>(time);
    frame.generation=static_cast<std::uint64_t>(generation);
    frame.world_valid=(flags&3)==3;
    frame.target_present=(flags&4)!=0;
    frame.target_visible=0; // No visibility certification from a ray hit alone.
    frame.target_alive=0; // No live entity health assumption.
    frame.eye_x=points[0];frame.eye_y=points[1];frame.eye_z=points[2];
    frame.target_x=points[3];frame.target_y=points[4];frame.target_z=points[5];
    frame.yaw=camera[0];frame.pitch=camera[1];
    SWSettings settings{};
    settings.abi_version=SW_ABI_VERSION;
    SWOutput output{};
    const int status=sw_step(context,&frame,&settings,&output);
    const bool safe=status==0 && output.abi_version==SW_ABI_VERSION &&
        !output.attempt_attack && !output.left_held && !output.right_held &&
        !output.has_rotation && !output.has_reach &&
        output.left_edge==0 && output.right_edge==0;
    if(!safe) return 0;
    session.ledger.commit(sample);
    const auto accepted=session.ledger.snapshot(); // Read only on client owner thread.
    // R466 one coherent native transaction: the Sprint source receipt is
    // taken ONLY after the zero-action frame was committed. It neither
    // selects nor activates any native module.
    if(!accepted || !session.original_sprint.record(
        *accepted,sprint_known==JNI_TRUE,sprinting==JNI_TRUE))return 0;
    const auto source=session.original_sprint.snapshot();
    // R467: the real reconstructed C++ module manager accepts an
    // observed tick with every selection explicitly disabled. No
    // proposal, activation, GUI authority or game write is admitted.
    if(!source || !session.disabled_sprint_owner.observe(
        sample,*source,gui_screen_state)) return 0;
    // Never publish a frame that has not passed native zero-action admission.
    if(!session.mailbox.publish(*accepted))return 0;
#ifdef _WIN32
    if(session.hud_ipc_enabled) {
        const auto published=session.mailbox.read();
        if(published) session.hud_ipc.publish(*published);
        // Local HUD IPC is best-effort and must never block the client tick.
    }
#endif
    return 1;
}

/** R468 ABI compatibility: existing enriched Sprint JNI also remains stable.
 * A caller with no authenticated vanilla GuiScreen source must pass UNKNOWN.
 */
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeObserveFrameWithSprint(
    JNIEnv* env,jclass cls,jlong handle,jlong time,jlong generation,jint flags,
    jdoubleArray xyz,jfloatArray angles,jboolean sprint_known,jboolean sprinting) {
    return Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeObserveFrameWithGuiSource(
        env,cls,handle,time,generation,flags,xyz,angles,
        sprint_known,sprinting,-1);
}

/** R467.1 ABI compatibility: unchanged six-argument native symbol.
 * Old clients have NO source-certified sprint bit. Unverified is not false
 * gameplay evidence; it remains "unknown" in the R466/R467 owner receipt.
 */
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeObserveFrame(
    JNIEnv* env,jclass cls,jlong handle,jlong time,jlong generation,jint flags,
    jdoubleArray xyz,jfloatArray angles) {
    return Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeObserveFrameWithSprint(
        env,cls,handle,time,generation,flags,xyz,angles,JNI_FALSE,JNI_FALSE);
}


// R1270: same-thread, SHA-pinned original Java ave.s source -> actual R211
// native selection and event-policy proposals. This JNI boundary owns no
// Minecraft objects and NEVER writes game fields or injects input.
namespace {
std::mutex originalControlMutex;
std::unordered_map<jlong,std::unique_ptr<slinkywinky::OriginalTwoModuleOwnerGate>>
    originalControlOwners;
std::atomic<std::uint64_t> originalControlNextId{1};
}
extern "C" JNIEXPORT jlong JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1270OriginalOwnerOpen(
    JNIEnv*,jclass) {
    // No C++ allocation/registration exception may escape a JNI entry
    // and terminate the hosting Java8 Minecraft JVM. Return a refused
    // handle just like capacity exhaustion or native manager rejection.
    try {
        auto owner=std::make_unique<slinkywinky::OriginalTwoModuleOwnerGate>();
        if(!owner->ready())return 0;
        std::lock_guard<std::mutex> guard(originalControlMutex);
        if(originalControlOwners.size()>=2u)return 0;
        const auto id=originalControlNextId.fetch_add(1);
        if(id==0 || id>static_cast<std::uint64_t>(
                std::numeric_limits<jlong>::max()))return 0;
        const jlong token=static_cast<jlong>(id);
        if(!originalControlOwners.emplace(token,std::move(owner)).second)
            return 0;
        return token;
    } catch(...) {
        return 0;
    }
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1270OriginalOwnerTick(
    JNIEnv* env,jclass,jlong handle,jlong tick,jint requested,jint jump,
    jfloat forward,jboolean using_item,jboolean sprinting) {
    if(handle<=0)return nullptr;
    try {
        std::lock_guard<std::mutex> guard(originalControlMutex);
        const auto it=originalControlOwners.find(handle);
        if(it==originalControlOwners.end())return nullptr;
        auto& owner=*it->second;
        // Foreign threads must not advance, retire, or poison a genuine
        // original game-thread manager, even when their inputs are bad.
        if(!owner.on_owner_thread())return nullptr;
        // The source owner gets exactly one terminal fate for malformed
        // JNI input. Do NOT reject before consulting its live manager:
        // otherwise the same handle can issue a later valid tick after
        // a rejected source sequence. Signed time/mask/cooldown and float
        // bounds are checked by the existing first-party R211 gate.
        if((using_item!=JNI_FALSE && using_item!=JNI_TRUE) ||
           (sprinting!=JNI_FALSE && sprinting!=JNI_TRUE)) {
            owner.retire_on_owner();
            return nullptr;
        }
        const auto value=owner.tick(
            static_cast<std::uint64_t>(tick),
            static_cast<unsigned>(requested),jump,forward,
            using_item==JNI_TRUE,sprinting==JNI_TRUE);
        if(!value)return nullptr;
        const jlong fields[5]={
            static_cast<jlong>(value->source_tick),
            static_cast<jlong>(value->requested_mask),
            static_cast<jlong>(value->active_mask),
            static_cast<jlong>(value->proposal_mask),
            static_cast<jlong>(value->world_generation)};
        jlongArray response=env->NewLongArray(5);
        if(response)env->SetLongArrayRegion(response,0,5,fields);
        return response;
    } catch(...) {
        // Never allow a native registry/VM allocation exception to unwind
        // across the Java8 JNI boundary. Failed JNI admission is no ACK.
        return nullptr;
    }
}
// R1291: owner-thread post-action source readback. The native manager
// supplies no independent game-field authority; this only completes the
// policy proposal -> source action -> observed readback transaction.
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1270OriginalOwnerPostEffect(
    JNIEnv*,jclass,jlong handle,jlong tick,jint requested,jint jump_after,
    jboolean jump_wrote,jboolean sprint_wrote,
    jboolean sprint_observed,jboolean sprint_after) {
    if(handle<=0)return 0;
    try {
        std::lock_guard<std::mutex> guard(originalControlMutex);
        const auto it=originalControlOwners.find(handle);
        if(it==originalControlOwners.end())return 0;
        auto& owner=*it->second;
        if(!owner.on_owner_thread())return 0;
        if((jump_wrote!=JNI_FALSE && jump_wrote!=JNI_TRUE) ||
           (sprint_wrote!=JNI_FALSE && sprint_wrote!=JNI_TRUE) ||
           (sprint_observed!=JNI_FALSE && sprint_observed!=JNI_TRUE) ||
           (sprint_after!=JNI_FALSE && sprint_after!=JNI_TRUE)) {
            owner.retire_on_owner();return 0;
        }
        return owner.confirm_effect(static_cast<std::uint64_t>(tick),
            static_cast<unsigned>(requested),jump_after,
            jump_wrote==JNI_TRUE,sprint_wrote==JNI_TRUE,
            sprint_observed==JNI_TRUE,sprint_after==JNI_TRUE)?1:0;
    } catch(...) {return 0;}
}
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1270OriginalOwnerClose(
    JNIEnv*,jclass,jlong handle) {
    std::lock_guard<std::mutex> guard(originalControlMutex);
    const auto it=originalControlOwners.find(handle);
    if(it==originalControlOwners.end())return 0;
    if(!it->second->on_owner_thread())return 0;
    if(!it->second->retired() && !it->second->retire_on_owner())
        return 0;
    // A fail-closed native tick already retired its R211 manager.
    // The true owner may still release its opaque JNI registry slot.
    originalControlOwners.erase(it);
    return 1;
}

/** R43: long-lived context, created and destroyed on the exact game thread. */
extern "C" JNIEXPORT jlong JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeOpenObservation(JNIEnv*,jclass) {
    const std::uint32_t seed[4]={1u,2u,3u,4u};
    SWContext* context=nullptr;
    if(sw_create(seed,&context)!=0 || !context) return 0;
    std::lock_guard<std::mutex> guard(observationMutex);
    if(observationContexts.size()>=maxObservationContexts) {
        sw_destroy(&context); // Same thread that created the context.
        return 0;
    }
    const auto index=observationNextId.fetch_add(1);
    if(index==0 || index>static_cast<std::uint64_t>(std::numeric_limits<jlong>::max())) {
        sw_destroy(&context);
        return 0;
    }
    const auto token=static_cast<jlong>(index);
    try {
        auto inserted=observationContexts.emplace(
            token,std::make_unique<ObservationRuntime>(context));
        if(!inserted.second) {
            sw_destroy(&context);
            return 0;
        }
#ifdef _WIN32
        const char* requested=std::getenv("SLINKYWINKY_HUD_IPC");
        if(requested && std::strcmp(requested,"1")==0) {
            auto& runtime=*inserted.first->second;
            if(!runtime.hud_ipc.open(GetCurrentProcessId())) {
                SWContext*& owned=runtime.engine;
                sw_destroy(&owned); // Invoked on creator thread.
                observationContexts.erase(inserted.first);
                return 0; // Opt-in could not be honored; fail admission.
            }
            runtime.hud_ipc_enabled=true;
        }
#endif
    } catch (...) {
        sw_destroy(&context);
        return 0;
    }
    return token;
}
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeCloseObservation(
    JNIEnv*,jclass,jlong handle) {
    std::lock_guard<std::mutex> guard(observationMutex);
    auto found=observationContexts.find(handle);
    if(found==observationContexts.end()) return 0;
    SWContext*& context=found->second->engine;
    if(sw_destroy(&context)!=0) return 0;
#ifdef _WIN32
    found->second->hud_ipc.revoke();
#endif
    found->second->sprint_request_gate.retire();
    found->second->sprint_input_sources.revoke();
    found->second->sprint_input_lease.revoke();
    const bool owner_retired=found->second->disabled_sprint_owner.retire();
    const bool sprint_revoked=found->second->original_sprint.revoke();
    const bool revoked=found->second->mailbox.revoke();
    observationContexts.erase(found);
    return (revoked && sprint_revoked && owner_retired) ? 1 : 0;
}


/** R466: owner-thread-only primitive source readback; NEVER module activation.
 * Java cannot substitute its local GUI toggle for the observed sprint bit.
 */
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeReadOriginalSprintSource(
    JNIEnv* env,jclass,jlong handle) {
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end())return nullptr;
    const auto receipt=found->second->original_sprint.snapshot();
    if(!receipt ||
       receipt->source_tick>static_cast<std::uint64_t>(std::numeric_limits<jlong>::max()) ||
       receipt->world_generation>static_cast<std::uint64_t>(std::numeric_limits<jlong>::max()))
        return nullptr;
    const jlong values[5]={
        static_cast<jlong>(receipt->source_tick),
        static_cast<jlong>(receipt->world_generation),
        receipt->world_ready?1L:0L,
        receipt->sprint_known?1L:0L,
        receipt->observed_sprinting?1L:0L
    };
    jlongArray out=env->NewLongArray(5);
    if(out)env->SetLongArrayRegion(out,0,5,values);
    return out;
}

/** R467: observed Sprint source joined to the EXISTING native module
 * manager's disabled runtime state. No selection or gameplay authority.
 */
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeReadOriginalSprintOwner(
    JNIEnv* env,jclass,jlong handle) {
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end())return nullptr;
    const auto source=found->second->original_sprint.snapshot();
    const auto owner=found->second->disabled_sprint_owner.snapshot();
    if(!source || !owner ||
       owner->source_tick!=source->source_tick ||
       owner->generation!=source->world_generation ||
       owner->world_ready!=source->world_ready ||
       owner->sprint_known!=source->sprint_known ||
       owner->observed_sprinting!=source->observed_sprinting ||
       owner->requested_enabled || owner->active_in_world ||
       owner->source_tick>static_cast<std::uint64_t>(std::numeric_limits<jlong>::max()) ||
       owner->generation>static_cast<std::uint64_t>(std::numeric_limits<jlong>::max()))
        return nullptr;
    const jlong values[7]={
        static_cast<jlong>(owner->source_tick),
        static_cast<jlong>(owner->generation),
        owner->world_ready?1L:0L,
        owner->sprint_known?1L:0L,
        owner->observed_sprinting?1L:0L,
        owner->requested_enabled?1L:0L,
        owner->active_in_world?1L:0L
    };
    jlongArray out=env->NewLongArray(7);
    if(out)env->SetLongArrayRegion(out,0,7,values);
    return out;
}

/** R468: extended owner-thread-only source status. The legacy seven-item
 * nativeReadOriginalSprintOwner ABI is intentionally unchanged.
 * The eighth primitive is -1 UNKNOWN / 0 absent / 1 present. This state
 * is not a GUI interaction lease, request, or input-suppression token.
 */
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeReadOriginalSprintOwnerWithGui(
    JNIEnv* env,jclass,jlong handle) {
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end())return nullptr;
    const auto source=found->second->original_sprint.snapshot();
    const auto owner=found->second->disabled_sprint_owner.snapshot();
    if(!source || !owner ||
       owner->source_tick!=source->source_tick ||
       owner->generation!=source->world_generation ||
       owner->world_ready!=source->world_ready ||
       owner->sprint_known!=source->sprint_known ||
       owner->observed_sprinting!=source->observed_sprinting ||
       owner->requested_enabled || owner->active_in_world ||
       owner->original_gui_state<-1 || owner->original_gui_state>1 ||
       owner->source_tick>static_cast<std::uint64_t>(std::numeric_limits<jlong>::max()) ||
       owner->generation>static_cast<std::uint64_t>(std::numeric_limits<jlong>::max()))
        return nullptr;
    const jlong values[8]={
        static_cast<jlong>(owner->source_tick),
        static_cast<jlong>(owner->generation),
        owner->world_ready?1L:0L,
        owner->sprint_known?1L:0L,
        owner->observed_sprinting?1L:0L,
        0L,0L,
        static_cast<jlong>(owner->original_gui_state)
    };
    jlongArray out=env->NewLongArray(8);
    if(out)env->SetLongArrayRegion(out,0,8,values);
    return out;
}

/** R53: owner-thread-only native status for a future read-only HUD. */
extern "C" JNIEXPORT jdoubleArray JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeReadObservationStatus(
    JNIEnv* env,jclass,jlong handle) {
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end()) return nullptr;
    const auto status=found->second->ledger.snapshot();
    if(!status) return nullptr;
    // No entity identities, pointers, packets or input commands are exposed.
    const jdouble values[9]={
        static_cast<jdouble>(status->valid_ticks),
        static_cast<jdouble>(status->session_transitions),
        static_cast<jdouble>(status->generation),
        static_cast<jdouble>(status->flags),
        static_cast<jdouble>(status->target_distance),
        static_cast<jdouble>(status->yaw),
        static_cast<jdouble>(status->pitch),
        static_cast<jdouble>(status->time_ms),
        static_cast<jdouble>(status->eye_y)
    };
    jdoubleArray result=env->NewDoubleArray(9);
    if(result) env->SetDoubleArrayRegion(result,0,9,values);
    return result;
}


/** R55: coherent, read-only published status for another JVM render/UI thread.
 * This never calls the owner-thread decision engine or exposes its pointers.
 * Format: existing nine status doubles followed by a publication sequence.
 */
extern "C" JNIEXPORT jdoubleArray JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeReadPublishedStatus(
    JNIEnv* env,jclass,jlong handle) {
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end()) return nullptr;
    const auto published=found->second->mailbox.read();
    if(!published) return nullptr;
    const auto& s=published->status;
    const jdouble values[10]={
        static_cast<jdouble>(s.valid_ticks),
        static_cast<jdouble>(s.session_transitions),
        static_cast<jdouble>(s.generation),
        static_cast<jdouble>(s.flags),
        static_cast<jdouble>(s.target_distance),
        static_cast<jdouble>(s.yaw),
        static_cast<jdouble>(s.pitch),
        static_cast<jdouble>(s.time_ms),
        static_cast<jdouble>(s.eye_y),
        static_cast<jdouble>(published->sequence)
    };
    jdoubleArray result=env->NewDoubleArray(10);
    if(result) env->SetDoubleArrayRegion(result,0,10,values);
    return result;
}

#ifdef _WIN32
/**
 * R78: read-only snapshot of the caller's CURRENT WGL context.
 *
 * No wglMakeCurrent, hook, GL mutation, input interception, or framebuffer read.
 * Opaque native HGLRC/HDC values are used only for comparison inside Java and
 * never logged. Missing context produces an all-zero tuple, not a GL call.
 */
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeCurrentWglSnapshot(
    JNIEnv* env,jclass) {
    const HGLRC context=wglGetCurrentContext();
    const HDC dc=wglGetCurrentDC();
    jlong sample[6]{};
    if(context!=nullptr && dc!=nullptr) {
        GLint viewport[4]{};
        glGetIntegerv(GL_VIEWPORT,viewport);
        sample[0]=static_cast<jlong>(reinterpret_cast<std::uintptr_t>(context));
        sample[1]=static_cast<jlong>(reinterpret_cast<std::uintptr_t>(dc));
        sample[2]=static_cast<jlong>(viewport[0]);
        sample[3]=static_cast<jlong>(viewport[1]);
        sample[4]=static_cast<jlong>(viewport[2]);
        sample[5]=static_cast<jlong>(viewport[3]);
    }
    jlongArray result=env->NewLongArray(6);
    if(result)env->SetLongArrayRegion(result,0,6,sample);
    return result;
}
/**
 * R94: operator-controlled finite visibility session.
 * A real owner-PID process creates the two named events, and only its
 * admitted native render callback polls them. No injected input, hooks,
 * message interception, thread creation, or context switching.
 *
 * Return values from poll: -1 invalid, 0 unchanged, 1 toggle, 2 stop.
 * VK_INSERT is sampled ONLY while the WGL-owned game window is foreground.
 */
namespace {
std::mutex visibility_mutex;
HANDLE visibility_toggle=nullptr;
HANDLE visibility_stop=nullptr;
std::unique_ptr<slinkywinky::ScopedVisibilityHotkey> visibility_hotkey;
std::uint64_t visibility_hotkey_epoch=0;
bool visibility_owner_ready=false;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeOpenManualVisibility(
    JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(visibility_mutex);
    if(visibility_owner_ready || visibility_toggle || visibility_stop)return JNI_FALSE;
    const auto pid=static_cast<std::uint32_t>(GetCurrentProcessId());
    const auto toggle_name=slinkywinky::visibility_toggle_event_name(pid);
    const auto stop_name=slinkywinky::visibility_stop_event_name(pid);
    HANDLE toggle=CreateEventW(nullptr,FALSE,FALSE,toggle_name.c_str());
    const bool fresh_toggle=toggle && GetLastError()!=ERROR_ALREADY_EXISTS;
    if(!fresh_toggle){
        const DWORD err=GetLastError();
        if(toggle)CloseHandle(toggle);
        std::fprintf(stderr,"R94_NATIVE_GATE_TOGGLE_OPEN_REFUSED win32=%lu\\n",
                     static_cast<unsigned long>(err));
        return JNI_FALSE;
    }
    HANDLE stop=CreateEventW(nullptr,TRUE,FALSE,stop_name.c_str());
    const bool fresh_stop=stop && GetLastError()!=ERROR_ALREADY_EXISTS;
    if(!fresh_stop) {
        const DWORD stop_error=GetLastError();
        if(stop)CloseHandle(stop);
        CloseHandle(toggle);
        std::fprintf(stderr,"R94_NATIVE_GATE_STOP_OPEN_REFUSED win32=%lu\\n",
                     static_cast<unsigned long>(stop_error));
        return JNI_FALSE;
    }
    visibility_toggle=toggle;
    visibility_stop=stop;
    visibility_hotkey.reset();
    // Each new manual session owns a distinct focus lease. The policy is
    // constructed later on the verified WGL render thread, not the Attach thread.
    if(++visibility_hotkey_epoch==0)++visibility_hotkey_epoch;
    visibility_owner_ready=true;
    return JNI_TRUE;
}
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativePollManualVisibility(
    JNIEnv*,jclass,jlong expectedContext,jlong expectedDc) {
    std::lock_guard<std::mutex> lock(visibility_mutex);
    if(!visibility_owner_ready || !visibility_toggle || !visibility_stop ||
       !expectedContext || !expectedDc ||
       wglGetCurrentContext()!=reinterpret_cast<HGLRC>(
           static_cast<std::uintptr_t>(expectedContext)) ||
       wglGetCurrentDC()!=reinterpret_cast<HDC>(
           static_cast<std::uintptr_t>(expectedDc)))
        return -1;
    if(WaitForSingleObject(visibility_stop,0)==WAIT_OBJECT_0)return 2;
    const DWORD toggle_state=WaitForSingleObject(visibility_toggle,0);
    if(toggle_state==WAIT_FAILED)return -1;
    const bool event_toggle=toggle_state==WAIT_OBJECT_0;
    // R106: the old PID-only foreground shortcut was weaker than the
    // source-pinned R101/R103 original WGL/HWND, title and viewport audit.
    // We do not read desktop-global key state unless THAT audit says the
    // active render owner itself is the unique foreground game window.
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    const auto focus=(viewport[0]==0 && viewport[1]==0 &&
                      viewport[2]>0 && viewport[3]>0)
        ? slinkywinky::audit_game_render_window(
            reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(expectedContext)),
            reinterpret_cast<HDC>(static_cast<std::uintptr_t>(expectedDc)),
            static_cast<unsigned>(viewport[2]),
            static_cast<unsigned>(viewport[3]))
        : slinkywinky::GameWindowFocus::Refused;
    bool pressed=false;
    bool buttons_released=false;
    if(focus==slinkywinky::GameWindowFocus::ValidForeground) {
        pressed=(GetAsyncKeyState(VK_INSERT)&0x8000)!=0;
        buttons_released=
            (GetAsyncKeyState(VK_LBUTTON)&0x8000)==0 &&
            (GetAsyncKeyState(VK_RBUTTON)&0x8000)==0 &&
            (GetAsyncKeyState(VK_MBUTTON)&0x8000)==0 &&
            (GetAsyncKeyState(VK_XBUTTON1)&0x8000)==0 &&
            (GetAsyncKeyState(VK_XBUTTON2)&0x8000)==0;
    }
    // This owner-only classifier admits only after released inputs and three
    // consecutive valid foreground render samples. Any later identity
    // ambiguity or focus loss latches until a new manual session/epoch.
    if(!visibility_hotkey)
        visibility_hotkey=std::make_unique<slinkywinky::ScopedVisibilityHotkey>(
            visibility_hotkey_epoch);
    const bool key_toggle=visibility_hotkey->sample(
        focus,pressed,buttons_released);
    // This remains a visibility-only signal, NOT a modal input consumer.
    // Distinguish real foreground Insert edges from external PID events.
    // R94 still accepts 1 and 3 as visibility toggles; R95 audits origin.
    return key_toggle?3:(event_toggle?1:0);
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeCloseManualVisibility(
    JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(visibility_mutex);
    if(!visibility_owner_ready || !visibility_toggle || !visibility_stop)
        return JNI_FALSE;
    const bool one=CloseHandle(visibility_toggle)!=0;
    const bool two=CloseHandle(visibility_stop)!=0;
    visibility_toggle=nullptr;
    visibility_stop=nullptr;
    visibility_owner_ready=false;
    visibility_hotkey.reset();
    return (one && two)?JNI_TRUE:JNI_FALSE;
}

/**
 * R91/R92/R93 explicitly opt in to bounded GL1.1 overlay drawing on
 * the source-admitted original renderer thread after stable WGL samples.
 *
 * No WGL context switching, framebuffer clear, input, networking or game
 * settings. A fresh owner-bound host is closed on the same callback; no
 * native renderer state is retained between frames.
 */
static jboolean drawValidatedMenuOverlay(
    jlong expectedContext,jlong expectedDc,jint width,jint height,
    slinkywinky::MenuGL11Mode mode,
    slinkywinky::WglRetainedMenuPreview* retained=nullptr,
    const slinkywinky::ModuleArrayListFeed* module_feed=nullptr,
    slinkywinky::BoundedPaintedRowReceipt* painted_rows=nullptr,
    const slinkywinky::MenuNativeReadOnlySprintPaint* readonly_sprint=nullptr) {
    if(readonly_sprint && (!painted_rows ||
       readonly_sprint->source_sequence==0 ||
       readonly_sprint->world_generation==0 ||
       readonly_sprint->catalog_index!=25u ||
       readonly_sprint->requested_enabled ||
       readonly_sprint->active_in_world))
        return JNI_FALSE;
    if(painted_rows) {
        *painted_rows=slinkywinky::BoundedPaintedRowReceipt{};
        if(retained || mode!=slinkywinky::MenuGL11Mode::BoundedOverlay)
            return JNI_FALSE;
    }
    if(expectedContext==0 || expectedDc==0 ||
       width<320 || width>8192 || height<240 || height>8192)
        return JNI_FALSE;
    const HGLRC context=reinterpret_cast<HGLRC>(
        static_cast<std::uintptr_t>(expectedContext));
    const HDC dc=reinterpret_cast<HDC>(
        static_cast<std::uintptr_t>(expectedDc));
    if(wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc)
        return JNI_FALSE;
    GLint viewportBefore[4]{},viewportAfter[4]{};
    GLint modeBefore=0,modeAfter=0;
    GLint attribBefore=0,attribAfter=0,clientBefore=0,clientAfter=0;
    GLfloat colorBefore[4]{},colorAfter[4]{};
    glGetIntegerv(GL_VIEWPORT,viewportBefore);
    if(viewportBefore[0]!=0 || viewportBefore[1]!=0 ||
       viewportBefore[2]!=width || viewportBefore[3]!=height)
        return JNI_FALSE;
    glGetIntegerv(GL_MATRIX_MODE,&modeBefore);
    glGetIntegerv(GL_ATTRIB_STACK_DEPTH,&attribBefore);
    glGetIntegerv(GL_CLIENT_ATTRIB_STACK_DEPTH,&clientBefore);
    glGetFloatv(GL_CURRENT_COLOR,colorBefore);
    bool drawn=false,closed=true;
    if(retained) {
        if(mode!=slinkywinky::MenuGL11Mode::CompactOverlay)
            return JNI_FALSE;
        drawn=retained->draw(context,dc,static_cast<unsigned>(width),
                             static_cast<unsigned>(height));
        // R209: only admitted authoritative runtime-state publications can
        // create ArrayList rows. No published snapshot -> no synthetic HUD.
        if(drawn && module_feed && module_feed->latest()) {
            slinkywinky::WglMenuOverlayHost hud_host;
            if(!hud_host.open(context,dc,static_cast<unsigned>(width),
                              static_cast<unsigned>(height)))return JNI_FALSE;
            const bool painted=hud_host.draw_active_modules(*module_feed);
            const bool released=hud_host.close();
            drawn=painted && released;
        }
        // The retained model is long-lived, but each frame's WGL host is
        // opened and closed on the original render owner inside draw().
    } else {
        slinkywinky::WglMenuOverlayHost host;
        slinkywinky::MenuState menu;
        slinkywinky::MenuProfileBridge profile(menu);
        // R515 only: local read-only Move page scrolls to the genuine
        // Sprint descriptor at index 25. This changes neither original
        // game state nor any live MenuState/GUI inputs.
        if(readonly_sprint &&
           (!menu.select(slinkywinky::MenuTab::Move) ||
            !menu.scroll_by(2)))
            return JNI_FALSE;
        if(!host.open(context,dc,static_cast<unsigned>(width),
                      static_cast<unsigned>(height)))
            return JNI_FALSE;
        drawn=readonly_sprint?
            host.draw_bounded_readonly_sprint_rows(
                menu,&profile,*readonly_sprint,*painted_rows):
            (painted_rows?
                host.draw_bounded_preview_rows(menu,&profile,*painted_rows):
                host.draw(menu,&profile,mode));
        closed=host.close();
    }
    glGetIntegerv(GL_VIEWPORT,viewportAfter);
    glGetIntegerv(GL_MATRIX_MODE,&modeAfter);
    glGetIntegerv(GL_ATTRIB_STACK_DEPTH,&attribAfter);
    glGetIntegerv(GL_CLIENT_ATTRIB_STACK_DEPTH,&clientAfter);
    glGetFloatv(GL_CURRENT_COLOR,colorAfter);
    if(!drawn || !closed || modeBefore!=modeAfter ||
       attribBefore!=attribAfter || clientBefore!=clientAfter ||
       wglGetCurrentContext()!=context || wglGetCurrentDC()!=dc)
        return JNI_FALSE;
    for(int i=0;i<4;i++)
        if(viewportBefore[i]!=viewportAfter[i] ||
           std::fabs(colorBefore[i]-colorAfter[i])>0.00001f)
            return JNI_FALSE;
    return JNI_TRUE;
}
// R101: read-only original game-window identity evidence. Status:
// -1 = denied identity/owner/context; 0 = exact identity but background;
//  1 = exact identity, currently foreground. Never sets focus or input.
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeAuditRenderWindow(
    JNIEnv*,jclass,jlong expectedContext,jlong expectedDc,jint width,jint height) {
    if(!expectedContext || !expectedDc || width<=0 || height<=0)
        return -1;
    const auto result=slinkywinky::audit_game_render_window(
        reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(expectedContext)),
        reinterpret_cast<HDC>(static_cast<std::uintptr_t>(expectedDc)),
        static_cast<unsigned>(width),static_cast<unsigned>(height));
    return static_cast<jint>(result);
}
// R172: exact original renderer's HWND + WGL + foreground read-only
// pointer sample. This is NOT a click delivery or a gameplay input owner.
// Do not log position, intercept buttons, or invoke retained->pointer().
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeObservePhysicalPointer(
    JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env || context==0 || dc==0 || width<320 || height<240 ||
       width>8192 || height>8192)return nullptr;
    const auto sample=slinkywinky::audit_original_render_pointer(
        reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(context)),
        reinterpret_cast<HDC>(static_cast<std::uintptr_t>(dc)),
        static_cast<unsigned>(width),static_cast<unsigned>(height));
    if(!sample)return nullptr;
    const jint receipt[4]={
        static_cast<jint>(sample->client_x),
        static_cast<jint>(sample->client_y),
        sample->inside_client?1:0,
        static_cast<jint>(sample->button_down_mask)};
    jintArray result=env->NewIntArray(4);
    if(result)env->SetIntArrayRegion(result,0,4,receipt);
    return result;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDrawReadOnlyOverlay(
    JNIEnv*,jclass,jlong context,jlong dc,jint width,jint height) {
    return drawValidatedMenuOverlay(context,dc,width,height,
        slinkywinky::MenuGL11Mode::BoundedOverlay);
}
// R511: exact same GL11 renderer + post-paint WGL/GL-state checks as R91.
// A single native call returns read-only bounds from the SAME painted
// frame. NO input is read here; NO command or gameplay setting can change.
// Wire: [version=1,count,tab,fbW,fbH, (catalog,left,top,right,bottom)*8].
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDrawBoundedRowReceipt(
    JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env)return nullptr;
    slinkywinky::BoundedPaintedRowReceipt rows{};
    if(drawValidatedMenuOverlay(
         context,dc,width,height,
         slinkywinky::MenuGL11Mode::BoundedOverlay,
         nullptr,nullptr,&rows)!=JNI_TRUE ||
       rows.count==0u || rows.count>8u ||
       rows.viewport_width!=width || rows.viewport_height!=height ||
       rows.tab<0 || rows.tab>4)
        return nullptr;
    std::array<jint,45> values{};
    values[0]=1;
    values[1]=static_cast<jint>(rows.count);
    values[2]=static_cast<jint>(rows.tab);
    values[3]=width;
    values[4]=height;
    for(unsigned i=0;i<rows.count;++i) {
        const auto& row=rows.rows[i];
        const std::size_t offset=5u+5u*i;
        values[offset]=row.catalog_index;
        values[offset+1]=row.left;
        values[offset+2]=row.top;
        values[offset+3]=row.right;
        values[offset+4]=row.bottom;
    }
    jintArray result=env->NewIntArray(
        static_cast<jsize>(values.size()));
    if(result)env->SetIntArrayRegion(
        result,0,static_cast<jsize>(values.size()),values.data());
    return result;
}
// R512: source-certified preview switch rectangles from the identical
// already GL11-painted original bounded frame. This wire has NO native
// module-owner state. Provenance value 1 means preview-only; a value
// of 2 MUST NEVER occur in this endpoint.
// Wire: [v=2,count,tab,fbW,fbH,8*(catalog,L,T,R,B),
//        8*(switchL,switchT,switchR,switchB,previewOrigin)] = 85 ints.
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDrawBoundedToggleReceipt(
    JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env)return nullptr;
    slinkywinky::BoundedPaintedRowReceipt rows{};
    if(drawValidatedMenuOverlay(
         context,dc,width,height,
         slinkywinky::MenuGL11Mode::BoundedOverlay,
         nullptr,nullptr,&rows)!=JNI_TRUE ||
       rows.count==0u || rows.count>8u ||
       rows.viewport_width!=width || rows.viewport_height!=height ||
       rows.tab<0 || rows.tab>4)
        return nullptr;
    std::array<jint,85> values{};
    values[0]=2;values[1]=static_cast<jint>(rows.count);
    values[2]=rows.tab;values[3]=width;values[4]=height;
    for(unsigned i=0;i<rows.count;++i) {
        const auto& row=rows.rows[i];
        const auto& sw=rows.switches[i];
        const std::size_t rowAt=5u+5u*i;
        const std::size_t swAt=45u+5u*i;
        values[rowAt]=row.catalog_index;
        values[rowAt+1]=row.left;values[rowAt+2]=row.top;
        values[rowAt+3]=row.right;values[rowAt+4]=row.bottom;
        if(sw.origin!=0 && sw.origin!=1)return nullptr;
        values[swAt]=sw.left;values[swAt+1]=sw.top;
        values[swAt+2]=sw.right;values[swAt+3]=sw.bottom;
        values[swAt+4]=sw.origin;
    }
    jintArray result=env->NewIntArray(
        static_cast<jsize>(values.size()));
    if(result)env->SetIntArrayRegion(
        result,0,static_cast<jsize>(values.size()),values.data());
    return result;
}

// R514: a GL11 frame with a *separate* genuine native-disabled Sprint
// owner observation from the SAME opaque original-game observation
// session. NO GUI preview can manufacture this receipt. Its switch
// geometry remains preview-only: metadata is not activation permission.
//
// Owner tail (8 longs) is sourceTick, worldGeneration, worldReady,
// sprintKnown, observedSprinting, requested=0, active=0, GUI=present.
// The owning C++ observation registry is sampled before and after
// GL drawing, with no lock held across OpenGL or Java allocation.
static std::optional<std::array<jlong,8>> r514_read_disabled_owner(
        jlong handle,jlong expectedTick,jlong expectedGeneration) {
    if(handle<=0 || expectedTick<=0 || expectedGeneration<=0)
        return std::nullopt;
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end())return std::nullopt;
    const auto observed=found->second->original_sprint.snapshot();
    const auto nativeOwner=found->second->disabled_sprint_owner.snapshot();
    if(!observed || !nativeOwner ||
       observed->source_tick!=static_cast<std::uint64_t>(expectedTick) ||
       observed->world_generation!=static_cast<std::uint64_t>(expectedGeneration) ||
       nativeOwner->source_tick!=observed->source_tick ||
       nativeOwner->generation!=observed->world_generation ||
       nativeOwner->world_ready!=observed->world_ready ||
       nativeOwner->sprint_known!=observed->sprint_known ||
       nativeOwner->observed_sprinting!=observed->observed_sprinting ||
       !nativeOwner->world_ready || !nativeOwner->source_tick ||
       nativeOwner->requested_enabled || nativeOwner->active_in_world ||
       nativeOwner->original_gui_state!=1)
        return std::nullopt;
    return std::array<jlong,8>{{
        expectedTick,expectedGeneration,1,
        nativeOwner->sprint_known?1L:0L,
        nativeOwner->observed_sprinting?1L:0L,
        0,0,1
    }};
}

// R514 JNI wire: 93 longs: first 85 R512 geometry (v3),
// followed by the exact read-only, game-source-authenticated owner state.
// The original R511/R512 entry points and ABI remain unchanged.
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDrawBoundedNativeOwnerReceipt(
    JNIEnv* env,jclass,jlong handle,jlong expectedTick,jlong expectedGeneration,
    jlong context,jlong dc,jint width,jint height) {
    if(!env)return nullptr;
    const auto before=r514_read_disabled_owner(
        handle,expectedTick,expectedGeneration);
    if(!before)return nullptr;
    slinkywinky::BoundedPaintedRowReceipt rows{};
    if(drawValidatedMenuOverlay(
         context,dc,width,height,
         slinkywinky::MenuGL11Mode::BoundedOverlay,
         nullptr,nullptr,&rows)!=JNI_TRUE ||
       rows.count==0u || rows.count>8u ||
       rows.viewport_width!=width || rows.viewport_height!=height ||
       rows.tab<0 || rows.tab>4)
        return nullptr;
    const auto after=r514_read_disabled_owner(
        handle,expectedTick,expectedGeneration);
    if(!after || *after!=*before)return nullptr;

    std::array<jlong,93> values{};
    values[0]=3;values[1]=static_cast<jlong>(rows.count);
    values[2]=rows.tab;values[3]=width;values[4]=height;
    for(unsigned i=0;i<rows.count;++i) {
        const auto& row=rows.rows[i];
        const auto& sw=rows.switches[i];
        const std::size_t rowAt=5u+5u*i;
        const std::size_t swAt=45u+5u*i;
        values[rowAt]=row.catalog_index;
        values[rowAt+1]=row.left;values[rowAt+2]=row.top;
        values[rowAt+3]=row.right;values[rowAt+4]=row.bottom;
        if(sw.origin!=0 && sw.origin!=1)return nullptr;
        values[swAt]=sw.left;values[swAt+1]=sw.top;
        values[swAt+2]=sw.right;values[swAt+3]=sw.bottom;
        values[swAt+4]=sw.origin; // R512 local preview only.
    }
    for(std::size_t i=0;i<before->size();++i)
        values[85u+i]=(*before)[i];
    jlongArray result=env->NewLongArray(
        static_cast<jsize>(values.size()));
    if(result)env->SetLongArrayRegion(
        result,0,static_cast<jsize>(values.size()),values.data());
    return result;
}

// R515: version-4 single native GL11 draw receipt. This endpoint
// paints the actual DISABLED native Sprint state on the real Sprint row
// of the read-only Move tab, not on synthetic GUI-owned module flags.
// Wire: 96 longs: [v4, R511 eight row slots, R512 eight preview switches,
// R514 genuine owner 8-long tail, source row 25, tick, generation].
// All three predecessor JNI receipt methods are left unchanged.
static jlongArray r516_draw_sprint_row(
    JNIEnv* env,jlong handle,jlong expectedTick,jlong expectedGeneration,
    jlong context,jlong dc,jint width,jint height,
    jlong exactDrawFrameSequence) {
    if(!env || exactDrawFrameSequence<0)return nullptr;
    const auto before=r514_read_disabled_owner(
        handle,expectedTick,expectedGeneration);
    if(!before || (*before)[5]!=0 || (*before)[6]!=0)return nullptr;
    const slinkywinky::MenuNativeReadOnlySprintPaint source{
        static_cast<std::uint64_t>(expectedTick),
        static_cast<std::uint64_t>(expectedGeneration),
        25u,false,false
    };
    slinkywinky::BoundedPaintedRowReceipt rows{};
    if(drawValidatedMenuOverlay(
         context,dc,width,height,
         slinkywinky::MenuGL11Mode::BoundedOverlay,
         nullptr,nullptr,&rows,&source)!=JNI_TRUE ||
       rows.count==0u || rows.count>8u ||
       rows.tab!=static_cast<int>(slinkywinky::MenuTab::Move) ||
       rows.viewport_width!=width || rows.viewport_height!=height)
        return nullptr;
    const auto after=r514_read_disabled_owner(
        handle,expectedTick,expectedGeneration);
    if(!after || *after!=*before)return nullptr;
    unsigned match=0;
    for(unsigned i=0;i<rows.count;++i)
        if(rows.rows[i].catalog_index==25 &&
           rows.switches[i].origin==1)++match;
    if(match!=1u)return nullptr;

    // R516: only a purpose-built original input-intent painter may
    // publish this actual native drawn rectangle to the SAME opaque
    // observation session. No Java-provided geometry can enter it.
    if(exactDrawFrameSequence>0) {
        const slinkywinky::BoundedPaintedPreviewSwitch* switchBox=nullptr;
        for(unsigned i=0;i<rows.count;++i)
            if(rows.rows[i].catalog_index==25)
                switchBox=&rows.switches[i];
        if(!switchBox || switchBox->origin!=1)return nullptr;
        std::lock_guard<std::mutex> guard(observationMutex);
        const auto found=observationContexts.find(handle);
        if(found==observationContexts.end())return nullptr;
        const auto observed=found->second->original_sprint.snapshot();
        const auto current=found->second->disabled_sprint_owner.snapshot();
        if(!observed || !current ||
           observed->source_tick!=static_cast<std::uint64_t>(expectedTick) ||
           observed->world_generation!=static_cast<std::uint64_t>(expectedGeneration) ||
           current->source_tick!=observed->source_tick ||
           current->generation!=observed->world_generation ||
           current->requested_enabled || current->active_in_world ||
           current->original_gui_state!=1 ||
           !found->second->sprint_input_lease.publish({
               static_cast<std::uint64_t>(expectedTick),
               static_cast<std::uint64_t>(expectedGeneration),
               static_cast<std::uint64_t>(exactDrawFrameSequence),
               width,height,switchBox->left,switchBox->top,
               switchBox->right,switchBox->bottom,25,1}))
            return nullptr;
    }

    std::array<jlong,96> values{};
    values[0]=4;values[1]=static_cast<jlong>(rows.count);
    values[2]=rows.tab;values[3]=width;values[4]=height;
    for(unsigned i=0;i<rows.count;++i) {
        const auto& row=rows.rows[i];
        const auto& sw=rows.switches[i];
        const std::size_t k=5u+5u*i;
        const std::size_t t=45u+5u*i;
        values[k]=row.catalog_index;
        values[k+1]=row.left;values[k+2]=row.top;
        values[k+3]=row.right;values[k+4]=row.bottom;
        if(sw.origin!=0 && sw.origin!=1)return nullptr;
        values[t]=sw.left;values[t+1]=sw.top;
        values[t+2]=sw.right;values[t+3]=sw.bottom;
        values[t+4]=sw.origin; // Native action authority = NONE.
    }
    for(std::size_t i=0;i<before->size();++i)
        values[85u+i]=(*before)[i];
    values[93]=25;values[94]=expectedTick;
    values[95]=expectedGeneration;
    jlongArray out=env->NewLongArray(
        static_cast<jsize>(values.size()));
    if(out)env->SetLongArrayRegion(out,0,
        static_cast<jsize>(values.size()),values.data());
    return out;
}

// R515 ABI preserved. R516 adds a separate explicit opt-in endpoint
// that captures the actual source frame sequence for ONE future intent.
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDrawBoundedSprintOwnerRow(
    JNIEnv* env,jclass,jlong handle,jlong tick,jlong generation,
    jlong context,jlong dc,jint width,jint height) {
    return r516_draw_sprint_row(env,handle,tick,generation,
                               context,dc,width,height,0);
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDrawSprintIntentFrame(
    JNIEnv* env,jclass,jlong handle,jlong tick,jlong generation,
    jlong drawFrameSequence,jlong context,jlong dc,jint width,jint height) {
    if(drawFrameSequence<=0)return nullptr;
    return r516_draw_sprint_row(env,handle,tick,generation,
                               context,dc,width,height,drawFrameSequence);
}

// R516: source owner tick consumes ONE original GUI callback candidate
// against the switch rectangle that the native GL11 host actually drew.
// This endpoint creates an INTENT RECEIPT only. Neither manager changes,
// module requests, GUI input suppression nor gameplay writes occur.
static jlongArray r517_consume_sprint_intent(
    JNIEnv* env,jlong handle,jlong observedTick,
    jlong generation,jlong candidateId,jlong drawFrameSequence,
    jint button,jint downX,jint downY,jint upX,jint upY,
    bool stage_request) {
    if(!env || handle<=0 || observedTick<=0 || generation<=0 ||
       candidateId<=0 || drawFrameSequence<=0)return nullptr;
    std::optional<slinkywinky::OriginalSprintInputIntent> intent;
    {
        std::lock_guard<std::mutex> guard(observationMutex);
        const auto found=observationContexts.find(handle);
        if(found==observationContexts.end())return nullptr;
        const auto source=found->second->original_sprint.snapshot();
        const auto nativeOwner=found->second->disabled_sprint_owner.snapshot();
        if(!source || !nativeOwner ||
           source->source_tick!=static_cast<std::uint64_t>(observedTick) ||
           source->world_generation!=static_cast<std::uint64_t>(generation) ||
           nativeOwner->source_tick!=source->source_tick ||
           nativeOwner->generation!=source->world_generation ||
           !nativeOwner->world_ready || nativeOwner->original_gui_state!=1 ||
           nativeOwner->requested_enabled || nativeOwner->active_in_world) {
            found->second->sprint_input_lease.revoke();
            return nullptr;
        }
        intent=found->second->sprint_input_lease.consume(
            static_cast<std::uint64_t>(candidateId),
            static_cast<std::uint64_t>(drawFrameSequence),
            static_cast<std::uint64_t>(observedTick),
            static_cast<std::uint64_t>(generation),
            button,downX,downY,upX,upY);
        if(stage_request && (!intent ||
           !found->second->sprint_request_gate.offer(
               *intent,*nativeOwner)))
            return nullptr;
    }
    if(!intent || intent->native_module_request ||
       intent->native_module_ack ||
       intent->candidate_id>static_cast<std::uint64_t>(
           std::numeric_limits<jlong>::max()))
        return nullptr;
    const jlong values[9]={
        1,static_cast<jlong>(intent->candidate_id),
        static_cast<jlong>(intent->painted_tick),
        static_cast<jlong>(intent->observed_tick),
        static_cast<jlong>(intent->world_generation),
        static_cast<jlong>(intent->frame_sequence),
        25,0,0
    };
    jlongArray out=env->NewLongArray(9);
    if(out)env->SetLongArrayRegion(out,0,9,values);
    return out;
}

// ABI retained for R516 and existing read-only mouse intent consumers.
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeConsumeSprintIntent(
    JNIEnv* env,jclass,jlong handle,jlong tick,jlong generation,
    jlong id,jlong frame,jint button,jint x0,jint y0,jint x1,jint y1) {
    return r517_consume_sprint_intent(
        env,handle,tick,generation,id,frame,button,x0,y0,x1,y1,false);
}

// R517: only this separately consented endpoint submits the R516
// original source-authenticated intent to the SAME actual C++ game owner
// request gate. The source actual Sprint selection is NOT changed.
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeConsumeSprintIntentForOwnerReview(
    JNIEnv* env,jclass,jlong handle,jlong tick,jlong generation,
    jlong id,jlong frame,jint button,jint x0,jint y0,jint x1,jint y1) {
    return r517_consume_sprint_intent(
        env,handle,tick,generation,id,frame,button,x0,y0,x1,y1,true);
}

// The authentic original Sprint module owner performs a source-matched
// review; with no authenticated movement/key/item-use input it explicitly
// DENIES the enable request, never returns an activation ACK.
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReviewSprintOwnerRequest(
    JNIEnv* env,jclass,jlong handle,jlong candidateId,
    jlong expectedTick,jlong expectedGeneration) {
    if(!env || handle<=0 || candidateId<=0 ||
       expectedTick<=0 || expectedGeneration<=0)return nullptr;
    std::optional<slinkywinky::OriginalSprintRequestReview> review;
    {
        std::lock_guard<std::mutex> guard(observationMutex);
        const auto found=observationContexts.find(handle);
        if(found==observationContexts.end())return nullptr;
        const auto source=found->second->original_sprint.snapshot();
        const auto actual=found->second->disabled_sprint_owner.snapshot();
        if(!source || !actual ||
           source->source_tick!=static_cast<std::uint64_t>(expectedTick) ||
           source->world_generation!=static_cast<std::uint64_t>(expectedGeneration) ||
           actual->source_tick!=source->source_tick ||
           actual->generation!=source->world_generation ||
           actual->requested_enabled || actual->active_in_world) {
            found->second->sprint_request_gate.retire();
            return nullptr;
        }
        review=found->second->sprint_request_gate.review_on_real_owner(
            found->second->disabled_sprint_owner,
            static_cast<std::uint64_t>(candidateId),*actual);
    }
    if(!review || review->request_id==0 ||
       review->request_id>static_cast<std::uint64_t>(
           std::numeric_limits<jlong>::max()) ||
       review->dispatched_to_live_controller || review->acknowledged ||
       review->active_in_world || !review->denied_missing_authenticated_inputs)
        return nullptr;
    const jlong values[11]={
        1,static_cast<jlong>(review->request_id),
        static_cast<jlong>(review->candidate_id),
        static_cast<jlong>(review->source_tick),
        static_cast<jlong>(review->world_generation),
        25,1,0,0,0,1
    };
    jlongArray out=env->NewLongArray(11);
    if(out)env->SetLongArrayRegion(out,0,11,values);
    return out;
}


/**
 * R521: Java's already source-admitted original owner tick submits the
 * movement/key/item-use primitives. Native independently matches these
 * coordinates to its current ORIGINAL observation and disabled Sprint
 * manager. This is data-only; JNI does NOT itself attest Java field
 * provenance or grant module/gameplay authority.
 */
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeStoreOriginalSprintSourceTriple(
    JNIEnv*,jclass,jlong handle,jlong tick,jlong generation,
    jfloat forward,jfloat strafe,jboolean sprintPressed,
    jboolean usingItem) {
    if(handle<=0 || tick<=0 || generation<=0 ||
       (sprintPressed!=JNI_TRUE && sprintPressed!=JNI_FALSE) ||
       (usingItem!=JNI_TRUE && usingItem!=JNI_FALSE) ||
       !std::isfinite(forward) || !std::isfinite(strafe))
        return 0;
    std::lock_guard<std::mutex> guard(observationMutex);
    const auto found=observationContexts.find(handle);
    if(found==observationContexts.end())return 0;
    auto& session=*found->second;
    const auto source=session.original_sprint.snapshot();
    const auto owner=session.disabled_sprint_owner.snapshot();
    if(!source || !owner ||
       source->source_tick!=static_cast<std::uint64_t>(tick) ||
       source->world_generation!=static_cast<std::uint64_t>(generation) ||
       !source->world_ready || !source->sprint_known ||
       owner->source_tick!=source->source_tick ||
       owner->generation!=source->world_generation ||
       !session.disabled_sprint_owner.deny_unverified_sprint_enable(
           static_cast<std::uint64_t>(tick),
           static_cast<std::uint64_t>(generation)))
        return 0;
    return session.sprint_input_sources.record(
        *owner,static_cast<std::uint64_t>(tick),
        static_cast<std::uint64_t>(generation),
        forward,strafe,sprintPressed==JNI_TRUE,usingItem==JNI_TRUE)?1:0;
}

/** R521: INDEPENDENT readback of current native read-only sample.
 * The 12-long result is a SOURCE receipt, never gameplay/action ACK:
 * [admitted,tick,worldGen,forwardFloatRawBits,strafeFloatRawBits,
 *  sprintKeyPressed,usingItem,movementKnown,sprintKeyKnown,itemUseKnown,
 *  physicalInputOwned,gameplayPermissionOrModuleActivated].
 * The last TWO permissions are always 0.
 */
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReadOriginalSprintSourceTriple(
    JNIEnv* env,jclass,jlong handle,jlong tick,jlong generation) {
    if(!env || handle<=0 || tick<=0 || generation<=0)return nullptr;
    std::optional<slinkywinky::OriginalSprintReadOnlyInputs> sample;
    {
        std::lock_guard<std::mutex> guard(observationMutex);
        const auto found=observationContexts.find(handle);
        if(found==observationContexts.end())return nullptr;
        const auto source=found->second->original_sprint.snapshot();
        const auto owner=found->second->disabled_sprint_owner.snapshot();
        if(!source || !owner ||
           source->source_tick!=static_cast<std::uint64_t>(tick) ||
           source->world_generation!=static_cast<std::uint64_t>(generation) ||
           !source->world_ready || !source->sprint_known ||
           owner->source_tick!=source->source_tick ||
           owner->generation!=source->world_generation)
            return nullptr;
        sample=found->second->sprint_input_sources.snapshot(*owner);
    }
    if(!sample || sample->source_tick!=static_cast<std::uint64_t>(tick) ||
       sample->world_generation!=static_cast<std::uint64_t>(generation) ||
       !sample->movement_known || !sample->sprint_key_known ||
       !sample->item_use_known || sample->physical_input_owned ||
       sample->gameplay_permission || sample->module_activated)
        return nullptr;
    std::uint32_t forwardBits=0,strafeBits=0;
    static_assert(sizeof(float)==sizeof(std::uint32_t),"float raw bits");
    std::memcpy(&forwardBits,&sample->forward,sizeof(float));
    std::memcpy(&strafeBits,&sample->strafe,sizeof(float));
    const jlong values[12]={
        1,static_cast<jlong>(sample->source_tick),
        static_cast<jlong>(sample->world_generation),
        static_cast<jlong>(forwardBits),
        static_cast<jlong>(strafeBits),
        sample->sprint_key_pressed?1L:0L,
        sample->using_item?1L:0L,
        1,1,1,0,0
    };
    jlongArray out=env->NewLongArray(12);
    if(out)env->SetLongArrayRegion(out,0,12,values);
    return out;
}


/** R523: same-owner R522 source-matched Sprint request DENIAL.
 * No game input, packet, native module activation or gameplay ACK.
 * [accepted,requestId,candidate,tick,generation,catalog,enable,
 *  forwardRawBits,strafeRawBits,keyPressed,usingItem,sourceMatched,
 *  physicalOwned,gameplayPermission,dispatched,acknowledged,active,denied].
 */
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReviewSprintSourceMatchedDenial(
    JNIEnv* env,jclass,jlong handle,jlong candidateId,
    jlong expectedTick,jlong expectedGeneration) {
    if(!env || handle<=0 || candidateId<=0 ||
       expectedTick<=0 || expectedGeneration<=0)return nullptr;
    std::optional<slinkywinky::OriginalSprintSourceControlDenial> result;
    {
        std::lock_guard<std::mutex> guard(observationMutex);
        const auto found=observationContexts.find(handle);
        if(found==observationContexts.end())return nullptr;
        auto& session=*found->second;
        const auto source=session.original_sprint.snapshot();
        const auto owner=session.disabled_sprint_owner.snapshot();
        if(!source || !owner ||
           source->source_tick!=static_cast<std::uint64_t>(expectedTick) ||
           source->world_generation!=static_cast<std::uint64_t>(expectedGeneration) ||
           owner->source_tick!=source->source_tick ||
           owner->generation!=source->world_generation ||
           !source->world_ready || !source->sprint_known ||
           owner->requested_enabled || owner->active_in_world) {
            session.sprint_request_gate.retire();
            return nullptr;
        }
        result=slinkywinky::OriginalSprintSourceControlJoin::review(
            session.sprint_request_gate,session.disabled_sprint_owner,
            session.sprint_input_sources,
            static_cast<std::uint64_t>(candidateId),
            static_cast<std::uint64_t>(expectedTick),
            static_cast<std::uint64_t>(expectedGeneration));
    }
    if(!result || result->request_id==0 ||
       result->request_id>static_cast<std::uint64_t>(
           std::numeric_limits<jlong>::max()) ||
       !result->source_inputs_matched || result->physical_input_owned ||
       result->gameplay_permission || result->dispatched_to_live_controller ||
       result->acknowledged || result->active_in_world)return nullptr;
    std::uint32_t forwardBits=0,strafeBits=0;
    static_assert(sizeof(float)==sizeof(std::uint32_t),"float raw bits");
    std::memcpy(&forwardBits,&result->forward,sizeof(float));
    std::memcpy(&strafeBits,&result->strafe,sizeof(float));
    const jlong values[18]={
        1,static_cast<jlong>(result->request_id),
        static_cast<jlong>(result->candidate_id),
        static_cast<jlong>(result->source_tick),
        static_cast<jlong>(result->world_generation),
        25,1,static_cast<jlong>(forwardBits),
        static_cast<jlong>(strafeBits),
        result->sprint_key_pressed?1L:0L,
        result->using_item?1L:0L,
        1,0,0,0,0,0,1
    };
    jlongArray out=env->NewLongArray(18);
    if(out)env->SetLongArrayRegion(out,0,18,values);
    return out;
}

// R99 owner-bound opt-in model. These exports are not called by R94/R95.
namespace {
std::mutex retained_preview_mutex;
bool retained_preview_armed=false;
std::unique_ptr<slinkywinky::WglRetainedMenuPreview> retained_preview;
std::unique_ptr<slinkywinky::OriginalPointerEdgeTrace> original_pointer_edges;
std::unique_ptr<slinkywinky::ModuleArrayListFeed> retained_module_feed;
std::array<HANDLE,13> operator_events{}; // 0..8 commands, 9..10 ACK, 11 mutex, 12 poison
bool operator_armed=false;
unsigned operator_commands_processed=0;
void close_operator_events() noexcept {
    for(HANDLE& event:operator_events) {
        if(event)CloseHandle(event);
        event=nullptr;
    }
    operator_commands_processed=0;
}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeArmRetainedPreview(
    JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(retained_preview_armed || retained_preview || operator_armed)return JNI_FALSE;
    retained_preview_armed=true;
    return JNI_TRUE;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDrawRetainedPreview(
    JNIEnv*,jclass,jlong context,jlong dc,jint width,jint height,
    jint originalScreenState) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !context || !dc ||
       originalScreenState<-1 || originalScreenState>1 ||
       width<320 || width>8192 || height<240 || height>8192 ||
       wglGetCurrentContext()!=reinterpret_cast<HGLRC>(
           static_cast<std::uintptr_t>(context)) ||
       wglGetCurrentDC()!=reinterpret_cast<HDC>(
           static_cast<std::uintptr_t>(dc)))
        return JNI_FALSE;
    // Lazy construction: JNI admission runs on the Attach worker, not the
    // original Minecraft WGL render thread. This model MUST be constructed
    // only on the first admitted original-owner draw callback.
    try {
        if(!retained_preview) {
            retained_preview=std::make_unique<slinkywinky::WglRetainedMenuPreview>();
            original_pointer_edges=std::make_unique<
                slinkywinky::OriginalPointerEdgeTrace>();
            retained_module_feed=std::make_unique<slinkywinky::ModuleArrayListFeed>();
        }
        // R175: only the exact admitted original Minecraft foreground
        // HWND/WGL owner can supply an untrusted physical hover hint.
        // Click delivery remains entirely disabled. The *first* frame
        // builds the original menu before any hover can be observed.
        if(retained_preview->active()) {
            const auto gl=reinterpret_cast<HGLRC>(
                static_cast<std::uintptr_t>(context));
            const auto hdc=reinterpret_cast<HDC>(
                static_cast<std::uintptr_t>(dc));
            // Keep the R175/R179 original/passive compatibility mode.
            // A failed foreground pointer admission is NOT itself proof
            // of a Win32 background/focus-loss transition. R182 counts
            // loss/recovery of this admitted foreground state only.
            // R188: bracket the passive physical pointer read with TWO
            // independent, exact original-HWND/WGL focus audits. A mid-read
            // foreground switch or missing cursor is REFUSED; it cannot
            // fabricate a foreground hit or a background/loss transition.
            const auto before=slinkywinky::audit_game_render_window(
                gl,hdc,static_cast<unsigned>(width),
                static_cast<unsigned>(height));
            const auto point=slinkywinky::audit_original_render_pointer(
                gl,hdc,static_cast<unsigned>(width),
                static_cast<unsigned>(height));
            const auto after=slinkywinky::audit_game_render_window(
                gl,hdc,static_cast<unsigned>(width),
                static_cast<unsigned>(height));
            const auto status=slinkywinky::reconcile_original_pointer_focus(
                before,point.has_value(),after);
            const bool foreground=
                status==slinkywinky::GameWindowFocus::ValidForeground;
            if(!retained_preview->observe_hover(
                gl,hdc,static_cast<unsigned>(width),
                static_cast<unsigned>(height),
                point?point->client_x:0,point?point->client_y:0,
                foreground,point &&
                slinkywinky::original_pointer_released_for_hover(*point)))
                return JNI_FALSE;
            // R183/R188: preserve separate HWND/OS tri-state evidence.
            // An invalid identity or audit race is not true background.
            if(!retained_preview->observe_original_window_focus(
                gl,hdc,static_cast<unsigned>(width),
                static_cast<unsigned>(height),
                static_cast<slinkywinky::OriginalWindowFocusState>(
                    static_cast<int>(status)),foreground))
                return JNI_FALSE;
            // R237: this is a real source-admitted original renderer
            // sample, NOT an injected click. Track only the previously
            // GL11-painted Auto Block Range control under the same two
            // independent exact-HWND foreground observations.
            const auto target=retained_preview->source_hover_target(
                gl,hdc,static_cast<unsigned>(width),
                static_cast<unsigned>(height));
            if(!original_pointer_edges ||
               !original_pointer_edges->observe(
                   status,target.has_value(),
                   foreground && point && target &&
                   target->contains(point->client_x,point->client_y),
                   foreground && point?point->button_down_mask:0u,
                   originalScreenState==0))
                return JNI_FALSE;
        }
        return drawValidatedMenuOverlay(context,dc,width,height,
            slinkywinky::MenuGL11Mode::CompactOverlay,retained_preview.get(),
            retained_module_feed.get());
    } catch(...) {
        return JNI_FALSE;
    }
}
// R209: only the admitted original render owner can publish a complete
// copy-only module-manager snapshot. This entry cannot activate modules,
// intercept input, or infer active state from the ClickGUI preview flags.
// Chat 2 owns the authoritative module manager and publication cadence.
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativePublishRetainedModuleArrayList(
    JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height,
    jlong sourceSequence,jlong worldGeneration,jboolean worldReady,
    jobjectArray canonicalNames,jbooleanArray requested,jbooleanArray active) {
    if(!env || !context || !dc || width<320 || width>8192 ||
       height<240 || height>8192)return JNI_FALSE;
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !retained_preview ||
       !retained_preview->active() || !retained_preview->owner_thread() ||
       !retained_module_feed || retained_module_feed->retired())
        return JNI_FALSE;
    const HGLRC gl=reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(context));
    const HDC hdc=reinterpret_cast<HDC>(static_cast<std::uintptr_t>(dc));
    // Bind the publisher to the same original-game WGL context as the
    // retained menu: foreign workers/frames must not submit state.
    if(!retained_preview->source_hover_evidence(
            gl,hdc,static_cast<unsigned>(width),static_cast<unsigned>(height)))
        return JNI_FALSE;
    GLint viewport[4]{};
    glGetIntegerv(GL_VIEWPORT,viewport);
    if(viewport[0]!=0 || viewport[1]!=0 ||
       viewport[2]!=width || viewport[3]!=height)return JNI_FALSE;
    const auto refuse=[&]() noexcept {
        retained_module_feed->retire(); // Never leave stale active rows.
        return JNI_FALSE;
    };
    if(sourceSequence<=0 || worldGeneration<0 || !canonicalNames ||
       !requested || !active ||
       (worldReady!=JNI_TRUE && worldReady!=JNI_FALSE))
        return refuse();
    const jsize count=env->GetArrayLength(canonicalNames);
    if(env->ExceptionCheck() || count<0 || count>66 ||
       env->GetArrayLength(requested)!=count ||
       env->GetArrayLength(active)!=count || env->ExceptionCheck())
        return refuse();
    try {
        std::vector<jboolean> req(static_cast<std::size_t>(count));
        std::vector<jboolean> act(static_cast<std::size_t>(count));
        if(count) {
            env->GetBooleanArrayRegion(requested,0,count,req.data());
            env->GetBooleanArrayRegion(active,0,count,act.data());
            if(env->ExceptionCheck())return refuse();
        }
        slinkywinky::ModuleArrayListSnapshot snapshot;
        snapshot.contract_version=1u;
        snapshot.source_sequence=static_cast<std::uint64_t>(sourceSequence);
        snapshot.world_generation=static_cast<std::uint64_t>(worldGeneration);
        snapshot.world_ready=worldReady==JNI_TRUE;
        snapshot.modules.reserve(static_cast<std::size_t>(count));
        for(jsize i=0;i<count;++i) {
            jstring item=static_cast<jstring>(
                env->GetObjectArrayElement(canonicalNames,i));
            if(env->ExceptionCheck() || !item)return refuse();
            const jsize len=env->GetStringUTFLength(item);
            if(env->ExceptionCheck() || len<1 || len>48) {
                env->DeleteLocalRef(item);
                return refuse();
            }
            const char* chars=env->GetStringUTFChars(item,nullptr);
            if(!chars || env->ExceptionCheck()) {
                env->DeleteLocalRef(item);
                return refuse();
            }
            slinkywinky::ModuleArrayListState row;
            row.canonical_name.assign(chars,static_cast<std::size_t>(len));
            env->ReleaseStringUTFChars(item,chars);
            env->DeleteLocalRef(item);
            row.requested_enabled=req[static_cast<std::size_t>(i)]==JNI_TRUE;
            row.active_in_world=act[static_cast<std::size_t>(i)]==JNI_TRUE;
            row.world_generation=snapshot.world_generation;
            if(req[static_cast<std::size_t>(i)]>1u ||
               act[static_cast<std::size_t>(i)]>1u)return refuse();
            snapshot.modules.push_back(std::move(row));
        }
        return retained_module_feed->publish(snapshot)?JNI_TRUE:JNI_FALSE;
    }catch(...) {return refuse();}
}

// R176: exact original WGL owner counter-only hover evidence. The return
// value cannot be used as a click input token and is never a profile write.
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReadRetainedHoverEvidence(
        JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env || !context || !dc || width<320 || height<240 ||
       width>8192 || height>8192)return nullptr;
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !retained_preview ||
       !retained_preview->active())return nullptr;
    try {
        const auto evidence=retained_preview->hover_evidence(
            reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(context)),
            reinterpret_cast<HDC>(static_cast<std::uintptr_t>(dc)),
            static_cast<unsigned>(width),static_cast<unsigned>(height));
        if(!evidence)return nullptr;
        jint counts[5]={};
        for(std::size_t i=0;i<5u;i++) {
            if((*evidence)[i]>static_cast<std::uint64_t>(
                    std::numeric_limits<jint>::max()))return nullptr;
            counts[i]=static_cast<jint>((*evidence)[i]);
        }
        jintArray result=env->NewIntArray(5);
        if(result)env->SetIntArrayRegion(result,0,5,counts);
        return result;
    }catch(...) {return nullptr;}
}
// R179: exact first-party source slider visibility + hit counters on the
// admitted original WGL render owner. No physical cursor coordinates cross
// JNI; samples never authorize Minecraft click interception or routing.
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReadOriginalSourceTargetEvidence(
        JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env || !context || !dc || width<320 || height<240 ||
       width>8192 || height>8192)return nullptr;
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !retained_preview ||
       !retained_preview->active())return nullptr;
    try {
        const auto evidence=retained_preview->source_hover_evidence(
            reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(context)),
            reinterpret_cast<HDC>(static_cast<std::uintptr_t>(dc)),
            static_cast<unsigned>(width),static_cast<unsigned>(height));
        if(!evidence)return nullptr;
        jint counts[3]={};
        for(std::size_t i=0;i<3u;i++) {
            if((*evidence)[i]>static_cast<std::uint64_t>(
                    std::numeric_limits<jint>::max()))return nullptr;
            counts[i]=static_cast<jint>((*evidence)[i]);
        }
        jintArray result=env->NewIntArray(3);
        if(result)env->SetIntArrayRegion(result,0,3,counts);
        return result;
    }catch(...) {return nullptr;}
}
// R182: focus-loss/reacquisition order on the same original WGL owner.
// Three counters only. No OS cursor position, mouse/keyboard state, hook,
// gameplay action, or claim of exclusive input ownership passes this boundary.
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReadRetainedFocusCycleEvidence(
        JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env || !context || !dc || width<320 || height<240 ||
       width>8192 || height>8192)return nullptr;
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !retained_preview ||
       !retained_preview->active())return nullptr;
    try {
        const auto evidence=retained_preview->focus_cycle_evidence(
            reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(context)),
            reinterpret_cast<HDC>(static_cast<std::uintptr_t>(dc)),
            static_cast<unsigned>(width),static_cast<unsigned>(height));
        if(!evidence)return nullptr;
        jint counts[3]={};
        for(std::size_t i=0;i<3u;i++) {
            if((*evidence)[i]>static_cast<std::uint64_t>(
                    std::numeric_limits<jint>::max()))return nullptr;
            counts[i]=static_cast<jint>((*evidence)[i]);
        }
        jintArray result=env->NewIntArray(3);
        if(result)env->SetIntArrayRegion(result,0,3,counts);
        return result;
    }catch(...) {return nullptr;}
}
// R183: source-pinned original WGL exact Win32 focus trace. Unlike the
// nullable R172 pointer hint, -1 is a REFUSAL, not a background sample.
// Counts are aggregate and strictly inert for original Minecraft input.
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReadExactWindowFocusEvidence(
        JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env || !context || !dc || width<320 || height<240 ||
       width>8192 || height>8192)return nullptr;
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !retained_preview ||
       !retained_preview->active())return nullptr;
    try {
        const auto evidence=retained_preview->original_window_focus_evidence(
            reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(context)),
            reinterpret_cast<HDC>(static_cast<std::uintptr_t>(dc)),
            static_cast<unsigned>(width),static_cast<unsigned>(height));
        if(!evidence)return nullptr;
        jint counts[6]={};
        for(std::size_t i=0;i<6u;i++) {
            if((*evidence)[i]>static_cast<std::uint64_t>(
                    std::numeric_limits<jint>::max()))return nullptr;
            counts[i]=static_cast<jint>((*evidence)[i]);
        }
        jintArray result=env->NewIntArray(6);
        if(result)env->SetIntArrayRegion(result,0,6,counts);
        return result;
    }catch(...) {return nullptr;}
}
// R237: read-only sampled button transitions over the exact already-painted
// original-client Auto Block Range source target. Never event dispatch.
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReadOriginalPointerEdgeEvidence(
        JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env || !context || !dc || width<320 || height<240 ||
       width>8192 || height>8192)return nullptr;
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !retained_preview ||
       !original_pointer_edges || !retained_preview->active())
        return nullptr;
    try {
        const auto hover=retained_preview->hover_evidence(
            reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(context)),
            reinterpret_cast<HDC>(static_cast<std::uintptr_t>(dc)),
            static_cast<unsigned>(width),static_cast<unsigned>(height));
        if(!hover)return nullptr;
        const auto counts=original_pointer_edges->counts();
        if(counts[0]!=(*hover)[1] || counts[1]>(*hover)[2] ||
           counts[3]+counts[4]>counts[2])return nullptr;
        jint data[5]{};
        for(std::size_t i=0u;i<5u;++i) {
            if(counts[i]>static_cast<std::uint64_t>(
                    std::numeric_limits<jint>::max()))return nullptr;
            data[i]=static_cast<jint>(counts[i]);
        }
        jintArray result=env->NewIntArray(5);
        if(result)env->SetIntArrayRegion(result,0,5,data);
        return result;
    }catch(...) {return nullptr;}
}
// R158: read-only JNI transfer of the exact profile held by the original
// render-owned retained menu. No movement/attack permission or settings
// mutation. Rejected unless it is this session's WGL context and viewport.
extern "C" JNIEXPORT jstring JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeReadRetainedProfile(
    JNIEnv* env,jclass,jlong context,jlong dc,jint width,jint height) {
    if(!env || context==0 || dc==0 ||
       width<320 || width>8192 || height<240 || height>8192)
        return nullptr;
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !retained_preview ||
       !retained_preview->active())return nullptr;
    try {
        const auto data=retained_preview->profile_snapshot(
            reinterpret_cast<HGLRC>(static_cast<std::uintptr_t>(context)),
            reinterpret_cast<HDC>(static_cast<std::uintptr_t>(dc)),
            static_cast<unsigned>(width),static_cast<unsigned>(height));
        return data?env->NewStringUTF(data->c_str()):nullptr;
    } catch(...) {return nullptr;}
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeRetainedPreviewAction(
    JNIEnv*,jclass,jint action) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || !retained_preview || operator_armed ||
       action<0 || action>7 || !retained_preview->owner_thread())
        return JNI_FALSE;
    try {
        return retained_preview->apply(
            static_cast<slinkywinky::MenuNavAction>(action))?JNI_TRUE:JNI_FALSE;
    } catch(...) {
        return JNI_FALSE;
    }
}
// R100: each action comes from a separate producer using PID + kernel-birth
// named Windows events. Only the source-admitted game render owner polls and
// mutates the local first-party menu. This never sends Minecraft input.
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeOpenOperatorMenu(
    JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(retained_preview_armed || retained_preview || operator_armed)
        return JNI_FALSE;
    std::uint64_t birth=0;
    const auto pid=static_cast<std::uint32_t>(GetCurrentProcessId());
    if(!slinkywinky::menu_operator_process_birth(pid,&birth))return JNI_FALSE;
    try {
        for(int slot=0;slot<=12;slot++) {
            const auto name=slinkywinky::menu_operator_event_name(pid,birth,slot);
            if(name.empty()) {close_operator_events();return JNI_FALSE;}
            // R223: the receiver keeps a non-owned mutex handle alive
            // through cleanup. If a sender dies while holding it, the
            // next sender can reliably receive WAIT_ABANDONED.
            HANDLE event=slot==11?
                CreateMutexW(nullptr,FALSE,name.c_str()):
                CreateEventW(nullptr,slot>=9,FALSE,name.c_str());
            const DWORD status=GetLastError();
            if(!event || status==ERROR_ALREADY_EXISTS) {
                if(event)CloseHandle(event);
                close_operator_events();
                return JNI_FALSE;
            }
            operator_events[static_cast<std::size_t>(slot)]=event;
        }
    } catch(...) {
        close_operator_events();
        return JNI_FALSE;
    }
    operator_armed=true;
    retained_preview_armed=true;
    return JNI_TRUE;
}
extern "C" JNIEXPORT jint JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativePollOperatorMenu(
    JNIEnv*,jclass,jlong expectedContext,jlong expectedDc) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!operator_armed || !retained_preview_armed || !retained_preview ||
       !retained_preview->active() || !retained_preview->owner_thread() ||
       !expectedContext || !expectedDc ||
       wglGetCurrentContext()!=reinterpret_cast<HGLRC>(
           static_cast<std::uintptr_t>(expectedContext)) ||
       wglGetCurrentDC()!=reinterpret_cast<HDC>(
           static_cast<std::uintptr_t>(expectedDc)))
        return -1;
    // R222: a timed-out sender may receive a late response. Abort this
    // original-render session before any later command can be admitted.
    if(!operator_events[12] ||
       WaitForSingleObject(operator_events[12],0)!=WAIT_TIMEOUT)
        return -1;
    if(operator_commands_processed>=16)return -1;
    const DWORD stop=WaitForSingleObject(operator_events[8],0);
    if(stop==WAIT_FAILED)return -1;
    if(stop==WAIT_OBJECT_0) {
        operator_commands_processed++;
        return SetEvent(operator_events[9])?9:-1;
    }
    for(int slot=0;slot<8;slot++) {
        const DWORD status=WaitForSingleObject(operator_events[slot],0);
        if(status==WAIT_FAILED)return -1;
        if(status!=WAIT_OBJECT_0)continue;
        if(WaitForSingleObject(operator_events[12],0)!=WAIT_TIMEOUT)
            return -1;
        operator_commands_processed++;
        bool accepted=false;
        try {
            accepted=retained_preview->apply(
                static_cast<slinkywinky::MenuNavAction>(slot));
        } catch(...) {
            accepted=false;
        }
        if(!SetEvent(operator_events[accepted?9:10]))return -1;
        return accepted?slot+1:slot+10;
    }
    return 0;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeCloseOperatorMenu(
    JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!operator_armed || !retained_preview_armed)return JNI_FALSE;
    // R81 must already have drained all source-pinned WGL callbacks. The
    // persistent model retains no GL host between frames.
    close_operator_events();
    if(retained_module_feed)retained_module_feed->retire();
    retained_module_feed.reset();
    original_pointer_edges.reset();
    retained_preview.reset();
    retained_preview_armed=false;
    operator_armed=false;
    return JNI_TRUE;
}
// Render-thread-only bounded UI evidence; no native pointers exposed.
extern "C" JNIEXPORT jintArray JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeRetainedPreviewSnapshot(
    JNIEnv* env,jclass) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!env || !retained_preview_armed || !retained_preview ||
       !retained_preview->active() || !retained_preview->owner_thread())
        return nullptr;
    const auto focus=retained_preview->focused_row();
    const jint data[6]={
        static_cast<jint>(retained_preview->drawn_frames()),
        static_cast<jint>(retained_preview->tab()),
        static_cast<jint>(focus?*focus:-1),
        static_cast<jint>(retained_preview->accepted_actions()),
        static_cast<jint>(retained_preview->refused_actions()),
        retained_preview->preview_enabled(1)?1:0
    };
    jintArray result=env->NewIntArray(6);
    if(result)env->SetIntArrayRegion(result,0,6,data);
    return result;
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeEndRetainedPreview(
    JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || operator_armed)return JNI_FALSE;
    if(retained_preview) {
        if(!retained_preview->owner_thread() ||
           !retained_preview->close())return JNI_FALSE;
        retained_preview.reset();
    }
    if(retained_module_feed)retained_module_feed->retire();
    retained_module_feed.reset();
    original_pointer_edges.reset();
    retained_preview_armed=false;
    return JNI_TRUE;
}
// R99 only for fail-closed cleanup after the R81 fence has drained every
// original render callback; no WGL resources are held between frames.
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDiscardRetainedPreview(
    JNIEnv*,jclass) {
    std::lock_guard<std::mutex> lock(retained_preview_mutex);
    if(!retained_preview_armed || operator_armed)return JNI_FALSE;
    if(retained_module_feed)retained_module_feed->retire();
    retained_module_feed.reset();
    original_pointer_edges.reset();
    retained_preview.reset();
    retained_preview_armed=false;
    return JNI_TRUE;
}
// R93 only: the same GL ownership and state guards, a 70%-scale panel.
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_RendererWglEvidence_nativeDrawCompactOverlay(
    JNIEnv*,jclass,jlong context,jlong dc,jint width,jint height) {
    return drawValidatedMenuOverlay(context,dc,width,height,
        slinkywinky::MenuGL11Mode::CompactOverlay);
}

#endif
