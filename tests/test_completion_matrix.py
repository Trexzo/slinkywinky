"""Fail-closed canonical scope and non-promotional evidence checks."""
import copy
import json
import sys
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/"tools"))
from verify_completion_matrix import validate

class CompletionMatrixTests(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good=json.loads((ROOT/"docs/COMPLETION_MATRIX.json").read_text(
            encoding="utf-8"))
        cls.legacy=(ROOT/"docs/MODULE_MATRIX.md").read_text(encoding="utf-8")
    def test_exact_native_scope_and_no_parity(self):
        self.assertEqual(validate(self.good,self.legacy),[])
        self.assertEqual(len(self.good["modules"]),66)
        self.assertEqual(self.good["module_counts"]["original_parity_accepted"],0)
    def test_forged_original_parity_flag_rejected(self):
        copy_doc=copy.deepcopy(self.good)
        copy_doc["modules"][0]["original_parity_verified"]=True
        self.assertTrue(validate(copy_doc,self.legacy))
    def test_promotion_without_exact_test_commit_rejected(self):
        copy_doc=copy.deepcopy(self.good)
        item=next(x for x in copy_doc["modules"] if x["status"]=="PARTIAL")
        item["status"]="TESTED"
        item["authorized_isolated_runtime_evidence"]={"status":"PASSED AT ASSESSMENT HEAD"}
        copy_doc["module_counts"]["TESTED"]+=1
        copy_doc["module_counts"]["PARTIAL"]-=1
        self.assertTrue(validate(copy_doc,self.legacy))
    def test_missing_native_target_rejected(self):
        copy_doc=copy.deepcopy(self.good)
        copy_doc["modules"].pop()
        self.assertTrue(validate(copy_doc,self.legacy))
    def test_descriptor_promoted_to_native_rejected(self):
        copy_doc=copy.deepcopy(self.good)
        copy_doc["modules"][0]["id"]="chest_stealer"
        self.assertTrue(validate(copy_doc,self.legacy))
    def test_forged_full_ci_green_rejected(self):
        copy_doc=copy.deepcopy(self.good)
        copy_doc["assessment_ci"]["all_required_green"]=True
        self.assertTrue(validate(copy_doc,self.legacy))
    def test_legacy_inventory_drift_rejected(self):
        text=self.legacy.replace("backtickno_jump_delaybacktick".replace(
            "backtick",chr(96)), "backtickunknown_modulebacktick".replace(
            "backtick",chr(96)))
        self.assertTrue(validate(self.good,text))
if __name__=="__main__":unittest.main()
