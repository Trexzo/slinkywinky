"""R583 fail-closed mutation cases for extra-consented read-only sources."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r583_readonly_sources as mod

ROOT=Path(__file__).resolve().parents[1]

class ReadOnlySourceContract(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good=mod.load(ROOT)
    def test_exact_source_shape(self):
        result=mod.audit(self.good)
        self.assertEqual(result["status"],"PASS",result)
        self.assertFalse(result["original_event18_attested"])
        self.assertFalse(result["in_game_field_actions_added"])
        self.assertFalse(result["all_66_modules_reconstructed"])
    def changed(self,key,from_text,to_text):
        fields=self.good.copy()
        self.assertIn(from_text,fields[key])
        fields[key]=fields[key].replace(from_text,to_text,1)
        result=mod.audit(fields)
        self.assertEqual(result["status"],"FAIL",result)
    def test_missing_preview_activation(self):
        self.changed("forge",
            "new ForgeR581TwoSourceReadOnlyTrial(Minecraft.getMinecraft())",
            "new UnrelatedPreview()")
    def test_missing_original_render_read(self):
        self.changed("shadow","port.readMaxHurtTime()","port.fakeRead()")
    def test_original_render_read_must_not_be_doubled(self):
        self.changed("shadow","port.readMaxHurtTime()",
                     "port.readMaxHurtTime()+port.readMaxHurtTime()")
    def test_missing_native_render_end_observation(self):
        self.changed("shadow","lease.renderEnd(","lease.skipEnd(")
    def test_missing_original_potion_observation(self):
        self.changed("shadow",
            "getActivePotionEffect(Potion.blindness)",
            "getUntrustedPotion()")
    def test_player_tick_before_first_paired_render_is_ignored(self):
        self.changed("shadow","lease.renderPairs()==0",
                     "lease.renderPairs()<0")
    def test_missing_player_readonly_receipt(self):
        self.changed("shadow","lease.observedPlayer(","lease.fakePlayer(")
    def test_fake_original_event18_claim(self):
        self.changed("shadow",
            "originalEvent18=UNVERIFIED",
            "originalEvent18=VERIFIED")
    def test_fake_original_renderer_claim(self):
        self.changed("shadow",
            "originalHook=UNVERIFIED","originalHook=VERIFIED")
    def test_fake_hurt_field_write(self):
        self.changed("shadow","void onPlayerTick(",
            "void untrusted(){writeMaxHurtTime(1);}\nvoid onPlayerTick(")
    def test_fake_portal_field_write(self):
        self.changed("shadow","void onPlayerTick(",
            "void untrusted(){setTimeInPortal(0);}\nvoid onPlayerTick(")
    def test_missing_jvm_lease_test(self):
        self.changed("cmake",
            "add_test(NAME r581_java8_renderer_player_source_fence_readonly",
            "add_test(NAME unrelated_fake_lease")
    def test_missing_monotonic_frame(self):
        self.changed("lease","frame<=lastRender","frame<0")
    def test_missing_world_epoch(self):
        self.changed("lease","generation==epoch","generation>=epoch")

if __name__=="__main__":unittest.main()
