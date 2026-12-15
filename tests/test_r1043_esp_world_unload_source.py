"""R1043: first-party R308 JNI style retirement after real WorldClient unload.

The distinct CI trial must complete 64 real styled GL frames, actually
unload the disposable Forge 1.8.9 singleplayer WorldClient, deliver native
source event26 and reject stale style through both Java and C++ on the
*same* JNI handle. Static source tests are not runtime acceptance.
"""
from pathlib import Path
import re
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "native":"java/dev/slinkywinky/EspNativeReadOnlyPreview.java",
 "jni":"reference_compat/src/esp_world_snapshot_jni.cpp",
 "fixture":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR1027RealPlayerScreenFixture.java",
 "gradle":"experimental/forge189/build.gradle",
 "driver":"tools/run_r1043_real_player_style_unload.sh",
 "workflow":".github/workflows/r1043-real-player-style-world-unload-jni.yml",
}
REQUIRED={
 "preview":(
    'Boolean.getBoolean("slinkywinky.r1043StyledUnloadCi")',
    "R1043_STYLED_WORLD_UNLOAD_CI_SOURCE_GATE_PASS",
    '"SLINKYWINKY_R1043_STYLED_UNLOAD_CI"',
    "r1043PendingUnload=true;",
    "if(R1043_STYLED_UNLOAD_CI && r1043PendingUnload)return;",
    "localChannel.disableAutoRead();",
    "localChannel.isLocalChannel()",
    "R1280_LOCAL_CLIENT_PACKET_READ_PAUSED",
    "client.loadWorld((net.minecraft.client.multiplayer.WorldClient)null);",
    "leavingWorld.sendQuittingDisconnectingPacket();",
    "R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED",
    "r301EspNative.sourceEvent(oldReceipt,26)",
    "r301EspNative.assertRetiredScreenStyleBlocked(",
    "R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS",
    "r1043PriorScreen=source;",
    "r1034RenderedStyledFrames!=64",
    "r1043WorldUnloadRequested=true;",
    "realWorldAbsent=1",
    "nativeR308StaleStyleDenied=1",
    "javaStaleStyleDenied=1",
    "originalClientLifecycle=UNVERIFIED",
    "r1043PendingUnload=r1043WorldUnloadRequested=false;",
    "r1043PriorScreen=null;",
 ),
 "native":(
    "public void assertRetiredScreenStyleBlocked(Result retired,",
    "screenStylePlan(retired,oldScreen);",
    "nativeScreenStyleRows(handle,new long[]{retired.worldToken,",
    "R1043 stale Java style accepted",
    "R1043 stale native R308 style accepted",
    '"R308 stale/mismatched style geometry".equals(expected.getMessage())',
    '"R308 stale/non-screen style source".equals(expected.getMessage())',
    "if(!javaDenied)",
    "if(!nativeDenied)",
 ),
 "jni":(
    "Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeSourceEvent(",
    "s.staged_style=false;",
    "s.source_phase=26;",
    "Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows(",
    "s.source_phase!=7",
 ),
 "fixture":(
    'Boolean.getBoolean("slinkywinky.r1043StyledUnloadCi")',
    '"SLINKYWINKY_R1043_STYLED_UNLOAD_CI"',
    "mc.theWorld==null && mc.thePlayer==null && fixture!=null",
    "R1043_REAL_CLIENT_PLAYER_FIXTURE_OWNER_UNLOADED",
    'fail("worldOrOwnerChanged")',
 ),
 "gradle":(
    "if(project.hasProperty('r1043StyledUnloadCi')) {",
    "client.jvmArgs('-Dslinkywinky.r1043StyledUnloadCi=true')",
    "System.getenv('SLINKYWINKY_R1043_STYLED_UNLOAD_CI') != '1'",
    "project.hasProperty('r1034StyledPlayerScreenCi')",
    "project.hasProperty('r1027RealPlayerScreenCi')",
    "R1043 genuine styled world-unload CI consent refused",
 ),
 "driver":(
    "export SLINKYWINKY_R1043_STYLED_UNLOAD_CI=1",
    "-Pr1027RealPlayerScreenCi -Pr1034StyledPlayerScreenCi -Pr1043StyledUnloadCi runClient --stacktrace",
    'await_marker "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS"',
    'await_marker "R1280_LOCAL_CLIENT_PACKET_READ_PAUSED"',
    'await_marker "R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED"',
    'await_marker "R305_SOURCE_EVENT26_UNLOAD_PASS"',
    'await_marker "R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS"',
    "nativeR308StaleStyleDenied=1 javaStaleStyleDenied=1",
    "originalClientLifecycle=UNVERIFIED",
 ),
 "workflow":(
    "name: R1043 real Minecraft first-party R308 styled Player ESP event26 world unload lifecycle",
    "tools/run_r1043_real_player_style_unload.sh",
    "test_r1043_esp_world_unload_source.py",
    "runs-on: ubuntu-24.04",
    "xvfb-run -a",
    "cmake --build build-r1027 --target slinkywinky_jni",
    "SLINKYWINKY_R1043_STYLED_UNLOAD_CI",
    "actions/upload-artifact@v4",
 ),
}
def audit(source):
    errors=[]
    for key,needles in REQUIRED.items():
        data=source.get(key,"")
        for needle in needles:
            if needle not in data:
                errors.append(key+" missing "+needle)
    preview=source.get("preview","")
    native=source.get("native","")
    gradle=source.get("gradle","")
    driver=source.get("driver","")
    jni=source.get("jni","")
    marker="    @SubscribeEvent public void onClientTick(TickEvent.ClientTickEvent event) {"
    tick=(preview.split(marker,1)[-1].split('if(toggle.isPressed())',1)[0]
          if marker in preview else "")
    mark=tick.find("r1043WorldUnloadRequested=true;")
    pause=tick.find("localChannel.disableAutoRead();")
    unload=tick.find("client.loadWorld((net.minecraft.client.multiplayer.WorldClient)null);")
    close=tick.find("leavingWorld.sendQuittingDisconnectingPacket();")
    if min(mark,pause,unload,close)<0 or not (mark<pause<unload<close) or (
            "localChannel.isLocalChannel()" not in tick) or (
            "client.getIntegratedServer()==null" not in tick) or (
            "R1280_LOCAL_CLIENT_PACKET_READ_PAUSED" not in tick):
        errors.append("R1280 local packet pause, actual Minecraft unload and post-unload close order required")
    if "client.theWorld!=null||client.thePlayer!=null" not in tick:
        errors.append("actual null world/player verification missing")
    event26=preview.split("r301EspNative.sourceEvent(oldReceipt,26)",1)[-1]
    stale=event26.find("r301EspNative.assertRetiredScreenStyleBlocked(")
    retire=event26.find("r300EspSampler.retire();")
    if "r301EspNative.sourceEvent(oldReceipt,26)" not in preview or (
            stale<0 or retire<0 or stale>retire):
        errors.append("native event26 must clear exact rows before closing sampler")
    if "if(++r1027Positive2DFrames==64)" not in preview:
        errors.append("64 actual GL frames before world unload missing")
    # RenderWorldLast / Text overlays can run repeatedly before one client
    # tick. Freeze *both* source observation and event7 GL once 64
    # consecutive positive styled frames have been observed.
    if preview.count("if(R1043_STYLED_UNLOAD_CI && r1043PendingUnload)return;")!=3:
        errors.append("extra render after 64th GL frame can overwrite JNI receipt")
    for row in ("cleared.chestRows!=0",
                "cleared.itemRows!=0",
                "cleared.playerRows!=0"):
        if row not in preview:
            errors.append("event26 real C++ controller row-zero acceptance lost "+row)
    # Separate R1050 rejoin profile also clears retained geometry once
    # after actual event26; keep stop(), startPreview() AND that path.
    expected_resets=3 if "R1050_REAL_SECOND_INTEGRATED_WORLD_LAUNCH_REQUESTED" in preview else 2
    if preview.count("r1043PriorScreen=null;")!=expected_resets:
        errors.append("enable/disable and exact rejoin must release old source geometry")
    if preview.count("R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS")!=1:
        errors.append("single genuine post-event26 success marker missing")
    probe="public void assertRetiredScreenStyleBlocked("
    scoped=native.split(probe,1)[-1].split("@Override public void close()",1)[0] if probe in native else ""
    if not scoped or scoped.find("screenStylePlan(retired,oldScreen)")<0 or (
        scoped.find("nativeScreenStyleRows(handle,")<scoped.find("screenStylePlan(retired,oldScreen)")):
        errors.append("read-only Java+first-party JNI stale style must both be denied")
    if "nativeScreenStyleRows(handle," not in scoped or "if(!nativeDenied)" not in scoped:
        errors.append("negative JNI style source check missing")
    # R1050's earlier *two-world* fixture also has a legitimate
    # null/null-world precondition. Do not let that copy satisfy the
    # existing R1043 single-world fixture's independent retirement gate.
    fixture=source.get("fixture","")
    r1043_fixture_marker="// R1043 only: the ForgePreview owner deliberately unloads this"
    r1043_fixture=(fixture.split(r1043_fixture_marker,1)[-1].split(
        'fail("worldOrOwnerChanged")',1)[0]
        if r1043_fixture_marker in fixture else "")
    if "mc.theWorld==null && mc.thePlayer==null && fixture!=null" not in r1043_fixture:
        errors.append("R1043 original single-world CI fixture lost null/null owner admission")
    jni_event="Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows("
    cpp=jni.split(jni_event,1)[-1] if jni_event in jni else ""
    if "s.source_phase!=7" not in cpp or "!s.staged_style" not in cpp:
        errors.append("native R308 style read must guard source phase and staged color")
    exclusive="\nif(project.hasProperty('r1043StyledUnloadCi')) {"
    # R1050 is a separate later Gradle profile with overlapping consent
    # flags; never let those later literals satisfy the R1043 block.
    gate=(gradle.rsplit(exclusive,1)[-1].split("\n}\n",1)[0]
          if exclusive in gradle else "")
    if gradle.count(exclusive)!=1:
        errors.append("R1043 final standalone Gradle gate missing")
    else:
        for needle in ("!project.hasProperty('r1027RealPlayerScreenCi')",
                       "!project.hasProperty('r1034StyledPlayerScreenCi')",
                       "System.getenv('GITHUB_ACTIONS') != 'true'",
                       "System.getenv('SLINKYWINKY_R1043_STYLED_UNLOAD_CI') != '1'"):
            if needle not in gate:
                errors.append("independent CI-only consent missing "+needle)
    ordered=[
        'await_marker "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS"',
        'await_marker "R1043_REAL_MINECRAFT_189_WORLDCLIENT_UNLOAD_REQUESTED"',
        'await_marker "R305_SOURCE_EVENT26_UNLOAD_PASS"',
        'await_marker "R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS"',
    ]
    positions=[driver.find(x) for x in ordered]
    if -1 in positions or positions!=sorted(positions):
        errors.append("actual 64-frame then real world unload then native event26 order lost")
    for key in ("preview","native","driver","fixture"):
        for bad in ("originalClientLifecycle=VERIFIED",
                    "originalCommercialPixels=VERIFIED_SOURCE",
                    "originalOnlinePlayer=VERIFIED"):
            if bad in source.get(key,""):
                errors.append("false commercial lifecycle claim "+bad)
    return errors


