"""R1114–R1117 isolated ORIGINAL 1.8.9 No Hit Delay field action audit.

Source contracts + negative mutation do not validate native decision
provenance or a live original Minecraft JVM. The field writer is dormant.
"""
from pathlib import Path
import re
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
  "writer":"loader/java/dev/slinkywinky/instrument/OriginalVanillaNoHitDelay189FieldTrial.java",
  "agent":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
  "launcher":"loader/java/dev/slinkywinky/attach/AttachMain.java",
  "windows":"src/windows_loader.cpp",
  "cmake":"CMakeLists.txt",
  "smoke":"tests/java/dev/slinkywinky/instrument/R1114OriginalVanillaNoHitDelayTrialSmoke.java",
  "jni":"tests/java/dev/slinkywinky/instrument/R1123NativeOriginalNoHitDelayRoundTripSmoke.java",
  "r536":"java/dev/slinkywinky/R536NoHitDelayNative.java",
  "native":"reference_compat/src/r536_no_hit_delay_jni.cpp",
}
WRITER_REQUIRED=(
    '!"ave".equals(type.getName())',
    'Class.forName("bdb",false,loader)',
    'Class.forName("bew",false,loader)',
    'Class.forName("axu",false,loader)',
    'getDeclaredField("ag")',
    "counter.getType()!=Integer.TYPE",
    "bindForIsolatedTrial(",
    "!explicitIsolatedTrial",
    "sourceGeneration,nativeGeneration,sourceSequence",
    "decision.nativeGeneration!=decision.sourceGeneration",
    "decision.sourceSequence<=lastSequence",
    "decision.sourceGeneration!=admittedGeneration",
    "!decision.isolated || !decision.primaryPress",
    "!decision.localWorld || !decision.requested || !decision.active",
    "!decision.admitted || !decision.clearCounter || decision.swingArm",
    "Thread.currentThread()!=owner",
    "worldField.get(game)!=world",
    "playerField.get(game)!=player",
    "screenField.get(game)!=null",
    "MAX_WRITES=8",
    "observedBefore>MAX_COOLDOWN",
    "sourceValue!=observedBefore",
    "counterField.setInt(game,0)",
    "final int after=counterField.getInt(game)",
    "if(after!=0)",
    "retired=true;",
    "void retire()",
)
JNI_REQUIRED=(
    "new R536NoHitDelayNative()",
    "owner.request(true)",
    "owner.evaluate(1,1,context(1,3,0,1,1))",
    "asOriginalTrial(granted,1,1)",
    "writer.clearExact(asOriginalTrial(granted,1,1),3)",
    "granted.generation==1",
    "!idle.admitted && !idle.clearClickCounter",
    "miss.admitted && miss.swingArmProposal",
    "owner.request(false);",
    "denied(disabled.port(),asOriginalTrial(deniedNative,1,4),3)",
    "denied(stale.port(),asOriginalTrial(secondWorld,1,1),3)",
    "owner.evaluate(2,1,context(1,3,0,1,1))",
    "finally {owner.close();}",
    "nativeR536=REAL",
    "syntheticMouse=1 liveMinecraft=UNVERIFIED",
)
SMOKE_REQUIRED=(
    "nativeAuthority=SIMULATED",
    "liveOriginalMinecraft=UNVERIFIED",
    "port.clearExact(grant(1,1,1),3)",
    "worldChanged.worldField.set(",
    "playerChanged.playerField.set(",
    "singletonChanged.singletonField.set(",
    "modal.screenField.set(",
    "foreignRefused.get()",
    "for(int i=1;i<=8;i++)",
    "refused(limitedPort,grant(1,1,9),9)",
    "OriginalVanillaNoHitDelay189FieldTrial.bindForIsolatedTrial(",
)

def audit(src):
    failures=[]
    w=src.get("writer","")
    for term in WRITER_REQUIRED:
        if term not in w:
            failures.append("field action missing "+term)
    # Substring scans alone consider MAX_WRITES=8000 equal to 8. Keep
    # the exact eight-write cap: longer decimal digits must not pass.
    if not re.search(r"\bMAX_WRITES=8\b", w):
        failures.append("original field action exceeded exact eight-write cap")
    for term in SMOKE_REQUIRED:
        if term not in src.get("smoke",""):
            failures.append("executable Java8 negative missing "+term)
    for term in JNI_REQUIRED:
        if term not in src.get("jni",""):
            failures.append("actual first-party JNI/fake-original integration missing "+term)
    if "nativeEvaluate(long handle," not in src.get("r536",""):
        failures.append("missing first-party Java JNI nativeEvaluate contract")
    if "Java_dev_slinkywinky_R536NoHitDelayNative_nativeEvaluate(" not in src.get("native",""):
        failures.append("missing actual native C++ policy implementation")
    if w.count("counterField.setInt(game,0)")!=1:
        failures.append("exactly one original game write is permitted")
    if w.count("counterField.getInt(game)")<2:
        failures.append("original source value and postwrite readback both required")
    if w.count("lastSequence=decision.sourceSequence;")!=1:
        failures.append("native source one-shot sequence not recorded")
    for key in ("agent","launcher","windows"):
        if "OriginalVanillaNoHitDelay189FieldTrial" in src.get(key,""):
            failures.append("dormant field writer leaked into executable route "+key)
    cmake=src.get("cmake","")
    if cmake.count("loader/java/dev/slinkywinky/instrument/OriginalVanillaNoHitDelay189FieldTrial.java")!=3:
        failures.append("standalone agent Java 8 package/dependency registration mismatched")
    for term in (
        "r1124_java8_real_cpp_jni_fake_original_nohit_field",
        "R1123NativeOriginalNoHitDelayRoundTripSmoke.java",
        '"-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"'):
        if term not in cmake:
            failures.append("real C++ JNI + fake original Windows CTest missing "+term)
    start=w.find("Receipt clearExact(")
    end=w.find("\n    void retire()",start)
    method=w[start:end] if start>=0 and end>start else ""
    if not method:
        failures.append("missing exact trial transaction")
    else:
        write=method.find("counterField.setInt(game,0)")
        for needle in ("Thread.currentThread()!=owner",
                       "decision.nativeGeneration!=decision.sourceGeneration",
                       "decision.sourceSequence<=lastSequence",
                       "decision.clearCounter",
                       "decision.primaryPress",
                       "worldField.get(game)!=world",
                       "playerField.get(game)!=player",
                       "screenField.get(game)!=null",
                       "sourceValue!=observedBefore"):
            i=method.find(needle)
            if i<0 or write<0 or i>write:
                failures.append("prewrite source/owner guard absent "+needle)
        if write>=0 and method.find("final int after=counterField.getInt(game)",write)<0:
            failures.append("original game field write lacks same-owner readback")
    if "fullOriginalParity=PASS" in w or "originalHardwareMouse=VERIFIED" in w:
        failures.append("unverified original/hardware parity misclaimed")
    return failures

