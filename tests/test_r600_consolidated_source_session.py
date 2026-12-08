"""R600 realistic but explicitly synthetic end-to-end negative receipts."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
sys.path.insert(0,str(Path(__file__).resolve().parent))
import audit_r600_consolidated_source_session as mod
from test_r553_three_native_trial_audit import good as triple_good

ARMED="R586_WORLD_INPUT_READONLY_ARMED nativeModuleWrites=0 source=Forge_PlayerTick_END"
RENDER="R581_NO_HURT_CAM_FORGE_RENDER_READ_ONLY_PASS renderPairs=8 source=FML_RenderTick_START_END originalHook=UNVERIFIED gameplayWrites=0"
EFFECTS="R581_ANTI_DEBUFF_PLAYER_FIELDS_READ_ONLY_PASS playerTicks=8 source=FML_PlayerTick_END originalEvent18=UNVERIFIED gameplayWrites=0"
DIGEST="deaddeadbeef1234"
def fields(count):
    return ("generation=1 frames=%d motion=%d itemUse=0 entityTarget=0 "
            "blockTarget=0 blindness=0 jumpCooldown=0 grounded=%d "
            "denied=0 digest=%s")%(count,count//2,count,DIGEST)

def good():
    pieces=triple_good().splitlines()
    pieces.insert(0,ARMED)
    for count in (32,64,96,128):
        pieces.append("R589_WORLD_INPUT_NATIVE_FAMILY_READONLY_RECEIPT "+
                      fields(count)+
                      " source=Forge_PlayerTick_END gameplayWrites=0 "+
                      "physicalKeysAttested=0")
    pieces.append("R590_SOURCE_WORLD_FAMILY_READONLY_RETIRED "+
                  fields(128)+" reason=bounded_128_source_ticks "+
                  "gameFieldWrites=0 originalNativeModuleParity=UNVERIFIED")
    pieces.extend((RENDER,EFFECTS))
    return "\n".join(pieces)+"\n"

class ConsolidatedAudit(unittest.TestCase):
    def deny(self,value):
        result=mod.audit(value)
        self.assertEqual(result["status"],"FAIL",result)
        self.assertFalse(result["physical_input_proven"])
        self.assertFalse(result["all_66_modules_reconstructed"])
    def test_exact_source_consistency_only(self):
        result=mod.audit(good())
        self.assertEqual(result["status"],"PASS",result)
        self.assertEqual(result["world_input_frames_verified"],4)
        self.assertEqual(result["additional_gameplay_modules_reconstructed"],0)
    def test_missing_world_source(self):
        self.deny(good().replace(ARMED,""))
    def test_missing_source_retire(self):
        self.deny(good().replace("R590_SOURCE_WORLD_FAMILY_READONLY_RETIRED",
                                 "not_retired"))
    def test_wrong_world_epoch(self):
        self.deny(good().replace(
            "generation=1 frames=96","generation=2 frames=96"))
    def test_frame_counter_regression(self):
        self.deny(good().replace(
            "frames=96 motion=48","frames=96 motion=1"))
    def test_wrong_source_order(self):
        self.deny(good().replace(
            "frames=96 motion=48","frames=64 motion=48"))
    def test_fake_original_renderer(self):
        self.deny(good().replace("originalHook=UNVERIFIED",
                                 "originalHook=VERIFIED"))
    def test_fake_original_event18(self):
        self.deny(good().replace("originalEvent18=UNVERIFIED",
                                 "originalEvent18=VERIFIED"))
    def test_duplicate_native_source_field(self):
        self.deny(good().replace("frames=32 motion=16",
                                 "frames=32 frames=32 motion=16"))
    def test_foreign_prefixed_marker_does_not_count(self):
        self.deny(good().replace(
            ARMED,"FORGED_"+ARMED))
    def test_source_denial_witness(self):
        self.deny(good()+"R586_WORLD_INPUT_READONLY_ABORT forged frame\n")
    def test_render_phase_missing(self):
        self.deny(good().replace(RENDER,""))
    def test_potion_source_missing(self):
        self.deny(good().replace(EFFECTS,""))
    def test_unmatched_native_baseline(self):
        self.deny(good().replace(
            "R548_REAL_MINECRAFT_PRECONSUME_NO_SLOW_NATIVE_WRITE",
            "NOT_AUTHENTIC_WRITE"))
    def test_invalid_nonfinite_world_counter(self):
        self.deny(good().replace(
            "frames=128 motion=64","frames=128 motion=nan"))
    def test_log_cannot_be_binary_or_oversized(self):
        with self.assertRaises(ValueError):
            mod.audit("invalid\x00")
        with self.assertRaises(ValueError):
            mod.audit("a"*2000001)

if __name__=="__main__":unittest.main()
