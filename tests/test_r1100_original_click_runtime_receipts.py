"""R1100 independent receipt-verifier adversarial fixtures, NEVER a JVM run."""
import unittest
from r1100_original_click_runtime_receipts import (
    PREFIX, ORIGINAL_AVE_SHA256, VerificationError, verify
)

def fixture():
    return [
        PREFIX+"NATIVE_CXX_PREFLIGHT_PASS",
        PREFIX+"GAME_THREAD_HOOK_INSTALLED class=ave",
        PREFIX+"NATIVE_SESSION_OPEN_PASS",
        PREFIX+"R1091_ORIGINAL_COOLDOWN_READONLY_SOURCE_BOUND owner=ave.ag fieldWrites=0 originalModule=OFF",
        PREFIX+("R1091_ORIGINAL_AVE_AW_COOLDOWN_RETURN_READONLY_PASS "+
                "source=ave.aw normalReturn=1 cooldown=5 sameOwner=1 "+
                "nativeAction=0 gameWrites=0 originalPhysicalMouse=UNVERIFIED"),
        PREFIX+("R362_REAL_ORIGINAL_CLICK_TO_NATIVE_E15 normalReturn=1 "+
                "timestampMatched=1 gameWrites=0 packetWrites=0"),
        PREFIX+("R1091_ORIGINAL_COUNTER_READONLY_SUMMARY "+
                "reads=1 ownerTicks=20 fieldWrites=0 nativeActivation=0 "+
                "sourceClosed=1"),
        PREFIX+("R358_NATIVE_SOURCE_SUMMARY "+
                "executed=20 candidateTargets=0 attackPhaseCandidates=0 "+
                "clickReturns=1 clickEvidenceNativeE15=1 nativeClosed=1 gameWrites=0"),
        PREFIX+"OBSERVATION_RELEASE_PASS",
        PREFIX+"NATIVE_SESSION_CLOSE_PASS",
        PREFIX+"GAME_THREAD_TICK_20_PASS ticks=20",
        PREFIX+"CLASS_BYTECODE_RESTORE_PASS sha256="+ORIGINAL_AVE_SHA256,
        PREFIX+"GAME_THREAD_HOOK_CLEANUP_PASS",
        PREFIX+("R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS "+
                "ticks=20 sourceReads=1 ownerTicks=20 nativeClickE15=1 "+
                "fieldWrites=0 originalPhysicalMouse=UNVERIFIED moduleEnabled=0"),
    ]

class SourceOnlyR1100Test(unittest.TestCase):
    def assert_rejected(self,lines):
        with self.assertRaises(VerificationError):
            verify("\n".join(lines)+"\n")
    def test_synthetic_fixture_only(self):
        accepted=verify("\n".join(fixture())+"\n")
        self.assertEqual(accepted["reported_source_reads"],1)
        self.assertEqual(accepted["reported_owner_ticks"],20)
        self.assertEqual(accepted["reported_click_e15"],1)
        self.assertEqual(accepted["original_hardware_mouse"],"UNVERIFIED")
        self.assertEqual(accepted["original_game_runtime"],"UNVERIFIED_BY_PARSER_ALONE")
    def test_every_stage_required(self):
        for i in range(len(fixture())):
            with self.subTest(stage=i):
                f=fixture()
                del f[i]
                self.assert_rejected(f)
    def test_generic_transform_is_not_original_tick_hook(self):
        f=fixture()
        f[1]=PREFIX+"INSTRUMENT_RETRANSFORM_PASS class=ave"
        self.assert_rejected(f)
    def test_wrong_hook_identity_is_refused(self):
        f=fixture()
        f[1]=PREFIX+"GAME_THREAD_HOOK_INSTALLED class=not_ave"
        self.assert_rejected(f)
    def test_no_reordered_stage(self):
        f=fixture()
        f[7],f[10]=f[10],f[7]
        self.assert_rejected(f)
    def test_no_duplicate_source(self):
        f=fixture()
        f.insert(5,f[4])
        self.assert_rejected(f)
    def test_final_witness_must_follow_verified_original_restoration(self):
        f=fixture()
        f[-1],f[-2]=f[-2],f[-1]
        self.assert_rejected(f)
    def test_final_witness_cannot_skip_native_read(self):
        f=fixture()
        f[-1]=f[-1].replace("nativeClickE15=1","nativeClickE15=0")
        self.assert_rejected(f)
    def test_final_witness_cannot_skip_real_owner_tick(self):
        f=fixture()
        f[-1]=f[-1].replace("ownerTicks=20","ownerTicks=0")
        self.assert_rejected(f)
    def test_final_witness_cannot_forge_extra_source_read(self):
        f=fixture()
        f[-1]=f[-1].replace("sourceReads=1","sourceReads=2")
        self.assert_rejected(f)
    def test_no_fake_restore_hash(self):
        f=fixture()
        f[11]=f[11].replace(ORIGINAL_AVE_SHA256,"0"*64)
        self.assert_rejected(f)
    def test_no_skipped_native_e15(self):
        f=fixture()
        f[7]=f[7].replace("clickEvidenceNativeE15=1","clickEvidenceNativeE15=0")
        self.assert_rejected(f)
    def test_no_unpaired_click(self):
        f=fixture()
        f[7]=f[7].replace("clickReturns=1","clickReturns=2")
        self.assert_rejected(f)
    def test_no_forged_raw_read_count(self):
        f=fixture()
        f[6]=f[6].replace("reads=1","reads=2")
        self.assert_rejected(f)
    def test_no_partial_tick_session(self):
        f=fixture()
        f[10]=f[10].replace("ticks=20","ticks=19")
        self.assert_rejected(f)
    def test_no_missing_source_ticks(self):
        f=fixture()
        f[6]=f[6].replace("ownerTicks=20","ownerTicks=0")
        self.assert_rejected(f)
    def test_no_invalid_cooldown(self):
        f=fixture()
        f[4]=f[4].replace("cooldown=5","cooldown=10001")
        self.assert_rejected(f)
    def test_no_long_counter_spam(self):
        f=fixture()
        f[6]=f[6].replace("reads=1","reads=100")
        self.assert_rejected(f)
    def test_no_premature_or_unconfirmed_recovery(self):
        for marker in ("NATIVE_SESSION_CLOSE_REJECTED",
                       "R362_CLICK_CALLBACK_ABORT",
                       "GAME_THREAD_HOOK_CLEANUP_FAIL"):
            with self.subTest(marker=marker):
                self.assert_rejected(fixture()+[PREFIX+marker])
    def test_no_fake_hardware_or_original_parity(self):
        for marker in ("originalPhysicalMouse=VERIFIED",
                       "fullOriginalParity=PASS"):
            with self.subTest(marker=marker):
                self.assert_rejected(fixture()+[marker])
    def test_no_forged_pass_suffix(self):
        f=fixture()
        f[4]+="_FAKE"
        self.assert_rejected(f)
        f=fixture()
        f[12]+=" junk"
        self.assert_rejected(f)
    def test_no_forged_success_after_real_marker(self):
        f=fixture()
        f.insert(6,f[4].replace("cooldown=5","cooldown=99999"))
        self.assert_rejected(f)
    def test_no_unbounded_stdout(self):
        self.assert_rejected(fixture()+["x"*262145])

if __name__=="__main__":
    unittest.main()
