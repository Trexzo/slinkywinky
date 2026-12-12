"""R1056: two *different* first-party native R308 styles across two
real Minecraft 1.8.9 WorldClient instances using SAME JNI handle.
Source and mutation checks cannot substitute for real-game CI.
All palettes synthetic test fixtures, not original Slinky settings.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
"preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
"adapter":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR1034StyledPlayerScreenAdapter.java",
"gradle":"experimental/forge189/build.gradle",
"driver":"tools/run_r1056_two_palette_player_style.sh",
"workflow":".github/workflows/r1056-real-player-two-palette-style-jni.yml",
"renderer":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePlayerEspScreenRenderer.java",
"jni":"reference_compat/src/esp_world_snapshot_jni.cpp",
"runner":"tests/test_r1040_minecraft_gl_ci_runner.py",
}
REQUIRED={
"preview":(
 'Boolean.getBoolean("slinkywinky.r1056TwoPaletteCi")',
 "R1056_TWO_WORLD_PALETTE_SOURCE_GATE_PASS",
 '"SLINKYWINKY_R1056_TWO_PALETTE_CI"',
 "R1056_TWO_PALETTE_CI&&r1050CompletedWorlds==1",
 "ForgeR1034StyledPlayerScreenAdapter.stageSecondWorld(",
 "r301EspNative,nativeReceipt,receipt):",
 "R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_SWITCH_STAGED",
 "nativeRgbInput=0.8,0.3,0.15",
 "nativeLineWidthInput=2.25",
 "r301EspNative.screenStylePlan(r303LastReceipt,source)",
 "ForgeR1034StyledPlayerScreenAdapter.drawVerified(",
 "R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_GL_CONFIRMED",
 "rgb=0.8,0.3,0.15",
 "lineWidth=2.25 actualGL=1",
 "r1056SecondPaletteStaged=r1056SecondPaletteGlSeen=false;",
 "r1050CompletedWorlds=2;",
 "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS",
 "r301EspNative!=r1050FirstNativeSession",
 ),
"adapter":(
 "public static boolean stageSecondWorld(",
 "private static void r1056Only(){",
 'SLINKYWINKY_R1056_TWO_PALETTE_CI',
 'Boolean.getBoolean("slinkywinky.r1050TwoWorldStyledCi")',
 'Boolean.getBoolean("slinkywinky.r1056TwoPaletteCi")',
 "R1056_RED=.80f,R1056_GREEN=.30f,R1056_BLUE=.15f",
 "R1056_LINE_WIDTH=2.25f",
 "new EspNativeReadOnlyPreview.SourceStyleSettings(",
 "nativeSession.stageScreenStyle(observed,source,second,styles);",
 "source.players.isEmpty()||source.players.size()>2",
 "observed.generation!=source.generation",
 "self!=1||dummy>1||source.players.size()!=self+dummy",
 "return dummy==1;",
 "Math.abs(style.lineWidth-R1056_LINE_WIDTH)>.00001f",
 "Math.abs(row.red-R1056_RED)>.00001f",
 "Math.abs(row.green-R1056_GREEN)>.00001f",
 "Math.abs(row.blue-R1056_BLUE)>.00001f",
 "frame.projectStyledSource(geometry,style)",
 "ForgePlayerEspScreenRenderer.drawStyled(frame,geometry,style,partialTicks);",
 "original GUI settings",
 ),
"gradle":(
 "if(project.hasProperty('r1056TwoPaletteCi')) {",
 "client.jvmArgs('-Dslinkywinky.r1056TwoPaletteCi=true')",
 "System.getenv('SLINKYWINKY_R1056_TWO_PALETTE_CI') != '1'",
 "!project.hasProperty('r1050TwoWorldStyledCi')",
 "!project.hasProperty('r1043StyledUnloadCi')",
 "!project.hasProperty('r1034StyledPlayerScreenCi')",
 "!project.hasProperty('r1027RealPlayerScreenCi')",
 "R1056 native two-palette world-source CI refused",
 ),
"driver":(
 "SLINKYWINKY_R1056_TWO_PALETTE_CI=1",
 "-Pr1050TwoWorldStyledCi -Pr1056TwoPaletteCi runClient --stacktrace",
 'await_marker "R1056_TWO_WORLD_PALETTE_SOURCE_GATE_PASS"',
 'await_marker "R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_SWITCH_STAGED"',
 'await_marker "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE"',
 'await_marker "R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_GL_CONFIRMED"',
 'await_marker "R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS"',
 'await_marker "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS"',
 "world1NativeRGB=0.2/0.65/0.9",
 "world2NativeRGB=0.8/0.3/0.15",
 "world2NativeWidth=2.25",
 "R1056_REAL_MINECRAFT_189_TWO_PALETTES_NATIVE_JNI_GL_PASS",
 'data.count("R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS source=real_CPP_JNI_R299_R308 styledRows=1 rgb=0.2,0.65,0.9 lineWidth=1.5")!=1',
 'data.count("R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS source=real_CPP_JNI_R299_R308 styledRows=1 rgb=0.8,0.3,0.15 lineWidth=2.25")!=1',
 ),
"workflow":(
 "name: R1056 real Minecraft two native Player ESP palettes across WorldClients",
 "tools/run_r1056_two_palette_player_style.sh",
 "tests/test_r1056_two_palette_source.py",
 'SLINKYWINKY_R1056_TWO_PALETTE_CI: "1"',
 "xvfb-run -a",
 "cmake --build build-r1027 --target slinkywinky_jni",
 "runs-on: ubuntu-24.04",
 ),
"renderer":(
 "public static void drawStyled(",
 "GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS)",
 "GL11.glPopAttrib();",
 ),
"jni":(
 "EspNativeReadOnlyPreview_nativeStageScreenStyle",
 "EspNativeReadOnlyPreview_nativeScreenStyleRows",
 "s.source_phase!=7",
 ),
"runner":(
 ".github/workflows/r1056-real-player-two-palette-style-jni.yml",
 ),
}
def audit(source):
    errors=[]
    for key,needles in REQUIRED.items():
        data=source.get(key,"")
        for needle in needles:
            if needle not in data:errors.append(key+" missing "+needle)
    adapter=source.get("adapter","")
    stage="public static boolean stageSecondWorld("
    scoped=adapter.split(stage,1)[-1].split("private static void r1056Only()",1)[0] if stage in adapter else ""
    if not scoped or "nativeSession.stageScreenStyle(observed,source,second,styles);" not in scoped:
        errors.append("R1056 actual JNI style settings not staged on second world")
    if "new float[]{R1056_RED,R1056_GREEN,R1056_BLUE}" not in scoped:
        errors.append("R1056 second native JNI source RGB not changed")
    # Real R1027 fixture registration can happen after first
    # PlayerTick in the next WorldClient. The first self-only
    # receipt must not abort the temporary world; only a genuine
    # dummy row may authorize the positive native GL witness.
    if ("source.players.isEmpty()||source.players.size()>2" not in scoped or
        "self!=1||dummy>1||source.players.size()!=self+dummy" not in scoped or
        "return dummy==1;" not in scoped):
        errors.append("R1056 world rejoin must admit self-only then require real dummy")
    if "1,false,false,true,true,true,true,R1056_LINE_WIDTH" not in scoped:
        errors.append("R1056 JNI line width not independently restaged")
    preview=source.get("preview","")
    second="R1056_TWO_PALETTE_CI&&r1050CompletedWorlds==1"
    if second not in preview or preview.find("ForgeR1034StyledPlayerScreenAdapter.stageSecondWorld(")>preview.find("r301EspNative.sourceEvent(nativeReceipt,0)"):
        errors.append("world two source style must be staged before native source event0")
    if preview.count("R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_SWITCH_STAGED")!=1 or preview.count("R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_GL_CONFIRMED")!=1:
        errors.append("source-stage and native-style GL witnesses must each be singular")
    if preview.count("r1056SecondPaletteStaged=r1056SecondPaletteGlSeen=false;")!=3:
        errors.append("R1056 style state must be cleared at enable/disable/rejoin")
    if "(!r1056SecondPaletteStaged||" not in preview or "!r1056SecondPaletteGlSeen))" not in preview:
        errors.append("R1056 retirement cannot accept unverified style stage/draw")
    gradle=source.get("gradle","")
    gate="\nif(project.hasProperty('r1056TwoPaletteCi')) {"
    block=(gradle.rsplit(gate,1)[-1].split("\n}\n",1)[0]
           if gate in gradle else "")
    if gradle.count(gate)!=1 or not block:
        errors.append("R1056 standalone final CI Gradle permission gate absent")
    else:
        for needle in (
          "!project.hasProperty('r1050TwoWorldStyledCi')",
          "System.getenv('GITHUB_ACTIONS') != 'true'",
          "System.getenv('SLINKYWINKY_R1056_TWO_PALETTE_CI') != '1'",
          "throw new GradleException('R1056 native two-palette world-source CI refused')",
        ):
            if needle not in block:
                errors.append("R1056 missing independent profile consent "+needle)
    driver=source.get("driver","")
    ordered=[
     'await_marker "R1056_TWO_WORLD_PALETTE_SOURCE_GATE_PASS"',
     'await_marker "R1050_REAL_FIRST_WORLD_NATIVE_EVENT26_RETIRED"',
     'await_marker "R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED world=2"',
     'await_marker "R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_SWITCH_STAGED"',
     'await_marker "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE"',
     'await_marker "R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_GL_CONFIRMED"',
     'await_marker "R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS"',
     'await_marker "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS"',
    ]
    positions=[driver.find(x) for x in ordered]
    if -1 in positions or positions!=sorted(positions):
        errors.append("R1056 genuine ordered native style transition evidence absent")
    for key in ("preview","adapter","gradle"):
        for bad in ("originalClientSettings=VERIFIED",
                    "originalCommercialPixels=VERIFIED",
                    "all66ModulesReconstructed=1"):
            if bad in source.get(key,""):errors.append("original source parity falsely claimed")
    return errors

class DifferentNativeStyleAcrossRealWorlds(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={key:(ROOT/path).read_text(encoding="utf-8") for key,path in P.items()}
    def test_strict_real_native_two_palette_contract(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new,scope=None):
        data=self.good[key]
        start=data.index(scope) if scope else 0
        at=data.find(old,start)
        self.assertGreaterEqual(at,0,(key,old,scope))
        changed=dict(self.good)
        changed[key]=data[:at]+new+data[at+len(old):]
        self.assertTrue(audit(changed),(key,old,new))
    def test_no_fake_native_second_style_stage(self):
        self.deny("adapter","nativeSession.stageScreenStyle(observed,source,second,styles);","pretendStageSecondStyle();")
    def test_alternate_rgb_must_reach_native(self):
        self.deny("adapter","new float[]{R1056_RED,R1056_GREEN,R1056_BLUE}","new float[]{RED,GREEN,BLUE}")
    def test_alternate_line_width_must_reach_native(self):
        self.deny("adapter","1,false,false,true,true,true,true,R1056_LINE_WIDTH","1,false,false,true,true,true,true,LINE_WIDTH")
    def test_real_native_red_read_must_check_alt(self):
        self.deny("adapter","Math.abs(row.red-R1056_RED)>.00001f","Math.abs(row.red-R1056_RED)>99f")
    def test_real_native_green_read_must_check_alt(self):
        self.deny("adapter","Math.abs(row.green-R1056_GREEN)>.00001f","Math.abs(row.green-R1056_GREEN)>99f")
    def test_real_native_blue_read_must_check_alt(self):
        self.deny("adapter","Math.abs(row.blue-R1056_BLUE)>.00001f","Math.abs(row.blue-R1056_BLUE)>99f")
    def test_self_only_source_during_real_world_rejoin_must_not_abort(self):
        self.deny("adapter","source.players.isEmpty()||source.players.size()>2",
                  "source.players.size()!=2",
                  scope="public static boolean stageSecondWorld(")
    def test_positive_world_two_stage_requires_real_dummy(self):
        self.deny("adapter","return dummy==1;","return true;",
                  scope="public static boolean stageSecondWorld(")
    def test_only_one_known_dummy_admitted(self):
        self.deny("adapter",
                  "self!=1||dummy>1||source.players.size()!=self+dummy",
                  "self!=1||dummy>1",
                  scope="public static boolean stageSecondWorld(")
    def test_native_styled_width_must_match(self):
        self.deny("adapter","Math.abs(style.lineWidth-R1056_LINE_WIDTH)>.00001f","Math.abs(style.lineWidth-R1056_LINE_WIDTH)>99f")
    def test_second_world_must_stage_style_in_first_party_jni(self):
        self.deny("preview","ForgeR1034StyledPlayerScreenAdapter.stageSecondWorld(","fakeStageSecondWorld(")
    def test_native_style_event7_source_required(self):
        self.deny("preview","r301EspNative.screenStylePlan(r303LastReceipt,source)","fakeStyleRow()")
    def test_native_second_style_gl_witness(self):
        self.deny("preview","R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_GL_CONFIRMED","R1056_FAKE_SECOND_GL")
    def test_second_style_stage_marker_mandatory(self):
        self.deny("preview","R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_SWITCH_STAGED","R1056_FAKE_SECOND_STAGE")
    def test_second_world_style_state_resets(self):
        self.deny("preview","r1056SecondPaletteStaged=r1056SecondPaletteGlSeen=false;","r1056SecondPaletteStaged=true;")
    def test_ci_requires_extra_gradle_consent(self):
        self.deny("gradle","System.getenv('SLINKYWINKY_R1056_TWO_PALETTE_CI') != '1'","false",scope="\nif(project.hasProperty('r1056TwoPaletteCi')) {")
    def test_ci_requires_prior_two_world_consent(self):
        self.deny("gradle","!project.hasProperty('r1050TwoWorldStyledCi')","false",scope="\nif(project.hasProperty('r1056TwoPaletteCi')) {")
    def test_no_skip_real_second_world_native_gl(self):
        self.deny("driver",'await_marker "R1056_REAL_SECOND_WORLD_CPP_NATIVE_STYLE_GL_CONFIRMED"','await_marker "FAKE_R1056_GL"')
    def test_no_skip_two_native_palette_source_receipts(self):
        self.deny("driver",'data.count("R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS source=real_CPP_JNI_R299_R308 styledRows=1 rgb=0.8,0.3,0.15 lineWidth=2.25")!=1','data.count("R1034_REAL_CPP_R308_NATIVE_STYLE_EVENT7_PASS source=real_CPP_JNI_R299_R308 styledRows=1 rgb=0.8,0.3,0.15 lineWidth=2.25")!=0')
    def test_native_cpp_must_reject_former_world(self):
        self.deny("driver",'await_marker "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE"','await_marker "R1054_FAKE_WORLD_DENIED"')
    def test_real_game_ci_cannot_be_source_only(self):
        self.deny("workflow","xvfb-run -a","echo skipped-real-minecraft")
    def test_stable_legacy_gl_runner(self):
        self.deny("workflow","runs-on: ubuntu-24.04","runs-on: ubuntu-latest")
    def test_actual_first_party_native_jni_build(self):
        self.deny("workflow","cmake --build build-r1027 --target slinkywinky_jni","echo fakeJNI")
    def test_no_original_commercial_palette_claim(self):
        changed=dict(self.good)
        changed["preview"]+="\noriginalClientSettings=VERIFIED\n"
        self.assertTrue(audit(changed))

if __name__=="__main__":
    unittest.main()
