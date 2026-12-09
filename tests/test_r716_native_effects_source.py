"""R716 executable-source and call ordering mutation tests, no Minecraft."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r716_native_effects_source as audit

ROOT=Path(__file__).resolve().parents[1]
class NativeEffectsSourceContract(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=audit.load(ROOT)
 def test_accepted_source_is_not_original_event18(self):
  result=audit.audit(self.good)
  self.assertEqual(result["status"],"PASS",result)
  self.assertEqual(result["java8_ctest_registrations"],6)
  self.assertFalse(result["original_event18_verified"])
  self.assertFalse(result["all_66_reconstructed"])
 def deny(self,key,old,new):
  files=self.good.copy()
  self.assertIn(old,files[key])
  files[key]=files[key].replace(old,new,1)
  result=audit.audit(files)
  self.assertEqual(result["status"],"FAIL",result)
 def test_world_source_cannot_rebind_after_disable(self):
  self.deny("owner","lineageWorld!=nextWorld",
            "lineageWorld==nextWorld")
 def test_input_source_cannot_rebind_after_disable(self):
  self.deny("owner","lineageInput!=realMovementInput",
            "lineageInput==realMovementInput")
 def test_release_cannot_erase_native_epoch(self):
  self.deny("owner",
            "world=player=input=null;epoch=lastTick=0L;",
            "world=player=input=null;epoch=lastTick=0L;highWaterTick=0L;")
 def test_source_field_duration_must_be_preflighted(self):
  self.deny("owner",
            "R710 invalid negative blindness duration",
            "unchecked negative blindness duration")
 def test_portal_nonfinite_values_must_be_denied(self):
  self.deny("owner",
            "R710 nonfinite portal distortion preflight",
            "unchecked portal distortion")
 def test_actual_gameplay_port_write_must_follow_preflight(self):
  self.deny("owner",
            "if(Float.isNaN(current) || Float.isInfinite(current) ||",
            "if(false && Float.isNaN(current) || Float.isInfinite(current) ||")
 def test_main_must_invoke_all_replay_cases(self):
  self.deny("r709",'changedIdentity("world");',
            'removedIdentity("world");')
 def test_main_must_invoke_invalid_field_case(self):
  self.deny("r710","invalidPreviousPortal();",
            "removedPreviousPortal();")
 def test_native_jni_observation_mandatory(self):
  self.deny("r711","R701NativeEffectsReenableJniSmoke.observe(",
            "MockNativeEffects.observe(")
 def test_no_hurt_cam_old_owner_cleanup_required(self):
  self.deny("r713","hurt.release(oldHurtPort,19,true)",
            "fakeRestore(oldHurtPort,19,true)")
 def test_511_unauthorized_combinations_required(self):
  self.deny("r714","gate.refused()==511",
            "gate.refused()==0")
 def test_ctest_wiring_required(self):
  self.deny("cmake",
            "add_test(NAME r711_java8_real_cpp_effects_world_lineage",
            "add_test(NAME removed_r711")
 def test_actual_workflow_execution_required(self):
  self.deny("workflow",
            "python3 tools/audit_r716_native_effects_source.py",
            "echo skipped")
 def test_prevent_false_original_event_claim(self):
  self.deny("r711","originalEvent18=UNVERIFIED",
            "originalEvent18=VERIFIED")
if __name__=="__main__":unittest.main()
