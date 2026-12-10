"""R1140 original-click JNI shadow log parser; synthetic transcripts ONLY."""
import unittest
from r1100_original_click_runtime_receipts import VerificationError
from test_r1100_original_click_runtime_receipts import fixture as base_fixture
from r1140_original_cpp_shadow_receipts import verify_shadow

P="[SlinkyWinkyInstrument] "
def fixture():
    lines=base_fixture()
    lines.insert(4,P+(
        "R1134_ORIGINAL_NOHIT_CPP_SHADOW_OPEN_PASS "+
        "owner=original-client-thread nativeR536=REAL nativeRequested=1 "+
        "gameplayEnabled=0 fieldWrites=0 inputOrigin=UNVERIFIED"))
    lines.insert(5,P+(
        "R1134_ORIGINAL_AVE_AW_CPP_EVENT14_SHADOW_PASS "+
        "cooldown=5 nativeAdmitted=1 clearProposed=1 "+
        "actualPrimaryMouse=UNVERIFIED gameplayEnabled=0 fieldWrites=0"))
    lines.insert(8,P+(
        "R1135_ORIGINAL_CPP_SHADOW_SUMMARY nativeEvents=1 "+
        "nativeClearProposals=1 closed=1 postCloseStateDenied=1 "+
        "originalHardwareInput=UNVERIFIED gameplayEnabled=0 fieldWrites=0"))
    lines.append(P+(
        "R1135_ORIGINAL_REAL_CPP_EVENT14_SHADOW_RESTORED_PASS "+
        "ticks=20 events=1 clearProposals=1 nativeController=R536 postCloseStateDenied=1 "+
        "originalHardware=UNVERIFIED gameplayEnabled=0 fieldWrites=0"))
    return lines

class R1140ShadowReceipts(unittest.TestCase):
    def assert_rejected(self,lines):
        with self.assertRaises(VerificationError):
            verify_shadow("\n".join(lines)+"\n")
    def test_synthetic_shadow_fixture_passes_as_structure_only(self):
        result=verify_shadow("\n".join(fixture())+"\n")
        self.assertEqual(result["reported_real_cpp_shadow_event14"],1)
        self.assertEqual(result["reported_cpp_clear_proposals"],1)
        self.assertEqual(result["original_game_runtime"],
                         "UNVERIFIED_BY_LOG_PARSER_ALONE")
        self.assertEqual(result["gameplay_module"],"OFF")
    def test_each_four_shadow_stages_independently_mandatory(self):
        for marker in ("R1134_ORIGINAL_NOHIT_CPP_SHADOW_OPEN_PASS",
                       "R1134_ORIGINAL_AVE_AW_CPP_EVENT14_SHADOW_PASS",
                       "R1135_ORIGINAL_CPP_SHADOW_SUMMARY",
                       "R1135_ORIGINAL_REAL_CPP_EVENT14_SHADOW_RESTORED_PASS"):
            with self.subTest(stage=marker):
                self.assert_rejected([x for x in fixture() if marker not in x])
    def test_fake_original_hardware_pressed_refused(self):
        f=fixture()
        f[5]=f[5].replace("actualPrimaryMouse=UNVERIFIED",
                          "actualPrimaryMouse=VERIFIED")
        self.assert_rejected(f)
    def test_non_original_cpp_owner_refused(self):
        f=fixture()
        f[4]=f[4].replace("nativeR536=REAL","nativeR536=SIMULATED")
        self.assert_rejected(f)
    def test_cpp_shadow_must_never_game_write(self):
        f=fixture()
        f[5]=f[5].replace("fieldWrites=0","fieldWrites=1")
        self.assert_rejected(f)
    def test_native_clear_proposal_must_match_counter(self):
        f=fixture()
        f[5]=f[5].replace("clearProposed=1","clearProposed=0")
        self.assert_rejected(f)
    def test_over_limit_observed_cooldown_refused(self):
        f=fixture()
        f[5]=f[5].replace("cooldown=5","cooldown=10001")
        self.assert_rejected(f)
    def test_no_missing_cpp_source_events(self):
        f=fixture()
        f[8]=f[8].replace("nativeEvents=1","nativeEvents=0")
        self.assert_rejected(f)
    def test_no_fabricated_extra_cpp_event(self):
        f=fixture()
        f[8]=f[8].replace("nativeEvents=1","nativeEvents=2")
        self.assert_rejected(f)
    def test_final_source_requires_rejected_old_native_handle(self):
        f=fixture()
        f[-1]=f[-1].replace("postCloseStateDenied=1","postCloseStateDenied=0")
        self.assert_rejected(f)
    def test_native_close_summary_requires_rejected_old_handle(self):
        f=fixture()
        f[8]=f[8].replace("postCloseStateDenied=1","postCloseStateDenied=0")
        self.assert_rejected(f)
    def test_no_shadow_proposals_over_events(self):
        f=fixture()
        f[8]=f[8].replace("nativeClearProposals=1","nativeClearProposals=2")
        self.assert_rejected(f)
    def test_final_cpp_receipt_must_match_summary(self):
        f=fixture()
        f[-1]=f[-1].replace("events=1","events=2")
        self.assert_rejected(f)
    def test_final_cpp_clear_must_match_summary(self):
        f=fixture()
        f[-1]=f[-1].replace("clearProposals=1","clearProposals=0")
        self.assert_rejected(f)
    def test_final_only_after_verified_original_restoration(self):
        f=fixture()
        f[-1],f[-2]=f[-2],f[-1]
        self.assert_rejected(f)
    def test_cpp_shadow_open_before_source_denied(self):
        f=fixture()
        f[3],f[4]=f[4],f[3]
        self.assert_rejected(f)
    def test_cpp_event14_shadow_before_owner_denied(self):
        f=fixture()
        f[4],f[5]=f[5],f[4]
        self.assert_rejected(f)
    def test_cpp_close_before_first_shadow_event_denied(self):
        f=fixture()
        f[5],f[8]=f[8],f[5]
        self.assert_rejected(f)
    def test_native_shadow_duplicate_success_denied(self):
        f=fixture()
        f.insert(6,f[5])
        self.assert_rejected(f)
    def test_cpp_shadow_can_open_but_cannot_claim_module_on(self):
        f=fixture()
        f[-1]=f[-1].replace("gameplayEnabled=0","gameplayEnabled=1")
        self.assert_rejected(f)
    def test_non_native_original_generic_hook_not_a_pass(self):
        f=fixture()
        f[1]=P+"INSTRUMENT_RETRANSFORM_PASS class=ave"
        self.assert_rejected(f)
    def test_missing_original_native_close_refused(self):
        f=fixture()
        f=[x for x in f if "NATIVE_SESSION_CLOSE_PASS" not in x]
        self.assert_rejected(f)
    def test_no_conflicting_accepted_shadow_marker(self):
        f=fixture()
        f.insert(6,f[5].replace("cooldown=5","cooldown=99999"))
        self.assert_rejected(f)
    def test_no_fake_restore_hash(self):
        f=fixture()
        for i,x in enumerate(f):
            if "CLASS_BYTECODE_RESTORE_PASS" in x:
                f[i]=x.replace("sha256=","sha256=dead")
        self.assert_rejected(f)

if __name__=="__main__":
    unittest.main()
