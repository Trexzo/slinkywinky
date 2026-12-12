"""R600 realistic but explicitly synthetic end-to-end negative receipts."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
sys.path.insert(0,str(Path(__file__).resolve().parent))
import audit_r600_consolidated_source_session as mod
from test_r553_three_native_trial_audit import good as triple_good

ARMED="R586_WORLD_INPUT_READONLY_ARMED nativeModuleWrites=0 source=Forge_PlayerTick_END"
SPRINT_ARMED="R620_SPRINT_NATIVE_READONLY_ARMED nativePolicyRequested=1 gameWrites=0 source=Forge_PlayerTick_END"
SPRINT_PASS=""
SPRINT_RETIRE=""
RENDER="R581_NO_HURT_CAM_FORGE_RENDER_READ_ONLY_PASS renderPairs=8 source=FML_RenderTick_START_END originalHook=UNVERIFIED gameplayWrites=0"
EFFECTS="R581_ANTI_DEBUFF_PLAYER_FIELDS_READ_ONLY_PASS playerTicks=8 source=FML_PlayerTick_END originalEvent18=UNVERIFIED gameplayWrites=0"
DIGEST="deaddeadbeef1234"
def masks(count):
    # Synthetic all-grounded alternating motion fixture (not a game).
    return "".join("44" if i%2==0 else "40"
                   for i in range(1,count+1))
def sprint_masks(count=128):
    # Synthetic proposal first 32 ticks, key-memory first 10 plus
    # ticks 33–34; movement is on even ticks, item-use absent.
    def one(i):
        bit=(1 if i<=10 or i in (33,34) else 0)
        bit|=(2 if i<=32 else 0)
        bit|=(4 if i%2==0 else 0)
        return format(bit,"02x")
    return "".join(one(i) for i in range(1,count+1))
def mask_hash(mask):
    digest=mod.FNV_OFFSET
    for i in range(0,len(mask),2):
        digest=((digest^int(mask[i:i+2],16))*mod.FNV_PRIME)&mod.MASK64
    return format(digest,"x")
def sprint_fields():
    trace=sprint_masks(128)
    return ("generation=1 samples=128 nativeProposed=32 "+
            "sprintKeyMemory=12 proposalsDiffer=24 denied=0 "+
            "motion=64 itemUse=0 sprintMaskTrace="+trace+
            " sprintMaskHash="+mask_hash(trace))
def sprint_pass():
    return ("R623_REAL_FORGE_SPRINT_NATIVE_READONLY_PASS "+
            sprint_fields()+" readOnly=1 gameAction=0 "+
            "originalSprintParity=UNVERIFIED "+
            "source=Forge_PlayerTick_END")
def sprint_retire():
    return ("R623_REAL_FORGE_SPRINT_NATIVE_READONLY_RETIRED "+
            sprint_fields()+" reason=bounded_128_native_sources "+
            "nativeOwnerClosed=1 gameWrites=0")
def fields(count):
    trace=masks(count)
    return ("generation=1 frames=%d motion=%d itemUse=0 entityTarget=0 "
            "blockTarget=0 blindness=0 jumpCooldown=0 grounded=%d "
            "denied=0 digest=%s maskTrace=%s maskHash=%s")%(
                count,count//2,count,DIGEST,trace,mask_hash(trace))

def good():
    pieces=triple_good().splitlines()
    pieces.insert(0,ARMED)
    pieces.insert(1,SPRINT_ARMED)
    for count in (32,64,96,128):
        pieces.append("R589_WORLD_INPUT_NATIVE_FAMILY_READONLY_RECEIPT "+
                      fields(count)+
                      " source=Forge_PlayerTick_END gameplayWrites=0 "+
                      "physicalKeysAttested=0")
    pieces.append("R590_SOURCE_WORLD_FAMILY_READONLY_RETIRED "+
                  fields(128)+" reason=bounded_128_source_ticks "+
                  "gameFieldWrites=0 originalNativeModuleParity=UNVERIFIED")
    pieces.extend((RENDER,EFFECTS,sprint_pass(),sprint_retire()))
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
    def test_missing_mask_witness(self):
        self.deny(good().replace(" maskTrace="+masks(32)," maskTrace=missing",1))
    def test_mask_counter_inconsistent(self):
        self.deny(good().replace("frames=64 motion=32","frames=64 motion=33"))
    def test_mask_hash_forged(self):
        self.deny(good().replace(
            "maskHash="+mask_hash(masks(96)),
            "maskHash="+("a"*16),1))
    def test_mask_prefix_replaced_with_same_counts(self):
        capture=good()
        old=masks(64)
        # Flip first two categories while keeping the same count/length,
        # then repair only that window's hash (prefix should still fail).
        changed="44"+"40"+old[4:]
        rewritten=capture.replace(
            "maskTrace="+old+" maskHash="+mask_hash(old),
            "maskTrace="+changed+" maskHash="+mask_hash(changed),1)
        self.deny(rewritten)
    def test_mask_unknown_target_kind(self):
        trace="43"+masks(32)[2:]
        capture=good().replace(
            "maskTrace="+masks(32)+" maskHash="+mask_hash(masks(32)),
            "maskTrace="+trace+" maskHash="+mask_hash(trace),1)
        self.deny(capture)
    def test_native_sprint_mask_missing(self):
        self.deny(good().replace(
            "sprintMaskTrace="+sprint_masks(128),
            "sprintMaskTrace=missing",1))
    def test_native_sprint_mask_hash_forged(self):
        self.deny(good().replace(
            "sprintMaskHash="+mask_hash(sprint_masks()),
            "sprintMaskHash="+("f"*16),1))
    def test_native_sprint_real_world_input_mismatch(self):
        original=sprint_masks(128)
        # Swap movement flags between adjacent original input ticks,
        # preserving counts, local JNI hash and retirement identity.
        # Only the independent world-to-Sprint tick join can reject it.
        changed="07"+"03"+original[4:]
        transcript=good().replace(
            "sprintMaskTrace="+original+
            " sprintMaskHash="+mask_hash(original),
            "sprintMaskTrace="+changed+
            " sprintMaskHash="+mask_hash(changed))
        self.deny(transcript)

    def test_matching_item_use_in_both_real_source_tracks(self):
        # Synthetic accepted scenario: one item-use tick on both
        # independently observable Forge source channels.
        transcript=good()
        for n in (32,64,96,128):
            old=masks(n)
            new=old[:8]+"48"+old[10:]
            transcript=transcript.replace(
                "maskTrace="+old+" maskHash="+mask_hash(old),
                "maskTrace="+new+" maskHash="+mask_hash(new))
        old=sprint_masks()
        new=old[:8]+format(int(old[8:10],16)|8,"02x")+old[10:]
        transcript=transcript.replace(
            "sprintMaskTrace="+old+" sprintMaskHash="+mask_hash(old),
            "sprintMaskTrace="+new+" sprintMaskHash="+mask_hash(new))
        transcript=transcript.replace("itemUse=0","itemUse=1")
        result=mod.audit(transcript)
        self.assertEqual(result["status"],"PASS",result)

    def test_item_use_native_source_shift_denied(self):
        transcript=good()
        old=sprint_masks()
        new=old[:8]+format(int(old[8:10],16)|8,"02x")+old[10:]
        transcript=transcript.replace(
            "sprintMaskTrace="+old+" sprintMaskHash="+mask_hash(old),
            "sprintMaskTrace="+new+" sprintMaskHash="+mask_hash(new))
        transcript=transcript.replace("itemUse=0","itemUse=1")
        self.deny(transcript)
    def test_native_sprint_proposal_count_forged(self):
        self.deny(good().replace(
            "nativeProposed=32","nativeProposed=33",1))
    def test_native_sprint_jni_source_missing(self):
        self.deny(good().replace(sprint_pass(),""))
    def test_native_sprint_source_epoch_mismatch(self):
        self.deny(good().replace(
            "R623_REAL_FORGE_SPRINT_NATIVE_READONLY_PASS generation=1",
            "R623_REAL_FORGE_SPRINT_NATIVE_READONLY_PASS generation=7"))
    def test_native_sprint_counter_impossible(self):
        self.deny(good().replace(
            "nativeProposed=32 sprintKeyMemory=12 proposalsDiffer=24",
            "nativeProposed=32 sprintKeyMemory=12 proposalsDiffer=1",1))
    def test_native_sprint_original_parity_forged(self):
        self.deny(good().replace("originalSprintParity=UNVERIFIED",
                                 "originalSprintParity=VERIFIED"))
    def test_native_sprint_jni_retirement_missing(self):
        self.deny(good().replace(sprint_retire(),""))
    def test_native_sprint_jni_source_abort(self):
        self.deny(good()+"R623_SPRINT_NATIVE_READONLY_ABORT world replaced\n")
    def test_native_sprint_native_owner_not_closed(self):
        self.deny(good().replace("nativeOwnerClosed=1",
                                 "nativeOwnerClosed=0"))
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
