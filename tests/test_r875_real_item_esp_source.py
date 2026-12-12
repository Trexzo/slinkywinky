"""R875 mutation tests for real-world Item ESP JNI/GL acceptance source."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r875_real_item_esp_source as mod

class RealItemEspSource(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.sources=mod.load(Path(__file__).resolve().parents[1])
 def test_exact_native_source(self):
  result=mod.audit(self.sources)
  self.assertEqual(result["status"],"PASS",result)
  self.assertFalse(result["original_66_module_fidelity_verified"])
 def deny(self,k,old,new):
  f=self.sources.copy()
  self.assertIn(old,f[k])
  f[k]=f[k].replace(old,new,1)
  r=mod.audit(f)
  self.assertEqual(r["status"],"FAIL",(k,old,new,r))
 def test_exact_r880_native_item_ci_temp_gate_required(self):
  self.deny("preview","R880R300ItemCiAdmission.check(",
            "R880R300ItemCiAdmission.mock(")
 def test_r880_separate_ci_consent_cannot_be_removed(self):
  self.deny("itemgate",
            "if(!githubActions || !separatelyConsented || !r861Selected)",
            "if(!r861Selected)")
 def test_all_16_unauthorized_profiles_are_exercised(self):
  self.deny("itemsmoke","must(refused==16,","must(refused==0,")
 def test_r884_java8_ctest_mandatory(self):
  self.deny("cmake",
            "add_test(NAME r884_java8_exact_item_ci_world_admission",
            "add_test(NAME removed_r884")
 def test_exact_item_ci_receipt_mandatory(self):
  self.deny("driver",
            'await_marker "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS"',
            'await_marker "R880_MOCK_CI_PASS"')
 def test_actual_integrated_server_spawn_required(self):
  self.deny("fixture","world.spawnEntityInWorld(drop)",
            "world.fakeSpawnEntityInWorld(drop)")
 def test_real_diamond_item_fixture_required(self):
  self.deny("fixture","new ItemStack(Items.diamond,3)",
            "new ItemStack(Items.air,3)")
 def test_server_tick_owner_required(self):
  self.deny("fixture","server.addScheduledTask(new Runnable()",
            "runUnsafeOnClientThread(new Runnable()")
 def test_only_ci_can_spawn(self):
  self.deny("fixture",'"true".equals(System.getenv("GITHUB_ACTIONS"))',
            '"false".equals(System.getenv("GITHUB_ACTIONS"))')
 def test_exact_game_directory_required(self):
  self.deny("fixture",
            '"slinkywinky-r304-independent-forge-R861CI".equals(game.getName())',
            '"slinkywinky-other-user-game".equals(game.getName())')
 def test_real_item_native_rows_required(self):
  self.deny("preview","nativeReceipt.itemRows>0 &&",
            "nativeReceipt.itemRows<0 &&")
 def test_no_dummy_native_entity_plan(self):
  self.deny("preview","r301EspNative.entityPlan(",
            "r301EspNative.fakeEntityPlan(")
 def test_exact_gl_error_checked_after_draw(self):
  self.deny("renderer","draw(plan,false);",
            "fakeDraw(plan,false);")
 def test_nonempty_item_draw_required(self):
  self.deny("renderer","if(positive<1 || positive>100)",
            "if(positive<0 || positive>100)")
 def test_actual_native_quantity_three_contract(self):
  self.deny("preview","R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS",
            "R965_FAKE_JAVA_ITEM_COUNT")
 def test_forged_one_item_stack_quantity_rejected(self):
  self.deny("preview","maxQuantity!=3",
            "maxQuantity!=0")
 def test_real_game_requires_quantity_receipt(self):
  self.deny("driver",
            'await_marker "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS"',
            'await_marker "R965_FAKE_ITEM_COUNT"')
 def test_exact_64frame_in_game_retirement(self):
  self.deny("preview","if(r861NonemptyGlFrames==64)",
            "if(r861NonemptyGlFrames==640000)")
 def test_ci_disabled_in_normal_profile(self):
  self.deny("gradle","if (project.hasProperty('r861RealItemEspCi')) {",
            "if (project.hasProperty('normalUserMode')) {")
 def test_actual_client_must_launch(self):
  self.deny("driver","-Pr861RealItemEspCi runClient --stacktrace",
            "-Pr861RealItemEspCi fakeRunClient")
 def test_script_rejects_empty_native_rows(self):
  self.deny("driver","int(native.group(1))<1",
            "int(native.group(1))<-1")
 def test_real_game_artifact_must_be_uploadable(self):
  self.deny("workflow","uses: actions/upload-artifact@v4",
            "uses: actions/fake-artifact@v4")
 def test_original_visual_parity_cannot_be_faked(self):
  self.deny("preview","originalCommercialRenderer=UNVERIFIED",
            "originalCommercialRenderer=VERIFIED")
if __name__=="__main__":
 unittest.main()
