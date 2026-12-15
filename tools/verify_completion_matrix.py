#!/usr/bin/env python3
"""Validate authoritative completion evidence against the historical 67-name inventory.

This runs offline, never downloads sources, and never promotes original parity
based on compilation or fixtures. A fresh exact-head CI review is separate.
"""
import json
import re
from collections import Counter
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
CANONICAL = ROOT / "docs" / "COMPLETION_MATRIX.json"
HISTORICAL = ROOT / "docs" / "MODULE_MATRIX.md"
VALID = {"NOT STARTED", "PARTIAL", "IMPLEMENTED", "TESTED",
         "VERIFIED", "BLOCKED", "OUT OF SCOPE"}
CATS = {"block": 7, "combat": 17, "move": 10, "utility": 17, "visual": 15}
ROW = re.compile(r"^\|\s*(block|combat|move|utility|visual)\s*\|\s*"
                 r"backtick([a-z][a-z0-9_]*)backtick\s*\|".replace("backtick", chr(96)))

def validate(ledger, text):
    errors = []
    modules, foundations = ledger.get("modules"), ledger.get("foundations")
    if not isinstance(modules, list) or not isinstance(foundations, list):
        return ["modules and foundations must both be arrays"]
    refs = [(m.group(1), m.group(2)) for line in text.splitlines()
            if (m := ROW.match(line))]
    expected = {(cat, name) for cat, name in refs if name != "chest_stealer"}
    if len(refs) != 67 or len(expected) != 66 or len(modules) != 66:
        errors.append("66 registered module / 67 descriptor inventory mismatch")
    seen = set()
    for module in modules:
        if not isinstance(module, dict):
            errors.append("malformed module row")
            continue
        name, category = module.get("id"), module.get("category")
        if (category,name) in seen or (category,name) not in expected:
            errors.append("duplicate/non-native module " + repr(name))
        seen.add((category,name))
        if module.get("status") not in VALID or module["status"] == "OUT OF SCOPE":
            errors.append("invalid native status " + repr(name))
        required = ("authorized_reference","legitimate_scope","requirements",
                    "implementation","dependencies","unit_tests",
                    "integration_tests","authorized_isolated_runtime_evidence",
                    "known_discrepancies","outstanding_blockers","acceptance_status",
                    "original_parity")
        if any(not module.get(key) for key in required):
            errors.append("incomplete module evidence " + repr(name))
        if module.get("original_parity_verified") is not False or (
                module.get("original_parity_acceptance") is not False) or (
                module.get("acceptance_status") != "NOT ACCEPTED") or (
                module.get("original_parity") != "BLOCKED"):
            errors.append("unsupported original parity promotion " + repr(name))
        e = module.get("authorized_isolated_runtime_evidence", {})
        if module.get("status") == "TESTED" and (
                e.get("status") != "PASSED AT ASSESSMENT HEAD" or
                e.get("commit") != ledger.get("snapshot_basis_commit") or
                not e.get("run_id")):
            errors.append("untied TESTED evidence " + repr(name))
    if seen != expected: errors.append("native targets/categories mismatch")
    if Counter(m["category"] for m in modules if isinstance(m,dict)) != CATS:
        errors.append("category distribution inconsistent")
    for foundation in foundations:
        if not foundation.get("id") or not foundation.get("known_discrepancies") or (
                foundation.get("status") not in VALID) or (
                foundation.get("original_parity_verified") is not False) or (
                foundation.get("acceptance_status") != "NOT ACCEPTED"):
            errors.append("foundation evidence missing " + repr(foundation.get("id")))
    if len(foundations) != 20 or len({f.get("id") for f in foundations}) != 20:
        errors.append("foundation inventory changed")
    excluded = {e.get("id") for e in ledger.get("scope",{}).get("excluded",[])
                if e.get("status") == "OUT OF SCOPE"}
    if excluded != {"chest_stealer","speed"}:
        errors.append("scope/excluded identifiers changed")
    counts = dict(Counter(m.get("status") for m in modules))
    expected_counts = ledger.get("module_counts",{})
    if counts.get("TESTED",0) != expected_counts.get("TESTED") or (
            counts.get("PARTIAL",0) != expected_counts.get("PARTIAL")):
        errors.append("module status counts not derived from rows")
    if (expected_counts.get("original_parity_accepted") != 0 or
            expected_counts.get("VERIFIED") != 0):
        errors.append("unsupported original parity total")
    if ledger.get("assessment_ci",{}).get("all_required_green") is not False:
        errors.append("unverified CI declared green")
    return errors

def main():
    report=json.loads(CANONICAL.read_text(encoding="utf-8"))
    errors=validate(report,HISTORICAL.read_text(encoding="utf-8"))
    if errors: raise SystemExit("COMPLETION_MATRIX_REJECTED: "+"; ".join(errors))
    print("COMPLETION_MATRIX_PASS native=66 original_parity=0 "
          "tested_isolated=%d partial=%d foundations=%d" %
          (report["module_counts"]["TESTED"],report["module_counts"]["PARTIAL"],
           len(report["foundations"])))
if __name__=="__main__":
    main()
