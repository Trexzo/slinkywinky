"""R606 disposable profile and fake log fixture; never launch Minecraft."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
sys.path.insert(0,str(Path(__file__).resolve().parent))
import verify_r606_one_pass_isolated_acceptance as mod
import test_r562_three_native_acceptance as existing
from test_r600_consolidated_source_session import good

ROOT=Path(__file__).resolve().parents[1]

class OnePassAcceptance(unittest.TestCase):
    def setUp(self):
        self.fixture=existing.AcceptanceTests(
            methodName="test_exact_evidence_consistency_only")
        self.fixture.setUp()
        self.root=self.fixture.root
        self.sha=self.fixture.sha
        self.log=self.root/"r207-forge-stdout.log"
        self.log.write_text(good(),encoding="utf-8")
    def tearDown(self):
        self.fixture.tearDown()
    def outcome(self,sha=None):
        return mod.verify(self.root,sha or self.sha,ROOT)
    def denied(self):
        result=self.outcome()
        self.assertEqual(result["status"],"FAIL",result)
        self.assertFalse(result["physical_input_proven"])
        self.assertFalse(result["all_66_modules_reconstructed"])
    def test_exact_consolidated_profile_is_only_log_consistency(self):
        result=self.outcome()
        self.assertEqual(result["status"],"PASS",result)
        self.assertEqual(result["original_gameplay_modules_verified"],0)
        self.assertFalse(result["original_client_attested"])
        self.assertFalse(result["physical_input_proven"])
        self.assertEqual(len(result["subchecks"]),3)
    def test_consolidated_native_dll_swap(self):
        (self.root/"natives"/"slinkywinky_jni.dll").write_bytes(
            b"substituted native fixture")
        self.denied()
    def test_consolidated_jar_swap(self):
        (self.root/"mods"/"slinkywinky-preview-r207-reobf.jar").write_bytes(
            b"substituted source jar")
        self.denied()
    def test_missing_world_evidence(self):
        self.log.write_text(good().replace(
            "R590_SOURCE_WORLD_FAMILY_READONLY_RETIRED",
            "NOT_RETIRED"),encoding="utf-8")
        self.denied()
    def test_missing_potion_source_evidence(self):
        self.log.write_text(good().replace(
            "R581_ANTI_DEBUFF_PLAYER_FIELDS_READ_ONLY_PASS",
            "FAKE_POTION_RECEIPT"),encoding="utf-8")
        self.denied()
    def test_missing_original_native_gui_proof(self):
        self.log.write_text(good().replace(
            "R548_REAL_MINECRAFT_PRECONSUME_NO_SLOW_NATIVE_WRITE",
            "FAKE_NO_SLOW_FIELD_WRITE"),encoding="utf-8")
        self.denied()
    def test_invalid_repo_inventory(self):
        import audit_r574_reconstruction_parity as ledger
        original=ledger.TARGET_COUNT
        try:
            ledger.TARGET_COUNT=100
            self.denied()
        finally:
            ledger.TARGET_COUNT=original
    def test_bad_review_digest(self):
        result=self.outcome("b"*64)
        self.assertEqual(result["status"],"FAIL")
    def test_reject_binary_capture(self):
        self.log.write_bytes(b"bad\x00session")
        with self.assertRaises(ValueError):
            self.outcome()
    def test_refuse_non_temp_profile(self):
        with self.assertRaises(ValueError):
            mod.verify(ROOT,self.sha,ROOT)

if __name__=="__main__":unittest.main()
