"""R727 mutation checks for real GuiScreen and original Forge render field."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r727_no_hurt_cam_gui_source as mod

class RealForgeNoHurtCamGuiSource(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=mod.load(Path(__file__).resolve().parents[1])
 def test_exact_source_and_runtime_boundaries(self):
  r=mod.audit(self.good)
  self.assertEqual(r["status"],"PASS",r)
  self.assertFalse(r["original_commercial_renderer_verified"])
  self.assertFalse(r["sixth_native_module_registered"])
 def deny(self,key,old,new):
  contents=self.good.copy()
  self.assertIn(old,contents[key])
  contents[key]=contents[key].replace(old,new,1)
  self.assertEqual(mod.audit(contents)["status"],"FAIL",(key,old,new))
 def test_vanilla_gui_button_mandatory(self):
  self.deny("screen","void actionPerformed(GuiButton clickedButton)",
            "void untrustedCallback(GuiButton clickedButton)")
 def test_no_programmatic_arm(self):
  self.deny("screen","trial.armFromRealGui(this,clickedButton",
            "sourcePreview.armFromRealGui(this,clickedButton")
 def test_genuine_forge_render_start(self):
  self.deny("trial","event.phase==TickEvent.Phase.START",
            "event.phase==TickEvent.Phase.END")
 def test_genuine_forge_render_end(self):
  self.deny("trial",
            "if(event.phase!=TickEvent.Phase.END || !frameOpen)return;",
            "if(event.phase!=TickEvent.Phase.START || !frameOpen)return;")
 def test_real_field_port_mandatory(self):
  self.deny("trial","new ForgeNoHurtCamFieldPort(mc)",
            "new DummyFieldPort(mc)")
 def test_old_field_cleanup_required(self):
  self.deny("trial","live.restorationOnly()",
            "live.untrustedRestore()")
 def test_temp_profile_required(self):
  self.deny("trial",'"R717Offline".equals(client.getSession().getUsername())',
            '"guest".equals(client.getSession().getUsername())')
 def test_separate_environment_consent_required(self):
  self.deny("trial",'"1".equals(System.getenv(ENV))',
            '"0".equals(System.getenv(ENV))')
 def test_six_frame_owner_cannot_coexist(self):
  self.deny("preview",
            'if(Boolean.getBoolean("slinkywinky.r379NoHurtCamForgeTrial"))\n                throw new IllegalStateException(',
            'if(Boolean.getBoolean("slinkywinky.r379OtherTrial"))\n                throw new IllegalStateException(')
 def test_missing_gui_admission_test(self):
  self.deny("r720","happyEightFrames();",
            "removedEightFrames();")
 def test_missing_restore_test(self):
  self.deny("r721","foreignWriterValueNeverOverwritten();",
            "removedForeignWriterTest();")
 def test_missing_java_ctest(self):
  self.deny("cmake",
            "add_test(NAME r721_java8_gui_no_hurt_cam_field_transactions",
            "add_test(NAME removed_r721")
 def test_false_original_renderer_receipt_refused(self):
  self.deny("trial","originalRenderer=UNVERIFIED",
            "originalRenderer=VERIFIED")
 def test_default_trigger_cannot_be_enabled(self):
  self.deny("preview",
            'Boolean.getBoolean("slinkywinky.r717NoHurtCamGuiTrial")',
            'Boolean.TRUE.booleanValue()')
if __name__=="__main__":unittest.main()
