"""R927: executable offline contracts for official 1.8 Minecraft asset cache.

No network, Minecraft process, user profile or gameDir is accessed by
these tests. Runtime downloading is independently CI-only and digest pinned.
"""
import hashlib
import io
import json
import os
from contextlib import redirect_stdout
from unittest import mock
from pathlib import Path
import sys
import tempfile
import unittest
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import prefetch_r925_minecraft189_assets as mod

def index(rows):
 return json.dumps({"objects":rows},sort_keys=True).encode("utf-8")
def row(blob):
 return {"hash":hashlib.sha1(blob).hexdigest(),"size":len(blob)}

class HttpsAssets(unittest.TestCase):
 def test_hash_pinned_exact_official_version(self):
  self.assertEqual(mod.INDEX_ID,"1.8")
  self.assertEqual(mod.INDEX_SHA1,
      "e264980ad255aad2174cbe4d674c102474ae5202")
  self.assertTrue(mod.INDEX_URL.startswith(
      "https://launchermeta.mojang.com/mc/assets/1.8/"))
  self.assertEqual(mod.ASSET_HOST,"resources.download.minecraft.net")
 def test_index_deduplicates_distinct_asset_hashes(self):
  a=row(b"abc"); b=row(b"xyz")
  entries,total=mod.validate_index(index(
   {"minecraft/a":a,"minecraft/b":a,"minecraft/c":b}),False)
  self.assertEqual(len(entries),2)
  self.assertEqual(total,6)
 def test_invalid_index_cannot_bypass_pinned_digest(self):
  with self.assertRaises(ValueError):
   mod.validate_index(index({"a":row(b"x")}),True)
 def test_bad_path_hash_refused(self):
  bad=row(b"x");bad["hash"]="../../outside"
  with self.assertRaises(ValueError):
   mod.validate_index(index({"a":bad}),False)
 def test_bool_sizes_cannot_bypass_integer_cap(self):
  entry=row(b"x");entry["size"]=True
  with self.assertRaises(ValueError):
   mod.validate_index(index({"a":entry}),False)
 def test_conflicting_object_size_refused(self):
  a=row(b"same");b=dict(a);b["size"]+=1
  with self.assertRaises(ValueError):
   mod.validate_index(index({"a":a,"b":b}),False)
 def test_oversized_asset_rejected(self):
  a=row(b"tiny");a["size"]=mod.OBJECT_LIMIT+1
  with self.assertRaises(ValueError):
   mod.validate_index(index({"a":a}),False)
 def test_index_size_bound(self):
  with self.assertRaises(ValueError):
   mod.validate_index(b"x"*500001,False)
 def test_verified_https_object_written_atomically(self):
  blob=b"verified-by-sha1"
  dig=hashlib.sha1(blob).hexdigest()
  calls=[]
  def fetch(url,cap,host):
   calls.append((url,cap,host))
   return blob
  with tempfile.TemporaryDirectory() as td:
   root=Path(td)
   self.assertTrue(mod.verified_object(root,dig,len(blob),fetch))
   path=root/"objects"/dig[:2]/dig
   self.assertEqual(path.read_bytes(),blob)
   self.assertEqual(calls,[
    ("https://resources.download.minecraft.net/"+dig[:2]+"/"+dig,
     len(blob),"resources.download.minecraft.net")])
   self.assertFalse(mod.verified_object(root,dig,len(blob),fetch))
   self.assertEqual(len(calls),1)
 def test_corrupted_cache_requires_real_hash_redownload(self):
  blob=b"intended"
  dig=hashlib.sha1(blob).hexdigest()
  with tempfile.TemporaryDirectory() as td:
   root=Path(td)
   old=root/"objects"/dig[:2]/dig
   old.parent.mkdir(parents=True)
   old.write_bytes(b"spoiled!")
   self.assertTrue(mod.verified_object(root,dig,len(blob),
      lambda u,n,h:blob))
   self.assertEqual(old.read_bytes(),blob)
 def test_corrupt_remote_payload_never_admitted(self):
  blob=b"expected"
  dig=hashlib.sha1(blob).hexdigest()
  with tempfile.TemporaryDirectory() as td:
   root=Path(td)
   with self.assertRaises(ValueError):
    mod.verified_object(root,dig,len(blob),
      lambda u,n,h:b"forgery!")
   self.assertFalse((root/"objects"/dig[:2]/dig).exists())
 def test_missing_object_does_not_create_user_game_dir(self):
  blob=b"xyzzy"
  dig=hashlib.sha1(blob).hexdigest()
  with tempfile.TemporaryDirectory() as td:
   root=Path(td)/"gradle-cache"
   user_world=Path(td)/"minecraft-user-save"
   mod.verified_object(root,dig,len(blob),lambda u,n,h:blob)
   self.assertFalse(user_world.exists())
 def test_https_url_host_guard(self):
  with self.assertRaises(ValueError):
   mod.request_https("http://resources.download.minecraft.net/x",2,
                     "resources.download.minecraft.net")
  with self.assertRaises(ValueError):
   mod.request_https("https://example.org/x",2,
                     "resources.download.minecraft.net")
 def test_r950_real_x11_assets_require_separate_consent(self):
  with tempfile.TemporaryDirectory() as td:
   env={"GITHUB_ACTIONS":"true","GRADLE_USER_HOME":td}
   argv=["prefetch_r925_minecraft189_assets.py","--profile","r738",
         "--asset-root",str(Path(td)/"caches"/"minecraft"/"assets")]
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with self.assertRaises(SystemExit):
       mod.main()
      fetch.assert_not_called()
   env["SLINKYWINKY_R717_NO_HURT_GUI"]="1"
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with redirect_stdout(io.StringIO()) as capture:
       mod.main()
      self.assertEqual(fetch.call_count,1)
      self.assertIn("profile=r738",capture.getvalue())
 def test_r950_cannot_reuse_item_ci_consent_for_x11(self):
  with tempfile.TemporaryDirectory() as td:
   env={"GITHUB_ACTIONS":"true","GRADLE_USER_HOME":td,
        "SLINKYWINKY_R861_ITEM_CI":"1"}
   argv=["prefetch_r925_minecraft189_assets.py","--profile","r738",
         "--asset-root",str(Path(td)/"caches"/"minecraft"/"assets")]
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with self.assertRaises(SystemExit):
       mod.main()
      fetch.assert_not_called()
 def test_r1022_player_assets_require_separate_consent(self):
  with tempfile.TemporaryDirectory() as td:
   env={"GITHUB_ACTIONS":"true","GRADLE_USER_HOME":td}
   argv=["prefetch_r925_minecraft189_assets.py","--profile","r1022",
         "--asset-root",str(Path(td)/"caches"/"minecraft"/"assets")]
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with self.assertRaises(SystemExit):
       mod.main()
      fetch.assert_not_called()
   env["SLINKYWINKY_R1022_PLAYER_CI"]="1"
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with redirect_stdout(io.StringIO()) as capture:
       mod.main()
      self.assertEqual(fetch.call_count,1)
      self.assertIn("profile=r1022",capture.getvalue())
 def test_r1022_cannot_reuse_item_ci_consent(self):
  with tempfile.TemporaryDirectory() as td:
   env={"GITHUB_ACTIONS":"true","GRADLE_USER_HOME":td,
        "SLINKYWINKY_R861_ITEM_CI":"1"}
   argv=["prefetch_r925_minecraft189_assets.py","--profile","r1022",
         "--asset-root",str(Path(td)/"caches"/"minecraft"/"assets")]
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with self.assertRaises(SystemExit):
       mod.main()
      fetch.assert_not_called()
 def test_r1027_screen_assets_require_separate_consent(self):
  with tempfile.TemporaryDirectory() as td:
   env={"GITHUB_ACTIONS":"true","GRADLE_USER_HOME":td}
   argv=["prefetch_r925_minecraft189_assets.py","--profile","r1027",
         "--asset-root",str(Path(td)/"caches"/"minecraft"/"assets")]
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with self.assertRaises(SystemExit):
       mod.main()
      fetch.assert_not_called()
   env["SLINKYWINKY_R1027_PLAYER_SCREEN_CI"]="1"
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with redirect_stdout(io.StringIO()) as capture:
       mod.main()
      self.assertEqual(fetch.call_count,1)
      self.assertIn("profile=r1027",capture.getvalue())
 def test_r1027_cannot_reuse_r1022_or_r861_consent(self):
  with tempfile.TemporaryDirectory() as td:
   env={"GITHUB_ACTIONS":"true","GRADLE_USER_HOME":td,
        "SLINKYWINKY_R1022_PLAYER_CI":"1",
        "SLINKYWINKY_R861_ITEM_CI":"1"}
   argv=["prefetch_r925_minecraft189_assets.py","--profile","r1027",
         "--asset-root",str(Path(td)/"caches"/"minecraft"/"assets")]
   with mock.patch.dict(os.environ,env,clear=True):
    with mock.patch.object(sys,"argv",argv):
     with mock.patch.object(mod,"prefetch",return_value=(722,722,114708537)) as fetch:
      with self.assertRaises(SystemExit):
       mod.main()
      fetch.assert_not_called()
 def test_invalid_parallelism_refused(self):
  with self.assertRaises(ValueError):
   mod.prefetch(Path("unused"),workers=0)
  with self.assertRaises(ValueError):
   mod.prefetch(Path("unused"),workers=17)

if __name__=="__main__":
 unittest.main()
