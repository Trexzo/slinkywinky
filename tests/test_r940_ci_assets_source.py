"""R940 adversarial asset preflight source checks."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r940_ci_assets_source as mod

class AssetsPreflight(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=mod.load(Path(__file__).resolve().parents[1])
 def test_official_https_assets_before_game(self):
  r=mod.audit(self.good)
  self.assertEqual(r["status"],"PASS",r)
  self.assertFalse(r["original_66_module_fidelity_verified"])
 def deny(self,key,old,new):
  f=self.good.copy()
  self.assertIn(old,f[key])
  f[key]=f[key].replace(old,new,1)
  r=mod.audit(f)
  self.assertEqual(r["status"],"FAIL",(key,old,new,r))
 def test_no_http_fetch(self):
  self.deny("fetch",'"https://launchermeta.mojang.com/mc/assets/1.8/"',
            '"http://launchermeta.mojang.com/mc/assets/1.8/"')
 def test_index_hash_pinned(self):
  self.deny("fetch",'"e264980ad255aad2174cbe4d674c102474ae5202"',
            '"e264980ad255aad2174cbe4d674c102474ae5203"')
 def test_per_asset_sha1_required(self):
  self.deny("fetch","sha1(payload)!=digest","False")
 def test_cache_must_not_be_game_directory(self):
  self.deny("fetch","if root!=expected:","if False:")
 def test_ci_only(self):
  self.deny("fetch",'if os.getenv("GITHUB_ACTIONS")!="true"',
            'if os.getenv("GITHUB_ACTIONS")=="false"')
 def test_preflight_actual_tool_mandatory(self):
  self.deny("workflow",
            "timeout --signal=TERM 240s python3 tools/prefetch_r925_minecraft189_assets.py",
            "echo skipping_asset_prefetch")
 def test_real_native_game_still_required(self):
  self.deny("workflow","Verify native R298 Item ESP inside integrated local Minecraft",
            "Skip Minecraft and emit fake receipt")
 def test_https_redirect_check_mandatory(self):
  self.deny("fetch",'target.scheme!="https"','target.scheme=="http"')
 def test_offline_tests_before_native_build(self):
  self.deny("workflow",
            "python3 -m unittest discover -s tests -p test_r927_minecraft_asset_https.py -v",
            "echo fake_tests")
if __name__=="__main__":
 unittest.main()
