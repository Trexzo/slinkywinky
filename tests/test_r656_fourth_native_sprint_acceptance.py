"""R656: disposable fourth-native source log and fake artifact tests only.

No test launches a game, uses credentials, writes Minecraft settings,
loads native libraries or claims original SlinkyWinky gameplay parity.
"""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
sys.path.insert(0,str(Path(__file__).resolve().parent))
import verify_r656_fourth_native_sprint_acceptance as mod
from test_r562_three_native_acceptance import AcceptanceTests
from test_r600_consolidated_source_session import good as r600_good

ROOT=Path(__file__).resolve().parents[1]
ON=("R644_REAL_MINECRAFT_GUISCREEN_SPRINT_NATIVE_ACK "+
    "generation=8 requested=1 active=1 clicks=1 "+
    "source=vanilla_gui_actionPerformed distinctConsent=1")
WRITE=("R645_REAL_FORGE_NATIVE_SPRINT_SOURCE_WRITE "+
       "generation=8 sourceMs=101000 nativeActive=1 requested=1 "+
       "beforeSprinting=0 afterSprinting=1 source=Forge_PlayerTick_END "+
       "keyInjected=0 distinctConsent=1")
OFF=("R644_REAL_MINECRAFT_GUISCREEN_SPRINT_NATIVE_ACK "+
    "generation=8 requested=0 active=0 clicks=2 "+
    "source=vanilla_gui_actionPerformed distinctConsent=1")
RETIRE=("R645_FOURTH_SPRINT_GAME_FIELD_OWNER_RETIRED "+
        "writtenSprinting=1 distinctConsent=1")

def good():
    # One single synthetic source epoch across original GUI and both
    # read-only 128-frame samplers. Not a real-client game launch.
    rows=r600_good().replace("generation=1","generation=8").splitlines()
    at=next(i for i,s in enumerate(rows)
            if s.startswith("R546_THREE_MODULE_NO_SLOW_OWNER_RETIRED "))
    rows[at:at]=[ON,WRITE,OFF]
    at=next(i for i,s in enumerate(rows)
            if s.startswith("R533_NATURAL_JUMP_LOCAL_OWNER_RETIRED "))
    rows.insert(at,RETIRE)
    return "\n".join(rows)+"\n"

class FourthSourceAcceptance(unittest.TestCase):
    def setUp(self):
        self.fixture=AcceptanceTests(
            methodName="test_exact_evidence_consistency_only")
        self.fixture.setUp()
        self.root=self.fixture.root
        self.sha=self.fixture.sha
        self.fixture.preflight.append("R641_FOURTH_NATIVE_SPRINT_PROFILE=True")
        self.fixture.put_preflight()
        (self.root/"r207-forge-stdout.log").write_text(good(),
            encoding="utf-8")
    def tearDown(self):
        self.fixture.tearDown()
    def result(self):
        return mod.verify(self.root,self.sha,ROOT)
    def denied(self):
        report=self.result()
        self.assertEqual(report["status"],"FAIL",report)
        self.assertFalse(report["original_client_attested"])
        self.assertFalse(report["physical_input_proven"])
        self.assertFalse(report["all_66_modules_reconstructed"])
    def replaced(self,old,new):
        path=self.root/"r207-forge-stdout.log"
        contents=path.read_text(encoding="utf-8")
        self.assertIn(old,contents)
        path.write_text(contents.replace(old,new,1),encoding="utf-8")
        self.denied()
    def test_exact_fourth_native_source_is_consistency_only(self):
        result=self.result()
        self.assertEqual(result["status"],"PASS",result)
        self.assertEqual(result["trial_native_action_modules"],4)
        self.assertEqual(result["source_sprint_writes"],1)
        self.assertEqual(result["original_gameplay_modules_verified"],0)
    def test_fourth_flag_missing(self):
        self.fixture.preflight.remove(
            "R641_FOURTH_NATIVE_SPRINT_PROFILE=True")
        self.fixture.put_preflight()
        self.denied()
    def test_fourth_flag_disabled(self):
        self.fixture.preflight=[
            x.replace("R641_FOURTH_NATIVE_SPRINT_PROFILE=True",
                      "R641_FOURTH_NATIVE_SPRINT_PROFILE=False")
            for x in self.fixture.preflight]
        self.fixture.put_preflight()
        self.denied()
    def test_missing_gui_enable(self):
        self.replaced(ON,"")
    def test_missing_gui_disable(self):
        self.replaced(OFF,"")
    def test_missing_real_sprint_write(self):
        self.replaced(WRITE,"")
    def test_forged_gui_native_ack(self):
        self.replaced("requested=1 active=1 clicks=1",
                      "requested=1 active=0 clicks=1")
    def test_synthetic_key_injection_denied(self):
        self.replaced("keyInjected=0 distinctConsent=1",
                      "keyInjected=1 distinctConsent=1")
    def test_foreign_source_event_denied(self):
        self.replaced("source=Forge_PlayerTick_END keyInjected=0",
                      "source=Fake_PlayerTick_END keyInjected=0")
    def test_foreign_world_epoch_denied(self):
        self.replaced("R645_REAL_FORGE_NATIVE_SPRINT_SOURCE_WRITE generation=8",
                      "R645_REAL_FORGE_NATIVE_SPRINT_SOURCE_WRITE generation=9")
    def test_genuine_gui_epoch_mismatch_readonly_world(self):
        self.replaced("R644_REAL_MINECRAFT_GUISCREEN_SPRINT_NATIVE_ACK generation=8",
                      "R644_REAL_MINECRAFT_GUISCREEN_SPRINT_NATIVE_ACK generation=1")
    def test_missing_native_owner_retirement(self):
        self.replaced(RETIRE,"")
    def test_wrong_owned_field_write_count(self):
        self.replaced("writtenSprinting=1 distinctConsent=1",
                      "writtenSprinting=0 distinctConsent=1")
    def test_zero_effect_native_does_not_count_as_gameplay(self):
        self.replaced("afterSprinting=1 source=Forge_PlayerTick_END",
                      "afterSprinting=0 source=Forge_PlayerTick_END")
    def test_exact_binary_native_artifact_swap_denied(self):
        (self.root/"natives"/"slinkywinky_jni.dll").write_bytes(
            b"substituted native DLL, not a loaded artifact")
        self.denied()
    def test_forged_three_module_baseline_denied(self):
        self.replaced("R548_REAL_MINECRAFT_PRECONSUME_NO_SLOW_NATIVE_WRITE",
                      "FAKE_NO_SLOW_SOURCE")
    def test_duplicate_native_ack_denied(self):
        trace=good().replace(ON,ON+"\n"+ON)
        (self.root/"r207-forge-stdout.log").write_text(trace,
            encoding="utf-8")
        self.denied()
    def test_source_field_write_after_off_denied(self):
        trace=good().replace(ON+"\n"+WRITE+"\n"+OFF,
                            ON+"\n"+OFF+"\n"+WRITE)
        (self.root/"r207-forge-stdout.log").write_text(trace,
            encoding="utf-8")
        self.denied()
    def test_binary_log_denied(self):
        (self.root/"r207-forge-stdout.log").write_bytes(
            b"untrusted\x00native source")
        with self.assertRaises(ValueError):
            self.result()

if __name__=="__main__":unittest.main()
