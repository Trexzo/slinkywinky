"""R574: fail closed on false 66-module reconstruction counts and claims."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r574_reconstruction_parity as mod

ROOT=Path(__file__).resolve().parents[1]
MATRIX=(ROOT/"docs/MODULE_MATRIX.md").read_text(encoding="utf-8")

class ParityLedgerTests(unittest.TestCase):
    def assertRejected(self,value):
        result=mod.audit(ROOT,value)
        self.assertEqual(result["status"],"FAIL",result)
        self.assertFalse(result["all_66_modules_reconstructed"])
    def test_exact_canonical_inventory_and_no_false_parity(self):
        result=mod.audit(ROOT,MATRIX)
        self.assertEqual(result["status"],"PASS",result)
        self.assertEqual(result["descriptor_candidates"],67)
        self.assertEqual(result["native_targets"],66)
        self.assertEqual(len(result["modules"]),66)
        self.assertFalse(result["all_66_modules_reconstructed"])
        self.assertEqual(result["original_gameplay_parity_verified_count"],0)
        self.assertTrue(all(not r["original_gameplay_parity_verified"]
                            for r in result["modules"]))
    def test_missing_native_target(self):
        self.assertRejected("\n".join(l for l in MATRIX.splitlines()
            if "`no_slow`" not in l))
    def test_duplicate_native_target(self):
        row=next(l for l in MATRIX.splitlines() if "`no_slow`" in l)
        self.assertRejected(MATRIX+"\n"+row)
    def test_chest_stealer_is_not_a_67th_native_target(self):
        self.assertRejected(MATRIX.replace(
            "`chest_stealer` | Not implemented",
            "`chest_stealer` | Native C++ controller"))
    def test_unsupported_full_parity_promotion(self):
        row=next(l for l in MATRIX.splitlines() if "`no_jump_delay`" in l)
        self.assertRejected(MATRIX.replace(
            row,row.replace("Offline C++ controller",
                            "100% reconstructed original runtime parity PASS")))
    def test_wrong_category(self):
        row=next(l for l in MATRIX.splitlines() if "`no_slow`" in l)
        self.assertRejected(MATRIX.replace(row,row.replace(
            "| move |","| combat |",1)))
    def test_missing_gate_description(self):
        row=next(l for l in MATRIX.splitlines() if "`no_hit_delay`" in l)
        parts=row.split("|")
        parts[-2]=" "
        self.assertRejected(MATRIX.replace(row,"|".join(parts)))
    def test_orphan_or_untrusted_descriptor(self):
        self.assertRejected(MATRIX+"\n| move | `invented` | fake | fake |\n")
    def test_eight_new_source_signals_are_not_gameplay_integration(self):
        result=mod.audit(ROOT,MATRIX)
        self.assertEqual(result["status"],"PASS",result)
        self.assertEqual(result["source_integration_candidates"],6)
        self.assertEqual(result["world_source_observation_only_candidates"],8)
        passive=[row for row in result["modules"]
                 if row["stage"]=="world_source_observation_only"]
        self.assertEqual(len(passive),8)
        self.assertTrue(all(row["read_only_world_signals"] and
                            not row["original_gameplay_parity_verified"]
                            for row in passive))
    def test_world_source_cannot_fake_action(self):
        item=mod.READ_ONLY_WORLD_SIGNALS.pop("reach")
        try:
            mod.SOURCE_CANDIDATES["reach"]=mod.READ_ONLY_WORLD_SOURCE
            self.assertRejected(MATRIX)
        finally:
            del mod.SOURCE_CANDIDATES["reach"]
            mod.READ_ONLY_WORLD_SIGNALS["reach"]=item
    def test_unjustified_new_integration_candidate(self):
        mod.SOURCE_CANDIDATES["invented"]=mod.READ_ONLY_WORLD_SOURCE
        try:
            self.assertRejected(MATRIX)
        finally:
            del mod.SOURCE_CANDIDATES["invented"]
    def test_missing_world_source_file(self):
        old=mod.READ_ONLY_WORLD_SOURCE
        try:
            mod.READ_ONLY_WORLD_SOURCE=("missing/world/source.java",)
            self.assertRejected(MATRIX)
        finally:
            mod.READ_ONLY_WORLD_SOURCE=old
    def test_source_reference_must_exist(self):
        old=mod.SOURCE_CANDIDATES["no_slow"]
        try:
            mod.SOURCE_CANDIDATES["no_slow"]=("untrusted/source.java",)
            self.assertRejected(MATRIX)
        finally:
            mod.SOURCE_CANDIDATES["no_slow"]=old

if __name__=="__main__":unittest.main()
