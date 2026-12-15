"""R654: mutation guards, source-only, no native DLL loaded."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r654_fourth_native_sprint_action as mod
ROOT=Path(__file__).resolve().parents[1]

class FourthNativeSprintContract(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=mod.load(ROOT)
 def test_source_gate_valid_but_not_original_gameplay_parity(self):
  r=mod.audit(self.good)
  self.assertEqual(r["status"],"PASS",r)
  self.assertFalse(r["original_game_client_parity_verified"])
  self.assertFalse(r["physical_input_proven"])
 def denied(self,key,a,b):
  data=self.good.copy()
  self.assertIn(a,data[key])
  data[key]=data[key].replace(a,b)
  r=mod.audit(data)
  self.assertEqual(r["status"],"FAIL",r)
 def test_missing_additional_consent(self):
  self.denied("profile",
   '"1".equals(sprintConsent)','true')
 def test_missing_r546_authentic_parent_profile(self):
  self.denied("profile",
   'R546ThreeNativeProfile.current(username,directory)',
   'true')
 def test_missing_user_pushed_gui_click(self):
  self.denied("gui",'movementOwner.r641SprintRequestFromMenu(this,sprintGate',
   'movementOwner.fakeFourthModule(this,sprintGate')
 def test_fourth_gui_becomes_always_present(self):
  self.denied("gui",'if(r641Fourth) {','if(true) {')
 def test_missing_native_owner_epoch(self):
  self.denied("action",'nativeGeneration!=next.generation',
   'nativeGeneration<0')
 def test_missing_source_world_player_identity(self):
  self.denied("action",'world!=w || player!=p || movement!=m',
   'false')
 def test_missing_gui_selection(self):
  self.denied("action",'!next.consented || !next.guiSelected || !next.sourceReady',
   '!next.consented || !next.sourceReady')
 def test_unrelated_native_sprint_state_not_allowed(self):
  self.denied("action",'!next.nativeRequested || !next.nativeActive',
   'false')
 def test_native_cpp_proposal_not_optional(self):
  self.denied("action",'!next.proposeSetSprinting || !next.proposedSprinting',
   'false')
 def test_gameplay_write_from_gui_refused(self):
  self.denied("gui",'void onGuiClosed()',
   'void sabotage(){setSprinting(true);}\nvoid onGuiClosed()')
 def test_gui_must_not_write_even_without_fake_callback(self):
  self.denied("gui","extends GuiScreen",
   "extends GuiScreen { void illegal(){setSprinting(true);} }")
 def test_key_injection_from_action_refused(self):
  self.denied("action",'void release() {',
   'void sabotage(){KeyBinding.setKeyBindState(1,true);}\nvoid release() {')
 def test_wrong_triple_consent_preflight(self):
  self.denied("launcher",'if(-not $R546TripleNativeModuleTrial -or',
   'if($false -or')
 def test_missing_extra_r641_consent_preflight(self):
  self.denied("launcher",'$env:SLINKYWINKY_R641_FOURTH_NATIVE_SPRINT_ACTION',
   '$env:UNTRUSTED_CONSENT')
 def test_missing_native_game_port_smoke(self):
  self.denied("cmake",
   'add_test(NAME r653_java8_real_cpp_sprint_native_game_port',
   'add_test(NAME omitted_native_port_test')
 def test_antidebuff_cannot_gain_unverified_activation(self):
  self.denied("lease",'antiRequested || antiActive',
   'antiRequested && antiActive')
 def test_default_three_module_gate_stays_strict(self):
  self.denied("lease",'sprintRequested || sprintActive',
   'sprintRequested && sprintActive')
if __name__=="__main__":unittest.main()
