"""R1022–R1024: strict real Forge Player ESP CI source and mutation gates.

Test source only, not a surrogate for a successful actual Minecraft runtime.
"""
import unittest
from pathlib import Path

ROOT=Path(__file__).resolve().parents[1]
P={
 "fixture":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR1022RealPlayerEspFixture.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "renderer":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeEntityEspDebugRenderer.java",
 "sampler":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeEspWorldSnapshotPort.java",
 "native":"java/dev/slinkywinky/EspNativeReadOnlyPreview.java",
 "admission":"java/dev/slinkywinky/R1022PlayerCiAdmission.java",
 "smoke":"tests/java/dev/slinkywinky/R1022PlayerCiAdmissionSmoke.java",
 "gradle":"experimental/forge189/build.gradle",
 "driver":"tools/run_r1022_real_player_esp.sh",
 "assets":"tools/prefetch_r925_minecraft189_assets.py",
 "workflow":".github/workflows/r1024-real-player-esp-jni-gl.yml",
}
REQUIRED={
 "fixture":(
    "new EntityOtherPlayerMP(", "mc.theWorld.addEntityToWorld(ENTITY_ID,candidate)",
    "mc.theWorld.playerEntities.contains(candidate)",
    "new GameProfile(FIXTURE_UUID,\"R1022Dummy\")",
    "candidate.setHealth(12.0f)", "candidate.setAbsorptionAmount(2.0f)",
    "candidate.hurtTime=3", "R1022_REAL_CLIENT_PLAYER_FIXTURE_INSERTED",
    "R1022_REAL_PLAYER_ESP_FIXTURE_ABORT", "GITHUB_ACTIONS",
    "SLINKYWINKY_R1022_PLAYER_CI",
 ),
 "preview":(
    "R1022PlayerCiAdmission.check(", "new ForgeR1022RealPlayerEspFixture(",
    "R1022_REAL_PLAYER_ESP_CI_SOURCE_GATE_PASS",
    "R1022_EXACT_R300_PLAYER_CI_ADMISSION",
    "R1022_REAL_CPP_JNI_PLAYER_SOURCE_ROWS_READY",
    "ForgeEntityEspDebugRenderer.drawVerifiedPlayers(entities)",
    "R1023_REAL_JNI_PLAYER_HEALTH_PASS",
    "R1024_REAL_MINECRAFT_189_PLAYER_ESP_JNI_GL_CI_PASS",
    "R1024_REAL_PLAYER_ESP_GL_ABORT",
    "Math.abs(first.health-expected)>.01f",
    "Math.abs(first.absorption-(2.0f/12.0f))>.01f",
    "nativeReceipt.playerRows>0", "R1022_REAL_PLAYER_CI",
    "if(r1022NonemptyGlFrames==64)",
 ),
 "renderer":(
    "drawVerifiedPlayers(", "plan.players.isEmpty()",
    "GL11.glGetError()", "draw(plan,true);",
    "R1023 first-party player JNI GL error",
 ),
 "sampler":(
    "for(EntityPlayer e:world.playerEntities)",
    "at(e.prevPosX,e.prevPosY,e.prevPosZ)",
    "e.getHealth(),e.getMaxHealth(),e.getAbsorptionAmount(),e.hurtTime",
 ),
 "native":("nativeEntityPlan","PlayerDraw"),
 "admission":(
    "EXCLUSIVE_R1022_PLAYER_CI_CONSENT_MISSING",
    "REQUIRED_FIRST_PARTY_R299_SOURCE_MISSING",
    "CONFLICTING_REAL_GAME_MODULE_PROFILE",
    "R1022_NOT_EXACT_CANONICAL_TEMP_CHILD",
    "NAME.equals(game.getName())","game.isDirectory()",
 ),
 "smoke":("for(int flags=0;flags<512;flags++)","denied.get()==511",
          "R1022_JAVA8_PLAYER_CI_ADMISSION_PASS"),
 "gradle":(
    "if (project.hasProperty('r1022RealPlayerEspCi')) {",
    "System.getenv('SLINKYWINKY_R1022_PLAYER_CI') != '1'",
    "project.hasProperty('r861RealItemEspCi')",
    "'slinkywinky-r304-independent-forge-R1022CI'",
    "if(trialRoot.exists())",
    "new File(nativeDir,'libslinkywinky_jni.so').isFile()",
    "'-Dslinkywinky.r1022RealPlayerEspCi=true'",
    "client.args('--username','R304Offline'","'-Xmx1536m'",
 ),
 "driver":(
    "-Pr1022RealPlayerEspCi runClient --stacktrace",
    "R1022_REAL_CLIENT_PLAYER_FIXTURE_INSERTED",
    'await_marker "R1022_REAL_CPP_JNI_PLAYER_SOURCE_ROWS_READY"',
    "R1023_REAL_JNI_PLAYER_HEALTH_PASS",
    "R1024_REAL_MINECRAFT_189_PLAYER_ESP_JNI_GL_CI_PASS",
    "originalCommercialRenderer=UNVERIFIED",
    "abs(float(health.group(2))-(14/22))>.01",
    "abs(float(health.group(3))-(2/12))>.01",
    "int(health.group(4))>10",
    "R1032_REAL_PLAYER_HURT_DECAY_ACCEPTED",
 ),
 "assets":(
    'choices=("r861","r738","r1022","r1027")',
    'os.getenv("SLINKYWINKY_R1022_PLAYER_CI")!="1"',
 ),
 "workflow":(
    "name: R1024 actual Minecraft 1.8.9 native Player ESP JNI GL",
    "tools/run_r1022_real_player_esp.sh",
    "R1022PlayerCiAdmissionSmoke",
    "--profile r1022",
    "cmake --build build-r1022 --target slinkywinky_jni",
    "xvfb-run -a",
    "test_r1022_real_player_source.py",
 ),
}
def audit(source):
    errors=[]
    for key,reqs in REQUIRED.items():
        data=source.get(key,"")
        for needle in reqs:
            if needle not in data:errors.append(key+" missing "+needle)
    fixture=source.get("fixture","")
    if fixture.count("mc.theWorld.addEntityToWorld(ENTITY_ID,candidate)")!=1:
        errors.append("client fixture world write must be exactly once in source")
    preview=source.get("preview","")
    if preview.count("ForgeEntityEspDebugRenderer.drawVerifiedPlayers(entities)")!=1:
        errors.append("one real native Player GL integration")
    if preview.count("R1024_REAL_MINECRAFT_189_PLAYER_ESP_JNI_GL_CI_PASS")!=1:
        errors.append("one final real-player GL witness")
    # A legacy R861 profile in this same Gradle file has similar tokens.
    # Check the *new* profile's exact source block, not an earlier match.
    gradle=source.get("gradle","")
    start=gradle.find("if (project.hasProperty('r1022RealPlayerEspCi')) {")
    section=gradle[start:].split("\n}\n",1)[0] if start>=0 else ""
    for needle in (
        "project.hasProperty('r861RealItemEspCi')",
        "client.args('--username','R304Offline'",
        "'slinkywinky-r304-independent-forge-R1022CI'",
        "if(trialRoot.exists())",
        "new File(nativeDir,'libslinkywinky_jni.so').isFile()",
        "'-Dslinkywinky.r1022RealPlayerEspCi=true'",
    ):
        if needle not in section:
            errors.append("R1022 scoped Gradle profile lost "+needle)
    # R1027 introduces another positive playerRows condition; verify
    # the exact R1022 branch rather than an arbitrary earlier match.
    exact="if(R1022_REAL_PLAYER_CI && nativeReceipt.rawPlayers>=2 &&\n                   nativeReceipt.playerRows>0 && !r1022NativePlayerSeen)"
    if exact not in preview:
        errors.append("R1022 original positive JNI Player ESP row gate drift")
    if preview.count("if(r1022NonemptyGlFrames==64)")!=1:
        errors.append("R1024 finite live-render retirement no longer exact")
    if "first.hurtTime<1" in preview:
        errors.append("R1030 genuine Minecraft client ticks may legitimately decay hurt animation")
    driver=source.get("driver","")
    if driver.count('await_marker "R1022_REAL_CPP_JNI_PLAYER_SOURCE_ROWS_READY"')!=1:
        errors.append("R1022 exact live JNI player row await missing")
    if driver.count("R1022_REAL_CPP_JNI_PLAYER_SOURCE_ROWS_READY")!=3:
        errors.append("R1022 real JNI player provenance receipt count drift")
    for key in ("fixture","preview","renderer","gradle"):
        for bad in ("originalCommercialRenderer=VERIFIED",
                    "originalNetworkPlayer=VERIFIED",
                    "fullOriginalParity=PASS"):
            if bad in source.get(key,""):errors.append(key+" false parity claim "+bad)
    return errors


