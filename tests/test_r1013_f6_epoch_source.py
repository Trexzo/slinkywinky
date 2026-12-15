"""R1014: negative source mutations for actual Forge GUI epoch/F6 lifecycle."""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
PATHS={
 "trial":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiTrial.java",
 "driver":"tools/run_r738_x11_input.sh",
 "workflow":".github/workflows/r750-real-forge-x11-gui.yml",
}
def audit(source):
    errors=[]
    trial=source.get("trial","")
    driver=source.get("driver","")
    workflow=source.get("workflow","")
    for needle in (
        "private int r1013OsHotkeyTicks;",
        "if(R738_OS_INPUT_CI && key.getKeyCode()!=Keyboard.KEY_F6)",
        "R1013 native trial F6 binding changed during registration",
        "if(key.getKeyCode()!=Keyboard.KEY_F6)",
        "R1013 foreign No Hurt Cam F6 writer detected",
        "if(++r1013OsHotkeyTicks>1600)",
        "R1013 real OS F6 never reached custom Forge keybinding",
        "generation!=epoch ||",
    ):
        if needle not in trial:errors.append("missing original Forge runtime guard: "+needle)
    if trial.find("generation!=epoch ||") < trial.find("void armFromRealGui("):
        errors.append("GUI epoch validation not on actual button admission path")
    if driver.count('python3 tools/verify_r1013_x11_evidence.py "$log"')!=1:
        errors.append("actual game log must run strict verifier once")
    if driver.find('python3 tools/verify_r1013_x11_evidence.py "$log"') > driver.find("python3 - <<'PY'"):
        errors.append("new strict verifier must precede previous success marker")
    if "python3 -m unittest discover -s tests -p 'test_r1013_*.py' -v" not in workflow:
        errors.append("CI does not run R1013 adversarial cases")
    if "tools/verify_r1013_x11_evidence.py" not in workflow:
        errors.append("CI missing strict verifier dependency trigger")
    for forbidden in ("physicalClickVerified=1","originalRenderer=VERIFIED","mc.gameSettings.saveOptions("):
        if forbidden in trial:errors.append("unverified game action claim or settings write: "+forbidden)
    return errors


class R1014ForgeSourceFences(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8") for k,p in PATHS.items()}
    def test_exact_game_source_gates(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new):
        body=dict(self.good)
        self.assertIn(old,body[key])
        body[key]=body[key].replace(old,new,1)
        self.assertTrue(audit(body),(key,old,new))
    def test_gui_old_epoch_cannot_be_accepted(self):
        self.deny("trial","generation!=epoch ||","generation==epoch ||")
    def test_custom_hotkey_drift_must_abort(self):
        self.deny("trial","if(key.getKeyCode()!=Keyboard.KEY_F6)",
                  "if(key.getKeyCode()==Keyboard.KEY_F6)")
    def test_f6_registration_cannot_be_unchecked(self):
        self.deny("trial","if(R738_OS_INPUT_CI && key.getKeyCode()!=Keyboard.KEY_F6)",
                  "if(R738_OS_INPUT_CI && key.getKeyCode()==Keyboard.KEY_F6)")
    def test_missing_hotkey_fails_bounded(self):
        self.deny("trial","if(++r1013OsHotkeyTicks>1600)",
                  "if(++r1013OsHotkeyTicks<0)")
    def test_actual_game_verifier_cannot_be_skipped(self):
        self.deny("driver",'python3 tools/verify_r1013_x11_evidence.py "$log"',
                  'echo "mock R1013 accepted"')
    def test_ci_unit_regression_guard_required(self):
        self.deny("workflow","python3 -m unittest discover -s tests -p 'test_r1013_*.py' -v",
                  "echo skip_r1013_negative_tests")


if __name__=="__main__":
    unittest.main()
