"""R1050: strictly isolated TWO real Minecraft WorldClient JNI trial.

Source contracts intentionally do not claim the game ran; a separate
real Forge 1.8.9 Xvfb/GL workflow MUST produce exact 2-world JNI
event26 + 64 styled frames per world evidence. No commercial parity.
"""
from pathlib import Path
import re
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "fixture":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR1027RealPlayerScreenFixture.java",
 "gradle":"experimental/forge189/build.gradle",
 "driver":"tools/run_r1050_two_world_player_style.sh",
 "workflow":".github/workflows/r1050-real-player-two-world-style-jni.yml",
 "native":"java/dev/slinkywinky/EspNativeReadOnlyPreview.java",
 "sampler":"java/dev/slinkywinky/EspWorldSnapshotSampler.java",
 "runner":"tests/test_r1040_minecraft_gl_ci_runner.py",
}
REQUIRED={
 "preview":(
    'Boolean.getBoolean("slinkywinky.r1050TwoWorldStyledCi")',
    "R1050_SECOND_WORLD_CI_SOURCE_GATE_PASS",
    '"SLINKYWINKY_R1050_TWO_WORLD_CI"',
    "r1050FirstNativeSession=r301EspNative;",
    "r1054RetiredWorldOneReceipt=oldReceipt;",
    "r1050FirstWorld=r303World;",
    "r1050FirstGeneration=oldReceipt.generation;",
    "r1050CompletedWorlds=1;",
    "R1050_REAL_FIRST_WORLD_NATIVE_EVENT26_RETIRED",
    "R1050_REAL_MINECRAFT_SECOND_WORLD_REJOIN_ADMITTED",
    "r1050SecondLaunchTicks>=4",
    'mc.displayGuiScreen(new GuiMainMenu());',
    'mc.launchIntegratedServer("R1050-second-local-only",',
    "R1050_REAL_SECOND_INTEGRATED_WORLD_LAUNCH_REQUESTED",
    "r1050SecondWorldLaunched=true;",
    "R1050_REAL_SECOND_WORLD_CPP_R299_R308_OWNER_READY",
    "r301EspNative!=r1050FirstNativeSession",
    "nativeReceipt.generation<=r1050FirstGeneration",
    "nativeReceipt.worldToken==r1050FirstWorldToken",
    "nativeReceipt.playerToken==r1050FirstPlayerToken",
    "mc.theWorld==r1050FirstWorld",
    "r1050SecondWorldProven=true;",
    "R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS",
    "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE",
    "r301EspNative.assertForeignStyleRejected(",
    "!r1054CrossWorldStyleDenied",
    "r1054RetiredWorldOneReceipt=null;",
    "r1054CrossWorldStyleDenied=false;",
    "r1027Positive2DFrames=r1027ScreenWatchdog=0;",
    "r1034NativeStyleStaged=false;r1034RenderedStyledFrames=0;",
    "r305WorldPhaseGeneration=r305WorldPhaseTick=-1;",
    "r1043WorldUnloadRequested=false;r1043PriorScreen=null;",
    "r301EspNative.assertRetiredScreenStyleBlocked(",
    "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS",
    "oldWorldStylesDenied=1 sameJNISession=1",
    "originalStandaloneLifecycle=UNVERIFIED",
    "r1050CompletedWorlds=2;",
 ),
 "fixture":(
    'Boolean.getBoolean("slinkywinky.r1050TwoWorldStyledCi")',
    '"SLINKYWINKY_R1050_TWO_WORLD_CI"',
    'mc.theWorld==null && mc.thePlayer==null && fixture!=null',
    "r1050UnloadedWorlds>2",
    "sourceWorld=sourcePlayer=null;",
    "fixture=null;inserted=false;ticks=0;",
    "R1050_REAL_PLAYER_FIXTURE_WORLD_RETIRED",
    "R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED",
    "world=\"+(r1050UnloadedWorlds+1)",
    "originalNetworkPlayer=UNVERIFIED",
    'fail("worldOrOwnerChanged")',
 ),
 "gradle":(
    "if(project.hasProperty('r1050TwoWorldStyledCi')) {",
    "client.jvmArgs('-Dslinkywinky.r1050TwoWorldStyledCi=true')",
    "System.getenv('SLINKYWINKY_R1050_TWO_WORLD_CI') != '1'",
    "project.hasProperty('r1043StyledUnloadCi')",
    "project.hasProperty('r1034StyledPlayerScreenCi')",
    "project.hasProperty('r1027RealPlayerScreenCi')",
    "R1050 two-world same-JNI Player ESP CI refused",
 ),
 "driver":(
    "export SLINKYWINKY_R1050_TWO_WORLD_CI=1",
    "-Pr1043StyledUnloadCi -Pr1050TwoWorldStyledCi runClient --stacktrace",
    'await_marker "R1050_REAL_FIRST_WORLD_NATIVE_EVENT26_RETIRED"',
    'await_marker "R1050_REAL_MINECRAFT_SECOND_WORLD_REJOIN_ADMITTED"',
    'await_marker "R1050_REAL_SECOND_INTEGRATED_WORLD_LAUNCH_REQUESTED"',
    'await_marker "R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED world=2"',
    'await_marker "R1050_REAL_SECOND_WORLD_CPP_R299_R308_OWNER_READY"',
    'await_marker "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE"',
    'await_marker "R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS"',
    'await_marker "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS"',
    'data.count("R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS frames=64")!=2',
    'data.count("R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS nativeRows=0")!=2',
    "R1050_REAL_MINECRAFT_189_TWO_WORLD_R308_JNI_GL_EVENT26_PASS",
    'data.count("R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE")!=1',
    "activeSecondWorldRejectsFirstWorldStyle=1",
    "originalCommercialRuntime=UNVERIFIED",
 ),
 "workflow":(
    "name: R1050 real Minecraft R308 Player ESP two WorldClients same JNI event26 GL",
    "test_r1050_two_world_source.py",
    "tools/run_r1050_two_world_player_style.sh",
    'SLINKYWINKY_R1050_TWO_WORLD_CI: "1"',
    "cmake --build build-r1027 --target slinkywinky_jni",
    "xvfb-run -a",
    "runs-on: ubuntu-24.04",
    "actions/upload-artifact@v4",
 ),
 "native":(
    "public void assertRetiredScreenStyleBlocked(Result retired,",
    "nativeScreenStyleRows(handle,new long[]{retired.worldToken,",
 ),
 "sampler":(
    "public void retire(){",
    "++generation;world=player=null;",
    "worldToken=playerToken=0;lastTick=-1;",
 ),
 "runner":(
    ".github/workflows/r1050-real-player-two-world-style-jni.yml",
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
    fixture=source.get("fixture","")
    gradle=source.get("gradle","")
    driver=source.get("driver","")
    # Keep this new mode separately consented; it must never become
    # unconditional normal Forge loading or overwrite the old R1043 trial.
    gate="\nif(project.hasProperty('r1050TwoWorldStyledCi')) {"
    # R1056 introduces a later independently consented profile.
    # Limit R1050's authorization audit to its own closing brace.
    block=(gradle.rsplit(gate,1)[-1].split("\n}\n",1)[0]
           if gate in gradle else "")
    if gradle.count(gate)!=1 or not block:
        errors.append("R1050 final exclusive Gradle profile missing")
    else:
        for needle in (
            "!project.hasProperty('r1027RealPlayerScreenCi')",
            "!project.hasProperty('r1034StyledPlayerScreenCi')",
            "!project.hasProperty('r1043StyledUnloadCi')",
            "System.getenv('GITHUB_ACTIONS') != 'true'",
            "System.getenv('SLINKYWINKY_R1050_TWO_WORLD_CI') != '1'",
            "throw new GradleException('R1050 two-world same-JNI Player ESP CI refused')",
        ):
            if needle not in block:
                errors.append("R1050 unauthorized Gradle second world "+needle)
    if preview.count('mc.launchIntegratedServer("R1050-second-local-only",')!=1:
        errors.append("R1050 needs exactly one explicit second real integrated server")
    if preview.count("r1050CompletedWorlds=1;")!=1 or (
        preview.count("r1050CompletedWorlds=2;")!=1):
        errors.append("R1050 must retire exactly two WorldClient sources")
    if preview.count("r301EspNative.assertRetiredScreenStyleBlocked(")!=1:
        errors.append("same native C++ style handle must be retired on both worlds")
    if "r1050SecondLaunchTicks>=4" not in preview or (
            "client.loadWorld((net.minecraft.client.multiplayer.WorldClient)null);" not in preview):
        errors.append("first disposable world must really unload before next world")
    # R1280: closing a local channel before loadWorld may cause server-side
    # onDisconnect to shut down IntegratedServer before loadWorld waits on
    # its scheduler. Preserve exact local-only proof and pause incoming
    # packets, but let Minecraft own its first server shutdown.
    pause=preview.find("localChannel.disableAutoRead();")
    unload=preview.find(
        "client.loadWorld((net.minecraft.client.multiplayer.WorldClient)null);")
    disconnect=preview.find("leavingWorld.sendQuittingDisconnectingPacket();")
    if pause<0 or unload<0 or disconnect<0 or not (
            pause<unload<disconnect) or (
            "localChannel.isLocalChannel()" not in preview) or (
            "localChannel.isChannelOpen()" not in preview) or (
            "client.getIntegratedServer()==null" not in preview) or (
            "oldHandler.getNetworkManager()!=localChannel" not in preview) or (
            "R1280_LOCAL_CLIENT_PACKET_READ_PAUSED" not in preview) or (
            "orderedAfterUnload=1 localAutoReadDisabled=1" not in preview):
        errors.append("R1280 local packet pause and game-owned unload-before-disconnect required")
    if 'await_marker "R1280_LOCAL_CLIENT_PACKET_READ_PAUSED"' not in driver or (
            'data.count("R1280_LOCAL_CLIENT_PACKET_READ_PAUSED")!=2' not in driver) or (
            'await_marker "R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED"' not in driver) or (
            'data.count("R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED")!=2' not in driver):
        errors.append("two local read-pause and post-unload channel closure observations required")
    second_source_marker=("if(R1050_TWO_WORLD_STYLED_CI &&\n"
                          "               r1050CompletedWorlds==1 && nativeReceipt.rawPlayers==2")
    second_source=preview.split(second_source_marker,1)[-1].split(
        "R1050_REAL_SECOND_WORLD_CPP_R299_R308_OWNER_READY",1)[0] if second_source_marker in preview else ""
    if not second_source or (
            "r301EspNative!=r1050FirstNativeSession" not in second_source):
        errors.append("R1050 same live first-party JNI owner not checked on second world admission")
    # R1056's *later* second-world style-stage source has another
    # legitimate generation check. Never let it mask loss of R1050's
    # own first-party native row-admission epoch ordering.
    for gate,explanation in (
        ("nativeReceipt.generation<=r1050FirstGeneration",
         "native event18 epoch must advance"),
        ("nativeReceipt.worldToken==r1050FirstWorldToken",
         "native event18 world token must change"),
        ("nativeReceipt.playerToken==r1050FirstPlayerToken",
         "native event18 player token must change"),
        ("mc.theWorld==r1050FirstWorld",
         "native event18 original WorldClient must not be reused"),
    ):
        if not second_source or gate not in second_source:
            errors.append("R1050 original admission guard missing: "+explanation)
    if preview.count("r1050FirstNativeSession=r301EspNative;")!=1:
        errors.append("R1050 must pin same JNI session before first retirement")
    # A positive second-world native style is insufficient: C++ must
    # actually reject the *first* WorldClient's old receipt while
    # native R308 has a currently valid second-world event7 style row.
    second_style_scope=preview.split(
        "final EspNativeReadOnlyPreview.SourceStylePlan style=",1)[-1].split(
        "ForgeR1034StyledPlayerScreenAdapter.drawVerified(",1)[0]
    if ("r301EspNative.assertForeignStyleRejected(" not in second_style_scope or
        "r1054RetiredWorldOneReceipt,r303LastReceipt" not in second_style_scope or
        "r1054CrossWorldStyleDenied=true;" not in second_style_scope):
        errors.append("R1054 active current-world JNI R308 must reject former world receipt")
    if preview.count("R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE")!=1:
        errors.append("R1054 genuine second-world negative native result must occur once")
    if fixture.count("r1050UnloadedWorlds>2")!=1 or (
            fixture.count("fixture=null;inserted=false;ticks=0;")!=1):
        errors.append("CI fixture cannot migrate old EntityOtherPlayerMP")
    # Strict source marker order: two independent actual worlds and
    # two complete event26 cycles; not merely printing synthetic success.
    ordered=[
        'await_marker "R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS"',
        'await_marker "R1043_REAL_MINECRAFT_189_NATIVE_PLAYER_STYLE_EVENT26_RETIRE_PASS"',
        'await_marker "R1050_REAL_FIRST_WORLD_NATIVE_EVENT26_RETIRED"',
        'await_marker "R1050_REAL_SECOND_INTEGRATED_WORLD_LAUNCH_REQUESTED"',
        'await_marker "R1050_REAL_CLIENT_PLAYER_FIXTURE_INSERTED world=2"',
        'await_marker "R1050_REAL_SECOND_WORLD_CPP_R299_R308_OWNER_READY"',
        'await_marker "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE"',
        'await_marker "R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS"',
        'await_marker "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS"',
    ]
    positions=[driver.find(m) for m in ordered]
    if -1 in positions or positions!=sorted(positions):
        errors.append("R1050 ordered real game/JNI event26 source markers missing")
    for key in ("preview","fixture","gradle"):
        for bad in ("originalCommercialRuntime=VERIFIED",
                    "originalCommercialPixels=VERIFIED",
                    "all66ModulesReconstructed=1"):
            if bad in source.get(key,""):
                errors.append("R1050 fabricated commercial original claim "+bad)
    return errors

class RealSecondWorldSource(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8")
                  for k,p in P.items()}
    def test_strict_real_two_world_cpp_jni_gl_contract(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new,scope=None):
        data=self.good[key]
        start=data.index(scope) if scope else 0
        at=data.find(old,start)
        self.assertGreaterEqual(at,0,(key,old,scope))
        changed=dict(self.good)
        changed[key]=data[:at]+new+data[at+len(old):]
        self.assertTrue(audit(changed),(key,old,new))
    def test_normal_minecraft_channel_close_required(self):
        self.deny("preview","leavingWorld.sendQuittingDisconnectingPacket();",
                  "System.out.println(\"pretend network closed\");")
    def test_network_close_must_follow_game_owned_world_release(self):
        self.deny("preview",
                  "client.loadWorld((net.minecraft.client.multiplayer.WorldClient)null);",
                  "client.theWorld=mockWorld;")
    def test_local_packet_read_pause_is_required(self):
        self.deny("preview","localChannel.disableAutoRead();",
                  "System.out.println(\"fakeReadPause\");")
    def test_original_client_channel_must_be_local(self):
        self.deny("preview","!localChannel.isLocalChannel()",
                  "!true")
    def test_original_server_must_be_alive_before_unload(self):
        self.deny("preview","client.getIntegratedServer()==null",
                  "false")
    def test_network_close_before_unload_is_rejected(self):
        self.deny("preview",
                  "leavingWorld.sendQuittingDisconnectingPacket();",
                  "System.out.println(\"fakeClosedFirst\");")
    def test_post_unload_close_receipt_required(self):
        self.deny("preview","orderedAfterUnload=1 localAutoReadDisabled=1",
                  "orderedBeforeUnload=1 localAutoReadDisabled=0")
    def test_driver_requires_two_local_autoread_pause_receipts(self):
        self.deny("driver",
                  'data.count("R1280_LOCAL_CLIENT_PACKET_READ_PAUSED")!=2',
                  'data.count("R1280_LOCAL_CLIENT_PACKET_READ_PAUSED")!=1')
    def test_driver_requires_exact_two_network_closes(self):
        self.deny("driver",
                  'data.count("R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED")!=2',
                  'data.count("R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED")!=1')
    def test_no_fake_second_game_server(self):
        self.deny("preview",'mc.launchIntegratedServer("R1050-second-local-only",',
                  'System.out.println("fakeSecondWorld"')
    def test_no_bypass_four_tick_fixture_rearm(self):
        self.deny("preview","r1050SecondLaunchTicks>=4",
                  "r1050SecondLaunchTicks>=0")
    def test_first_native_owner_must_be_retained(self):
        self.deny("preview","r1050FirstNativeSession=r301EspNative;",
                  "r1050FirstNativeSession=null;")
    def test_no_epoch_rollback_admission(self):
        self.deny("preview","nativeReceipt.generation<=r1050FirstGeneration",
                  "nativeReceipt.generation<0",
                  scope="r1050CompletedWorlds==1 && nativeReceipt.rawPlayers==2")
    def test_new_world_token_required(self):
        self.deny("preview","nativeReceipt.worldToken==r1050FirstWorldToken",
                  "nativeReceipt.worldToken<0",
                  scope="r1050CompletedWorlds==1 && nativeReceipt.rawPlayers==2")
    def test_new_player_token_required(self):
        self.deny("preview","nativeReceipt.playerToken==r1050FirstPlayerToken",
                  "nativeReceipt.playerToken<0",
                  scope="r1050CompletedWorlds==1 && nativeReceipt.rawPlayers==2")
    def test_cannot_reenter_same_first_world(self):
        self.deny("preview","mc.theWorld==r1050FirstWorld",
                  "mc.theWorld==null",
                  scope="r1050CompletedWorlds==1 && nativeReceipt.rawPlayers==2")
    def test_native_handle_cannot_change(self):
        self.deny("preview","r301EspNative!=r1050FirstNativeSession",
                  "false",scope="r1050CompletedWorlds==1 && nativeReceipt.rawPlayers==2")
    def test_active_second_world_rejects_first_source_in_real_cpp(self):
        self.deny("preview","r301EspNative.assertForeignStyleRejected(",
                  "fakeJavaPointerOnlyTest(")
    def test_old_world_receipt_saved_before_native_teardown(self):
        self.deny("preview","r1054RetiredWorldOneReceipt=oldReceipt;",
                  "r1054RetiredWorldOneReceipt=null;")
    def test_live_cxx_negative_receipt_not_only_reported(self):
        self.deny("preview","r1054CrossWorldStyleDenied=true;",
                  "r1054CrossWorldStyleDenied=false;")
    def test_live_cxx_negative_receipt_must_be_awaited(self):
        self.deny("driver",
                  'await_marker "R1054_REAL_SECOND_WORLD_CPP_JNI_REJECTED_FIRST_WORLD_STYLE"',
                  'await_marker "FAKE_R1054_READ"')
    def test_second_world_must_emit_real_64_gl(self):
        self.deny("preview","R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS",
                  "R1050_SECOND_WORLD_FAKE_GL")
    def test_second_world_event26_must_emit(self):
        self.deny("preview","R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS",
                  "R1050_SECOND_WORLD_FAKE_E26")
    def test_second_fixture_must_be_new_real_entity(self):
        self.deny("fixture","fixture=null;inserted=false;ticks=0;",
                  "fixture=candidateFromPriorWorld;inserted=true;")
    def test_second_fixture_count_bounded(self):
        self.deny("fixture","r1050UnloadedWorlds>2",
                  "r1050UnloadedWorlds>100")
    def test_second_profile_not_autoenabled(self):
        self.deny("gradle","if(project.hasProperty('r1050TwoWorldStyledCi')) {",
                  "if(true) {",scope="// R1049-R1051:")
    def test_second_profile_needs_own_env_consent(self):
        self.deny("gradle",
                  "System.getenv('SLINKYWINKY_R1050_TWO_WORLD_CI') != '1'",
                  "false",scope="\nif(project.hasProperty('r1050TwoWorldStyledCi')) {")
    def test_second_profile_needs_first_source_style(self):
        self.deny("gradle","!project.hasProperty('r1034StyledPlayerScreenCi')",
                  "false",scope="\nif(project.hasProperty('r1050TwoWorldStyledCi')) {")
    def test_second_profile_needs_previous_world_retirement(self):
        self.deny("gradle","!project.hasProperty('r1043StyledUnloadCi')",
                  "false",scope="\nif(project.hasProperty('r1050TwoWorldStyledCi')) {")
    def test_cannot_skip_second_real_jni_gl_marker(self):
        self.deny("driver",
                  'await_marker "R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS"',
                  'await_marker "R1050_FAKE_GL_PASS"')
    def test_cannot_skip_second_real_event26_marker(self):
        self.deny("driver",
                  'await_marker "R1050_REAL_SECOND_WORLD_NATIVE_EVENT26_RETIRE_PASS"',
                  'await_marker "R1050_FAKE_E26_PASS"')
    def test_source_has_two_styled_gl_pass_lines(self):
        self.deny("driver",
                  'data.count("R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS frames=64")!=2',
                  'data.count("R1035_REAL_MINECRAFT_189_PLAYER_R308_STYLED_JNI_GL_CI_PASS frames=64")!=1')
    def test_must_have_actual_first_party_native_jni(self):
        self.deny("workflow",
                  "cmake --build build-r1027 --target slinkywinky_jni",
                  "echo nativeFake")
    def test_must_run_real_minecraft_display(self):
        self.deny("workflow","xvfb-run -a","echo skippedDisplay")
    def test_real_game_ci_runner_stably_pinned(self):
        self.deny("workflow","runs-on: ubuntu-24.04",
                  "runs-on: ubuntu-latest")
    def test_no_false_all_modules_claim(self):
        changed=dict(self.good)
        changed["preview"]+="\nall66ModulesReconstructed=1\n"
        self.assertTrue(audit(changed))

if __name__=="__main__":
    unittest.main()
