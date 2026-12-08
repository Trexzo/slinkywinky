"""R697 contract mutation checks. Java8/JNI execution belongs to CTest."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r697_effects_quarantine_source as mod

class EffectsQuarantineSourceContract(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good=mod.load(Path(__file__).resolve().parents[1])
    def test_real_sources_registered_and_original_unverified(self):
        report=mod.audit(self.good)
        self.assertEqual(report["status"],"PASS",report)
        self.assertFalse(report["original_event18_verified"])
        self.assertFalse(report["original_66_module_parity"])
    def deny(self,key,original,replacement):
        sources=self.good.copy()
        self.assertIn(original,sources[key])
        sources[key]=sources[key].replace(original,replacement,1)
        self.assertEqual(mod.audit(sources)["status"],"FAIL")
    def test_no_exception_quarantine_is_rejected(self):
        self.deny("owner","catch (RuntimeException | Error failure)",
                  "catch (SecurityException failure)")
    def test_quarantine_must_close_owner(self):
        self.deny("owner","++writeFailures;","++refused;")
    def test_native_jni_policy_must_be_executed(self):
        self.deny("r694","nativeOwner.observeFourModules(",
                  "nativeOwner.fakeEffects(")
    def test_java_failure_case_is_required(self):
        self.deny("r693","partialPortalWrite()","omittedPortalWrite()")
    def test_temporal_stress_must_cover_replay(self):
        self.deny("r695","gate.refused()==ticks*4","gate.refused()==0")
    def test_live_original_event_claim_is_refused(self):
        self.deny("r694","originalEvent18=UNVERIFIED",
                  "originalEvent18=VERIFIED")
    def test_missing_ctest_is_refused(self):
        self.deny("cmake",
                  "add_test(NAME r694_java8_real_cpp_effects_failure_quarantine",
                  "add_test(NAME removed_r694")
    def test_missing_workflow_java_gate_refused(self):
        self.deny("workflow","cmake --build build-r697 --parallel 4",
                  "echo no game tests")
if __name__=="__main__":unittest.main()
