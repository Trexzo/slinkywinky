"""R1016-R1020: first-party real Minecraft Chest/Item JNI/GL log evidence.

Offline regression fixtures use *the exact Forge source prefix pattern* from
historically successful real-client CI artifacts. Fixture success never counts
as independent original-client gameplay acceptance.
"""
import sys
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1] / "tools"))
from verify_r1016_esp_receipts import verify, SOURCES, CHEST, ITEM


def logged(marker, message):
    thread, clazz, method = SOURCES[marker]
    decoration = "[SlinkyWinkyPreview] " if clazz == "ForgePreview" else ""
    return ("[04:16:54] [%s/INFO]: "
            "[dev.slinkywinky.forge.%s:%s:42]: %s%s" %
            (thread, clazz, method, decoration, message))


def chest():
    receipt = [
        "R751_CHEST_GUI_TEMP_GATE_PASS manualF4=1 nativeChestPlan=readOnly originalGui=UNVERIFIED",
        "R790_EXACT_R300_CHEST_CI_ADMISSION status=PASS reason=EXACT_R766_NATIVE_CHEST_CI_PROFILE sprint=1 noAction=1 r303World=1",
        "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_REQUESTED ciOnly=1 actionModuleWorldWrites=0",
        "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_STAGED serverWrite=1 readOnlyChestModule=1",
        "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY chestRows=1 source=real_R300_R301_CPP_JNI fixtureWorldWrite=1 moduleWorldWrites=0",
        "R752_REAL_MINECRAFT_CHEST_GUI_OPENED nativeDraws=0 gameWrites=0",
        "R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK generation=1 nativeChestPlan=R297 maxFrames=64 gameWrites=0",
        "R754_REAL_FORGE_NATIVE_CHEST_GUI_64_FRAMES_PASS frames=64 latestRows=1 source=real_JNI_R297_Forge_RenderWorldLast gameWrites=0 originalGui=UNVERIFIED",
        "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS frames=64 latestRows=1 nativeController=R297 openGlSubmitted=1 glError=0 verifiedGlRows=1 automatedX11Input=1 physicalClickVerified=0 fixtureWorldWrite=1 chestModuleWorldWrites=0 originalCommercialGui=UNVERIFIED",
    ]
    return "\n".join(logged(m, r) for m, r in zip(CHEST, receipt)) + "\n"


def item():
    receipt = [
        "R861_REAL_ITEM_CI_SOURCE_GATE_PASS serverFixtureOnly=1 moduleWorldWrites=0",
        "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS reason=EXACT_NATIVE_ITEM_ESP_CI_WORLD ciOnly=1 originalEvent18=UNVERIFIED",
        "R304_LOCAL_WORLD_REQUESTED",
        "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_REQUESTED item=diamond stack=3 ciOnly=1 itemModuleWorldWrites=0",
        "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED item=diamond stack=3 serverWorldWrites=1 itemEspModuleWrites=0",
        "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY nativeRows=1 rawDrops=1 source=real_R300_R301_CPP_R298 originalEvent18=UNVERIFIED moduleWorldWrites=0",
        "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS positiveRows=1 maxQuantity=3 source=real_R298_cpp nativeRowsVerified=1 originalItemText=UNVERIFIED",
        "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS frames=64 latestItemRows=1 nativeController=R298 glError=0 integratedItemFixtureWrites=1 itemEspWorldWrites=0 originalEvent18=UNVERIFIED originalCommercialRenderer=UNVERIFIED",
    ]
    return "\n".join(logged(m, r) for m, r in zip(ITEM, receipt)) + "\n"


