"""R737 adversarial source tests for CI-only real Minecraft GUI acceptance."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r737_real_forge_gui_ci as mod

class RealForgeGuiCiSource(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=mod.load(Path(__file__).resolve().parents[1])
 def test_exact_sources_and_no_original_parity(self):
  r=mod.audit(self.good)
  self.assertEqual(r["status"],"PASS",r)
  self.assertTrue(r["ci_synthetic_click_not_human"])
  self.assertFalse(r["original_commercial_renderer_verified"])
  self.assertFalse(r["all_66_reconstructed"])
 def deny(self,key,old,new):
  src=self.good.copy()
  self.assertIn(old,src[key])
  src[key]=src[key].replace(old,new,1)
  r=mod.audit(src)
  self.assertEqual(r["status"],"FAIL",(key,old,new,r))
 def test_actual_game_world_mandatory(self):
  self.deny("trial",
            'R733_CI?"R733-local-only":"R738-local-only",',
            'R733_CI?"untrusted":"untrusted",')
 def test_actual_gui_callback_is_required(self):
  self.deny("screen","actionPerformed(confirm);",
            "mockButton(confirm);")
 def test_ci_only_screen_flag_is_mandatory(self):
  self.deny("screen",'Boolean.getBoolean("slinkywinky.r733NoHurtCamCi")',
            'Boolean.getBoolean("slinkywinky.unverifiedGuiFlag")')
 def test_main_trial_submits_gui(self):
  self.deny("trial","screen.r733CiSimulatedClick();",
            "screen.fakeClick();")
 def test_manual_click_cannot_be_falsely_verified(self):
  self.deny("trial","simulatedGuiClick=1 physicalClickVerified=0",
            "simulatedGuiClick=1 physicalClickVerified=1")
 def test_ci_only_gradle_gate_mandatory(self):
  self.deny("gradle",
            "if (project.hasProperty('r733NoHurtCamGuiCi')) {",
            "if (project.hasProperty('untrustedCi')) {")
 def test_explicit_environment_consent_mandatory(self):
  self.deny("gradle",
            "if (project.hasProperty('r733NoHurtCamGuiCi')) {\n    if (System.getenv('GITHUB_ACTIONS') != 'true' ||\n        System.getenv('SLINKYWINKY_R717_NO_HURT_GUI') != '1' ||",
            "if (project.hasProperty('r733NoHurtCamGuiCi')) {\n    if (System.getenv('GITHUB_ACTIONS') != 'true' ||\n        System.getenv('SLINKYWINKY_R717_NO_HURT_GUI') != '0' ||")
 def test_exclusive_r381_profile_is_mandatory(self):
  self.deny("gradle",
            "System.getenv('SLINKYWINKY_R717_NO_HURT_GUI') != '1' ||\n        project.hasProperty('r381NoHurtCamCi') ||",
            "System.getenv('SLINKYWINKY_R717_NO_HURT_GUI') != '1' ||\n        project.hasProperty('fakeSafeProfile') ||")
 def test_fresh_temp_world_required(self):
  self.deny("gradle",
            "'slinkywinky-r717-independent-forge-R733CI'",
            "'slinkywinky-untrusted-default'")
 def test_exact_client_test_has_real_gradle_launch(self):
  self.deny("workflow",
            "-Pr733NoHurtCamGuiCi runClient --stacktrace",
            "-Pr733NoHurtCamGuiCi fakeClient --stacktrace")
 def test_real_render_acceptance_logged_and_checked(self):
  self.deny("workflow",
            '"R733_REAL_FORGE_GUI_EIGHT_RENDER_FRAMES_CI_PASS",',
            '"R733_FAKE_GUI_EIGHT_RENDER_FRAMES_CI_PASS",')
 def test_old_ender_guard_required(self):
  self.deny("existing",
            "if(event.phase!=TickEvent.Phase.END || !frameOpen)return;",
            "if(event.phase!=TickEvent.Phase.START || !frameOpen)return;")
 def test_two_real_jni_decisions_remain_required(self):
  self.deny("effects",
            'r711.count("R701NativeEffectsReenableJniSmoke.observe(")!=2',
            'r711.count("R701NativeEffectsReenableJniSmoke.observe(")!=1')
 def test_no_default_enable(self):
  self.deny("preview",
            'Boolean.getBoolean("slinkywinky.r717NoHurtCamGuiTrial")',
            'Boolean.getBoolean("slinkywinky.untrustedAlwaysEnabled")')
if __name__=="__main__":
 unittest.main()
