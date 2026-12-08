"""R543: fail-closed synthetic log controls. Never launches Minecraft."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r543_two_native_trial as mod

def good():
    return "\n".join((
        "R533_NATURAL_JUMP_LOCAL_ISOLATION_GATE_PASS unifiedR539=1",
        "R537_NO_HIT_DELAY_REAL_FORGE_MOUSE_SOURCE_READY unifiedR539=1",
        "R534_REAL_MINECRAFT_GUISCREEN_JUMP_NATIVE_ACK generation=8 requested=1 active=1 clicks=1 source=vanilla_gui_actionPerformed",
        "R538_REAL_MINECRAFT_GUISCREEN_NO_HIT_NATIVE_ACK generation=8 requested=1 active=1 clicks=1 source=vanilla_gui_actionPerformed",
        "R533_NATURAL_JUMP_LOCAL_REPEATED_HOPS_OBSERVED sameHeldKey=1 hops=2 nativeOwnerActive=1 writes=3 source=Forge_PlayerTick_END",
        "R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR worldEpoch=8 event=1 before=9 after=0 JNIrequested=1 JNIactive=1 source=FML_MouseInputEvent",
        "R538_REAL_MINECRAFT_GUISCREEN_NO_HIT_NATIVE_ACK generation=8 nativeGeneration=8 requested=0 active=0 clicks=2 source=vanilla_gui_actionPerformed",
        "R534_REAL_MINECRAFT_GUISCREEN_JUMP_NATIVE_ACK generation=8 requested=0 active=0 clicks=2 source=vanilla_gui_actionPerformed",
        "R533_NATURAL_JUMP_LOCAL_OWNER_RETIRED hops=2 ownedCooldownWrites=3",
        "R537_NO_HIT_DELAY_NATIVE_SOURCE_RETIRED mousePresses=1 exactClears=1 denied=0",
    ))+"\n"

class AuditTests(unittest.TestCase):
    def assertRejected(self,payload):
        self.assertEqual(mod.audit(payload)["status"],"FAIL")
    def test_exact_good_is_log_consistency_only(self):
        result=mod.audit(good())
        self.assertEqual(result["status"],"PASS",result["errors"])
        self.assertIs(result["physical_input_proven"],False)
        self.assertIs(result["original_runtime_parity_verified"],False)
        self.assertIs(result["original_minecraft_attested"],False)
    def multi(self):
        rows=good().splitlines()
        at=next(i for i,row in enumerate(rows)
                if "R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR" in row)
        second=rows[at].replace("event=1","event=2").replace("before=9","before=7")
        rows.insert(at+1,second)
        rows=[row.replace("mousePresses=1 exactClears=1",
                          "mousePresses=2 exactClears=2")
              for row in rows]
        return "\n".join(rows)+"\n"

    def test_realistic_multiple_clicks_admitted(self):
        # A genuine local session often clicks repeatedly; duplicates of
        # source events remain refused, but distinct events are allowed.
        trace=self.multi()
        result=mod.audit(trace)
        self.assertEqual(result["status"],"PASS",result["errors"])
        self.assertEqual(result["distinct_click_clears"],2)
        self.assertIs(result["physical_input_proven"],False)
    def test_repeated_click_event_id_refused(self):
        self.assertRejected(self.multi().replace("event=2","event=1"))
    def test_gap_in_retired_clear_count_refused(self):
        self.assertRejected(self.multi().replace(
            "mousePresses=2 exactClears=2",
            "mousePresses=2 exactClears=3"))
    def test_foreign_world_epoch_click_refused(self):
        self.assertRejected(self.multi().replace("worldEpoch=8 event=2",
                                                 "worldEpoch=9 event=2"))
    def test_after_disable_extra_click_refused(self):
        rows=self.multi().splitlines()
        click=next(row for row in rows
            if "R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR" in row
            and "event=2" in row)
        rows.remove(click)
        off=next(i for i,row in enumerate(rows)
            if "R538_REAL_MINECRAFT_GUISCREEN_NO_HIT_NATIVE_ACK" in row
            and "requested=0" in row)
        rows.insert(off+1,click)
        self.assertRejected("\n".join(rows)+"\n")

    def test_empty(self):self.assertRejected("")
    def test_no_jump_owner(self):
        self.assertRejected(good().replace("R533_NATURAL_JUMP_LOCAL_OWNER_RETIRED","OTHER"))
    def test_no_hit_owner(self):
        self.assertRejected(good().replace("R537_NO_HIT_DELAY_NATIVE_SOURCE_RETIRED","OTHER"))
    def test_no_gui_enable(self):
        self.assertRejected(good().replace("requested=1 active=1","requested=0 active=0",1))
    def test_duplicate_action(self):
        text=good()
        row=next(x for x in text.splitlines() if "R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR" in x)
        self.assertRejected(text+row+"\n")
    def test_action_after_disable(self):
        text=good().splitlines()
        text[4],text[7]=text[7],text[4]
        self.assertRejected("\n".join(text))
    def test_stale_epoch(self):
        self.assertRejected(good().replace("generation=8 requested=0","generation=9 requested=0"))
    def test_foreign_gui(self):
        self.assertRejected(good().replace("source=vanilla_gui_actionPerformed","source=fake_button",1))
    def test_wrong_mouse_source(self):
        self.assertRejected(good().replace("source=FML_MouseInputEvent","source=synthetic"))
    def test_invalid_jump_counters(self):
        self.assertRejected(good().replace("hops=2 ownedCooldownWrites=3","hops=0 ownedCooldownWrites=0"))
    def test_invalid_hit_retirement(self):
        self.assertRejected(good().replace("mousePresses=1 exactClears=1","mousePresses=0 exactClears=0"))
    def test_aborted_source_even_with_other_receipts(self):
        self.assertRejected(good()+"R537_NO_HIT_DELAY_MOUSE_SOURCE_ABORT IllegalStateException\n")
    def test_missing_original_button_source(self):
        self.assertRejected(good().replace("before=9 after=0","before=0 after=0"))
    def test_duplicate_gui_ack(self):
        self.assertRejected(good()+"R534_REAL_MINECRAFT_GUISCREEN_JUMP_NATIVE_ACK generation=8 requested=0 active=0 source=vanilla_gui_actionPerformed\n")
    def test_no_unified_profile(self):
        self.assertRejected(good().replace("unifiedR539=1","unifiedR539=0",1))
    def test_binary_and_oversized_refused(self):
        with self.assertRaises(ValueError):mod.audit("\x00")
        with self.assertRaises(ValueError):mod.audit("a"*2000001)

if __name__=="__main__":unittest.main()
