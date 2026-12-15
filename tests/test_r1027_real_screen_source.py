"""R1027-R1029: real Forge event7 Player ESP 2D screen source gates.

Offline adversarial tests. Never count fixture tests as in-game evidence
or claim commercial original Slinky pixel parity.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
 "fixture":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR1027RealPlayerScreenFixture.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "screen":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePlayerEspScreenRenderer.java",
 "projection":"java/dev/slinkywinky/PlayerEspScreenProjection.java",
 "native":"java/dev/slinkywinky/EspNativeReadOnlyPreview.java",
 "gradle":"experimental/forge189/build.gradle",
 "driver":"tools/run_r1027_real_player_screen.sh",
 "assets":"tools/prefetch_r925_minecraft189_assets.py",
 "forensics":"tools/collect_r785_minecraft_forensics.py",
 "workflow":".github/workflows/r1029-real-player-screen-jni-gl.yml",
}
REQUIRED={
 "fixture":(
    "public final class ForgeR1027RealPlayerScreenFixture",
    'slinkywinky.r1027RealPlayerScreenCi',
    "new EntityOtherPlayerMP(",
    'new GameProfile(FIXTURE_UUID,"R1027Dummy")',
    "mc.theWorld.addEntityToWorld(ENTITY_ID,candidate)",
    "mc.theWorld.playerEntities.contains(candidate)",
    "candidate.setHealth(12.0f)",
    "candidate.setAbsorptionAmount(2.0f)",
    "Math.toRadians(mc.thePlayer.rotationYaw)",
    "R1027_REAL_CLIENT_PLAYER_FIXTURE_INSERTED",
    "SLINKYWINKY_R1027_PLAYER_SCREEN_CI",
    '"R307Offline".equals(client.getSession().getUsername())',
    "slinkywinky-r307-independent-forge-R1027CI",
 ),
 "preview":(
    "if(R1027_REAL_SCREEN_CI) {",
    "new ForgeR1027RealPlayerScreenFixture(Minecraft.getMinecraft())",
    "R1027_REAL_PLAYER_SCREEN_CI_SOURCE_GATE_PASS",
    "R1027_REAL_CPP_PLAYER_EVENT18_ROWS_READY",
    "r301EspNative.sourceEvent(r303LastReceipt,7)",
    "r306Camera.camera.projectSource(source)",
    "ForgePlayerEspScreenRenderer.drawSource(",
    "org.lwjgl.opengl.GL11.glGetError()",
    "r1027NativeScreenSeen && source.players.size()==1",
    "rects.size()==1",
    "R1028_REAL_PLAYER_EVENT7_NATIVE_SCREEN_PASS",
    "R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS",
    "R1029_REAL_PLAYER_SCREEN_GL_ABORT",
    "originalEvent7=UNVERIFIED",
    "originalCommercialPixels=UNVERIFIED",
    "Math.abs(player.health-expected)>.01f",
    "Math.abs(player.absorption-(2.0f/12.0f))>.01f",
    "if(++r1027Positive2DFrames==64)",
 ),
 "screen":(
    "public static void drawSource(",
    "GL11.glPushAttrib(GL11.GL_ALL_ATTRIB_BITS)",
    "GL11.glPopAttrib();",
    "sourceHealthSegments(",
    "private static final IntBuffer VIEWPORT=BufferUtils.createIntBuffer(16);",
    "GL11.glGetInteger(GL11.GL_VIEWPORT,VIEWPORT);",
    "VIEWPORT.get(viewport);",
 ),
 "projection":(
    "projectSource(",
    "sourceHealthSegments(",
    "sourceVisibleBounds(",
 ),
 "native":(
    "public ScreenPlan playerScreenPlan(",
    "nativePlayerScreenRows(",
    "source!=lastSource",
    "out[1]!=source.playerRows",
 ),
 "gradle":(
    "if (project.hasProperty('r1027RealPlayerScreenCi')) {",
    "System.getenv('SLINKYWINKY_R1027_PLAYER_SCREEN_CI') != '1'",
    "project.hasProperty('r1022RealPlayerEspCi')",
    "'slinkywinky-r307-independent-forge-R1027CI'",
    "new File(nativeDir,'libslinkywinky_jni.so').isFile()",
    "'-Dslinkywinky.r305SourcePhaseTest=true'",
    "'-Dslinkywinky.r306PlayerScreenRenderProbe=true'",
    "'-Dslinkywinky.r307SourceScreenGeometryTest=true'",
    "'-Dslinkywinky.r1027RealPlayerScreenCi=true'",
    "client.args('--username','R307Offline'",
 ),
 "driver":(
    "SLINKYWINKY_R1027_PLAYER_SCREEN_CI=1",
    "R305_SOURCE_RENDER_FAIL|R305_SOURCE_DISPATCH_FAIL",
    "-Pr1027RealPlayerScreenCi runClient --stacktrace",
    'await_marker "R1027_REAL_CLIENT_PLAYER_FIXTURE_INSERTED"',
    'await_marker "R1027_REAL_CPP_PLAYER_EVENT18_ROWS_READY"',
    'await_marker "R1028_REAL_PLAYER_EVENT7_NATIVE_SCREEN_PASS"',
    'await_marker "R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS"',
    "projection=R307_source_eight_corners",
    "originalCommercialPixels=UNVERIFIED",
    "abs(float(overlay.group(3))-(14/22))>.01",
    "abs(float(overlay.group(4))-(2/12))>.01",
 ),
 "assets":(
    'choices=("r861","r738","r1022","r1027")',
    'os.getenv("SLINKYWINKY_R1027_PLAYER_SCREEN_CI")!="1"',
 ),
 "forensics":(
    '"r1027":"slinkywinky-r307-independent-forge-R1027CI"',
    '"r1027":"R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS"',
 ),
 "workflow":(
    "name: R1029 real Minecraft Player ESP R299 JNI event7 source 2D GL",
    "tools/run_r1027_real_player_screen.sh",
    "test_r1027_real_screen_source.py",
    "--profile r1027",
    "cmake --build build-r1027 --target slinkywinky_jni",
    "xvfb-run -a",
    "actions/upload-artifact@v4",
 ),
}

def audit(src):
    failures=[]
    for key,terms in REQUIRED.items():
        data=src.get(key,"")
        for needle in terms:
            if needle not in data:failures.append(key+" missing "+needle)
    if src.get("projection","").count("projectSource(")!=2:
        failures.append("both source projection definition and call must remain")
    if src.get("native","").count("nativePlayerScreenRows(")!=2:
        failures.append("both original C++ JNI screen declaration and call required")
    fixture=src.get("fixture","")
    if fixture.count("mc.theWorld.addEntityToWorld(ENTITY_ID,candidate)")!=1:
        failures.append("exact one isolated real WorldClient fixture insertion")
    preview=src.get("preview","")
    for needle in (
        "R1027_REAL_CPP_PLAYER_EVENT18_ROWS_READY",
        "R1028_REAL_PLAYER_EVENT7_NATIVE_SCREEN_PASS",
        "R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS",
        "if(++r1027Positive2DFrames==64)",
    ):
        if preview.count(needle)!=1:failures.append("unique source witness "+needle)
    if preview.count("org.lwjgl.opengl.GL11.glGetError()")!=2:
        failures.append("both original-game pre/post GL error guards are mandatory")
    gradle=src.get("gradle","")
    gate="if (project.hasProperty('r1027RealPlayerScreenCi')) {"
    section=gradle.split(gate,1)[1].split("\n}\n",1)[0] if gate in gradle else ""
    for term in (
        "project.hasProperty('r861RealItemEspCi')",
        "project.hasProperty('r1022RealPlayerEspCi')",
        "'slinkywinky-r307-independent-forge-R1027CI'",
        "client.args('--username','R307Offline'",
        "System.getenv('SLINKYWINKY_R1027_PLAYER_SCREEN_CI') != '1'",
        "'-Dslinkywinky.r307SourceScreenGeometryTest=true'",
    ):
        if term not in section:failures.append("scoped R1027 Gradle source missing "+term)
    if src.get("driver","").count('await_marker "R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS"')!=1:
        failures.append("actual game 64-frame receipt await absent")
    for key in ("fixture","preview","screen","projection","native","gradle"):
        for bad in ("originalCommercialPixels=VERIFIED",
                    "originalEvent7=VERIFIED",
                    "originalNetworkPlayer=VERIFIED",
                    "fullOriginalParity=PASS"):
            if bad in src.get(key,""):failures.append("false commercial parity "+bad)
    return failures

class R1029RealPlayerEvent7Screen(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={key:(ROOT/path).read_text(encoding="utf-8")
                  for key,path in P.items()}
    def test_exact_repo_source_contract(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new,scoped=False):
        f=dict(self.good)
        source=f[key]
        if scoped:
            marker="if (project.hasProperty('r1027RealPlayerScreenCi')) {"
            left,right=source.split(marker,1)
            self.assertIn(old,right)
            f[key]=left+marker+right.replace(old,new,1)
        else:
            self.assertIn(old,source)
            f[key]=source.replace(old,new,1)
        self.assertTrue(audit(f),(key,old,new))
    def test_only_real_client_world_player_eligible(self):
        self.deny("fixture","mc.theWorld.addEntityToWorld(ENTITY_ID,candidate)",
                  "fakeWorld.injectNpc(candidate)")
    def test_actual_entityotherplayermp_required(self):
        self.deny("fixture","new EntityOtherPlayerMP(",
                  "new SyntheticNativeRow(")
    def test_correct_fake_profile_admission(self):
        self.deny("fixture",'"R307Offline".equals(client.getSession().getUsername())',
                  '"yourUserName".equals(client.getSession().getUsername())')
    def test_client_fixture_has_real_health(self):
        self.deny("fixture","candidate.setHealth(12.0f)","candidate.setHealth(20.0f)")
    def test_client_fixture_has_real_absorption(self):
        self.deny("fixture","candidate.setAbsorptionAmount(2.0f)",
                  "candidate.setAbsorptionAmount(0.0f)")
    def test_native_r299_event18_rows_required(self):
        self.deny("preview","R1027_REAL_CPP_PLAYER_EVENT18_ROWS_READY",
                  "R1027_FAKE_SOURCE")
    def test_actual_source_event7_required(self):
        self.deny("preview","r301EspNative.sourceEvent(r303LastReceipt,7)",
                  "r301EspNative.sourceEvent(r303LastReceipt,6)")
    def test_source_geometry_not_approximated_diagnostic(self):
        self.deny("preview","r306Camera.camera.projectSource(source)",
                  "r306Camera.camera.project(source)")
    def test_real_gl_draw_required(self):
        self.deny("preview","ForgePlayerEspScreenRenderer.drawSource(",
                  "fakeRenderer.drawSource(")
    def test_before_gl_guard_required(self):
        self.deny("preview","org.lwjgl.opengl.GL11.glGetError()",
                  "mockGL.getError()")
    def test_64_nonempty_frames_exact(self):
        self.deny("preview","if(++r1027Positive2DFrames==64)",
                  "if(++r1027Positive2DFrames==640000)")
    def test_health_normalization_required(self):
        self.deny("preview","Math.abs(player.health-expected)>.01f",
                  "Math.abs(player.health-expected)>20.0f")
    def test_2d_rect_must_be_visible(self):
        self.deny("preview","rects.size()==1",
                  "rects.size()>=0")
    def test_r1033_lwjgl_generic_viewport_requires_16_int_scratch(self):
        self.deny("screen","private static final IntBuffer VIEWPORT=BufferUtils.createIntBuffer(16);",
                  "private static final IntBuffer VIEWPORT=BufferUtils.createIntBuffer(4);")
    def test_r1033_real_gl_viewport_query_not_fabricated(self):
        self.deny("screen","GL11.glGetInteger(GL11.GL_VIEWPORT,VIEWPORT);",
                  "System.out.println(\"pretend GL_VIEWPORT accepted\");")
    def test_r1033_reads_only_actual_four_viewport_values(self):
        self.deny("screen","VIEWPORT.get(viewport);",
                  "VIEWPORT.get(new int[16]);")
    def test_r1033_fail_fast_on_real_render_abort(self):
        self.deny("driver","R305_SOURCE_RENDER_FAIL|R305_SOURCE_DISPATCH_FAIL",
                  "fake_source_errors_ignored")
    def test_original_screen_geometry_required(self):
        self.deny("screen","public static void drawSource(",
                  "public static void fakeDrawSource(")
    def test_world_camera_8corner_projection_required(self):
        self.deny("projection","projectSource(",
                  "fakeProjection(")
    def test_native_sourced_screen_rows_required(self):
        self.deny("native","nativePlayerScreenRows(",
                  "fakeNativeRows(")
    def test_gradle_profile_cannot_borrow_new_r1034_overlap_gate(self):
        self.deny("gradle","project.hasProperty('r1022RealPlayerEspCi')",
                  "project.hasProperty('neverHappens')",scoped=True)
    def test_gradle_profile_cannot_use_item_ci(self):
        self.deny("gradle","project.hasProperty('r861RealItemEspCi')",
                  "project.hasProperty('neverHappens')",scoped=True)
    def test_gradle_cannot_use_original_username(self):
        self.deny("gradle","client.args('--username','R307Offline'",
                  "client.args('--username','real-user'",scoped=True)
    def test_r307_source_enablement_cannot_be_removed(self):
        self.deny("gradle","'-Dslinkywinky.r307SourceScreenGeometryTest=true'",
                  "'-Dslinkywinky.r307SourceScreenGeometryTest=false'",scoped=True)
    def test_actual_game_run_required(self):
        self.deny("driver","-Pr1027RealPlayerScreenCi runClient --stacktrace",
                  "-Pr1027RealPlayerScreenCi mockRunClient")
    def test_real_game_acceptance_marker_required(self):
        self.deny("driver",'await_marker "R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS"',
                  'await_marker "R1029_FAKE_PLAYER_2D_DONE"')
    def test_distinct_official_mojang_asset_consent(self):
        self.deny("assets",'os.getenv("SLINKYWINKY_R1027_PLAYER_SCREEN_CI")!="1"',
                  'os.getenv("SLINKYWINKY_R1022_PLAYER_CI")!="1"')
    def test_exact_forensic_profile_mapping_required(self):
        self.deny("forensics",'"r1027":"slinkywinky-r307-independent-forge-R1027CI"',
                  '"r1027":"ordinary-minecraft-user-profile"')
    def test_real_game_ci_job_cannot_be_skipped(self):
        self.deny("workflow","xvfb-run -a","echo skip_x11_game")
    def test_commercial_pixel_parity_claim_refused(self):
        f=dict(self.good);f["preview"]+="\noriginalCommercialPixels=VERIFIED\n"
        self.assertTrue(audit(f))

if __name__=="__main__":
    unittest.main()
