"""R850: the real X11 workflows must run executable receipt tests first.

R780 and R750 previously entered expensive Minecraft/ForgeGradle tests
without validating the driver's actual shell and its embedded Python
log parser. These mutation tests keep the fast preflight before Java,
Gradle setup, C++ JNI build or the real X11 game launch.
"""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
P={
 "chest":ROOT/".github/workflows/r780-real-forge-chest-x11.yml",
 "cam":ROOT/".github/workflows/r750-real-forge-x11-gui.yml",
 "gate":ROOT/".github/workflows/r820-exact-world-gui-recovery.yml",
 "fast":ROOT/".github/workflows/r850-x11-driver-parser.yml",
 "chest_script":ROOT/"tools/run_r766_chest_x11_input.sh",
 "cam_script":ROOT/"tools/run_r738_x11_input.sh",
}

def audit(contents):
 failures=[]
 command="python3 -m unittest discover -s tests -p test_r842_x11_driver_exec.py -v"
 for name in ("chest","cam"):
  wf=contents.get(name,"")
  if wf.count(command)!=1:
   failures.append(name+" must execute the R842 log parser fixture tests exactly once")
  if wf.count("bash -n tools/run_r738_x11_input.sh")!=1 or wf.count(
        "bash -n tools/run_r766_chest_x11_input.sh")!=1:
   failures.append(name+" must Bash-parse both drivers before Minecraft")
  test=wf.find(command)
  expensive=wf.find("name: Java 8")
  # Strictly early preflight: before Java8 setup, legacy Forge Gradle,
  # native C++ build or launching the real Minecraft client.
  if test<0 or expensive<0 or test>expensive:
   failures.append(name+" expensive Forge launch may bypass fast driver preflight")
  if wf.count("      - 'tests/test_r842_x11_driver_exec.py'")!=2:
   failures.append(name+" both push and PR must retrigger on receipt verifier changes")
 for name in ("gate","fast"):
  if command not in contents.get(name,""):
   failures.append(name+" independent source gates do not execute R842 verifier")
 for name in ("cam_script","chest_script"):
  src=contents.get(name,"")
  if src.count("xdotool windowfocus --sync")!=1:
   failures.append(name+" lost exact LWJGL focus source")
  expected_clicks=2 if name=="cam_script" else 1
  if src.count("xdotool click --clearmodifiers 1")!=expected_clicks:
   failures.append(name+" lost exact X11 GUI/focus click source")
  if name=="cam_script" and (
    "R950_REAL_MINECRAFT_X11_INGAME_LEFT_FOCUS_REQUESTED" not in src or
    "R951_REAL_MINECRAFT_GUI_LEFT_CLICK_SENT" not in src):
   failures.append("No Hurt Cam must distinguish in-world focus and GUI clicks")
  if src.count("printf 'R801_REAL_")!=1:
   failures.append(name+" lost atomic focus receipt")
  if "physicalInputVerified=1" in src:
   failures.append(name+" OS automation falsely claimed physical human input")
 if "glError=0 verifiedGlRows=(\\\\d+)" in contents.get("chest_script",""):
  failures.append("R780 Python raw regex incorrectly expects a literal backslash")
 return failures

class PrelaunchProvenance(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.files={k:p.read_text(encoding="utf-8") for k,p in P.items()}
 def test_exact_prelaunch_workflows(self):
  self.assertEqual(audit(self.files),[])
 def deny(self,k,old,new):
  f=self.files.copy()
  self.assertIn(old,f[k])
  f[k]=f[k].replace(old,new,1)
  self.assertNotEqual(audit(f),[],(k,old,new))
 def test_r780_can_not_skip_log_verifier(self):
  self.deny("chest",
   "python3 -m unittest discover -s tests -p test_r842_x11_driver_exec.py -v",
   "echo verified")
 def test_r750_can_not_skip_log_verifier(self):
  self.deny("cam",
   "python3 -m unittest discover -s tests -p test_r842_x11_driver_exec.py -v",
   "echo verified")
 def test_r780_must_have_bash_syntax_gate(self):
  self.deny("chest","bash -n tools/run_r766_chest_x11_input.sh",
            "bash -n nonexisting-driver.sh")
 def test_r750_must_have_bash_syntax_gate(self):
  self.deny("cam","bash -n tools/run_r738_x11_input.sh",
            "bash -n nonexisting-driver.sh")
 def test_legacy_r820_source_audit_must_execute_real_receipts(self):
  self.deny("gate",
   "python3 -m unittest discover -s tests -p test_r842_x11_driver_exec.py -v",
   "echo nothing")
 def test_r780_must_retrigger_on_receipt_file(self):
  self.deny("chest",
   "      - 'tests/test_r842_x11_driver_exec.py'",
   "      - 'tests/fake.py'")
 def test_x11_real_focus_still_required(self):
  self.deny("cam_script",'xdotool windowfocus --sync "$window"',
            'echo "mock focus"')
 def test_no_physical_input_claim(self):
  self.deny("chest_script","physicalInputVerified=0",
            "physicalInputVerified=1")
if __name__=="__main__":
 unittest.main()
