"""R562: test the one-pass verifier against disposable evidence only."""
import hashlib
import sys
import tempfile
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
sys.path.insert(0,str(Path(__file__).resolve().parent))
import verify_r562_three_native_acceptance as mod
from test_r553_three_native_trial_audit import good

ROOT=Path(__file__).resolve().parents[1]

class AcceptanceTests(unittest.TestCase):
    def setUp(self):
        self.temp=tempfile.TemporaryDirectory(
            prefix="slinkywinky-r539-independent-forge-R562Test_",
            dir=tempfile.gettempdir())
        self.root=Path(self.temp.name)
        # TemporaryDirectory itself uses an unpredictable suffix, but the
        # exact TMP parent/prefix still matches the source-only admission.
        (self.root/"mods").mkdir()
        (self.root/"natives").mkdir()
        (self.root/"saves"/"R562-local").mkdir(parents=True)
        (self.root/"saves"/"R562-local"/"level.dat").write_bytes(b"fixture")
        self.jar=b"R562 test jar, not executable"
        (self.root/"mods"/"slinkywinky-preview-r207-reobf.jar").write_bytes(
            self.jar)
        self.sha=hashlib.sha256(self.jar).hexdigest()
        self.dll=b"R568 disposable native fixture, never executed"
        (self.root/"natives"/"slinkywinky_jni.dll").write_bytes(self.dll)
        self.native_sha=hashlib.sha256(self.dll).hexdigest()
        self.preflight=[
            "REOBF_SHA256="+self.sha,
            "R546_EXPECTED_SOURCE_JAR_SHA256="+self.sha,
            "R546_THREE_NATIVE_MODULE_LOCAL_PROFILE=True",
            "R546_EXPLICIT_POST_SLOW_AGENT=True",
            "R539_TWO_NATIVE_MODULE_LOCAL_PROFILE=False",
            "R565_NATIVE_JNI_TEMP_STAGED=True",
            "PROFILE=ISOLATED_TEMPORARY",
            "LOGIN=OFFLINE_DUMMY",
            "NATIVE_JNI_SHA256="+self.native_sha,
        ]
        self.put_preflight()
        (self.root/"r207-forge-stdout.log").write_text(good(),
            encoding="utf-8")
        (self.root/"r207-forge-stderr.log").write_text("",
            encoding="utf-8")
    def tearDown(self):
        self.temp.cleanup()
    def put_preflight(self):
        (self.root/"R207_INDEPENDENT_FORGE_PREFLIGHT.txt").write_text(
            "\n".join(self.preflight)+"\n",encoding="utf-8")
    def check(self,sha=None):
        return mod.verify(self.root,sha or self.sha,ROOT)
    def deny(self):
        result=self.check()
        self.assertEqual(result["status"],"FAIL",result)
        self.assertFalse(result["installation_performed"])
    def test_exact_evidence_consistency_only(self):
        result=self.check()
        self.assertEqual(result["status"],"PASS",result)
        self.assertFalse(result["physical_input_proven"])
        self.assertFalse(result["original_client_attested"])
        self.assertFalse(result["all_66_modules_reconstructed"])
    def test_dll_binary_must_not_be_parsed_as_preflight(self):
        # The real R565 staged native DLL is binary. The verifier
        # must parse index 2 (preflight), not index 1 (DLL bytes).
        (self.root/"natives"/"slinkywinky_jni.dll").write_bytes(
            b"\\x00native binary fixture\\xff")
        native=hashlib.sha256(
            (self.root/"natives"/"slinkywinky_jni.dll").read_bytes()
        ).hexdigest()
        self.preflight=[x.replace(
            "NATIVE_JNI_SHA256="+self.native_sha,
            "NATIVE_JNI_SHA256="+native) for x in self.preflight]
        self.put_preflight()
        self.assertEqual(self.check()["status"],"PASS")

    def test_stderr_is_not_mistaken_for_stdout(self):
        (self.root/"r207-forge-stderr.log").write_text(
            "R548_NO_SLOW_SOURCE_ABORT bad source",encoding="utf-8")
        self.deny()

    def test_missing_real_stdout_rejected(self):
        (self.root/"r207-forge-stdout.log").unlink()
        self.deny()

    def test_missing_extra_consent_witness(self):
        self.preflight.remove(
            "R546_THREE_NATIVE_MODULE_LOCAL_PROFILE=True")
        self.put_preflight()
        self.deny()
    def test_digest_mismatch(self):
        self.assertEqual(self.check("b"*64)["status"],"FAIL")
    def test_staged_bytes_mutated(self):
        (self.root/"mods"/"slinkywinky-preview-r207-reobf.jar").write_bytes(
            b"wrong bytes")
        self.deny()
    def test_missing_local_world(self):
        (self.root/"saves"/"R562-local"/"level.dat").unlink()
        self.deny()
    def test_duplicate_preflight(self):
        self.preflight.append("LOGIN=OFFLINE_DUMMY")
        self.put_preflight()
        self.deny()
    def test_wrong_profile_mode(self):
        self.preflight=[x.replace(
            "R539_TWO_NATIVE_MODULE_LOCAL_PROFILE=False",
            "R539_TWO_NATIVE_MODULE_LOCAL_PROFILE=True")
            for x in self.preflight]
        self.put_preflight()
        self.deny()
    def test_malformed_native_witness(self):
        self.preflight=[x.replace("NATIVE_JNI_SHA256="+self.native_sha,
                                   "NATIVE_JNI_SHA256=empty")
                        for x in self.preflight]
        self.put_preflight()
        self.deny()
    def test_native_bytes_swapped_after_preflight(self):
        (self.root/"natives"/"slinkywinky_jni.dll").write_bytes(
            b"different fixture, not a loaded DLL")
        self.deny()
    def test_native_dll_removed_after_preflight(self):
        (self.root/"natives"/"slinkywinky_jni.dll").unlink()
        self.deny()
    def test_native_digest_forged_in_preflight(self):
        self.preflight=[x.replace("NATIVE_JNI_SHA256="+self.native_sha,
                                   "NATIVE_JNI_SHA256="+"d"*64)
                        for x in self.preflight]
        self.put_preflight()
        self.deny()
    def test_native_staging_flag_missing(self):
        self.preflight.remove("R565_NATIVE_JNI_TEMP_STAGED=True")
        self.put_preflight()
        self.deny()
    def test_native_artifact_symlink_denied(self):
        dll=self.root/"natives"/"slinkywinky_jni.dll"
        dll.unlink()
        try:
            dll.symlink_to(self.root/"mods"/"slinkywinky-preview-r207-reobf.jar")
        except (OSError,NotImplementedError):
            self.skipTest("symlink permission not granted")
        self.deny()
    def test_no_slow_source_abort(self):
        with (self.root/"r207-forge-stdout.log").open("a") as f:
            f.write("R548_NO_SLOW_SOURCE_ABORT invalid world\n")
        self.deny()
    def test_incomplete_three_module_receipts(self):
        (self.root/"r207-forge-stdout.log").write_text(
            "No genuine No Slow field receipts\n",encoding="utf-8")
        self.deny()
    def test_missing_source_contract(self):
        fake={k:"" for k in ("gui","jump","hit","lease",
                            "preview","launcher","cmake")}
        import audit_r560_three_native_menu_contract as menu
        self.assertEqual(menu.audit(fake)["status"],"FAIL")
    def test_invalid_non_temp_path(self):
        with self.assertRaises(ValueError):
            mod.verify(ROOT,self.sha,ROOT)
    def test_invalid_digest(self):
        with self.assertRaises(ValueError):
            self.check("not-a-sha")

if __name__=="__main__":unittest.main()
