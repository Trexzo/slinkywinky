"""R1021: fail-closed cross-profile source and CI-wiring invariants.

The three strict receipt verifiers must execute on actual game stdout,
not a fabricated success string or independent fixture. These static
mutation checks do not replace the real ForgeGradle game workflows.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
PATHS={
 "f6":"tools/verify_r1013_x11_evidence.py",
 "chest":"tools/run_r766_chest_x11_input.sh",
 "item":"tools/run_r861_real_item_esp.sh",
 "chestci":".github/workflows/r780-real-forge-chest-x11.yml",
 "itemci":".github/workflows/r875-real-item-esp-jni-gl.yml",
 "f6ci":".github/workflows/r750-real-forge-x11-gui.yml",
}


def audit(src):
    failures=[]
    f6=src.get("f6","")
    for needle in (
        "FORGE_SOURCE = re.compile(",
        r"\[Client thread/INFO\]",
        "SOURCE_METHODS = {",
        "def _parse_game_lines(log):",
        "raise ValueError(\"untrusted or malformed Minecraft receipt prefix:",
        "raise ValueError(\"receipt emitted by wrong Minecraft source callback:",
        "lines = _parse_game_lines(log)",
    ):
        if needle not in f6:failures.append("F6 source admission lost "+needle)
    for profile in ("chest","item"):
        driver=src.get(profile,"")
        workflow=src.get(profile+"ci","")
        check='python3 tools/verify_r1016_esp_receipts.py --profile '+profile+' "$log"'
        if driver.count(check)!=1:
            failures.append(profile+" real game log verifier missing or repeated")
        if driver.count('wait "$game_pid"')!=1 or not (driver.find('wait "$game_pid"') <
                driver.find(check) <
                driver.find("python3 - <<'PY'")):
            failures.append(profile+" source verifier not run before acceptance")
        if workflow.count("tests/test_r1016_esp_receipts.py") != 2:
            failures.append(profile+" expected both GitHub path triggers")
        suite = "python3 -m unittest discover -s tests -p test_r1016_esp_receipts.py -v"
        if workflow.count(suite) != (1 if profile == "chest" else 2):
            failures.append(profile+" expected exact CI source/mutation executions")
        for needle in (
            "tools/verify_r1016_esp_receipts.py",
            "tests/test_r1016_esp_receipts.py",
            "python3 -m unittest discover -s tests -p test_r1016_esp_receipts.py -v",
        ):
            if needle not in workflow:
                failures.append(profile+" CI missing independent provenance tests "+needle)
        for forbidden in (
            "originalCommercialRenderer=VERIFIED",
            "originalCommercialGui=VERIFIED",
            "physicalClickVerified=1",
        ):
            if forbidden in driver:failures.append(profile+" false original/human claim")
    if "python3 -m unittest discover -s tests -p 'test_r1013_*.py' -v" not in src.get("f6ci",""):
        failures.append("F6 offline strict source tests omitted from CI")
    return failures


class ExactGameEvidenceSourceWiring(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={key:(ROOT/path).read_text(encoding="utf-8")
                  for key,path in PATHS.items()}
    def test_exact_three_profiles_still_verified(self):
        self.assertEqual(audit(self.good),[])
    def deny(self,key,old,new):
        src=dict(self.good)
        self.assertIn(old,src[key])
        src[key]=src[key].replace(old,new,1)
        self.assertTrue(audit(src),(key,old,new))
    def test_chest_must_use_real_game_stdout(self):
        self.deny("chest",'python3 tools/verify_r1016_esp_receipts.py --profile chest "$log"',
                  'echo "fake chest accepted"')
    def test_item_must_use_real_game_stdout(self):
        self.deny("item",'python3 tools/verify_r1016_esp_receipts.py --profile item "$log"',
                  'echo "fake item accepted"')
    def test_item_must_not_use_chest_source_profile(self):
        self.deny("item",'--profile item "$log"','--profile chest "$log"')
    def test_chest_must_not_use_item_source_profile(self):
        self.deny("chest",'--profile chest "$log"','--profile item "$log"')
    def test_f6_must_keep_real_client_prefix_parse(self):
        self.deny("f6","lines = _parse_game_lines(log)", "lines = log.splitlines()")
    def test_chest_mutation_gate_mandatory(self):
        self.deny("chestci","tests/test_r1016_esp_receipts.py",
                  "tests/test_fake_esp_source.py")
    def test_item_mutation_gate_mandatory(self):
        self.deny("itemci","tests/test_r1016_esp_receipts.py",
                  "tests/test_fake_esp_source.py")
    def test_original_gui_cannot_be_promoted_on_chest(self):
        src=dict(self.good)
        src["chest"]+="\noriginalCommercialGui=VERIFIED\n"
        self.assertTrue(audit(src))
    def test_java_client_restoration_precedes_provenance(self):
        self.deny("chest",'wait "$game_pid"', 'echo skipMinecraft')
    def test_original_human_input_not_attested_by_item(self):
        src=dict(self.good)
        src["item"]+="\nphysicalClickVerified=1\n"
        self.assertTrue(audit(src))


if __name__ == "__main__":
    unittest.main()
