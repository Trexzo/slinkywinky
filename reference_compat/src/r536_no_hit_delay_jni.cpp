// R536: independent JNI owner for the first-party No Hit Delay source policy.
//
// The native controller ONLY proposes a cooldown decision. It does NOT
// read input from LWJGL, write Minecraft fields, invoke attacks, swing,
// send packets or install any original-game hook.
#include "slinkywinky/no_hit_delay_controller.hpp"
#include <jni.h>
#include <cstdint>
#include <limits>
#include <map>
#include <mutex>
#include <thread>

namespace {
using slinkywinky::reference_compat::NoHitDelayController;
using slinkywinky::reference_compat::NoHitDelayInput;
using slinkywinky::reference_compat::NoHitDelayDecision;

struct NoHitSession {
    std::thread::id owner=std::this_thread::get_id();
    bool requested=false;
    bool active=false;
    std::uint64_t generation=0;
    std::uint64_t last_sequence=0;
    NoHitDelayController policy{};
};
std::mutex g_no_hit_mutex;
std::map<jlong,NoHitSession> g_no_hit_sessions;
jlong g_no_hit_next=1;

void refused(JNIEnv* env,const char* why,const char* type=
        "java/lang/IllegalStateException") {
    jclass cls=env->FindClass(type);
    if(cls)env->ThrowNew(cls,why);
}
bool valid_flag(jint v) noexcept {return v==0 || v==1;}
NoHitSession* admit(JNIEnv* env,jlong id) {
    auto it=g_no_hit_sessions.find(id);
    if(it==g_no_hit_sessions.end() ||
       it->second.owner!=std::this_thread::get_id()) {
        refused(env,"R536 native module owner missing, closed or foreign");
        return nullptr;
    }
    return &it->second;
}
jlongArray deliver(JNIEnv* env,const jlong* receipt,jsize count) {
    jlongArray result=env->NewLongArray(count);
    if(!result)return nullptr;
    env->SetLongArrayRegion(result,0,count,receipt);
    return env->ExceptionCheck()?nullptr:result;
}
} // namespace

extern "C" JNIEXPORT jlong JNICALL
Java_dev_slinkywinky_R536NoHitDelayNative_nativeCreate(
        JNIEnv* env,jclass) {
    std::lock_guard<std::mutex> lock(g_no_hit_mutex);
    if(g_no_hit_next<=0 ||
       g_no_hit_next==std::numeric_limits<jlong>::max()) {
        refused(env,"R536 No Hit Delay native handle exhausted");
        return 0;
    }
    const jlong id=g_no_hit_next++;
    g_no_hit_sessions.emplace(id,NoHitSession{});
    return id;
}

extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_R536NoHitDelayNative_nativeRequest(
        JNIEnv* env,jclass,jlong id,jboolean enabled) {
    std::lock_guard<std::mutex> lock(g_no_hit_mutex);
    NoHitSession* session=admit(env,id);
    if(!session)return JNI_FALSE;
    if(enabled!=JNI_TRUE && enabled!=JNI_FALSE) {
        refused(env,"R536 invalid native module request",
                "java/lang/IllegalArgumentException");
        return JNI_FALSE;
    }
    session->requested=(enabled==JNI_TRUE);
    if(!session->requested)session->active=false;
    return JNI_TRUE;
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_R536NoHitDelayNative_nativeState(
        JNIEnv* env,jclass,jlong id) {
    std::lock_guard<std::mutex> lock(g_no_hit_mutex);
    const NoHitSession* session=admit(env,id);
    if(!session)return nullptr;
    const jlong receipt[4]={
        1,session->requested?1:0,session->active?1:0,
        static_cast<jlong>(session->generation)};
    return deliver(env,receipt,4);
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_R536NoHitDelayNative_nativeEvaluate(
        JNIEnv* env,jclass,jlong id,jlongArray clocks,
        jintArray context) {
    // clocks=[worldGeneration,eventSequence]
    // context=[inGame,realAttackClick,leftClickCounter,mode,
    //          targetPresent,targetTypeOrdinal,usingItem]
    if(!clocks || !context || env->GetArrayLength(clocks)!=2 ||
       env->GetArrayLength(context)!=7) {
        refused(env,"R536 invalid typed event14 context",
                "java/lang/IllegalArgumentException");
        return nullptr;
    }
    jlong clock[2]={};
    jint c[7]={};
    env->GetLongArrayRegion(clocks,0,2,clock);
    env->GetIntArrayRegion(context,0,7,c);
    if(env->ExceptionCheck())return nullptr;
    if(clock[0]<=0 || clock[1]<=0 ||
       !valid_flag(c[0]) || !valid_flag(c[1]) ||
       !valid_flag(c[4]) || !valid_flag(c[6]) ||
       (c[1]==1 && c[0]==0) ||
       c[2]<0 || c[2]>10000 ||
       c[3]<0 || c[3]>1 ||
       c[5]<0 || c[5]>10000 ||
       (c[4]==0 && c[5]!=0)) {
        refused(env,"R536 contradictory source event14 input",
                "java/lang/IllegalArgumentException");
        return nullptr;
    }
    std::lock_guard<std::mutex> lock(g_no_hit_mutex);
    NoHitSession* session=admit(env,id);
    if(!session)return nullptr;
    const auto generation=static_cast<std::uint64_t>(clock[0]);
    const auto sequence=static_cast<std::uint64_t>(clock[1]);
    if(generation<session->generation ||
       (generation==session->generation &&
        sequence<=session->last_sequence)) {
        refused(env,"R536 stale, replayed or foreign native source epoch");
        return nullptr;
    }
    if(generation>session->generation) {
        session->generation=generation;
        session->last_sequence=0;
        session->active=false;
    }
    session->last_sequence=sequence;
    const bool game=c[0]==1;
    const bool click=c[1]==1;
    session->active=session->requested && game;
    const bool admitted=session->active && click;
    NoHitDelayDecision decision{};
    if(admitted) {
        NoHitDelayInput frame{};
        frame.attack_click=true;
        frame.jvm_ready=true;
        frame.left_click_counter=c[2];
        frame.mode=static_cast<unsigned>(c[3]);
        frame.target_present=c[4]==1;
        frame.target_type_ordinal=c[5];
        frame.player_using_item=c[6]==1;
        decision=session->policy.evaluate(frame);
    }
    const jlong receipt[7]={
        1,admitted?1:0,session->requested?1:0,
        session->active?1:0,decision.clear_click_counter?1:0,
        decision.swing_arm?1:0,
        static_cast<jlong>(session->generation)};
    return deliver(env,receipt,7);
}

extern "C" JNIEXPORT void JNICALL
Java_dev_slinkywinky_R536NoHitDelayNative_nativeClose(
        JNIEnv* env,jclass,jlong id) {
    std::lock_guard<std::mutex> lock(g_no_hit_mutex);
    if(!admit(env,id))return;
    g_no_hit_sessions.erase(id);
}


// R1130: original-client READ-ONLY shadow entrypoints. These are ONLY thin
// JNI symbol adapters to the exact existing first-party R536 controller.
// No new policy, input hook, field writer or secondary native manager.
// The original vanilla observer must close the same handle on its game
// thread, and never invokes an original gameplay action from these receipts.
extern "C" JNIEXPORT jlong JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitCreate(
        JNIEnv* env,jclass caller) {
    return Java_dev_slinkywinky_R536NoHitDelayNative_nativeCreate(env,caller);
}
extern "C" JNIEXPORT jboolean JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitRequest(
        JNIEnv* env,jclass caller,jlong handle,jboolean requested) {
    return Java_dev_slinkywinky_R536NoHitDelayNative_nativeRequest(
        env,caller,handle,requested);
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitState(
        JNIEnv* env,jclass caller,jlong handle) {
    return Java_dev_slinkywinky_R536NoHitDelayNative_nativeState(
        env,caller,handle);
}
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitEvaluate(
        JNIEnv* env,jclass caller,jlong handle,
        jlongArray sourceClocks,jintArray context) {
    return Java_dev_slinkywinky_R536NoHitDelayNative_nativeEvaluate(
        env,caller,handle,sourceClocks,context);
}
extern "C" JNIEXPORT void JNICALL
Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitClose(
        JNIEnv* env,jclass caller,jlong handle) {
    Java_dev_slinkywinky_R536NoHitDelayNative_nativeClose(env,caller,handle);
}