class RealWorldNativeStyleRetirement(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8")
                  for k,p in P.items()}
    def test_exact_source_contract(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new,scope=None):
        data=self.good[key]
        if scope:
            self.assertIn(scope,data)
            start=data.index(scope)
            at=data.find(old,start)
        else:
            at=data.find(old)
        self.assertGreaterEqual(at,0,(key,old))
        source=dict(self.good)
        source[key]=data[:at]+new+data[at+len(old):]
        self.assertTrue(audit(source),(key,old,new))
    def test_no_extra_world_render_event6_between_frame64_and_unload(self):
        self.deny("preview",
                  "if(R1043_STYLED_UNLOAD_CI && r1043PendingUnload)return;",
                  "if(false)return;",
                  scope="    @SubscribeEvent public void onR303ChestWorldRender(RenderWorldLastEvent event) {")
    def test_no_extra_render_overlay_between_frame64_and_unload(self):
        self.deny("preview",
                  "if(R1043_STYLED_UNLOAD_CI && r1043PendingUnload)return;",
                  "if(false)return;",
                  scope="    @SubscribeEvent public void onOverlay(RenderGameOverlayEvent.Text event) {")
    def test_real_world_unload_not_stubbed(self):
        self.deny("preview",
                  "client.loadWorld((net.minecraft.client.multiplayer.WorldClient)null);",
                  "System.out.println(\"pretend world unloaded\");")
    def test_local_autoread_pause_before_unload(self):
        self.deny("preview","localChannel.disableAutoRead();",
                  "System.out.println(\"pretend packet pause\");")
    def test_reject_foreign_or_multiplayer_channel(self):
        self.deny("preview","!localChannel.isLocalChannel()",
                  "!true")
    def test_original_integrated_server_must_be_present(self):
        self.deny("preview","client.getIntegratedServer()==null",
                  "false")
    def test_no_early_60_frame_acceptance(self):
        self.deny("preview","if(++r1027Positive2DFrames==64)",
                  "if(++r1027Positive2DFrames==1)")
    def test_real_native_event26_required(self):
        self.deny("preview","r301EspNative.sourceEvent(oldReceipt,26)",
                  "r301EspNative.sourceEvent(oldReceipt,7)")
    def test_fail_closed_stale_native_probe(self):
        self.deny("preview","r301EspNative.assertRetiredScreenStyleBlocked(",
                  "fakeNativeProof(")
    def test_event26_clean_rows_mandatory(self):
        self.deny("preview","cleared.playerRows!=0",
                  "cleared.playerRows<0")
    def test_no_world_still_loaded(self):
        self.deny("preview","client.theWorld!=null||client.thePlayer!=null",
                  "false||false")
    def test_no_source_tick_between_screen_receipt_and_event26(self):
        self.deny("preview",
                  "if(R1043_STYLED_UNLOAD_CI && r1043PendingUnload)return;",
                  "if(false)return;")
    def test_no_new_original_commercial_client_claim(self):
        source=dict(self.good);source["preview"]+="\noriginalClientLifecycle=VERIFIED\n"
        self.assertTrue(audit(source))
    def test_reject_stale_java_style(self):
        self.deny("native","screenStylePlan(retired,oldScreen);",
                  "pretendScreenStyleDenied();")
    def test_reject_stale_first_party_cpp_style(self):
        self.deny("native","nativeScreenStyleRows(handle,new long[]{retired.worldToken,",
                  "mockStyleRows(handle,new long[]{retired.worldToken,")
    def test_native_phase26_must_refuse_style(self):
        self.deny("jni","s.source_phase!=7",
                  "s.source_phase<0",
                  scope="Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows(")
    def test_native_color_staging_refused_after_retire(self):
        self.deny("jni","!s.staged_style",
                  "false",
                  scope="Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows(")
    def test_only_exact_ci_world_can_unload(self):
        self.deny("fixture","mc.theWorld==null && mc.thePlayer==null && fixture!=null",
                  "true",
                  scope="// R1043 only: the ForgePreview owner deliberately unloads this")
    def test_ci_world_unload_separate_consent_required(self):
        self.deny("gradle",
                  "System.getenv('SLINKYWINKY_R1043_STYLED_UNLOAD_CI') != '1'",
                  "false",
                  scope="\nif(project.hasProperty('r1043StyledUnloadCi')) {")
    def test_ci_world_unload_needs_both_styled_and_screen_profiles(self):
        self.deny("gradle",
                  "!project.hasProperty('r1034StyledPlayerScreenCi')",
                  "false",
                  scope="\nif(project.hasProperty('r1043StyledUnloadCi')) {")
    def test_64_real_render_receipts_cannot_be_bypassed(self):
        self.deny("driver",
                  'await_marker "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS"',
                  'await_marker "R1043_FAKE_64_FRAMES"')
    def test_native_event26_actual_receipt_required(self):
        self.deny("driver",
                  'await_marker "R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS"',
                  'await_marker "R1043_FAKE_EVENT26"')
    def test_actual_minecraft_gui_not_mock(self):
        self.deny("driver","-Pr1043StyledUnloadCi runClient --stacktrace",
                  "-Pr1043StyledUnloadCi echo_fake_client")
    def test_xvfb_real_game_maintained(self):
        self.deny("workflow","xvfb-run -a","echo skipped_display")
    def test_legacy_24_04_libs_available(self):
        self.deny("workflow","runs-on: ubuntu-24.04",
                  "runs-on: ubuntu-latest")
    def test_close_clears_previous_style_geometry(self):
        self.deny("preview","r1043PriorScreen=null;",
                  "r1043PriorScreen=oldLeakedGeometry;")

if __name__=="__main__":
    unittest.main()
