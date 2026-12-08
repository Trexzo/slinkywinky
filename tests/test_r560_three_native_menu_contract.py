"""R560 static source contract negatives; never starts Minecraft."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r560_three_native_menu_contract as mod

ROOT=Path(__file__).resolve().parents[1]

class CombinedMenuContract(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.original=mod.load(ROOT)

    def test_exact_source_admitted_as_static_only(self):
        result=mod.audit(self.original)
        self.assertEqual(result["status"],"PASS",result)
        self.assertFalse(result["original_runtime_parity_verified"])
        self.assertFalse(result["physical_input_proven"])
        self.assertFalse(result["all_66_modules_reconstructed"])

    def altered(self,name,old,new):
        contents=self.original.copy()
        self.assertIn(old,contents[name])
        contents[name]=contents[name].replace(old,new,1)
        result=mod.audit(contents)
        self.assertEqual(result["status"],"FAIL",result)

    def test_remove_real_source_button(self):
        self.altered("gui","new GuiButton(558,","new GuiButton(559,")

    def test_remove_hit_native_row(self):
        self.altered("gui","hitOwner.r556NativeMenuState(",
                     "hitOwner.previewState(")

    def test_remove_no_slow_native_readback(self):
        self.altered("jump","nativeOwner.moduleState(module)",
                     "previewState(module)")

    def test_remove_independent_hit_native_request(self):
        self.altered("hit","nativeOwner.request(!before.requested)",
                     "new java.lang.Object()")

    def test_remove_client_epoch_gate(self):
        self.altered("lease","jumpNativeGeneration!=generation",
                     "jumpNativeGeneration==generation")

    def test_remove_hit_epoch_gate(self):
        self.altered("lease","(hitNativeGeneration!=0 && hitNativeGeneration!=generation)",
                     "(hitNativeGeneration!=0 && false)")

    def test_gameplay_write_from_gui_disallowed(self):
        self.altered("gui","void onGuiClosed()",
                     "void misuse() { setSprinting(true); }\nvoid onGuiClosed()")

    def test_unapproved_launcher(self):
        self.altered("launcher","SLINKYWINKY_R546_THREE_NATIVE_ACTIONS",
                     "IGNORED_EXTRA_CONSENT")

    def test_dormant_native_row_readback_required(self):
        self.altered("gui","r569DormantNativeMenuState(",
                     "previewDormantModuleState(")

    def test_dormant_native_guard_cannot_be_removed(self):
        self.altered("jump","state.requestedEnabled || state.activeInWorld",
                     "false")

    def test_dormant_lease_guard_cannot_be_removed(self):
        self.altered("lease","antiRequested || antiActive","false")

    def test_missing_java8_smoke(self):
        self.altered("cmake","r556_java8_three_module_combined_gui_lease",
                     "removed_test")

if __name__=="__main__":unittest.main()
