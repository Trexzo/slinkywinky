"""R815: executable source integrity of repaired live Forge acceptance paths."""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
FILES={
 "gate":ROOT/"java/dev/slinkywinky/R790R300CiWorldAdmission.java",
 "smoke":ROOT/"tests/java/dev/slinkywinky/R795R300CiWorldAdmissionSmoke.java",
 "preview":ROOT/"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "trial":ROOT/"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiTrial.java",
 "r738":ROOT/"tools/run_r738_x11_input.sh",
 "r780":ROOT/"tools/run_r766_chest_x11_input.sh",
 "cmake":ROOT/"CMakeLists.txt",
}
def audit(files):
 issues=[]
 expected={
  "gate":(
   'public static final String NAME="slinkywinky-r303-independent-forge-R766CI"',
   'public static final String USER="R303Offline"',
   'if(!githubActions || !separateConsent || !ciProperty)',
   'if(!r300Source || !r301Native || !r303World || !r751Gui)',
   'if(!sprintObservation || incompatibleProfile)',
   'getCanonicalFile()',
   'tmp.equals(game.getParentFile())',
   '!game.isDirectory()',
  ),
  "smoke":(
   'R795_EXACT_NATIVE_CHEST_CI_WORLD_GATE_PASS',
   'yes(refused==15,',
  ),
  "preview":(
   'R790R300CiWorldAdmission.check(',
   'R790_EXACT_R300_CHEST_CI_ADMISSION',
   'R790 exact R300 Chest CI source refused:',
   '} else if(!SPRINT_OBSERVATION||R212_ACTION_TEST',
   'R801_CHEST_CI_LOST_FOCUS_PAUSE_DISABLED ciOnly=1',
   'R300_ESP_TEMP_GATE_PASS',
  ),
  "trial":(
   'R799_REAL_FORGE_RENDER_FAILURE_DETAIL',
   'error.printStackTrace(System.err);',
   'R799_REAL_FORGE_RENDER_START_SENTINEL',
   'R799_REAL_FORGE_RENDER_END_CONFIRMED',
   'R801_NO_HURT_GUI_CI_LOST_FOCUS_PAUSE_DISABLED',
   'if(R733_CI || R738_OS_INPUT_CI)',
   'if(R738_OS_INPUT_CI && ciWorldRequested && !ciOsReadyLogged &&',
  ),
  "r738":(
   'xdotool windowfocus --sync "$window"',
   'R801_REAL_MINECRAFT_X11_FOCUSED_BEFORE_READY',
   'await_marker "R738_REAL_FORGE_OS_INPUT_READY"',
   'xdotool keydown --clearmodifiers F6',
  ),
  "r780":(
   'await_marker "R790_EXACT_R300_CHEST_CI_ADMISSION status=PASS"',
   'xdotool windowfocus --sync "$window"',
   'R801_REAL_CHEST_X11_FOCUSED_BEFORE_NATIVE_ROWS',
   'await_marker "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY"',
   'xdotool keydown --clearmodifiers F4',
  ),
  "cmake":(
   "R790R300CiWorldAdmission.java",
   "R795R300CiWorldAdmissionSmoke.java",
   "add_test(NAME r795_java8_exact_chest_ci_world_admission",
  ),
 }
 # The dedicated smoke program executes all fifteen separate refusals.
 for name,terms in expected.items():
  for term in terms:
   if term not in files.get(name,""):
    issues.append(name+" missing "+term)
 gate=files.get("gate","")
 if gate.count('return denied(')<6:
  issues.append("R790 must fail closed with distinct reasons")
 preview=files.get("preview","")
 before=preview.find("if(R766_CHEST_GUI_X11_CI) {",preview.find(
     "R781_CHEST_CI_FORGE_INIT_PRE_R300_SOURCE"))
 # Above there may be an earlier marker before the R300 source block.
 # The exact dedicated path is immediately before the untouched old guard.
 scope=preview.find("R790R300CiWorldAdmission.check(")
 legacy=preview.find("} else if(!SPRINT_OBSERVATION||R212_ACTION_TEST",scope)
 if scope<0 or legacy<scope:
  issues.append("R790 cannot displace the historical non-CI R300 guard")
 for name,focus,ready,key in (
  ("r738",'xdotool windowfocus --sync "$window"',
   'await_marker "R738_REAL_FORGE_OS_INPUT_READY"',
   "xdotool keydown --clearmodifiers F6"),
  ("r780",'xdotool windowfocus --sync "$window"',
   'await_marker "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY"',
   "xdotool keydown --clearmodifiers F4"),
 ):
  driver=files.get(name,"")
  pos=[driver.find(x) for x in (focus,ready,key)]
  if any(k<0 for k in pos) or pos!=sorted(pos):
   issues.append(name+" X11 focus must precede ready and OS input")
 trial=files.get("trial","")
 if trial.count("error.printStackTrace(System.err);")!=1:
  issues.append("R799 exact exception stack must have single CI-only owner")
 if "originalRenderer=VERIFIED" in trial or "all66Reconstructed=true" in trial:
  issues.append("R799 original-client parity incorrectly claimed")
 return issues

class LiveForgeAdmission(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.sources={k:v.read_text(encoding="utf-8") for k,v in FILES.items()}
 def test_exact_profiles_and_focus_order(self):
  self.assertEqual(audit(self.sources),[])
 def deny(self,key,old,new):
  src=self.sources.copy()
  self.assertIn(old,src[key])
  src[key]=src[key].replace(old,new,1)
  self.assertTrue(audit(src),(key,old,new))
 def test_exact_temp_gate_not_prefix_match(self):
  self.deny("gate","tmp.equals(game.getParentFile())",
            "tmp.equals(new java.io.File(\"/tmp/guess\"))")
 def test_ci_consent_cannot_be_removed(self):
  self.deny("gate","if(!githubActions || !separateConsent || !ciProperty)",
            "if(!ciProperty)")
 def test_no_missing_native_sources(self):
  self.deny("gate","if(!r300Source || !r301Native || !r303World || !r751Gui)",
            "if(false)")
 def test_original_r300_users_still_covered(self):
  self.deny("preview","} else if(!SPRINT_OBSERVATION||R212_ACTION_TEST",
            "} else if(false||R212_ACTION_TEST")
 def test_no_hurt_ci_stack_preserved(self):
  self.deny("trial","error.printStackTrace(System.err);",
            "System.err.println(\"hidden cause\");")
 def test_start_phase_ack_required(self):
  self.deny("trial","R799_REAL_FORGE_RENDER_START_SENTINEL",
            "R799_FAKE_SENTINEL")
 def test_end_phase_ack_required(self):
  self.deny("trial","R799_REAL_FORGE_RENDER_END_CONFIRMED",
            "R799_FAKE_END")
 def test_r738_real_focus_precedes_ready(self):
  self.deny("r738",'xdotool windowfocus --sync "$window"',
            'echo "no focus"')
 def test_r780_real_focus_precedes_ready(self):
  self.deny("r780",'xdotool windowfocus --sync "$window"',
            'echo "no focus"')
 def test_ctest_exact_java8_world_gate(self):
  self.deny("cmake",
            "add_test(NAME r795_java8_exact_chest_ci_world_admission",
            "add_test(NAME removed_exact_chest_ci_gate")
if __name__=="__main__":
 unittest.main()
