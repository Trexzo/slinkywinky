"""Disposable source-log accept/reject tests; no Minecraft execution."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
sys.path.insert(0,str(Path(__file__).resolve().parent))
import verify_r679_fifth_native_effects_acceptance as mod
from test_r562_three_native_acceptance import AcceptanceTests
from test_r600_consolidated_source_session import good as base_good
from test_r656_fourth_native_sprint_acceptance import good as four_good

ROOT=Path(__file__).resolve().parents[1]
def on(epoch):
 return ("R670_REAL_MINECRAFT_GUISCREEN_ANTIDEBUFF_NATIVE_ACK "+
         "generation=%d requested=1 active=1 clicks=1 "%epoch+
         "source=vanilla_gui_actionPerformed "+
         "originalEvent18=UNVERIFIED distinctConsent=1")
def effect(epoch):
 return ("R671_REAL_FORGE_NATIVE_ANTIDEBUFF_FIELD_WRITE "+
         "generation=%d sourceMs=100090 nativeActive=1 requested=1 "%epoch+
         "blindnessWritten=1 portalWritten=1 "+
         "source=FML_PlayerTick_END originalEvent18=UNVERIFIED "+
         "distinctConsent=1")
def off(epoch):
 return ("R670_REAL_MINECRAFT_GUISCREEN_ANTIDEBUFF_NATIVE_ACK "+
         "generation=%d requested=0 active=0 clicks=2 "%epoch+
         "source=vanilla_gui_actionPerformed "+
         "originalEvent18=UNVERIFIED distinctConsent=1")
def retire():
 return ("R671_FIFTH_ANTIDEBUFF_GAME_FIELD_OWNER_RETIRED "+
         "blindnessWrites=1 portalWrites=1 "+
         "originalEvent18=UNVERIFIED distinctConsent=1")
def good(fourth=False):
 source=four_good() if fourth else base_good()
 epoch=8 if fourth else 1
 lines=source.splitlines()
 at=next(i for i,line in enumerate(lines)
         if line.startswith("R546_THREE_MODULE_NO_SLOW_OWNER_RETIRED "))
 lines[at:at]=[on(epoch),effect(epoch),off(epoch)]
 at=next(i for i,line in enumerate(lines)
         if line.startswith("R533_NATURAL_JUMP_LOCAL_OWNER_RETIRED "))
 lines.insert(at,retire())
 return "\n".join(lines)+"\n"

class FifthNativeEffects(unittest.TestCase):
 def setUp(self):
  self.fixture=AcceptanceTests(
      methodName="test_exact_evidence_consistency_only")
  self.fixture.setUp()
  self.root=self.fixture.root
  self.sha=self.fixture.sha
  self.fixture.preflight.append("R665_FIFTH_NATIVE_ANTIDEBUFF_PROFILE=True")
  self.fixture.put_preflight()
  self.log=self.root/"r207-forge-stdout.log"
  self.log.write_text(good(),encoding="utf-8")
 def tearDown(self):
  self.fixture.tearDown()
 def report(self):
  return mod.verify(self.root,self.sha,ROOT)
 def deny(self):
  r=self.report()
  self.assertEqual(r["status"],"FAIL",r)
  self.assertFalse(r["original_client_attested"])
  self.assertFalse(r["original_event18_verified"])
  self.assertFalse(r["all_66_modules_reconstructed"])
 def replaced(self,old,new):
  text=self.log.read_text(encoding="utf-8")
  self.assertIn(old,text)
  self.log.write_text(text.replace(old,new,1),encoding="utf-8")
  self.deny()
 def test_pure_source_accepts_unverified_event18(self):
  result=mod.audit_text(good(),
      "R665_FIFTH_NATIVE_ANTIDEBUFF_PROFILE=True\n"+
      "R546_THREE_NATIVE_MODULE_LOCAL_PROFILE=True\n"+
      "R565_NATIVE_JNI_TEMP_STAGED=True\n"+
      "PROFILE=ISOLATED_TEMPORARY\nLOGIN=OFFLINE_DUMMY",1)
  self.assertEqual(result["status"],"PASS",result)
  self.assertEqual(result["blindness_field_writes"],1)
  self.assertEqual(result["portal_field_writes"],1)
 def test_full_base_three_plus_fifth_source_gate(self):
  report=self.report()
  self.assertEqual(report["status"],"PASS",report)
  self.assertEqual(report["local_trial_native_action_modules"],4)
  self.assertFalse(report["original_event18_verified"])
 def test_optional_fourth_plus_fifth_source_gate(self):
  self.fixture.preflight.append("R641_FOURTH_NATIVE_SPRINT_PROFILE=True")
  self.fixture.put_preflight()
  self.log.write_text(good(True),encoding="utf-8")
  report=self.report()
  self.assertEqual(report["status"],"PASS",report)
  self.assertEqual(report["local_trial_native_action_modules"],5)
  self.assertFalse(report["original_client_attested"])
 def test_missing_extra_fifth_consent(self):
  self.fixture.preflight.remove("R665_FIFTH_NATIVE_ANTIDEBUFF_PROFILE=True")
  self.fixture.put_preflight()
  self.deny()
 def test_unverified_original_event18_cannot_be_promoted(self):
  self.replaced("originalEvent18=UNVERIFIED",
                "originalEvent18=VERIFIED")
 def test_missing_fifth_native_gui_ack(self):
  self.replaced(on(1),"")
 def test_missing_native_effect_field_action(self):
  self.replaced(effect(1),"")
 def test_missing_field_action_retirement(self):
  self.replaced(retire(),"")
 def test_no_game_field_write_cannot_pass(self):
  self.replaced("blindnessWritten=1 portalWritten=1",
                "blindnessWritten=0 portalWritten=0")
 def test_fake_original_event18_source_cannot_pass(self):
  self.replaced("source=FML_PlayerTick_END originalEvent18",
                "source=FAKE_original_event18 originalEvent18")
 def test_native_gui_wrong_epoch_cannot_pass(self):
  self.replaced("R670_REAL_MINECRAFT_GUISCREEN_ANTIDEBUFF_NATIVE_ACK generation=1",
                "R670_REAL_MINECRAFT_GUISCREEN_ANTIDEBUFF_NATIVE_ACK generation=3")
 def test_field_counts_must_equal_retirement_receipt(self):
  self.replaced("blindnessWrites=1 portalWrites=1",
                "blindnessWrites=0 portalWrites=1")
 def test_source_field_write_after_off_gui_denied(self):
  old=on(1)+"\n"+effect(1)+"\n"+off(1)
  self.replaced(old,on(1)+"\n"+off(1)+"\n"+effect(1))
 def test_cross_owned_native_artifact_swap_denied(self):
  (self.root/"natives"/"slinkywinky_jni.dll").write_bytes(
      b"substituted unreviewed native data")
  self.deny()
 def test_duplicate_native_source_ack_denied(self):
  self.log.write_text(good().replace(on(1),on(1)+"\n"+on(1)),
                      encoding="utf-8")
  self.deny()
 def test_native_source_broken_without_fifth_still_fails(self):
  self.replaced("R548_REAL_MINECRAFT_PRECONSUME_NO_SLOW_NATIVE_WRITE",
                "FAKE_NO_SLOW_WRITE")
 def test_binary_or_overlong_source_log_refused(self):
  with self.assertRaises(ValueError):
   mod.audit_text("binary\x00log","",1)
  with self.assertRaises(ValueError):
   mod.audit_text("a"*2000001,"",1)

if __name__=="__main__":unittest.main()