class NativeEspRealGameSourceProvenance(unittest.TestCase):
    def test_chest_genuine_source_format_accepted(self):
        proof = verify(chest(), "chest")
        self.assertEqual((proof["frames"], proof["native_rows"], proof["gl_rows"]), (64, 1, 1))
        self.assertFalse(proof["original_client_verified"])
    def test_item_genuine_source_format_accepted(self):
        proof = verify(item(), "item")
        self.assertEqual((proof["frames"], proof["stack_quantity"]), (64, 3))
        self.assertFalse(proof["original_client_verified"])
    def bad(self, profile, before, after):
        log = chest() if profile == "chest" else item()
        self.assertIn(before, log)
        with self.assertRaises(ValueError):
            verify(log.replace(before, after, 1), profile)
    def test_chest_reject_server_world_fixture_from_client_thread(self):
        self.bad("chest", "[Server thread/INFO]", "[Client thread/INFO]")
    def test_item_reject_server_world_fixture_from_client_thread(self):
        self.bad("item", "[Server thread/INFO]", "[Client thread/INFO]")
    def test_chest_reject_fake_cpp_provenance(self):
        self.bad("chest", "source=real_R300_R301_CPP_JNI", "source=synthetic_R297")
    def test_item_reject_fake_cpp_provenance(self):
        self.bad("item", "source=real_R300_R301_CPP_R298", "source=synthetic")
    def test_chest_reject_forged_source_method(self):
        self.bad("chest", "ForgePreview:sampleR300ReadOnlyEsp", "ForgePreview:initialize")
    def test_item_reject_forged_source_method(self):
        self.bad("item", "ForgePreview:sampleR300ReadOnlyEsp", "ForgePreview:initialize")
    def test_chest_reject_missing_preview_logger(self):
        self.bad("chest", "[SlinkyWinkyPreview] R751", "R751")
    def test_item_reject_missing_preview_logger(self):
        self.bad("item", "[SlinkyWinkyPreview] R861", "R861")
    def test_chest_reject_zero_drawn_rows(self):
        self.bad("chest", "latestRows=1 nativeController=R297", "latestRows=0 nativeController=R297")
    def test_item_reject_zero_native_rows(self):
        self.bad("item", "nativeRows=1 rawDrops=1", "nativeRows=0 rawDrops=1")
    def test_chest_reject_fake_gl_error_code(self):
        self.bad("chest", "glError=0 verifiedGlRows=1", "glError=1280 verifiedGlRows=1")
    def test_item_reject_fake_gl_error_code(self):
        self.bad("item", "nativeController=R298 glError=0", "nativeController=R298 glError=1282")
    def test_item_reject_wrong_merged_quantity(self):
        self.bad("item", "maxQuantity=3", "maxQuantity=1")
    def test_item_reject_wrong_integrated_server_stack(self):
        self.bad("item", "stack=3", "stack=2")
    def test_chest_reject_player_writes(self):
        self.bad("chest", "chestModuleWorldWrites=0", "chestModuleWorldWrites=1")
    def test_item_reject_player_writes(self):
        self.bad("item", "itemEspWorldWrites=0", "itemEspWorldWrites=1")
    def test_chest_reject_human_click_claim(self):
        self.bad("chest", "physicalClickVerified=0", "physicalClickVerified=1")
    def test_chest_reject_fake_original_client(self):
        self.bad("chest", "originalCommercialGui=UNVERIFIED",
                 "originalCommercialGui=VERIFIED")
    def test_item_reject_fake_original_renderer(self):
        self.bad("item", "originalCommercialRenderer=UNVERIFIED",
                 "originalCommercialRenderer=VERIFIED")
    def test_chest_reject_duplicate_final_gl_receipt(self):
        log = chest()
        with self.assertRaises(ValueError):
            verify(log + log.splitlines()[-1] + "\n", "chest")
    def test_item_reject_duplicate_final_gl_receipt(self):
        log = item()
        with self.assertRaises(ValueError):
            verify(log + log.splitlines()[-1] + "\n", "item")
    def test_chest_reject_marker_in_gradle_echo(self):
        with self.assertRaises(ValueError):
            verify(chest() + "gradle echo R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS\n", "chest")
    def test_item_reject_marker_in_gradle_echo(self):
        with self.assertRaises(ValueError):
            verify(item() + "gradle echo R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS\n", "item")
    def test_chest_reject_stale_reordered_gl(self):
        lines = chest().splitlines()
        lines[-1], lines[-2] = lines[-2], lines[-1]
        with self.assertRaises(ValueError):
            verify("\n".join(lines), "chest")
    def test_item_reject_stale_reordered_quantity(self):
        lines = item().splitlines()
        lines[-1], lines[-2] = lines[-2], lines[-1]
        with self.assertRaises(ValueError):
            verify("\n".join(lines), "item")
    def test_chest_reject_cross_profile(self):
        with self.assertRaises(ValueError):
            verify(chest() + item(), "chest")
    def test_item_reject_cross_profile(self):
        with self.assertRaises(ValueError):
            verify(item() + chest(), "item")
    def test_accept_ordinary_gradle_noise(self):
        self.assertEqual(verify("BUILD SUCCESSFUL\n" + chest(), "chest")["status"], "PASS")
    def test_reject_bare_chest_marker(self):
        with self.assertRaises(ValueError):
            verify("R751_CHEST_GUI_TEMP_GATE_PASS\n" + chest(), "chest")
    def test_reject_bare_item_marker(self):
        with self.assertRaises(ValueError):
            verify("R861_REAL_ITEM_CI_SOURCE_GATE_PASS\n" + item(), "item")


if __name__ == "__main__":
    unittest.main()
