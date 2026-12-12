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
        self.deny("r693","\n        partialPortalWrite();",
                  "\n        omittedPortalWrite();")
    def test_temporal_stress_must_cover_replay(self):
        self.deny("r695","gate.refused()==ticks*4","gate.refused()==0")
    def test_live_original_event_claim_is_refused(self):
        self.deny("r694","originalEvent18=UNVERIFIED",
                  "originalEvent18=VERIFIED")
    def test_missing_ctest_is_refused(self):
        self.deny("cmake",
                  "add_test(NAME r694_java8_real_cpp_effects_failure_quarantine",
                  "add_test(NAME removed_r694")
    def test_same_epoch_replay_fence_is_required(self):
        self.deny("owner","next.tick<=highWaterTick","next.tick<0")
    def test_different_world_rearm_is_refused(self):
        self.deny("owner","next.generation!=leasedGeneration",
                  "next.generation<0")
    def test_post_write_field_identity_is_required(self):
        self.deny("owner","port.playerIdentity()!=nextPlayer",
                  "port.playerIdentity()==nextPlayer")
    def test_real_native_jni_policy_is_required(self):
        self.deny("r701","owner.observeFourModules(",
                  "owner.fakeEffects(")
    def test_cross_module_fault_owner_is_required(self):
        self.deny("r704","\n        failedEffectsMustNotStrandRenderer();",
                  "\n        removedFieldFaultScenario();")
    def test_sticky_lineage_guard_is_required(self):
        self.deny("owner","lineageWorld!=nextWorld",
                  "lineageWorld==nextWorld")
    def test_negative_duration_preflight_is_required(self):
        self.deny("owner","R710 invalid negative blindness duration",
                  "R710 unchecked negative duration")
    def test_real_native_lineage_test_is_required(self):
        self.deny("r711","oldOwner.lineageRefusals()==1",
                  "oldOwner.lineageRefusals()<0")
    def test_long_session_stress_is_required(self):
        self.deny("r712","final int samples=8192",
                  "final int samples=0")
    def test_workflow_requires_actual_ctest_expression(self):
        self.deny("workflow","^(r69[345]|r70[0149]|r71[0-4])_java8_",
                  "echo pass")
    def test_missing_workflow_java_gate_refused(self):
        self.deny("workflow","cmake --build build-r697 --parallel 4",
                  "echo no game tests")
if __name__=="__main__":unittest.main()
