"""R1010: native-controller inventory invariant alongside real Forge evidence.

This is an inventory/evidence coherence check. It does NOT turn a
successful experimental Forge/JNI test into original 66-module parity.
"""
import contextlib
import io
from pathlib import Path
import sys
import tempfile
import unittest
from unittest import mock

ROOT=Path(__file__).resolve().parents[1]
sys.path.insert(0,str(ROOT/"tools"))
import audit_module_coverage as coverage

TARGETS={
 "chest_esp":"R780 accepted on real Minecraft 1.8.9",
 "item_esp":"R875 accepted on real Minecraft 1.8.9",
 "no_hurt_cam":"R733 accepted in real Minecraft 1.8.9",
}
def lines():
 return (ROOT/"docs"/"MODULE_MATRIX.md").read_text(
     encoding="utf-8").splitlines()
def native_status(rows,name):
 found=[row.split("|")[3].strip() for row in rows
        if row.startswith("| visual | `"+name+"` |")]
 if len(found)!=1:raise AssertionError("R1010 missing/duplicated "+name)
 return found[0]

class ControllerInventoryAndRealGameEvidence(unittest.TestCase):
 def test_original_r258_inventory_accounting_still_passes(self):
  with contextlib.redirect_stdout(io.StringIO()) as output:
   coverage.verify()
  self.assertIn("R258_RECONSTRUCTION_COVERAGE_PASS",
                output.getvalue())
  self.assertIn("native=67 java=68",
                output.getvalue())
 def test_three_native_controllers_remain_offline_at_source_level(self):
  for name in TARGETS:
   self.assertTrue(native_status(lines(),name).startswith("Offline "),
                   name+" original controller inventory removed")
 def test_real_game_acceptance_documented_but_not_commercial_parity(self):
  for name,accepted in TARGETS.items():
   status=native_status(lines(),name)
   self.assertIn(accepted,status)
   self.assertIn("UNVERIFIED",status)
  self.assertIn("R738 independent X11 F6 still rejected",
                native_status(lines(),"no_hurt_cam"))
 def test_removed_offline_marker_rejected_by_existing_audit(self):
  for name in TARGETS:
   original=lines()
   mutated=[]
   for line in original:
    if line.startswith("| visual | `"+name+"` |"):
     self.assertIn("| Offline ",line)
     line=line.replace("| Offline ","| Verified commercial ",1)
    mutated.append(line)
   with tempfile.TemporaryDirectory(prefix="slinky-r1010-") as root:
    replacement=Path(root)/"MODULE_MATRIX.md"
    replacement.write_text("\n".join(mutated)+"\n",encoding="utf-8")
    with mock.patch.object(coverage,"matrix",replacement):
     with self.assertRaisesRegex(ValueError,"Controller status drift"):
      coverage.verify()
 def test_full_original_reconstruction_is_not_claimed(self):
  full="\n".join(lines())
  for forbidden in ("all66Reconstructed=true",
                    "originalCommercialRenderer=VERIFIED",
                    "originalClient=VERIFIED",
                    "all 66 modules fully reconstructed"):
   self.assertNotIn(forbidden,full)

if __name__=="__main__":
 unittest.main()
