#!/usr/bin/env python3
"""R1047: exact Java8 + first-party C++ JNI Player ESP rejoin regression.

Not a Minecraft integration test. The R1046 *real* Forge WorldClient
unload has independent exact-head CI evidence. This verifies that the
same native C++ session rejects event26-retired style, can reobserve a
fresh world/player generation, and that a fresh native handle refuses
source receipts belonging to the former handle. It does NOT prove
commercial SlinkyWinky original-world rejoin or standalone parity.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
    "smoke":"tests/java/dev/slinkywinky/EspNativeReadOnlyPreviewSmoke.java",
    "native":"java/dev/slinkywinky/EspNativeReadOnlyPreview.java",
    "cpp":"reference_compat/src/esp_world_snapshot_jni.cpp",
    "test":"tests/run_r301_esp_native_jni.cmake",
    "workflow":".github/workflows/r308-native-player-style.yml",
}
REQUIRED={
    "smoke":(
        "colorNative.assertRetiredScreenStyleBlocked(a7,automaticGeo);",
        "colorFixture.world=new Object();",
        "colorFixture.player=new Object();",
        "colorSampler.observe(colorFixture,0)",
        "rejoinStage.generation>a7.generation",
        "rejoinStage.worldToken!=a7.worldToken",
        "rejoinStage.playerToken!=a7.playerToken",
        "rejoinStage.chestRows==-1&&rejoinStage.playerRows==-1",
        "colorNative.stageScreenStyle(rejoinStage,rejoinSource,automatic,facts);",
        "colorNative.sourceEvent(rejoinStage,0)",
        "colorNative.sourceEvent(rejoin0,18)",
        "colorNative.sourceEvent(rejoin18,6)",
        "colorNative.sourceEvent(rejoin6,7)",
        "colorNative.screenStylePlan(rejoin7,rejoinGeo)",
        "colorNative.sourceEvent(rejoin7,26)",
        "colorNative.assertRetiredScreenStyleBlocked(rejoin7,rejoinGeo);",
        "new EspNativeReadOnlyPreview(true);",
        "freshNative.observe(freshTick,15,15,20)",
        "freshNative.stageScreenStyle(freshStage,freshTick,automatic,facts);",
        "freshNative.sourceEvent(freshStage,0)",
        "freshNative.sourceEvent(fresh0,18)",
        "freshNative.sourceEvent(fresh18,6)",
        "freshNative.sourceEvent(fresh6,7)",
        "freshNative.screenStylePlan(fresh7,freshGeo)",
        "freshNative.screenStylePlan(rejoin7,rejoinGeo);",
        "freshNative.assertForeignStyleRejected(rejoin7,fresh7);",
        "freshNative.assertForeignStyleRejected(a7,fresh7);",
        "freshNative.assertForeignStyleRejected(fresh7,fresh7);",
        "freshNative.sourceEvent(fresh7,26)",
        "freshNative.assertRetiredScreenStyleBlocked(fresh7,freshGeo);",
        "R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS",
    ),
    "native":(
        "public void assertRetiredScreenStyleBlocked(Result retired,",
        "nativeScreenStyleRows(handle,new long[]{retired.worldToken,",
        "R1043 stale native R308 style accepted",
        "public void assertForeignStyleRejected(Result foreign,Result current){",
        "nativeScreenStyleRows(handle,new long[]{foreign.worldToken,",
        "R1047 old style authorized new native handle",
        "R1047 old style identity not distinct from current owner",
    ),
    "cpp":(
        "Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeSourceEvent(",
        "s.staged_style=false;",
        "s.source_phase=26;",
        "Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows(",
        "s.source_phase!=7",
    ),
    "test":(
        "EspNativeReadOnlyPreviewSmoke.java",
        "EspNativeReadOnlyPreviewSmoke",
        'NOT OUT MATCHES "R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS"',
    ),
    "workflow":(
        "real-java8-jni-player-style-provenance:",
        "ctest --test-dir build/r308 -R '^r301_java8_real_native_three_esp_controllers$'",
        "test_r1047_native_rejoin_source.py",
        "grep -Fq 'R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS' tests/java/dev/slinkywinky/EspNativeReadOnlyPreviewSmoke.java",
        "grep -Fq 'NOT OUT MATCHES \"R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS\"' tests/run_r301_esp_native_jni.cmake",
    ),
}
def audit(source):
    errors=[]
    for key,terms in REQUIRED.items():
        data=source.get(key,"")
        for needle in terms:
            if needle not in data:
                errors.append(key+" missing "+needle)
    smoke=source.get("smoke","")
    native=source.get("native","")
    cpp=source.get("cpp","")
    # Prove there are two sequential, independently expired JNI owners
    # after first-party style rows were read. Include actual owner and
    # generation changes rather than merely obtaining another Java handle.
    order=[
        "colorNative.assertRetiredScreenStyleBlocked(a7,automaticGeo);",
        "colorFixture.world=new Object();",
        "colorFixture.player=new Object();",
        "colorNative.observe(rejoinSource,15,15,20)",
        "colorNative.stageScreenStyle(rejoinStage,rejoinSource,automatic,facts);",
        "colorNative.screenStylePlan(rejoin7,rejoinGeo)",
        "colorNative.sourceEvent(rejoin7,26)",
        "colorNative.assertRetiredScreenStyleBlocked(rejoin7,rejoinGeo);",
        "colorNative.close();",
        "new EspNativeReadOnlyPreview(true);",
        "freshNative.observe(freshTick,15,15,20)",
        "freshNative.screenStylePlan(fresh7,freshGeo)",
        "freshNative.assertForeignStyleRejected(rejoin7,fresh7);",
        "freshNative.assertForeignStyleRejected(a7,fresh7);",
        "freshNative.sourceEvent(fresh7,26)",
        "freshNative.assertRetiredScreenStyleBlocked(fresh7,freshGeo);",
        "freshNative.close();",
    ]
    positions=[smoke.find(x) for x in order]
    # The smoke has unrelated previous close() calls, so restrict the
    # above sequence to the new R1047 code section.
    block=smoke.split("// R1047:",1)[-1] if "// R1047:" in smoke else ""
    positions=[block.find(x) for x in order]
    if not block or -1 in positions or positions!=sorted(positions):
        errors.append("R1047 same-handle rejoin/fresh-handle lifecycle order lost")
    if smoke.count("R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS")!=1:
        errors.append("R1047 Java8 runtime success marker must be singular")
    if "new EspNativeReadOnlyPreview(true);" not in block:
        errors.append("new JNI source phase session absent")
    cppstyle="Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows("
    if cppstyle not in cpp or "s.source_phase!=7" not in cpp.split(cppstyle,1)[1]:
        errors.append("first-party JNI must refuse event26 style after teardown")
    if "if(!nativeDenied)" not in native:
        errors.append("C++ denied-style required; Java-only proof invalid")
    return errors

class FirstPartyNativeWorldRejoin(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8")
                  for k,p in P.items()}
    def test_strict_cpp_and_java_runtime_source(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new,scope=None):
        data=self.good[key]
        if scope is not None:
            self.assertIn(scope,data)
            start=data.index(scope)
            at=data.find(old,start)
        else:
            at=data.find(old)
        self.assertGreaterEqual(at,0,(key,old,scope))
        changed=dict(self.good)
        changed[key]=data[:at]+new+data[at+len(old):]
        self.assertTrue(audit(changed),(key,old,new))
    def test_world_identity_replaced(self):
        self.deny("smoke","colorFixture.world=new Object();",
                  "colorFixture.world=colorFixture.world;")
    def test_player_identity_replaced(self):
        self.deny("smoke","colorFixture.player=new Object();",
                  "colorFixture.player=colorFixture.player;")
    def test_generation_must_advance(self):
        self.deny("smoke","rejoinStage.generation>a7.generation",
                  "rejoinStage.generation<0")
    def test_new_native_style_stage_is_actual(self):
        self.deny("smoke",
                  "colorNative.stageScreenStyle(rejoinStage,rejoinSource,automatic,facts);",
                  "skipNativeSourceStyles();")
    def test_new_owner_must_collect_native_event18(self):
        self.deny("smoke","colorNative.sourceEvent(rejoin0,18)",
                  "colorNative.sourceEvent(rejoin0,7)")
    def test_new_owner_must_read_real_native_style(self):
        self.deny("smoke","colorNative.screenStylePlan(rejoin7,rejoinGeo)",
                  "mockStyleOfNewWorld()")
    def test_retired_rejoin_style_native_denied(self):
        self.deny("smoke","colorNative.assertRetiredScreenStyleBlocked(rejoin7,rejoinGeo);",
                  "ignoreStaleNativeStyle();")
    def test_fresh_handle_native_factory(self):
        self.deny("smoke","new EspNativeReadOnlyPreview(true);",
                  "makeMockJNI();",
                  scope="// R1047: exact live first-party C++ JNI denial")
    def test_new_cpp_handle_must_reject_former_session_identity(self):
        self.deny("smoke",
                  "freshNative.assertForeignStyleRejected(rejoin7,fresh7);",
                  "verifyByJavaPointerOnly();")
    def test_new_cpp_handle_must_reject_older_world_identity(self):
        self.deny("smoke",
                  "freshNative.assertForeignStyleRejected(a7,fresh7);",
                  "skipCrossWorldJNIIdentity();")
    def test_real_native_cpp_read_required_for_foreign_identity(self):
        self.deny("native",
                  "nativeScreenStyleRows(handle,new long[]{foreign.worldToken,",
                  "mockForeignSourceRejected(new long[]{foreign.worldToken,")
    def test_java_must_not_approve_current_owner_as_foreign(self):
        self.deny("native",
                  "R1047 old style identity not distinct from current owner",
                  "UNSAFE_ALLOW_CURRENT_IDENTITY")
    def test_new_session_not_allowed_old_style(self):
        self.deny("smoke","freshNative.screenStylePlan(rejoin7,rejoinGeo);",
                  "freshNative.screenStylePlan(fresh7,freshGeo);")
    def test_fresh_session_must_retire_native_source(self):
        self.deny("smoke","freshNative.sourceEvent(fresh7,26)",
                  "freshNative.sourceEvent(fresh7,7)")
    def test_fresh_session_stale_native_denial(self):
        self.deny("smoke","freshNative.assertRetiredScreenStyleBlocked(fresh7,freshGeo);",
                  "ignoreNativeRetirement();")
    def test_native_source_phase26_is_required(self):
        self.deny("cpp","s.source_phase=26;",
                  "s.source_phase=7;")
    def test_native_styled_source_strict_phase(self):
        marker="Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows("
        original=self.good["cpp"]
        self.assertIn(marker,original)
        before,after=original.split(marker,1)
        self.assertIn("s.source_phase!=7",after)
        changed=dict(self.good)
        changed["cpp"]=before+marker+after.replace("s.source_phase!=7",
                                                  "s.source_phase<0",1)
        self.assertTrue(audit(changed))
    def test_ci_requires_first_party_cpp_jni_ctest(self):
        self.deny("workflow",
                  "ctest --test-dir build/r308 -R '^r301_java8_real_native_three_esp_controllers$'",
                  "echo fakeJniPass")
    def test_ci_requires_r1047_runtime_marker(self):
        self.deny("workflow",
                  "grep -Fq 'R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS' tests/java/dev/slinkywinky/EspNativeReadOnlyPreviewSmoke.java",
                  "grep -Fq 'R1047_FAKE_SOURCE' tests/java/dev/slinkywinky/EspNativeReadOnlyPreviewSmoke.java")
    def test_ci_requires_real_ctest_runtime_marker_not_just_grep(self):
        self.deny("workflow",
                  "grep -Fq 'NOT OUT MATCHES \"R1047_REAL_NATIVE_R308_STYLE_WORLD_REJOIN_AND_FRESH_SESSION_PASS\"' tests/run_r301_esp_native_jni.cmake",
                  "echo skipping_real_java8_native_r1047_ctest_verification")
    def test_declared_java8_test_is_executable(self):
        self.deny("test","EspNativeReadOnlyPreviewSmoke.java",
                  "EmptyCompileTest.java")

if __name__=="__main__":
    unittest.main()
