"""R626 adversarial source/JNI source-contract fixture tests."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r626_native_sprint_source as mod

ROOT=Path(__file__).resolve().parents[1]

class SprintNativeSourceAudit(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good=mod.load(ROOT)
    def test_exact_native_source_shape(self):
        result=mod.audit(self.good)
        self.assertEqual(result["status"],"PASS",result)
        self.assertFalse(result["sprint_gameplay_enabled"])
        self.assertFalse(result["physical_key_attested"])
    def denied(self,key,a,b):
        data=self.good.copy()
        self.assertIn(a,data[key])
        data[key]=data[key].replace(a,b,1)
        result=mod.audit(data)
        self.assertEqual(result["status"],"FAIL",result)
    def test_source_bootstrap_required(self):
        self.denied("forge",
            "new ForgeR623RealSprintNativeReadOnlyTrial(Minecraft.getMinecraft())",
            "new UntrustedNativeOwner()")
    def test_native_client_thread_source_required(self):
        self.denied("source","mc.isCallingFromMinecraftThread()",
                    "untrusted.isClientThread()")
    def test_actual_keybinding_memory_required(self):
        self.denied("source","mc.gameSettings.keyBindSprint.isKeyDown()",
                    "inventedKeyState()")
    def test_actual_native_cpp_decision_required(self):
        self.denied("source","nativeProbe.observeModules(",
                    "simulatedPolicy(")
    def test_unrelated_native_actions_must_remain_off(self):
        self.denied("source","d.hasJumpTicks || d.noSlowEvaluated",
                    "false")
    def test_native_epoch_required(self):
        self.denied("lease","nativeGeneration!=generation",
                    "false")
    def test_owner_identity_required(self):
        self.denied("lease","actualPlayer!=player",
                    "false")
    def test_field_mutation_refused(self):
        self.denied("source","void retire(String why) {",
                    "void misuse(){mc.thePlayer.setSprinting(true);}\n"+
                    "void retire(String why) {")
    def test_original_parity_must_remain_unverified(self):
        self.denied("source","originalSprintParity=UNVERIFIED",
                    "originalSprintParity=VERIFIED")
    def test_native_jni_smoke_required(self):
        self.denied("cmake",
            "add_test(NAME r622_java8_real_cpp_sprint_readonly_jni_policy",
            "add_test(NAME omitted_test")

if __name__=="__main__":unittest.main()
