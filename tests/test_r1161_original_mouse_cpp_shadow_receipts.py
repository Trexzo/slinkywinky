"""R1161 strictly ordered candidate input → original C++ shadow transcripts.

All test inputs are fabricated strings, never original game runtime evidence.
"""
import unittest
from r1100_original_click_runtime_receipts import VerificationError
from test_r1140_original_cpp_shadow_receipts import fixture as shadow_fixture
from r1161_original_mouse_cpp_shadow_receipts import verify_mouse_shadow

P="[SlinkyWinkyInstrument] "
def fixture():
    f=shadow_fixture()
    f.insert(5,P+(
        "R1155_ORIGINAL_LWJGL_PRIMARY_CANDIDATE_CORRELATED "+
        "sameClientTick=1 priorMouseQueuePress=1 "+
        "hardwareInput=UNVERIFIED nativeAction=0 gameWrites=0"))
    f.insert(9,P+(
        "R1157_ORIGINAL_MOUSE_QUEUE_CORRELATION_SUMMARY "+
        "polls=1 primaryCandidates=1 correlatedClicks=1 "+
        "retired=1 hardwareInput=UNVERIFIED gameplayEnabled=0 fieldWrites=0"))
    f.append(P+(
        "R1157_ORIGINAL_MOUSE_QUEUE_CPP_SHADOW_RESTORED_PASS "+
        "ticks=20 mouseCorrelations=1 mousePolls=1 cppEvent14=1 "+
        "hardwareInput=UNVERIFIED gameplayEnabled=0 fieldWrites=0"))
    return f

class R1161OriginalMouseCppShadowTranscript(unittest.TestCase):
    def assert_rejected(self,rows):
        with self.assertRaises(VerificationError):
            verify_mouse_shadow("\n".join(rows)+"\n")
    def test_synthetic_fixture_structural_only(self):
        result=verify_mouse_shadow("\n".join(fixture())+"\n")
        self.assertEqual(result["lwjgl_queue_primaries_correlated"],1)
        self.assertEqual(result["reported_real_cpp_event14"],1)
        self.assertEqual(result["physical_mouse"],"UNVERIFIED")
        self.assertFalse(result["module_enabled"])
        self.assertEqual(result["game_writes"],0)
    def test_missing_stages_deny(self):
        for needle in ("R1155_ORIGINAL_LWJGL_PRIMARY_CANDIDATE_CORRELATED",
                       "R1157_ORIGINAL_MOUSE_QUEUE_CORRELATION_SUMMARY",
                       "R1157_ORIGINAL_MOUSE_QUEUE_CPP_SHADOW_RESTORED_PASS"):
            with self.subTest(stage=needle):
                self.assert_rejected([x for x in fixture() if needle not in x])
    def test_correlated_press_requires_same_game_tick(self):
        f=fixture()
        f[5]=f[5].replace("sameClientTick=1","sameClientTick=0")
        self.assert_rejected(f)
    def test_correlated_press_does_not_claim_hardware(self):
        f=fixture()
        f[5]=f[5].replace("hardwareInput=UNVERIFIED","hardwareInput=VERIFIED")
        self.assert_rejected(f)
    def test_candidate_cannot_create_game_write(self):
        f=fixture()
        f[5]=f[5].replace("gameWrites=0","gameWrites=1")
        self.assert_rejected(f)
    def test_queued_poll_requires_retirement(self):
        f=fixture()
        f[9]=f[9].replace("retired=1","retired=0")
        self.assert_rejected(f)
    def test_queued_candidate_cannot_exceed_actual_poll(self):
        f=fixture()
        f[9]=f[9].replace("polls=1","polls=0")
        self.assert_rejected(f)
    def test_queued_primaries_cannot_exceed_poll_count(self):
        f=fixture()
        f[9]=f[9].replace("primaryCandidates=1","primaryCandidates=2")
        self.assert_rejected(f)
    def test_correlations_cannot_outnumber_source_candidates(self):
        f=fixture()
        f[9]=f[9].replace("correlatedClicks=1","correlatedClicks=2")
        self.assert_rejected(f)
    def test_correlations_cannot_exceed_cpp_event14(self):
        f=fixture()
        f[-1]=f[-1].replace("cppEvent14=1","cppEvent14=0")
        self.assert_rejected(f)
    def test_original_cpp_shadow_must_remain_off(self):
        f=fixture()
        f[-1]=f[-1].replace("gameplayEnabled=0","gameplayEnabled=1")
        self.assert_rejected(f)
    def test_final_witness_must_match_source_correlations(self):
        f=fixture()
        f[-1]=f[-1].replace("mouseCorrelations=1","mouseCorrelations=2")
        self.assert_rejected(f)
    def test_final_witness_must_match_actual_poll_count(self):
        f=fixture()
        f[-1]=f[-1].replace("mousePolls=1","mousePolls=2")
        self.assert_rejected(f)
    def test_no_fake_early_final_before_bytecode_restore(self):
        f=fixture()
        f[-1],f[-2]=f[-2],f[-1]
        self.assert_rejected(f)
    def test_no_queued_mouse_candidate_before_native_open(self):
        f=fixture()
        f[4],f[5]=f[5],f[4]
        self.assert_rejected(f)
    def test_queued_retire_cannot_follow_cpp_close(self):
        f=fixture()
        f[9],f[10]=f[10],f[9]
        self.assert_rejected(f)
    def test_no_duplicate_source_candidate_accepted(self):
        f=fixture()
        f.insert(6,f[5])
        self.assert_rejected(f)
    def test_no_forged_cpp_original_native_restore(self):
        f=fixture()
        for i,x in enumerate(f):
            if "CLASS_BYTECODE_RESTORE_PASS" in x:
                f[i]=x.replace("sha256=","sha256=dead")
        self.assert_rejected(f)
    def test_no_unclosed_original_native_module(self):
        f=fixture()
        f=[x for x in f if "NATIVE_SESSION_CLOSE_PASS" not in x]
        self.assert_rejected(f)

if __name__=="__main__":
    unittest.main()