class RealPlayerEspSource(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8") for k,p in P.items()}
    def test_exact_native_source(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new):
        f=dict(self.good)
        self.assertIn(old,f[key])
        f[key]=f[key].replace(old,new,1)
        self.assertTrue(audit(f),(key,old,new))
    def test_client_world_entity_is_genuine(self):
        self.deny("fixture","mc.theWorld.addEntityToWorld(ENTITY_ID,candidate)",
                  "fakeWorld.injectNpc(candidate)")
    def test_dummy_client_player_only(self):
        self.deny("fixture","new EntityOtherPlayerMP(","new FakeEntityOtherPlayerMP(")
    def test_health_fixture_not_default(self):
        self.deny("fixture","candidate.setHealth(12.0f)","candidate.setHealth(20.0f)")
    def test_absorption_fixture_not_default(self):
        self.deny("fixture","candidate.setAbsorptionAmount(2.0f)","candidate.setAbsorptionAmount(0.0f)")
    def test_native_player_row_required(self):
        self.deny("preview",
                  "if(R1022_REAL_PLAYER_CI && nativeReceipt.rawPlayers>=2 &&\n                   nativeReceipt.playerRows>0 && !r1022NativePlayerSeen)",
                  "if(R1022_REAL_PLAYER_CI && nativeReceipt.rawPlayers>=2 &&\n                   nativeReceipt.playerRows>=0 && !r1022NativePlayerSeen)")
    def test_native_gl_renderer_required(self):
        self.deny("preview","ForgeEntityEspDebugRenderer.drawVerifiedPlayers(entities)",
                  "fakePlayerDraw(entities)")
    def test_health_normalization_required(self):
        self.deny("preview","Math.abs(first.health-expected)>.01f",
                  "Math.abs(first.health-expected)>20.0f")
    def test_real_gl_error_required(self):
        self.deny("renderer","R1023 first-party player JNI GL error","fakePlayerGL")
    def deny_scoped_gradle(self,old,new):
        f=dict(self.good)
        key="if (project.hasProperty('r1022RealPlayerEspCi')) {"
        self.assertIn(key,f["gradle"])
        before,scoped=f["gradle"].split(key,1)
        self.assertIn(old,scoped)
        f["gradle"]=before+key+scoped.replace(old,new,1)
        self.assertTrue(audit(f),(old,new))
    def test_no_other_session_allowed(self):
        self.deny_scoped_gradle("client.args('--username','R304Offline'",
                               "client.args('--username','normal-user'")
    def test_no_real_world_profile(self):
        self.deny("gradle","'slinkywinky-r304-independent-forge-R1022CI'",
                  "'normal-minecraft-game'")
    def test_fixture_cannot_run_without_consent(self):
        self.deny("fixture","SLINKYWINKY_R1022_PLAYER_CI",
                  "SLINKYWINKY_FAKE_PLAYER_CI")
    def test_no_old_entity_world_write_overlap(self):
        self.deny_scoped_gradle("project.hasProperty('r861RealItemEspCi')",
                               "project.hasProperty('neverHappens')")
    def test_real_game_must_run(self):
        self.deny("driver","-Pr1022RealPlayerEspCi runClient --stacktrace",
                  "-Pr1022RealPlayerEspCi fakeRunClient")
    def test_synthetic_native_positive_rows_not_allowed(self):
        self.deny("sampler","for(EntityPlayer e:world.playerEntities)",
                  "for(EntityPlayer e:javaFakePlayers)")
    def test_exact_r299_source_required(self):
        self.deny("driver",'await_marker "R1022_REAL_CPP_JNI_PLAYER_SOURCE_ROWS_READY"',
                  'await_marker "R1022_FAKE_JNI_PLAYER_ROWS"')
    def test_64frames_exact_retirement(self):
        self.deny("preview","if(r1022NonemptyGlFrames==64)",
                  "if(r1022NonemptyGlFrames==640000)")
    def test_native_absorption_normalization_required(self):
        self.deny("preview","Math.abs(first.absorption-(2.0f/12.0f))>.01f",
                  "Math.abs(first.absorption-(2.0f/12.0f))>20.0f")
    def test_r1030_does_not_invent_static_positive_hurt_time(self):
        f=dict(self.good)
        f["preview"]=f["preview"].replace(
            "Math.abs(first.health-expected)>.01f",
            "Math.abs(first.health-expected)>.01f || first.hurtTime<1",1)
        self.assertTrue(audit(f))
    def test_real_game_accepts_zero_hurt_tick_decay(self):
        self.deny("driver","int(health.group(4))>10",
                  "int(health.group(4))<1")
    def test_real_game_reports_dynamic_hurt_observation(self):
        self.deny("driver","R1032_REAL_PLAYER_HURT_DECAY_ACCEPTED",
                  "R1032_FAKE_ANIMATION_PROVENANCE")
    def test_asset_consent_is_separate(self):
        self.deny("assets",'os.getenv("SLINKYWINKY_R1022_PLAYER_CI")!="1"',
                  'os.getenv("SLINKYWINKY_R861_ITEM_CI")!="1"')
    def test_wrong_game_dir_rejected(self):
        self.deny("admission","NAME.equals(game.getName())","true")
    def test_java_512_profile_matrix_mandatory(self):
        self.deny("smoke","for(int flags=0;flags<512;flags++)",
                  "for(int flags=0;flags<0;flags++)")
    def test_true_original_network_player_cannot_be_claimed(self):
        f=dict(self.good)
        f["fixture"]+="\noriginalNetworkPlayer=VERIFIED\n"
        self.assertTrue(audit(f))


if __name__=="__main__":
    unittest.main()
