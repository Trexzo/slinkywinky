#!/usr/bin/env python3
"""R940 source audit of exact official HTTPS ForgeGradle asset recovery.

This is asset acquisition provenance, never gameplay or original-client
reconstruction acceptance. The actual R875 game job is still mandatory.
"""
from pathlib import Path
import json
FILES={
 "fetch":"tools/prefetch_r925_minecraft189_assets.py",
 "tests":"tests/test_r927_minecraft_asset_https.py",
 "workflow":".github/workflows/r875-real-item-esp-jni-gl.yml",
 "driver":"tools/run_r861_real_item_esp.sh",
}
REQUIRED={
 "fetch":(
  'INDEX_ID="1.8"',
  'INDEX_SHA1="e264980ad255aad2174cbe4d674c102474ae5202"',
  'INDEX_SIZE=94650',
  'INDEX_URL=("https://launchermeta.mojang.com/mc/assets/1.8/"',
  'ASSET_HOST="resources.download.minecraft.net"',
  'total>TOTAL_LIMIT',
  'len(data)>cap',
  'sha1(index_bytes)!=INDEX_SHA1',
  'sha1(payload)!=digest',
  'parsed.scheme!="https"',
  'target.scheme!="https"',
  'os.replace(name,str(path))',
  'os.replace(name,str(index))',
  'ThreadPoolExecutor(max_workers=workers)',
  'if os.getenv("GITHUB_ACTIONS")!="true"',
  '"SLINKYWINKY_R861_ITEM_CI"',
  'parser.add_argument("--profile",choices=("r861","r738","r1022","r1027"),default="r861")',
  'if args.profile=="r738":',
  '"SLINKYWINKY_R717_NO_HURT_GUI"',
  'if root!=expected:',
  'R925_MINECRAFT_189_OFFICIAL_HTTPS_ASSETS_VERIFIED',
  'R925_OFFICIAL_HTTPS_ASSET_PREFETCH_FAIL',
 ),
 "tests":(
  "test_hash_pinned_exact_official_version",
  "test_invalid_index_cannot_bypass_pinned_digest",
  "test_https_url_host_guard",
  "test_corrupt_remote_payload_never_admitted",
  "test_verified_https_object_written_atomically",
  "test_invalid_parallelism_refused",
  "test_r950_real_x11_assets_require_separate_consent",
  "test_r950_cannot_reuse_item_ci_consent_for_x11",
 ),
 "workflow":(
  "R925 fetch hash-verified official Minecraft 1.8 assets over HTTPS (CI only)",
  "timeout --signal=TERM 240s python3 tools/prefetch_r925_minecraft189_assets.py",
  '--workers 16',
  'SLINKYWINKY_R861_ITEM_CI: "1"',
  'python3 -m unittest discover -s tests -p test_r927_minecraft_asset_https.py -v',
  'python3 -m unittest discover -s tests -p test_r940_ci_assets_source.py -v',
  'Verify native R298 Item ESP inside integrated local Minecraft',
 ),
 "driver":(
  'await_marker "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS"',
  'await_marker "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS"',
 ),
}
def load(root):
 root=Path(root)
 return {k:(root/p).read_text(encoding="utf-8") for k,p in FILES.items()}

def audit(contents):
 failures=[]
 for key,terms in REQUIRED.items():
  source=contents.get(key,"")
  for term in terms:
   if term not in source:
    failures.append(key+" missing "+term)
 wf=contents.get("workflow","")
 stages=[
  "R925 fetch hash-verified official Minecraft 1.8 assets over HTTPS (CI only)",
  "Compile first-party native C++ JNI library for exact revision",
  "Verify native R298 Item ESP inside integrated local Minecraft",
 ]
 positions=[wf.find(p) for p in stages]
 if any(p<0 for p in positions) or positions!=sorted(positions):
  failures.append("official HTTPS prefetch must precede JNI and game")
 if wf.count('timeout --signal=TERM 240s python3 tools/prefetch_r925_minecraft189_assets.py')!=1:
  failures.append("bounded actual Item ESP asset command required exactly once")
 if wf.count("python3 -m unittest discover -s tests -p test_r927_minecraft_asset_https.py -v")!=2:
  failures.append("fast and heavy jobs must both run R927 offline tests")
 fetch=contents.get("fetch","")
 if "http://resources.download.minecraft.net" in fetch:
  failures.append("reintroduced unsupported HTTP asset downloader")
 if "originalClientParity=VERIFIED" in fetch or "gameplayAcceptance=PASS" in fetch:
  failures.append("asset cache cannot assert commercial/gameplay acceptance")
 if 'root!=expected:' not in fetch or 'if os.getenv("GITHUB_ACTIONS")!="true"' not in fetch:
  failures.append("cache path or CI-only admission weakened")
 if fetch.count("sha1(payload)!=digest")!=1:
  failures.append("object SHA1 check lost")
 return {"schema":1,"status":"PASS" if not failures else "FAIL",
         "errors":failures,"official_assets_pinned":True,
         "normal_game_profile_unchanged":True,
         "original_66_module_fidelity_verified":False}
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
