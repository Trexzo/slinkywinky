"""R1260 one-hook original Minecraft 1.8.9 module hotkey controller.

Actual original game-shaped Java8 ASM fixture and main Windows CTest
are separate from these mutation guards.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
"trial":"loader/java/dev/slinkywinky/instrument/OriginalVanillaNoJumpDelay189Trial.java",
"port":"loader/java/dev/slinkywinky/instrument/OriginalVanillaJumpTicks189Port.java",
"sprint_port":"loader/java/dev/slinkywinky/instrument/OriginalVanillaSprint189Port.java",
"combined":"tests/java/dev/slinkywinky/instrument/R1250OriginalCombinedMovementActionSmoke.java",
"agent":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
"attach":"loader/java/dev/slinkywinky/attach/AttachMain.java",
"loader":"src/windows_loader.cpp",
"script":"tools/control_original_no_jump_delay.ps1",
"fixture":"tests/java/dev/slinkywinky/instrument/R1260OriginalHotkeyControllerSmoke.java",
"cmake":"CMakeLists.txt",
"fast":".github/workflows/r1205-original-two-class.yml",
"windows":".github/workflows/native-attach.yml",
}
REQUIRED={
"trial":(
    'controllerMode=controller;',
    'jumpEnabled=!controller;',
    'sprintEnabled=withSprint && !controller;',
    'bindOriginalToggle(game.getClassLoader(),"KEY_F7")',
    'bindOriginalToggle(game.getClassLoader(),"KEY_F9")',
    'if(!jumpDown)jumpKeyReleased=true;',
    'if(!sprintDown)sprintKeyReleased=true;',
    'jumpDown && jumpKeyReleased && !previousJumpKey',
    'sprintDown && sprintKeyReleased && !previousSprintKey',
    'jumpEnabled=!jumpEnabled;',
    'sprintEnabled=!sprintEnabled;',
    'if(controllerMode)port.verifyEpoch();',
    'final boolean jumpDown=controllerMode && jumpToggleKey.down();',
    'final boolean sprintDown=controllerMode && sprintToggleKey.down();',
    'R1262_CONTROLLER_SOURCE_QUARANTINED',
    'R1262_CONTROLLER_IDLE_NO_ACTIONS',
    'final boolean nextSprintEnabled=controllerMode ?',
    'sprintPort.verifyEpoch();',
    'if(jumpEnabled)writes+=port.clearIfPositive();',
    'if(sprintEnabled)',
    'R1260_ORIGINAL_MODULE_CONTROLLER_APPLIED',
    'return new Session(game,loader,stop,true,true,jump,sprint);',
    'start(inst,withSprint,false);',
),
"sprint_port":(
    'synchronized void verifyEpoch()',
    'Sprint preflight invalid movement',
    'Float.isFinite(forward)',
    'Thread.currentThread()==owner',
),
"combined":(
    'combined invalid Sprint preflight partially wrote Jump',
),
"port":(
    'synchronized void verifyEpoch()',
    'worldField.get(game)==world',
    'playerField.get(game)==player',
    'screenField.get(game)==null',
    'Thread.currentThread()==owner',
),
"agent":(
    'minecraft-original-module-hotkeys-r1260',
    'OriginalVanillaNoJumpDelay189Trial.start(instrumentation,true,true)',
),
"attach":(
    '--original-module-hotkeys=36000',
    'SLINKYWINKY_ORIGINAL_CONTROLLER',
    'SLINKYWINKY_ORIGINAL_SPRINT_ACTION',
    'originalHotkeysR1260',
    'minecraft-original-module-hotkeys-r1260',
    'bothModulesInitially=OFF',
),
"loader":(
    '--original-module-hotkeys=36000',
    'original_hotkey_controller',
),
"script":(
    '[switch]$HotkeyController',
    'SLINKYWINKY_ORIGINAL_CONTROLLER',
    '$option=\'--original-module-hotkeys=36000\'',
),
"fixture":(
    'R1260_ORIGINAL_HOTKEY_CONTROLLER_JAVA8_PASS',
    'pre-held F7/F9/F8 incorrectly enabled or stopped modules',
    'F7 toggle failed to exclusively enable original jump action',
    'F9 did not enable separately controlled Sprint action',
    'disabled controller still wrote game state',
    'original world changed while both modules disabled',
    'keyboard observation failure left gameplay module enabled',
    'invalid world admitted F7 before epoch preflight',
    'partial keyboard read mutated controller state',
    'F8 emergency stop lost priority to other key failure',
    'new simultaneous modules wrote Jump before Sprint preflight',
    'active Sprint invalid source allowed partial Jump write',
    'disabled Sprint incorrectly blocked independent Jump',
),
"cmake":(
    'R1260OriginalHotkeyControllerSmoke.java',
    'r1260_java8_original_hotkey_controller',
),
"fast":(
    'test_r1260_original_hotkey_controller.py',
    'dev.slinkywinky.instrument.R1260OriginalHotkeyControllerSmoke',
    'R1260_ORIGINAL_HOTKEY_CONTROLLER_JAVA8_CI_PASS',
),
"windows":('test_r1260_original_hotkey_controller.py',),
}
def audit(source):
    errors=[key+" missing "+term
            for key,needles in REQUIRED.items()
            for term in needles if term not in source[key]]
    if source["trial"].count('return weaveGame(raw);')!=1:
        errors.append("exactly one original game hook allowed")
    if 'setInt(' in source["agent"]:
        # Other unrelated agent modes are allowed, but the
        # shared controller itself must never write from Attach.
        section=source["agent"].split(
            'if("minecraft-original-module-hotkeys-r1260".equals(options))')[1]
        section=section.split('// R1250:',1)[0]
        if 'setInt(' in section:errors.append("Attach-thread direct field write")
    return errors

class R1260OriginalModuleController(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/path).read_text(encoding="utf-8")
                  for k,path in P.items()}
    def test_exact_source(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,key,term):
        self.assertIn(term,self.good[key])
        copy=dict(self.good)
        copy[key]=copy[key].replace(term,"R1260_REMOVED")
        self.assertNotEqual(audit(copy),[],(key,term))
    def test_both_initially_off(self):
        self.mutate("trial","jumpEnabled=!controller;")
    def test_only_real_owner_writes(self):
        self.mutate("port","Thread.currentThread()==owner")
    def test_idle_controller_checks_world(self):
        self.mutate("trial","if(controllerMode)port.verifyEpoch();")
    def test_epoch_before_any_toggle(self):
        s=self.good["trial"]
        self.assertLess(s.index("if(controllerMode)port.verifyEpoch();"),
                        s.index("jumpEnabled=!jumpEnabled;"))
        self.assertLess(s.index("if(controllerMode)port.verifyEpoch();"),
                        s.index("sprintEnabled=!sprintEnabled;"))
        self.mutate("trial","if(controllerMode)port.verifyEpoch();")
    def test_no_partial_controller_toggle_on_key_failure(self):
        self.mutate("fixture",
                    "partial keyboard read mutated controller state")
    def test_f8_stop_precedes_other_key_reads(self):
        s=self.good["trial"]
        self.assertLess(s.index("hotkeyStop=true;stop();return;"),
                        s.index("final boolean jumpDown=controllerMode"))
        self.mutate("fixture","F8 emergency stop lost priority to other key failure")
    def test_preflight_sprint_before_jump_write(self):
        s=self.good["trial"]
        self.assertLess(s.index("sprintPort.verifyEpoch();"),
                        s.index("if(jumpEnabled)writes+=port.clearIfPositive();"))
        self.mutate("trial","sprintPort.verifyEpoch();")
        self.mutate("sprint_port","Sprint preflight invalid movement")
        self.mutate("combined",
                    "combined invalid Sprint preflight partially wrote Jump")
    def test_retired_controller_has_no_enabled_modules(self):
        self.assertIn("if(controllerMode){jumpEnabled=false;sprintEnabled=false;}",
                      self.good["trial"])
        self.mutate("fixture",
                    "active Sprint invalid source allowed partial Jump write")
    def test_independent_sprint_on_off(self):
        self.mutate("trial","sprintEnabled=!sprintEnabled;")
    def test_fresh_rising_only_jump(self):
        self.mutate("trial","jumpDown && jumpKeyReleased && !previousJumpKey")
    def test_fresh_rising_only_sprint(self):
        self.mutate("trial","sprintDown && sprintKeyReleased && !previousSprintKey")
    def test_original_keyboard_f9(self):
        self.mutate("trial",'bindOriginalToggle(game.getClassLoader(),"KEY_F9")')
    def test_explicit_controller_consent(self):
        self.mutate("attach","SLINKYWINKY_ORIGINAL_CONTROLLER")
    def test_windows_loader_route(self):
        self.mutate("loader","original_hotkey_controller")
    def test_main_windows_ctest(self):
        self.mutate("cmake","r1260_java8_original_hotkey_controller")
    def test_fast_java8_execution(self):
        self.mutate("fast","R1260_ORIGINAL_HOTKEY_CONTROLLER_JAVA8_CI_PASS")
    def test_independent_disposable_jvm_fixture(self):
        self.mutate("fixture","R1260_ORIGINAL_HOTKEY_CONTROLLER_JAVA8_PASS")

if __name__=="__main__":
    unittest.main()
