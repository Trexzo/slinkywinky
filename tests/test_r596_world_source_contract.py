"""R596 strictly passive real Forge source inspection with mutations."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r596_world_source_contract as mod

ROOT=Path(__file__).resolve().parents[1]

class WorldSourceContract(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good=mod.load(ROOT)
    def test_exact_source_is_only_read_only(self):
        result=mod.audit(self.good)
        self.assertEqual(result["status"],"PASS",result)
        self.assertFalse(result["gameplay_module_actions_added"])
        self.assertFalse(result["all_66_modules_reconstructed"])
    def altered(self,key,old,new):
        contents=self.good.copy()
        self.assertIn(old,contents[key])
        contents[key]=contents[key].replace(old,new,1)
        result=mod.audit(contents)
        self.assertEqual(result["status"],"FAIL",result)
    def test_unapproved_bootstrap(self):
        self.altered("forge",
            "new ForgeR586WorldSourceObserver(Minecraft.getMinecraft())",
            "new FakeWorldSourceObserver()")
    def test_no_owner_permission(self):
        self.altered("observer","R546ThreeNativeProfile.current(",
                     "R546ThreeNativeProfile.bypass(")
    def test_missing_mouse_target(self):
        self.altered("observer","mc.objectMouseOver","fakePacketRay")
    def test_missing_jump_cooldown_source(self):
        self.altered("observer",".readJumpTicks()",".inventedCooldown()")
    def test_missing_item_use_source(self):
        self.altered("observer","current.isUsingItem()",
                     "syntheticItemUse()")
    def test_missing_potion_source(self):
        self.altered("observer","Potion.blindness","FakePotion")
    def test_missing_world_source(self):
        self.altered("observer","mc.theWorld.isRemote",
                     "fakeWorld.isRemote")
    def test_unverified_original_promotion(self):
        self.altered("observer",
            "originalNativeModuleParity=UNVERIFIED",
            "originalNativeModuleParity=VERIFIED")
    def test_gameplay_write_from_passive_source(self):
        self.altered("observer",
            "void retire(String why) {",
            "void untrusted(){new ForgeModuleActionPort(mc).writeJumpTicks(0);}\n"+
            "void retire(String why) {")
    def test_missing_readonly_lifecycle(self):
        self.altered("observer","timeline.closed()",
                     "timeline.neverClose()")
    def test_missing_cpp_source_fence(self):
        self.altered("lease","frame.input!=input","false")
    def test_missing_bounded_capacity(self):
        self.altered("lease","if(frames==CAPACITY)close()",
                     "if(false)close()")
    def test_missing_java8_test(self):
        self.altered("cmake",
            "add_test(NAME r586_java8_bounded_world_module_source_timeline",
            "add_test(NAME omitted_source_test")

if __name__=="__main__":unittest.main()
