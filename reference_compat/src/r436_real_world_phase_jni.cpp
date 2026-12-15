// R436: CI-only Java8 native phase bridge driven from the real Minecraft
// WorldClient.updateEntities() invocation. Never links or loads original DLL.
// EventReplay has FIRST-PARTY OBSERVER callbacks, no gameplay mutators.
#include <jni.h>
#include "slinkywinky/candidate_world_tick_sequence.hpp"
#include "slinkywinky/native_event18_claim_ledger.hpp"
#include "slinkywinky/reference_event_model.hpp"
#include <cstdint>
#include <memory>
#include <mutex>
#include <thread>
#include <vector>

using namespace slinkywinky::reference_compat;
namespace {
struct PhaseOwner final {
    CandidateWorldTickSequence phases;
    std::vector<unsigned> delivered;
    EventReplay engine;
    NativeEvent18ClaimLedger event18_claims;
    std::uint64_t generation=0,tick=0,completed=0;
    // R439: the E18 callback must belong to a distinct Anti Debuff
    // descriptor, not to the generic R436 phase observer.
    std::size_t anti_debuff_recipient=kCandidateModules;
    std::size_t observed_event18_recipient=kCandidateModules;
    unsigned anti_debuff_event18_deliveries=0;
    // R441: event-18 authorization requires an explicit GUI-owned
    // selection from the existing R390 JNI module owner.
    bool selection_synced=false;
    std::uint64_t selection_tick=0;
    bool foreign_event18=false;
    PhaseOwner(bool initial_enabled,bool source_owner_staged)
      : engine([this](const Delivery& d,bool&) {
        delivered.push_back(d.event);
        if(d.event==18u) {
            ++anti_debuff_event18_deliveries;
            observed_event18_recipient=d.recipient;
            if(d.recipient!=anti_debuff_recipient ||
               phases.phase()!=CandidateWorldTickSequence::Phase::Dispatching ||
               delivered!=std::vector<unsigned>{16u,17u,18u})
                foreign_event18=true;
        }
    }) {
        engine.add(ModuleSpec{"R436-Observed-Phase",0,
            {{16,30},{17,20},{13,0}},true});
        anti_debuff_recipient=engine.add(ModuleSpec{"Anti Debuff",2,
            {{18,0}},initial_enabled});
        // Only a title-screen owner acknowledgement can authorize
        // initial event delivery in R442 mode. Legacy R436 leaves
        // this false; R441 post-update synchronization remains valid.
        selection_synced=source_owner_staged;
    }
    bool dispatch(unsigned event) {
        return engine.dispatch(event) && !foreign_event18;
    }
};
std::mutex mutex_;
std::unique_ptr<PhaseOwner> owner_;

void reject(JNIEnv* env,const char* why) {
    jclass type=env->FindClass("java/lang/IllegalStateException");
    if(type) {env->ThrowNew(type,why);env->DeleteLocalRef(type);}
}
jlongArray array(JNIEnv* env,const std::vector<jlong>& receipt) {
    jlongArray out=env->NewLongArray(static_cast<jsize>(receipt.size()));
    if(!out)return nullptr;
    env->SetLongArrayRegion(out,0,static_cast<jsize>(receipt.size()),
                            receipt.data());
    return out;
}
bool properOwner(JNIEnv* env) {
    if(!owner_ || !owner_->phases.is_owner()) {
        reject(env,"R436 wrong or retired native world owner");
        return false;
    }
    return true;
}
bool validEpoch(JNIEnv* env,jlong generation,jlong tick) {
    if(!properOwner(env))return false;
    if(generation<=0 || tick<=0 ||
       owner_->generation!=static_cast<std::uint64_t>(generation) ||
       owner_->tick!=static_cast<std::uint64_t>(tick)) {
        reject(env,"R436 stale native world generation/tick");
        return false;
    }
    return true;
}
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R435RunTickAgent_nativeBeginWorldUpdate(
    JNIEnv* env,jclass,jlong generation,jlong tick,
    jboolean initial_enabled,jboolean owner_staged) {
    std::lock_guard<std::mutex> guard(mutex_);
    if(generation<=0 || tick<=0) {
        reject(env,"R436 invalid game epoch");
        return nullptr;
    }
    if(!owner_) {
        // R442: native descriptor subscription exists only if the
        // authoritative GUI selection was staged before the first
        // actual Minecraft world update. Legacy R436 uses its original
        // test configuration but does not gain claim authority.
        owner_=std::make_unique<PhaseOwner>(
            initial_enabled==JNI_TRUE,owner_staged==JNI_TRUE);
        if(!owner_->phases.attach_world(static_cast<std::uint64_t>(generation))) {
            reject(env,"R436 cannot attach first world generation");
            owner_.reset();
            return nullptr;
        }
        owner_->generation=static_cast<std::uint64_t>(generation);
    }
    if(!properOwner(env))return nullptr;
    if(owner_->generation!=static_cast<std::uint64_t>(generation) ||
       owner_->tick>=static_cast<std::uint64_t>(tick)) {
        reject(env,"R436 generation or tick reuse");
        return nullptr;
    }
    owner_->tick=static_cast<std::uint64_t>(tick);
    owner_->delivered.clear();
    owner_->anti_debuff_event18_deliveries=0;
    owner_->observed_event18_recipient=kCandidateModules;
    owner_->foreign_event18=false;
    auto& seq=owner_->phases;
    auto dispatch=[](unsigned event){return owner_->dispatch(event);};
    if(!seq.begin_tick(owner_->generation,owner_->tick) ||
       !seq.event16(dispatch) || !seq.event17(dispatch) ||
       !seq.begin_world_update() ||
       owner_->delivered!=std::vector<unsigned>{16u,17u}) {
        seq.abort_tick();
        reject(env,"R436 native pre-world phase failed");
        return nullptr;
    }
    return array(env,{generation,tick,16,17,
                      static_cast<jlong>(owner_->delivered.size())});
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R435RunTickAgent_nativeCompleteWorldUpdate(
    JNIEnv* env,jclass,jlong generation,jlong tick) {
    std::lock_guard<std::mutex> guard(mutex_);
    if(!validEpoch(env,generation,tick))return nullptr;
    auto& seq=owner_->phases;
    auto dispatch=[](unsigned event){return owner_->dispatch(event);};
    // The recovered candidate's is_event_handled(13) branch skips event13
    // when the first-party test observer is already registered for slot 13.
    bool handled13=!owner_->engine.handlers(13).empty();
    if(!seq.complete_world_update() ||
       !seq.event18(dispatch) ||
       !seq.rotation_gate(handled13,dispatch) ||
       !seq.finish_tick()) {
        seq.abort_tick();
        reject(env,"R436 native post-world phase failed");
        return nullptr;
    }
    const auto& receipt=seq.last_receipt();
    // The phase event is dispatched on every world update, but module
    // callbacks only execute while the GUI-owned subscription is enabled.
    // A disabled module must not make the entire game tick invalid.
    const bool active=owner_->engine.enabled(owner_->anti_debuff_recipient);
    std::vector<unsigned> expected={16u,17u};
    if(active)expected.push_back(18u);
    const auto& callbacks=owner_->engine.handlers(18u);
    if(owner_->delivered!=expected ||
       owner_->foreign_event18 ||
       owner_->anti_debuff_event18_deliveries!=(active?1u:0u) ||
       owner_->observed_event18_recipient!=
           (active?owner_->anti_debuff_recipient:kCandidateModules) ||
       callbacks.size()!=(active?1u:0u) ||
       (active && callbacks.front()!=owner_->anti_debuff_recipient) ||
       !receipt.world_update_completed ||
       receipt.event16!=1 || receipt.event17!=1 ||
       receipt.event18!=1 || receipt.event13!=0 ||
       !receipt.event13_skipped_by_gate) {
        reject(env,"R436 native callback receipt mismatch");
        return nullptr;
    }
    ++owner_->completed;
    return array(env,{generation,tick,
        static_cast<jlong>(receipt.event16),
        static_cast<jlong>(receipt.event17),
        static_cast<jlong>(receipt.event18),
        static_cast<jlong>(receipt.event13),
        static_cast<jlong>(receipt.event13_skipped_by_gate?1:0),
        static_cast<jlong>(owner_->delivered.size())});
}


// R441: synchronize the R390 GUI owner's acknowledged module state only
// after a completed native event phase, never during dispatch or from
// another thread. This first-party test bridge does not attest original
// Slinky descriptor ownership.
extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R435RunTickAgent_nativeSyncAntiDebuffEnabled(
    JNIEnv* env,jclass,jlong generation,jlong tick,jboolean enabled) {
    std::lock_guard<std::mutex> guard(mutex_);
    if(!validEpoch(env,generation,tick))return nullptr;
    auto& node=*owner_;
    const bool target=enabled==JNI_TRUE;
    if(node.phases.phase()!=CandidateWorldTickSequence::Phase::Idle ||
       node.completed!=static_cast<std::uint64_t>(tick) ||
       (node.selection_synced && node.selection_tick>=static_cast<std::uint64_t>(tick)) ||
       node.anti_debuff_recipient>=node.engine.module_count()) {
        reject(env,"R441 stale or unpaired native selection admission");
        return nullptr;
    }
    const bool prior=node.engine.enabled(node.anti_debuff_recipient);
    if(prior!=target) {
        if(!node.engine.request(node.anti_debuff_recipient,target) ||
           !node.engine.apply(true,true)) {
            reject(env,"R441 Anti Debuff native subscriber transition denied");
            return nullptr;
        }
    }
    const auto& callbacks=node.engine.handlers(18u);
    if(node.engine.enabled(node.anti_debuff_recipient)!=target ||
       callbacks.size()!=(target?1u:0u) ||
       (target && callbacks.front()!=node.anti_debuff_recipient)) {
        reject(env,"R441 Anti Debuff subscriber state drift");
        return nullptr;
    }
    node.selection_synced=true;
    node.selection_tick=static_cast<std::uint64_t>(tick);
    return array(env,{generation,tick,
        static_cast<jlong>(target?1:0),
        static_cast<jlong>(callbacks.size())});
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R435RunTickAgent_nativeClaimEvent18(
    JNIEnv* env,jclass,jlong generation,jlong tick) {
    std::lock_guard<std::mutex> guard(mutex_);
    if(!validEpoch(env,generation,tick))return nullptr;
    auto& seq=owner_->phases;
    if(owner_->completed!=static_cast<std::uint64_t>(tick) ||
       !owner_->selection_synced ||
       !owner_->engine.enabled(owner_->anti_debuff_recipient) ||
       owner_->foreign_event18 ||
       owner_->anti_debuff_event18_deliveries!=1u ||
       owner_->observed_event18_recipient!=owner_->anti_debuff_recipient ||
       !owner_->event18_claims.claim(
         static_cast<std::uint64_t>(generation),
         static_cast<std::uint64_t>(tick),seq.last_receipt(),
         seq.phase()==CandidateWorldTickSequence::Phase::Idle,
         owner_->generation!=0)) {
        reject(env,"R438 native E18 missing, stale, replayed or foreign");
        return nullptr;
    }
    return array(env,{generation,tick,18L,
        static_cast<jlong>(owner_->completed),
        static_cast<jlong>(owner_->anti_debuff_recipient)});
}

extern "C" JNIEXPORT jlongArray JNICALL
Java_dev_slinkywinky_forgegui_R435RunTickAgent_nativeRetireWorld(
    JNIEnv* env,jclass,jlong generation,jlong tick) {
    std::lock_guard<std::mutex> guard(mutex_);
    if(!validEpoch(env,generation,tick))return nullptr;
    if(owner_->phases.phase()!=CandidateWorldTickSequence::Phase::Idle ||
       owner_->completed==0 || !owner_->phases.lose_world()) {
        reject(env,"R436 unpaired native world retirement");
        return nullptr;
    }
    jlongArray answer=array(env,{generation,tick,
                             static_cast<jlong>(owner_->completed)});
    owner_->event18_claims.retire();
    owner_->engine.stop();
    owner_.reset(); // no JNI refs or gameplay state survive
    return answer;
}