class R1114OriginalNoHitTrialSource(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8") for k,p in P.items()}
    def test_exact_source(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,k,old,new):
        text=self.good[k]
        self.assertIn(old,text)
        sample=dict(self.good)
        sample[k]=text.replace(old,new)
        self.assertTrue(audit(sample),(k,old,new))
    def test_no_nonconsented_trial(self):
        self.mutate("writer","!explicitIsolatedTrial","false")
    def test_no_other_obfuscated_field(self):
        self.mutate("writer",'getDeclaredField("ag")','getDeclaredField("whatever")')
    def test_no_native_epoch_bypass(self):
        self.mutate("writer","decision.nativeGeneration!=decision.sourceGeneration","false")
    def test_no_event_replay(self):
        self.mutate("writer","decision.sourceSequence<=lastSequence","false")
    def test_no_foreign_source_thread(self):
        self.mutate("writer","Thread.currentThread()!=owner","false")
    def test_no_multiplayer_action(self):
        self.mutate("writer","!decision.localWorld || !decision.requested","false")
    def test_no_unapproved_native_clear(self):
        self.mutate("writer","!decision.admitted || !decision.clearCounter","false")
    def test_no_cross_world_action(self):
        self.mutate("writer","worldField.get(game)!=world","false")
    def test_no_cross_player_action(self):
        self.mutate("writer","playerField.get(game)!=player","false")
    def test_no_gui_overlay_action(self):
        self.mutate("writer","screenField.get(game)!=null","false")
    def test_no_stale_counter_write(self):
        self.mutate("writer","sourceValue!=observedBefore","false")
    def test_no_fake_write_count(self):
        self.mutate("writer","MAX_WRITES=8","MAX_WRITES=8000")
    def test_no_write_without_proof_of_readback(self):
        self.mutate("writer","final int after=counterField.getInt(game)",
                    "final int after=0")
    def test_no_switched_writer_alias(self):
        self.mutate("writer","counterField.setInt(game,0)","counterField.setInt(game,5)")
    def test_no_production_autoactivation(self):
        other=dict(self.good)
        other["agent"]+="\nOriginalVanillaNoHitDelay189FieldTrial.bindForIsolatedTrial();"
        self.assertTrue(audit(other))
    def test_no_unverified_source_authority_claim(self):
        self.mutate("smoke","nativeAuthority=SIMULATED","nativeAuthority=REAL")
    def test_real_native_cpp_input_must_exist(self):
        self.mutate("native",
            "Java_dev_slinkywinky_R536NoHitDelayNative_nativeEvaluate(",
            "Java_fake_nativeEvaluate(")
    def test_real_cpp_jni_cannot_be_faked_in_java(self):
        self.mutate("jni",
            "owner.evaluate(1,1,context(1,3,0,1,1))",
            "new fakeResult()")
    def test_native_world_swap_not_reused_for_old_field(self):
        self.mutate("jni",
            "denied(stale.port(),asOriginalTrial(secondWorld,1,1),3)",
            "stale.port().clearExact(asOriginalTrial(secondWorld,1,1),3)")
    def test_disabled_native_cannot_write_original_field(self):
        self.mutate("jni",
            "denied(disabled.port(),asOriginalTrial(deniedNative,1,4),3)",
            "disabled.port().clearExact(asOriginalTrial(deniedNative,1,4),3)")
    def test_r1124_uses_real_native_jni_dll(self):
        self.mutate("cmake",
            '"-Djava.library.path=$<TARGET_FILE_DIR:slinkywinky_jni>"',
            '"-Djava.library.path=/fake"')
    def test_negative_fixture_covers_lifecycle(self):
        self.mutate("smoke","modal.screenField.set(","modal.fakeOpen(")

if __name__=="__main__":
    unittest.main()
