"""R553: synthetic negative controls, never launches or changes Minecraft."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
sys.path.insert(0,str(Path(__file__).resolve().parent))
import audit_r553_three_native_trial as audit
from test_r543_two_native_trial_audit import good as two_native

AGENT="[SlinkyWinkyR546] R546_THREE_NATIVE_AGENT_ADMITTED"
OPEN="R549_REAL_NO_SLOW_GUI_OPENED generation=8"
ON="R549_REAL_MINECRAFT_GUISCREEN_NO_SLOW_NATIVE_ACK generation=8 requested=1 active=1 clicks=1 source=vanilla_gui_actionPerformed"
WRITE="R548_REAL_MINECRAFT_PRECONSUME_NO_SLOW_NATIVE_WRITE worldEpoch=8 sourceMs=1000 beforeForward=0.2 afterForward=1.0 beforeStrafe=0.0 afterStrafe=0.0 source=EntityPlayerSP_onLivingUpdate_postSlow"
OFF="R549_REAL_MINECRAFT_GUISCREEN_NO_SLOW_NATIVE_ACK generation=8 requested=0 active=0 clicks=2 source=vanilla_gui_actionPerformed"
RETIRE="R546_THREE_MODULE_NO_SLOW_OWNER_RETIRED preConsumeWrites=1"

def good():
    rows=two_native().splitlines()
    rows.insert(0,AGENT)
    at=next(i for i,row in enumerate(rows)
            if "NO_HIT_NATIVE_ACK" in row and "requested=1" in row)
    rows[at+1:at+1]=[OPEN,ON]
    at=next(i for i,row in enumerate(rows)
            if "R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR" in row)
    rows.insert(at+1,WRITE)
    at=next(i for i,row in enumerate(rows)
            if "NO_HIT_NATIVE_ACK" in row and "requested=0" in row)
    rows.insert(at+1,OFF)
    at=next(i for i,row in enumerate(rows)
            if "R533_NATURAL_JUMP_LOCAL_OWNER_RETIRED" in row)
    rows.insert(at,RETIRE)
    return "\n".join(rows)+"\n"

class ThreeNativeAudit(unittest.TestCase):
    def deny(self,data):
        result=audit.audit(data)
        self.assertEqual(result["status"],"FAIL",result)
    def test_exact_good_is_log_consistency_only(self):
        result=audit.audit(good())
        self.assertEqual(result["status"],"PASS",result)
        self.assertFalse(result["physical_input_proven"])
        self.assertFalse(result["original_runtime_parity_verified"])
        self.assertFalse(result["all_66_modules_reconstructed"])
    def test_missing_agent(self):
        self.deny(good().replace(AGENT,""))
    def test_forged_agent_label(self):
        self.deny(good().replace(AGENT,"prefix_R546_THREE_NATIVE_AGENT_ADMITTED"))
    def test_missing_gui_on(self):
        self.deny(good().replace(ON,""))
    def test_missing_gui_off(self):
        self.deny(good().replace(OFF,""))
    def test_no_native_movement_write(self):
        self.deny(good().replace(WRITE,""))
    def test_wrong_preconsume_phase(self):
        self.deny(good().replace("EntityPlayerSP_onLivingUpdate_postSlow",
                                 "Forge_PlayerTick_END"))
    def test_wrong_epoch(self):
        self.deny(good().replace("worldEpoch=8 sourceMs",
                                 "worldEpoch=9 sourceMs"))
    def test_duplicate_source_ms(self):
        rows=good().splitlines()
        index=rows.index(WRITE)
        rows.insert(index+1,WRITE)
        rows=[r.replace("preConsumeWrites=1","preConsumeWrites=2")
              for r in rows]
        self.deny("\n".join(rows)+"\n")
    def test_write_after_disable(self):
        rows=good().splitlines()
        rows.remove(WRITE)
        rows.insert(rows.index(OFF)+1,WRITE)
        self.deny("\n".join(rows)+"\n")
    def test_missing_retirement(self):
        self.deny(good().replace(RETIRE,""))
    def test_counter_mismatch(self):
        self.deny(good().replace("preConsumeWrites=1","preConsumeWrites=2"))
    def test_nonnumeric_movement(self):
        self.deny(good().replace("afterForward=1.0","afterForward=nan"))
    def test_fake_no_effect_field(self):
        self.deny(good().replace("afterForward=1.0","afterForward=0.2"))

    def test_strafe_only_native_effect_is_valid(self):
        trace=good().replace(
            "beforeForward=0.2 afterForward=1.0 beforeStrafe=0.0 afterStrafe=0.0",
            "beforeForward=0.0 afterForward=0.0 beforeStrafe=0.2 afterStrafe=1.0")
        self.assertEqual(audit.audit(trace)["status"],"PASS")

    def test_strafe_only_without_effect_rejected(self):
        trace=good().replace(
            "beforeForward=0.2 afterForward=1.0 beforeStrafe=0.0 afterStrafe=0.0",
            "beforeForward=0.0 afterForward=0.0 beforeStrafe=0.2 afterStrafe=0.2")
        self.deny(trace)

    def test_missing_strafe_receipt_rejected(self):
        trace=good().replace(" beforeStrafe=0.0 afterStrafe=0.0","")
        self.deny(trace)

    def test_nonfinite_strafe_receipt_rejected(self):
        self.deny(good().replace("afterStrafe=0.0","afterStrafe=nan"))
    def test_cross_owner_epoch(self):
        self.deny(good().replace("NO_SLOW_NATIVE_ACK generation=8",
                                 "NO_SLOW_NATIVE_ACK generation=9"))
    def test_source_abort(self):
        self.deny(good()+"R548_NO_SLOW_SOURCE_ABORT IllegalStateException\n")
    def test_underlying_jump_missing(self):
        self.deny(good().replace("R533_NATURAL_JUMP_LOCAL_OWNER_RETIRED",
                                 "UNRELATED"))
    def test_unbounded(self):
        with self.assertRaises(ValueError):audit.audit("\x00")
        with self.assertRaises(ValueError):audit.audit("a"*2000001)

if __name__=="__main__":unittest.main()
