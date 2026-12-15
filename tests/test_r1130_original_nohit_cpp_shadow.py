"""R1130-R1138 genuine C++ NoHitDelayController original callback SHADOW.

No real Minecraft, hardware input, game field writes, JNI gameplay
activation or original Slinky commercial parity is asserted by these tests.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
 "agent":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
 "launcher":"loader/java/dev/slinkywinky/attach/AttachMain.java",
 "windows":"src/windows_loader.cpp",
 "native":"reference_compat/src/r536_no_hit_delay_jni.cpp",
 "jni_smoke":"tests/java/dev/slinkywinky/instrument/R1136OriginalNativeNoHitShadowBridgeSmoke.java",
 "cmake":"CMakeLists.txt",
 "writer":"loader/java/dev/slinkywinky/instrument/OriginalVanillaNoHitDelay189FieldTrial.java",
 "reader":"loader/java/dev/slinkywinky/instrument/OriginalVanillaClickCounter189Port.java",
}
R={
 "launcher":(
    '"--original-nohit-native-shadow-readonly-r1130".equals(requestedOption)',
    '"minecraft-original-nohit-native-shadow-readonly-r1130"',
    "SLINKYWINKY_ORIGINAL_NOHIT_NATIVE_SHADOW_READONLY",
    "SLINKYWINKY_ORIGINAL_CLICK_COUNTER_READONLY",
    "SLINKYWINKY_SOURCE_NATIVE_READONLY",
    "SLINKYWINKY_SOURCE_CLICK_READONLY",
    "SLINKYWINKY_EXPERIMENTAL_HOOK",
    "if (sourceDiagnostic && test)",
 ),
 "windows":(
    'option == L"--original-nohit-native-shadow-readonly-r1130"',
    "const bool hook_option = source_option ||",
    'folder / L"slinkywinky_jni.dll"',
 ),
 "agent":(
    'minecraft-original-nohit-native-shadow-readonly-r1130".equals(mode)',
    'r1130NoHitShadowReadOnly=shadowMode;',
    'r1090OriginalCounterReadOnly=counterMode;',
    "if(counterMode && requestedLimit!=DEFAULT_TICK_LIMIT)",
    "OriginalVanillaClickCounter189Port.bind(",
    'new long[]{evidence.generation,sample.sequence}',
    'new int[]{1,1,sample.leftClickCounter,0,0,0,0}',
    "sample.sequence<=r1130NoHitShadowLastSequence",
    "final long expectedClear=sample.leftClickCounter>0?1:0;",
    "decision[4]!=expectedClear",
    "decision[5]!=0",
    "decision[6]!=evidence.generation",
    "final long[] after=nativeR1130NoHitState(h);",
    "after[3]!=evidence.generation",
    "postCloseRefused=true;",
    "if(!postCloseRefused)",
    "postCloseStateDenied=1",
    "r1130NoHitShadowLastSequence=sample.sequence;",
    "nativeR1130NoHitCreate()",
    "nativeR1130NoHitRequest(h,true)",
    "nativeR1130NoHitState(h)",
    "nativeR1130NoHitEvaluate(",
    "nativeR1130NoHitClose(h)",
    "r1130NoHitShadowClosed=true;",
    "r1135CapturedShadowEvents==r1105CapturedClicks",
    "R1134_ORIGINAL_NOHIT_CPP_SHADOW_OPEN_PASS",
    "R1134_ORIGINAL_AVE_AW_CPP_EVENT14_SHADOW_PASS",
    "R1135_ORIGINAL_CPP_SHADOW_SUMMARY",
    "R1135_ORIGINAL_REAL_CPP_EVENT14_SHADOW_RESTORED_PASS",
    "fieldWrites=0",
    "originalHardware=UNVERIFIED",
    "gameplayEnabled=0",
    "R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS",
 ),
 "native":(
    "Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitCreate(",
    "Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitRequest(",
    "Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitState(",
    "Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitEvaluate(",
    "Java_dev_slinkywinky_instrument_InstrumentationProbe_nativeR1130NoHitClose(",
    "Java_dev_slinkywinky_R536NoHitDelayNative_nativeCreate(env,caller)",
    "Java_dev_slinkywinky_R536NoHitDelayNative_nativeRequest(",
    "Java_dev_slinkywinky_R536NoHitDelayNative_nativeState(",
    "Java_dev_slinkywinky_R536NoHitDelayNative_nativeEvaluate(",
    "return Java_dev_slinkywinky_R536NoHitDelayNative_nativeEvaluate(",
    "Java_dev_slinkywinky_R536NoHitDelayNative_nativeClose(",
 ),
 "jni_smoke":(
    "InstrumentationProbe.class.getDeclaredMethod(name,args)",
    "java.lang.reflect.Modifier.isNative(selected.getModifiers())",
    "System.load(args[0]);",
    'method("nativeR1130NoHitCreate")',
    'method("nativeR1130NoHitRequest",',
    'method("nativeR1130NoHitEvaluate",',
    'method("nativeR1130NoHitClose",',
    "new int[]{1,1,3,0,0,0,0}",
    "new int[]{1,1,0,0,0,0,0}",
    "new int[]{1,0,3,0,0,0,0}",
    "new int[]{1,1,3,1,0,0,0}",
    "foreignRejected.get()",
    "rejected(state,h)",
    "R1136_REAL_FIRST_PARTY_CPP_EVENT14_SHADOW_JAVA8_PASS",
    "sourceClick=SIMULATED",
    "gameWrites=0 gameplayModule=OFF",
 ),
 "cmake":(
    "R1136OriginalNativeNoHitShadowBridgeSmoke.java",
    "r1137_java8_original_nohit_real_cpp_native_shadow",
    'dev.slinkywinky.instrument.R1136OriginalNativeNoHitShadowBridgeSmoke',
    '"$<TARGET_FILE:slinkywinky_jni>"',
 ),
 "reader":(
    'getDeclaredField("ag")',
    "worldField.get(game)!=world",
    "playerField.get(game)!=player",
    "screenField.get(game)!=null",
    "Thread.currentThread()!=owner",
    "static OriginalVanillaClickCounter189Port bind(",
    "Sample read()",
 ),
 "writer":(
    "counterField.setInt(game,0)",
    "bindForIsolatedTrial(",
 )
}
BRIDGES=(
    "Create","Request","State","Evaluate","Close",
)

def audit(src):
    failures=[]
    for key,terms in R.items():
        value=src.get(key,"")
        for term in terms:
            if term not in value:
                failures.append(key+" missing "+term)
    reader=src.get("reader","")
    binder=reader.split("static OriginalVanillaClickCounter189Port bind(",1)
    bind=binder[1].split("Sample read()",1)[0] if len(binder)==2 else ""
    if "screenField.get(game)!=null" not in bind or (
        "worldField.get(game)" not in bind) or (
        "playerField.get(game)" not in bind):
        failures.append("read-only original source bind lacks initial world/player/GUI checks")
    scoped=reader.split("Sample read()",1)
    read=scoped[1].split("void retire()",1)[0] if len(scoped)==2 else ""
    if "screenField.get(game)!=null" not in read or (
        "worldField.get(game)!=world" not in read) or (
        "playerField.get(game)!=player" not in read):
        failures.append("original source post-bind epoch/GUI check weakened")
    native=src.get("native","")
    for name in BRIDGES:
        symbol=("Java_dev_slinkywinky_instrument_InstrumentationProbe_"+
                "nativeR1130NoHit"+name+"(")
        if native.count(symbol)!=1:
            failures.append("ambiguous C++ R536 bridge "+name)
    agent=src.get("agent","")
    if "OriginalVanillaNoHitDelay189FieldTrial" in agent or (
        "counterField.setInt(" in agent):
        failures.append("shadow activated dormant original field writer")
    if agent.count("nativeR1130NoHitEvaluate(")!=2:
        # exactly one JNI declaration + one callback call
        failures.append("shadow source native-evaluate callsite ambiguous")
    if agent.count("nativeR1130NoHitClose(h)")!=1:
        failures.append("shadow native handle closure not unique")
    callback=agent.split("public static void onOriginalClickReturn(){",1)
    callback=callback[1].split("public static void onGameTick()",1)[0] if len(callback)==2 else ""
    if not callback or "r362ClickFence.onClick(" not in callback or (
            "source.read();" not in callback) or (
            "nativeR1130NoHitEvaluate(" not in callback):
        failures.append("native shadow not bound to accepted original normal-return")
    call=callback.find("nativeR1130NoHitEvaluate(")
    if callback.find("sample.sequence<=r1130NoHitShadowLastSequence")<0 or (
        callback.find("sample.sequence<=r1130NoHitShadowLastSequence")>call):
        failures.append("native JNI source event allowed a replay")
    if callback.find("source.read();")<0 or callback.find("source.read();")>call:
        failures.append("native shadow executes before actual original cooldown read")
    if callback.find("r358Source.observe(")<0 or (
        callback.find("r358Source.observe(")>call):
        failures.append("R536 event14 ran before original native source e15")
    begin=agent.find("if(r1130NoHitShadowReadOnly) {",agent.find("public static void onGameTick()"))
    end=agent.find("if(r1090CounterSource!=null) {",begin)
    init=agent[begin:end] if begin>=0 and end>begin else ""
    for term in ("nativeR1130NoHitCreate()","nativeR1130NoHitRequest(h,true)",
                 "nativeR1130NoHitState(h)"):
        if term not in init:
            failures.append("shadow native initialization missing "+term)
    if native.count("NoHitDelayController policy{};")!=1:
        failures.append("duplicate NoHitDelay policy or missing original controller")
    if "gameWrites=1" in agent or "originalHardware=VERIFIED" in agent:
        failures.append("fabricated game action/hardware input")
    return failures

class R1130RealCppShadow(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8") for k,p in P.items()}
    def test_exact_repository_source(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,key,old,new):
        value=self.good[key]
        self.assertIn(old,value)
        other=dict(self.good)
        other[key]=value.replace(old,new,1)
        self.assertTrue(audit(other),(key,old,new))
    def test_separate_native_shadow_consent(self):
        self.mutate("launcher",
            "SLINKYWINKY_ORIGINAL_NOHIT_NATIVE_SHADOW_READONLY",
            "SLINKYWINKY_GENERIC_READ")
    def test_native_loader_option(self):
        self.mutate("windows",
            'option == L"--original-nohit-native-shadow-readonly-r1130"',
            'option == L"--wrong-original-option"')
    def test_real_native_cpp_bridge_required(self):
        self.mutate("native",
            "return Java_dev_slinkywinky_R536NoHitDelayNative_nativeEvaluate(",
            "return Java_fake_nohit_evaluate(")
    def test_actual_game_counter_must_be_used(self):
        self.mutate("agent",
            'new int[]{1,1,sample.leftClickCounter,0,0,0,0}',
            'new int[]{1,1,3,0,0,0,0}')
    def test_primitive_client_tick_source_required(self):
        self.mutate("agent",
            "sample.sequence<=r1130NoHitShadowLastSequence",
            "false")
    def test_refuse_wrong_native_clear_proposal(self):
        self.mutate("agent","decision[4]!=expectedClear","false")
    def test_refuse_wrong_world_generation(self):
        self.mutate("agent","decision[6]!=evidence.generation","false")
    def test_refuse_cpp_swing_action(self):
        self.mutate("agent","decision[5]!=0","false")
    def test_native_state_acks_same_world_generation_after_event(self):
        self.mutate("agent",
            "after[3]!=evidence.generation",
            "after[3]<0")
    def test_native_close_requires_rejected_old_handle(self):
        self.mutate("agent","if(!postCloseRefused)","if(false)")
    def test_no_native_cpp_handle_leak(self):
        self.mutate("agent","nativeR1130NoHitClose(h)",
                    "nativeR1130NoHitState(h)")
    def test_no_false_live_input_claim(self):
        self.mutate("agent","originalHardware=UNVERIFIED",
                    "originalHardware=VERIFIED")
    def test_no_dormant_writer_activated(self):
        copy=dict(self.good)
        copy["agent"]+="\nOriginalVanillaNoHitDelay189FieldTrial.bindForIsolatedTrial();"
        self.assertTrue(audit(copy))
    def test_release_witness_requires_matching_native_e15(self):
        self.mutate("agent",
            "r1135CapturedShadowEvents==r1105CapturedClicks",
            "r1135CapturedShadowEvents>=0")
    def test_only_real_cpp_dll_accepted_by_test(self):
        self.mutate("cmake",'"$<TARGET_FILE:slinkywinky_jni>"',
                    '"fakeNoHitPolicy.dll"')
    def test_jni_smoke_test_cannot_forge_native_methods(self):
        self.mutate("jni_smoke",
            "java.lang.reflect.Modifier.isNative(selected.getModifiers())",
            "true")
    def test_original_bind_screen_is_independently_fenced(self):
        self.mutate("reader","screenField.get(game)!=null","false")
    def test_original_gui_epoch_enforced(self):
        self.mutate("reader","screenField.get(game)!=null","false")
    def test_20_tick_cap_enforced(self):
        self.mutate("agent",
            "if(counterMode && requestedLimit!=DEFAULT_TICK_LIMIT)",
            "if(false)")

if __name__=="__main__":
    unittest.main()
