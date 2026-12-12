"""R685 source contract mutations, no game/JNI execution."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r685_fifth_native_effects_source as mod

ROOT=Path(__file__).resolve().parents[1]
class FifthEffectsSourceContract(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=mod.load(ROOT)
 def test_actual_gameplay_port_source_not_original_event18(self):
  r=mod.audit(self.good)
  self.assertEqual(r["status"],"PASS",r)
  self.assertFalse(r["original_event18_verified"])
  self.assertFalse(r["all_66_modules_reconstructed"])
 def deny(self,key,old,new):
  f=self.good.copy()
  self.assertIn(old,f[key])
  f[key]=f[key].replace(old,new,1)
  r=mod.audit(f)
  self.assertEqual(r["status"],"FAIL",r)
 def test_missing_extra_local_consent(self):
  self.deny("profile",
   '"1".equals(consent)','true')
 def test_parent_three_native_source_required(self):
  self.deny("profile",
   'R546ThreeNativeProfile.current(username,directory)','true')
 def test_original_gui_fifth_action_must_be_authorized(self):
  self.deny("gui",'movementOwner.r665AntiRequestFromMenu(this,antiGate',
   'fakeSource.r665AntiRequestFromMenu(this,antiGate')
 def test_gameplay_port_must_read_real_potion_duration(self):
  self.deny("port",
   'PotionEffect.class.getDeclaredField(name)',
   'UntrustedPotion.class.getDeclaredField(name)')
 def test_native_cpp_four_module_policy_mandatory(self):
  self.deny("jump",
   'nativeOwner.observeFourModules(','nativeOwner.fakeEffects(')
 def test_source_event18_promotion_refused(self):
  self.deny("jump","originalEvent18=UNVERIFIED distinctConsent=1",
   "originalEvent18=VERIFIED distinctConsent=1")
 def test_potion_seeding_disallowed(self):
  self.deny("jump",'r665Actions.apply(',
   'seedBlindness(100);r665Actions.apply(')
 def test_foreign_effects_gui_epoch_refused(self):
  self.deny("lease",
   'antiNativeGeneration!=generation',
   'antiNativeGeneration<0')
 def test_duplicate_effects_epoch_guard_is_not_validated(self):
  self.deny("lease",
   'antiNativeGeneration!=generation',
   'antiNativeGeneration!=generation || antiNativeGeneration!=generation')
 def test_effects_native_separate_gui_consent(self):
  self.deny("lease",
   '!effectsSeparatelyConsented','false')
 def test_cross_enable_sprint_not_inherited(self):
  self.deny("lease",
   '(!sprintSeparatelyConsented &&',
   '(sprintSeparatelyConsented &&')
 def test_real_native_field_write_code_required(self):
  self.deny("field",'port.setBlindnessDuration(0)',
   'new Object()')
 def test_native_field_owner_snapshot_required(self):
  self.deny("effect",
   '!next.nativeRequested || !next.nativeActive',
   'false')
 def test_replay_next_tick_denied(self):
  self.deny("effect",'next.tick<=lastTick','next.tick<0')
 def test_missing_real_java8_native_port_test(self):
  self.deny("cmake",
   'add_test(NAME r677_java8_real_cpp_native_effects_to_field_port',
   'add_test(NAME omitted_r677_effect_test')
 def test_fifth_launcher_not_default(self):
  self.deny("launcher",
   '[switch]$R665FifthNativeAntiDebuffTrial',
   '[switch]$UntrustedFifth')
if __name__=="__main__":unittest.main()
