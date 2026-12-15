"""R765 mutation tests for actual Forge Chest GUI and C++ source plan."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r765_chest_esp_gui_source as mod

class RealChestEspGuiContract(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=mod.load(Path(__file__).resolve().parents[1])
 def test_exact_native_source_and_unverified_original(self):
  r=mod.audit(self.good)
  self.assertEqual(r["status"],"PASS",r)
  self.assertFalse(r["original_gui_parity_verified"])
  self.assertFalse(r["all_66_reconstructed"])
 def deny(self,key,old,new):
  sources=self.good.copy()
  self.assertIn(old,sources[key])
  sources[key]=sources[key].replace(old,new,1)
  report=mod.audit(sources)
  self.assertEqual(report["status"],"FAIL",(key,old,new,report))
 def test_all_four_distinct_consent_boundaries_required(self):
  needle='"1".equals(System.getenv("SLINKYWINKY_R751_CHEST_GUI"))'
  self.assertEqual(self.good["preview"].count(needle),4)
  for occurrence in range(4):
   source=self.good["preview"]
   at=-1
   for _ in range(occurrence+1):
    at=source.find(needle,at+1)
   self.assertGreaterEqual(at,0)
   modified=source[:at]+'"0".equals(System.getenv("SLINKYWINKY_R751_CHEST_GUI"))'+source[at+len(needle):]
   payload=self.good.copy()
   payload["preview"]=modified
   report=mod.audit(payload)
   self.assertEqual(report["status"],"FAIL",report)
 def test_actual_minecraft_gui_action_is_mandatory(self):
  self.deny("screen","void actionPerformed(GuiButton button)",
            "void untrustedFakeClick(GuiButton button)")
 def test_actual_button_source_is_unique(self):
  self.deny("screen",
            "observer.r751ChestGuiClick(this,world,player,",
            "mock.r751ChestGuiClick(this,world,player,")
 def test_default_no_user_click_no_gl(self):
  self.deny("preview",
            'Boolean.getBoolean("slinkywinky.r751ChestEspGuiTrial")',
            'Boolean.getBoolean("slinkywinky.untrustedAlwaysOn")')
 def test_separate_r751_consent_is_required(self):
  self.deny("preview",
            '"1".equals(System.getenv("SLINKYWINKY_R751_CHEST_GUI"))',
            '"0".equals(System.getenv("SLINKYWINKY_R751_CHEST_GUI"))')
 def test_real_native_plan_is_required(self):
  self.deny("preview",
            "r301EspNative.chestPlan(",
            "r301EspNative.fakeChestPlan(")
 def test_64frame_finite_lease_is_required(self):
  self.deny("gate","public static final int MAX_FRAMES=64",
            "public static final int MAX_FRAMES=999999")
 def test_gl_has_actual_native_plan_input(self):
  self.deny("preview","ForgeChestEspDebugRenderer.draw(plan);",
            "ForgeChestEspDebugRenderer.fake(plan);")
 def test_gui_must_refuse_stale_native_world(self):
  self.deny("gate","worldToken==wt && playerToken==pt",
            "worldToken==wt || playerToken==pt")
 def test_gl_completion_required_before_ack(self):
  self.deny("preview","r751ChestGate.finish(mc.theWorld,mc.thePlayer,",
            "r751ChestGate.fakeFinish(mc.theWorld,mc.thePlayer,")
 def test_jni_plan_gate_is_not_simulated(self):
  self.deny("native",
            "EspNativeReadOnlyPreview.ChestPlan nativePlan=\n                nativePreview.chestPlan(result,0.25,1.0,2.0);",
            "EspNativeReadOnlyPreview.ChestPlan nativePlan=\n                mockPreview.chestPlan(result,0.25,1.0,2.0);")
 def test_real_cpp_jni_output_mandatory(self):
  self.deny("jni_runner",
            'NOT OUT MATCHES "R762_REAL_CPP_JNI_CHEST_GUI_64_PLAN_GATE_PASS"',
            'NOT OUT MATCHES "R762_FAKE_GUI_PLAN_GATE_PASS"')
 def test_stress_test_must_execute(self):
  self.deny("r760",
            "for(int i=0;i<4096;i++)one(i);",
            "for(int i=0;i<0;i++)one(i);")
 def test_java8_ctest_registration_mandatory(self):
  self.deny("cmake",
            "add_test(NAME r760_java8_chest_esp_gui_lifetime_stress",
            "add_test(NAME removed_r760")
 def test_original_gui_parity_claim_refused(self):
  self.deny("preview","originalGui=UNVERIFIED",
            "originalGui=VERIFIED")
 def test_actual_render_world_last_path_required(self):
  self.deny("preview",
            "@SubscribeEvent public void onR303ChestWorldRender(RenderWorldLastEvent event)",
            "public void fakeRender(RenderWorldLastEvent event)")
if __name__=="__main__":
 unittest.main()
