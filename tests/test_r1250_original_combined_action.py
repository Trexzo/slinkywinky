"""R1250: one original ave.s game tick, two independent positive actions.

This is a static mutation gate in addition to the actual compiled Java 8
disposable-original-classes field-action CTest. Original game parity is not
verified by these source checks.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
"port":"loader/java/dev/slinkywinky/instrument/OriginalVanillaSprint189Port.java",
"trial":"loader/java/dev/slinkywinky/instrument/OriginalVanillaNoJumpDelay189Trial.java",
"source":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
"fixture":"tests/java/dev/slinkywinky/instrument/R1250OriginalCombinedMovementActionSmoke.java",
"attach":"loader/java/dev/slinkywinky/attach/AttachMain.java",
"loader":"src/windows_loader.cpp",
"script":"tools/control_original_no_jump_delay.ps1",
"cmake":"CMakeLists.txt",
"workflow":".github/workflows/r1205-original-two-class.yml",
"windows_ci":".github/workflows/native-attach.yml",
}
REQUIRED={
"port":(
    'Class.forName("pk",false,loader)',
    'Class.forName("wn",false,loader)',
    'Class.forName("bew",false,loader)',
    'Class.forName("beu",false,loader)',
    'baseEntity.getDeclaredMethod("aw")',
    'baseEntity.getDeclaredMethod("d",Boolean.TYPE)',
    'basePlayer.getDeclaredMethod("bS")',
    'playerType.getDeclaredField("b")',
    'inputType.getDeclaredField("b")',
    'forward<0.8F',
    '((Boolean)itemUse).booleanValue()',
    'setSprinting.invoke(player,Boolean.TRUE)',
    'Boolean.TRUE.equals(isSprinting.invoke(player))',
    'screenField.get(game)==null',
    'playerField.get(game)==player',
    'worldField.get(game)==world',
    'gameOrigin.equals(origin(baseEntity))',
),
"trial":(
    'OriginalVanillaSprint189Port.bind(game,loader)',
    'sprintWrites+=sprintPort.sprintIfForwardAndFree()',
    'start(inst,false)',
    'final boolean withSprint',
    'return new Session(game,loader,key,true)',
    'R1241_ORIGINAL_NO_JUMP_ACTION_SUMMARY',
    'InstrumentationProbe.finishRenderDiagnostic(restored)',
),
"source":(
    '"minecraft-original-jump-and-sprint-r1250".equals(options)',
    'OriginalVanillaNoJumpDelay189Trial.start(instrumentation,true)',
    'OriginalVanillaNoJumpDelay189Trial.onOriginalTick()',
),
"fixture":(
    'R1250_ORIGINAL_JUMP_AND_SPRINT_JAVA8_PASS',
    'oneASMGameHook=1 twoFieldActions=1',
    's.sprintWrites==1',
    'item-use unexpectedly bypassed Sprint guard',
    'idle state caused a sprint action',
    'GUI was allowed to retain a combined native field writer',
    'foreign thread took control of original source action',
    'fresh F8 rising edge did not atomically stop both actions',
),
"attach":(
    '--original-no-jump-and-sprint=36000',
    'SLINKYWINKY_ORIGINAL_SPRINT_ACTION',
    'SLINKYWINKY_ORIGINAL_NO_JUMP_ACTION',
    'minecraft-original-jump-and-sprint-r1250',
),
"loader":(
    'original_combined_option',
    '--original-no-jump-and-sprint=36000',
),
"script":(
    '[switch]$WithSprint',
    'SLINKYWINKY_ORIGINAL_SPRINT_ACTION',
    '$option=\'--original-no-jump-and-sprint=36000\'',
),
"cmake":(
    'OriginalVanillaSprint189Port.java',
    'R1250OriginalCombinedMovementActionSmoke.java',
    'add_test(NAME r1250_java8_original_combined_jump_sprint',
),
"workflow":(
    'test_r1250_original_combined_action.py',
    'dev.slinkywinky.instrument.R1250OriginalCombinedMovementActionSmoke',
    'dev.slinkywinky.instrument.R1241OriginalNoJumpDelaySourceSmoke',
    'R1250_JAVA8_ONE_SOURCE_TWO_ACTIONS_CI_PASS',
),
"windows_ci":(
    'test_r1250_original_combined_action.py',
    'ctest --test-dir build-inject -C Release --output-on-failure',
),
}
def audit(source):
    errors=[key+" missing "+term
            for key,needles in REQUIRED.items()
            for term in needles if term not in source[key]]
    trial=source["trial"]
    if trial.count('OriginalVanillaNoJumpDelay189Trial.onOriginalTick()')!=0:
        errors.append("trial must not recursively dispatch original source")
    if trial.count('return weaveGame(raw);')!=1:
        errors.append("combined client tick must have one original ASM hook")
    if trial.count('inst.retransformClasses(game);')!=2:
        errors.append("original source patch/restore uncertain")
    if 'setSprinting(' in source["script"]:
        errors.append("launcher wrote gameplay field")
    return errors

class OriginalCombinedSource(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/path).read_text(encoding="utf-8")
                  for k,path in P.items()}
    def test_exact_pushed_sources(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,key,term):
        self.assertIn(term,self.good[key])
        x=dict(self.good)
        x[key]=x[key].replace(term,"R1250_REMOVED")
        self.assertTrue(audit(x),(key,term))
    def test_original_sprint_mutator(self):
        self.mutate("port",'baseEntity.getDeclaredMethod("d",Boolean.TYPE)')
    def test_original_sprint_readback(self):
        self.mutate("port","Boolean.TRUE.equals(isSprinting.invoke(player))")
    def test_gui_world_binding(self):
        self.mutate("port","screenField.get(game)==null")
    def test_real_native_action_jvm_test(self):
        self.mutate("cmake","add_test(NAME r1250_java8_original_combined_jump_sprint")
    def test_combined_opt_in(self):
        self.mutate("attach","SLINKYWINKY_ORIGINAL_SPRINT_ACTION")
    def test_no_second_asm_hook(self):
        self.mutate("trial","return weaveGame(raw);")
    def test_original_forward_source(self):
        self.mutate("port",'inputType.getDeclaredField("b")')
    def test_user_stop_both(self):
        self.mutate("fixture","fresh F8 rising edge did not atomically stop both actions")
    def test_single_zip_control(self):
        self.mutate("script","[switch]$WithSprint")
    def test_windows_full_ctest_kept(self):
        self.mutate("windows_ci",
                    "ctest --test-dir build-inject -C Release --output-on-failure")
    def test_fast_real_java8_asm_execution_mandatory(self):
        self.mutate("workflow",
                    "R1250_JAVA8_ONE_SOURCE_TWO_ACTIONS_CI_PASS")
    def test_original_game_claim_not_added(self):
        self.assertIn("originalMinecraft=NOT_LAUNCHED",
                      self.good["fixture"])

if __name__=="__main__":
    unittest.main()
