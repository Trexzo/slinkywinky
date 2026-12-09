"""R1013 offline adversarial tests of the exact REAL-client evidence verifier."""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "tools"))
from verify_r1013_x11_evidence import verify, SENTINEL


def game_fixture(original=7):
    lines = [
        "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED originalF6=64 temporarilyDisabled=1 nativeModuleKeyUnchanged=1 settingsSaved=0",
        "R717_NO_HURT_CAM_REAL_FORGE_GUI_TEMP_GATE_PASS manualF6=1 nativeRegistered=0 originalRenderer=UNVERIFIED",
        "R738_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED",
        "R738_REAL_FORGE_OS_INPUT_READY game=integratedWorld gui=null frames=8",
        "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED source=LWJGL_Keyboard physicalKeyVerified=0",
        "R718_REAL_FORGE_GUI_OPENED noFieldWrites=1",
        "R718_REAL_FORGE_NO_HURT_CAM_GUI_CLICK_ACK epoch=1 maxFrames=8 fieldWrites=0",
        "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK source=GuiScreen_actionPerformed physicalClickVerified=0",
    ]
    for n in range(1, 9):
        before = original if n == 1 else SENTINEL
        lines.append("R799_REAL_FORGE_RENDER_START_SENTINEL frame=%d observedBefore=%d after=%d originalRenderer=UNVERIFIED" % (n, before, SENTINEL))
        lines.append("R799_REAL_FORGE_RENDER_END_CONFIRMED frame=%d originalRenderer=UNVERIFIED" % n)
    lines.extend([
        "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED restoredF6=64 nativeModuleKeyUnchanged=1 settingsSaved=0",
        "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS frames=8 nativeRegistered=0 source=FML_RenderTick restoredValue=%d originalRenderer=UNVERIFIED" % original,
        "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS frames=8 originalMax=%d restoredMax=%d x11Keyboard=1 x11Mouse=1 physicalClickVerified=0 originalRenderer=UNVERIFIED" % (original, original),
    ])
    return "\n".join(lines) + "\n"


class StrictRealGameEvidence(unittest.TestCase):
    def test_exact_good_realistic_fixture(self):
        good = verify(game_fixture())
        self.assertEqual(good["frames"], 8)
        self.assertEqual(good["original_max_hurt_time"], 7)
        self.assertFalse(good["all_66_reconstructed"])
        self.assertFalse(good["physical_human_input_verified"])
    def test_nonzero_vanilla_field(self):
        self.assertEqual(verify(game_fixture(original=10))["original_max_hurt_time"], 10)
    def reject(self, before, after):
        good = game_fixture()
        self.assertIn(before, good)
        with self.assertRaises(ValueError):
            verify(good.replace(before, after, 1))
    def test_reject_absent_os_hotkey(self):
        self.reject("R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED", "fake-hotkey")
    def test_reject_non_lwjgl_hotkey(self):
        self.reject("source=LWJGL_Keyboard", "source=syntheticJava")
    def test_reject_wrong_original_stream_key(self):
        self.reject("originalF6=64", "originalF6=65")
    def test_reject_missing_restoration(self):
        self.reject("restoredF6=64", "restoredF6=0")
    def test_reject_gui_without_real_callback(self):
        self.reject("source=GuiScreen_actionPerformed", "source=simulatedClick")
    def test_reject_start_missing(self):
        self.reject("R799_REAL_FORGE_RENDER_START_SENTINEL frame=5", "missing_start frame=5")
    def test_reject_end_missing(self):
        self.reject("R799_REAL_FORGE_RENDER_END_CONFIRMED frame=5", "missing_end frame=5")
    def test_reject_wrong_frame_number(self):
        self.reject("RENDER_START_SENTINEL frame=5", "RENDER_START_SENTINEL frame=4")
    def test_reject_replayed_frame(self):
        with self.assertRaises(ValueError):
            verify(game_fixture() + "R799_REAL_FORGE_RENDER_END_CONFIRMED frame=8 originalRenderer=UNVERIFIED\n")
    def test_reject_missing_start_sentinel(self):
        self.reject("after=2147483647", "after=0")
    def test_reject_mid_session_external_field_writer(self):
        self.reject("frame=4 observedBefore=2147483647", "frame=4 observedBefore=7")
    def test_reject_wrong_old_value_restored(self):
        self.reject("restoredValue=7", "restoredValue=99")
    def test_reject_wrong_final_receipt_old_value(self):
        self.reject("restoredMax=7", "restoredMax=0")
    def test_reject_premature_restore(self):
        good = game_fixture().splitlines()
        restore = next(i for i, line in enumerate(good) if line.startswith("R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED"))
        element = good.pop(restore)
        good.insert(9, element)
        with self.assertRaises(ValueError):
            verify("\n".join(good))
    def test_reject_duplicate_final_success(self):
        good = game_fixture()
        final = good.splitlines()[-1]
        with self.assertRaises(ValueError):
            verify(good + final + "\n")
    def test_reject_failed_runtime_even_if_success_markers_exist(self):
        with self.assertRaises(ValueError):
            verify(game_fixture() + "R738_REAL_FORGE_X11_GUI_CI_ABORT noAcceptanceReceipt=1\n")
    def test_reject_simulated_gui_action(self):
        with self.assertRaises(ValueError):
            verify(game_fixture() + "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED\n")
    def test_reject_human_input_claim(self):
        self.reject("physicalClickVerified=0", "physicalClickVerified=1")
    def test_reject_original_renderer_claim(self):
        self.reject("originalRenderer=UNVERIFIED", "originalRenderer=VERIFIED")
    def test_reject_final_missing_native_unregistered_witness(self):
        self.reject("frames=8 nativeRegistered=0", "frames=8 nativeRegistered=1")


if __name__ == "__main__":
    unittest.main()
