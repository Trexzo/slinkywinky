"""R1034-R1035 strictly isolated real native R299/R308 styled Player ESP.

Only deliberate CI fixture palette/relationship facts can enter
first-party JNI; never treat an offline dummy RGB as a real user or
commercial original SlinkyWinky style. The 64-frame genuine Minecraft
acceptance, not these source tests, is the actual runtime proof.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
 "adapter":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR1034StyledPlayerScreenAdapter.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "renderer":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePlayerEspScreenRenderer.java",
 "native":"java/dev/slinkywinky/EspNativeReadOnlyPreview.java",
 "jni":"reference_compat/src/esp_world_snapshot_jni.cpp",
 "gradle":"experimental/forge189/build.gradle",
 "driver":"tools/run_r1034_real_player_style_screen.sh",
 "workflow":".github/workflows/r1035-real-player-source-style-jni-gl.yml",
}
REQUIRED={
 "adapter":(
    "public final class ForgeR1034StyledPlayerScreenAdapter",
    'SLINKYWINKY_R1034_STYLED_SCREEN_CI',
    'SLINKYWINKY_R1027_PLAYER_SCREEN_CI',
    'Boolean.getBoolean("slinkywinky.r1034StyledPlayerScreenCi")',
    "UUID.fromString(",
    '"bc748516-34b8-4d01-a2fe-34106d2ab5fc"',
    "new EspNativeReadOnlyPreview.SourcePlayerStyle(",
    "row.uuid,0,false,.25f,.75f,.95f",
    "new EspNativeReadOnlyPreview.SourceStyleSettings(",
    "1,false,false,true,true,true,true,LINE_WIDTH",
    "nativeSession.stageScreenStyle(observed,source,diagnostic,styles);",
    "nativeSession.stageScreenStyle(",
    "frame.projectStyledSource(geometry,style)",
    "ForgePlayerEspScreenRenderer.drawStyled(frame,geometry,style,partialTicks)",
    'source.players.size()!=self+dummy',
    'geometry.players.size()!=1||style.rows.size()!=1',
    'Math.abs(row.red-RED)>.00001f',
    'Math.abs(row.green-GREEN)>.00001f',
    'Math.abs(row.blue-BLUE)>.00001f',
    'style.rows.get(0)',
    'style.filled||!style.hurtEffect',
    'style.generation',
    'style.tick',
    "original GUI settings" ,
 ),
 "preview":(
    'Boolean.getBoolean("slinkywinky.r1034StyledPlayerScreenCi")',
    "R1034_REAL_STYLED_PLAYER_CI_SOURCE_GATE_PASS",
    "ForgeR1034StyledPlayerScreenAdapter.stage(",
    "R1034_REAL_CPP_PLAYER_SOURCE_STYLE_STAGED",
    "r1034NativeStyleStaged",
    "ForgeR1034StyledPlayerScreenAdapter.drawVerified(",
    "r301EspNative.screenStylePlan(r303LastReceipt,source)",
    "R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS",
    "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS",
    "r1034RenderedStyledFrames!=64",
    "originalGuiSettings=UNVERIFIED",
    "originalClientSettings=UNVERIFIED",
 ),
 "renderer":(
    "public static void drawStyled(",
    "frame.projectStyledSource(geometry,style)",
    "GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS)",
    "GL11.glPopAttrib();",
 ),
 "native":(
    "public void stageScreenStyle(",
    "public SourceStylePlan screenStylePlan(",
    "nativeStageScreenStyle(handle,",
    "nativeScreenStyleRows(handle,",
    "p.uuid.equals(original.uuid)",
 ),
 "jni":(
    "EspNativeReadOnlyPreview_nativeStageScreenStyle",
    "s.source_phase!=0",
    "s.staged_style=true",
    "EspNativeReadOnlyPreview_nativeScreenStyleRows",
    "s.source_phase!=7",
    "row.source_rgb_known",
 ),
 "gradle":(
    "if(project.hasProperty('r1034StyledPlayerScreenCi'))",
    'System.getenv(\'SLINKYWINKY_R1034_STYLED_SCREEN_CI\') != \'1\'',
    "project.hasProperty('r1027RealPlayerScreenCi')",
    "client.jvmArgs('-Dslinkywinky.r1034StyledPlayerScreenCi=true')",
 ),
 "driver":(
    "export SLINKYWINKY_R1034_STYLED_SCREEN_CI=1",
    "-Pr1027RealPlayerScreenCi -Pr1034StyledPlayerScreenCi runClient --stacktrace",
    'await_marker "R1034_REAL_STYLED_PLAYER_CI_SOURCE_GATE_PASS"',
    'await_marker "R1034_REAL_CPP_PLAYER_SOURCE_STYLE_STAGED"',
    'await_marker "R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS"',
    'await_marker "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS"',
    "originalGuiSettings=UNVERIFIED",
    "originalClientSettings=UNVERIFIED",
 ),
 "workflow":(
    "name: R1035 real Minecraft first-party R299 R308 styled Player ESP event7 GL",
    "tools/run_r1034_real_player_style_screen.sh",
    "test_r1034_styled_player_source.py",
    "--profile r1027",
    "cmake --build build-r1027 --target slinkywinky_jni",
    "xvfb-run -a",
    "actions/upload-artifact@v4",
 ),
}
def audit(source):
    errors=[]
    for key,terms in REQUIRED.items():
        data=source.get(key,"")
        for needle in terms:
            if needle not in data:errors.append(key+" missing "+needle)
    adapter=source.get("adapter","")
    # R1056 has a deliberately separate second-world style source with
    # another valid dummy UUID row. Require R1034's FIRST original style
    # method to remain fail-closed, rather than borrowing that newer row.
    original_stage=(
        adapter.split("public static boolean stage(",1)[-1].split(
            "public static boolean stageSecondWorld(",1)[0]
        if "public static boolean stage(" in adapter else "")
    if "row.uuid,0,false,.25f,.75f,.95f" not in original_stage:
        errors.append("R1034 original style roster must keep neutral dummy flags")
    for needle in ("nativeSession.stageScreenStyle(observed,source,diagnostic,styles);",
                   "ForgePlayerEspScreenRenderer.drawStyled(frame,geometry,style,partialTicks)"):
        if adapter.count(needle)!=1:errors.append("adapter exact source stage/draw "+needle)
    preview=source.get("preview","")
    staged=preview.find("ForgeR1034StyledPlayerScreenAdapter.stage(")
    zero=preview.find("r301EspNative.sourceEvent(nativeReceipt,0)")
    if staged<0 or zero<0 or staged>=zero:
        errors.append("R308 must stage before C++ event0, never after")
    if preview.count("R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS")!=1:
        errors.append("R308 first positive source only once")
    if preview.count("R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS")!=1:
        errors.append("R308 64 real GL frames success marker once")
    # R1043's *different* teardown-path check may also use this test
    # condition. Require the exact R1035 64-frame renderer branch.
    rendered=preview.split("if(++r1027Positive2DFrames==64)",1)[-1]
    if "if(++r1027Positive2DFrames==64)" not in preview or (
            "r1034RenderedStyledFrames!=64" not in rendered):
        errors.append("R1035 exact 64 styled GL acceptance guard missing")
    if "R1034_STYLED_SCREEN_CI && r1034NativeStyleStaged" not in preview:
        errors.append("no pre-fixture empty NativeScreenPlan style draw")
    # Keep the older normal Forge preview exactly unstyled without
    # diagnostic environment consent and source identity.
    if "ForgePlayerEspScreenRenderer.drawStyled(" in preview:
        errors.append("unsafe direct original source-style enablement")
    gradle=source.get("gradle","")
    if gradle.count("client.jvmArgs('-Dslinkywinky.r1034StyledPlayerScreenCi=true')")!=1:
        errors.append("single isolated styled JVM consent")
    # Independent style opt-in is the final explicit Gradle gate,
    # not the benign earlier branch that passes an authorized JVM flag.
    style_gate="\nif(project.hasProperty('r1034StyledPlayerScreenCi')) {"
    scoped_gate=(gradle.rsplit(style_gate,1)[-1].split("\n}\n",1)[0]
                 if style_gate in gradle else "")
    if gradle.count(style_gate)!=1 or not scoped_gate:
        errors.append("R1034 exclusive CI Gradle source gate missing")
    else:
        for needle in (
            "project.hasProperty('r1027RealPlayerScreenCi')",
            "System.getenv('GITHUB_ACTIONS') != 'true'",
            "System.getenv('SLINKYWINKY_R1034_STYLED_SCREEN_CI') != '1'",
            "project.hasProperty('r861RealItemEspCi')",
            "throw new GradleException('R1034 independent styled Player ESP CI refused')",
        ):
            if needle not in scoped_gate:
                errors.append("R1034 scoped styled Gradle admission lost "+needle)
    # C++ also has an earlier *unstyled* R306 source event7 gate.
    # Require the *R308* nativeScreenStyleRows read to retain its own
    # source event7 requirement, not just another method's copy.
    jni=source.get("jni","")
    style_entry="Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows("
    if style_entry not in jni or "s.source_phase!=7" not in jni.split(style_entry,1)[1]:
        errors.append("R308 styled JNI phase7-specific guard missing")
    for key in ("adapter","preview","gradle"):
        for bad in ("originalCommercialPixels=VERIFIED",
                    "originalClientSettings=VERIFIED",
                    "originalMultiplayerPlayer=VERIFIED",
                    "all66ModulesReconstructed=1"):
            if bad in source.get(key,""):errors.append("unverified client claim "+bad)
    # A real-game shell guard must contain forbidden receipt labels
    # to reject them: these are negative matches, not asserted success.
    # Do not misclassify defensive literals as fabricated game claims.
    driver=source.get("driver","")
    for guard in ("originalCommercialPixels=VERIFIED",
                  "originalEvent7=VERIFIED",
                  "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS"):
        if guard not in driver:
            errors.append("missing explicit negative-source or positive-frame guard "+guard)
    return errors


class StyledRealPlayerSource(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={name:(ROOT/path).read_text(encoding="utf-8")
                  for name,path in P.items()}
    def test_strict_real_source_contract(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new):
        src=dict(self.good)
        self.assertIn(old,src[key])
        src[key]=src[key].replace(old,new,1)
        self.assertTrue(audit(src),(key,old,new))
    def test_real_native_style_stage_mandatory(self):
        self.deny("adapter","nativeSession.stageScreenStyle(observed,source,diagnostic,styles);",
                  "pretendStageStyles();")
    def test_only_exact_dummy_uuid(self):
        self.deny("adapter",'"bc748516-34b8-4d01-a2fe-34106d2ab5fc"',
                  '"00000000-0000-0000-0000-000000000001"')
    def test_deny_unapproved_ci(self):
        self.deny("adapter",'SLINKYWINKY_R1034_STYLED_SCREEN_CI',
                  'R1034_ALWAYS_ON')
    def test_deny_fake_original_name_palette(self):
        self.deny("adapter","row.uuid,0,false,.25f,.75f,.95f",
                  "row.uuid,0,true,.25f,.75f,.95f")
    def test_native_manual_style_not_automatic_original(self):
        self.deny("adapter","1,false,false,true,true,true,true,LINE_WIDTH",
                  "0,false,false,true,true,true,true,LINE_WIDTH")
    def test_native_style_has_verified_rgb(self):
        self.deny("adapter","Math.abs(row.red-RED)>.00001f",
                  "Math.abs(row.red-RED)>99f")
    def test_native_style_health_and_fill(self):
        self.deny("adapter","style.filled||!style.hurtEffect",
                  "false||false")
    def test_source_stage_not_after_event0(self):
        self.deny("preview","ForgeR1034StyledPlayerScreenAdapter.stage(",
                  "fakeStageAdapter.stage(")
    def test_native_screen_style_plan_required(self):
        self.deny("preview","r301EspNative.screenStylePlan(r303LastReceipt,source)",
                  "fakeNativeSourceStylePlan()")
    def test_source_row_aligned_gl_render_required(self):
        self.deny("adapter","ForgePlayerEspScreenRenderer.drawStyled(frame,geometry,style,partialTicks)",
                  "FakeRenderer.drawStyled(frame,geometry,style,partialTicks)")
    def test_64_real_styled_gl_frames_required(self):
        anchor="if(++r1027Positive2DFrames==64)"
        before,scoped=self.good["preview"].split(anchor,1)
        self.assertIn("r1034RenderedStyledFrames!=64",scoped)
        modified=dict(self.good)
        modified["preview"]=before+anchor+scoped.replace(
            "r1034RenderedStyledFrames!=64",
            "r1034RenderedStyledFrames!=1",1)
        self.assertTrue(audit(modified))
    def test_styled_pass_marker_cannot_be_forged(self):
        self.deny("preview","R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS",
                  "R1035_FAKE_STYLED_PASS")
    def test_true_real_game_render_required(self):
        self.deny("driver","-Pr1027RealPlayerScreenCi -Pr1034StyledPlayerScreenCi runClient --stacktrace",
                  "-Pr1027RealPlayerScreenCi echo_not_game")
    def test_real_game_acceptance_await_required(self):
        self.deny("driver",'await_marker "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS"',
                  'await_marker "R1035_FAKE_PASS"')
    def test_shell_guard_must_reject_forged_commercial_parity(self):
        self.deny("driver","originalCommercialPixels=VERIFIED",
                  "ordinary_fixture_is_original")
    def test_shell_guard_must_reject_forged_source_event7(self):
        self.deny("driver","originalEvent7=VERIFIED",
                  "ordinary_forge_dispatch_is_original")
    def test_source_style_original_client_not_claimed(self):
        src=dict(self.good);src["adapter"]+="\noriginalClientSettings=VERIFIED\n"
        self.assertTrue(audit(src))
    def test_no_normal_untested_styled_enablement(self):
        src=dict(self.good);src["preview"]+="\nForgePlayerEspScreenRenderer.drawStyled();\n"
        self.assertTrue(audit(src))
    def test_deny_native_missing_phase7(self):
        marker="Java_dev_slinkywinky_EspNativeReadOnlyPreview_nativeScreenStyleRows("
        source=self.good["jni"]
        self.assertIn(marker,source)
        prefix,style=source.split(marker,1)
        self.assertIn("s.source_phase!=7",style)
        changed=dict(self.good)
        changed["jni"]=prefix+marker+style.replace(
            "s.source_phase!=7","s.source_phase<0",1)
        self.assertTrue(audit(changed))
    def test_deny_native_missing_selected_color(self):
        self.deny("jni","row.source_rgb_known","fakeRowColor")
    def test_deny_windowless_game_ci(self):
        self.deny("workflow","xvfb-run -a","echo bypass_frame_render")
    def test_deny_normal_profile_ci(self):
        marker="\nif(project.hasProperty('r1034StyledPlayerScreenCi')) {"
        source=self.good["gradle"]
        self.assertIn(marker,source)
        before,scoped=source.rsplit(marker,1)
        changed=dict(self.good)
        changed["gradle"]=before+"\nif(false) {"+scoped
        self.assertTrue(audit(changed))
    def test_deny_styled_ci_unauthorized_second_profile(self):
        marker="\nif(project.hasProperty('r1034StyledPlayerScreenCi')) {"
        before,scoped=self.good["gradle"].rsplit(marker,1)
        self.assertIn("System.getenv('SLINKYWINKY_R1034_STYLED_SCREEN_CI') != '1'",scoped)
        changed=dict(self.good)
        changed["gradle"]=before+marker+scoped.replace(
            "System.getenv('SLINKYWINKY_R1034_STYLED_SCREEN_CI') != '1'",
            "false",1)
        self.assertTrue(audit(changed))
    def test_source_style_actual_gl_renderer_required(self):
        self.deny("renderer","public static void drawStyled(",
                  "public static void fakeDrawStyled(")

if __name__=="__main__":
    unittest.main()
