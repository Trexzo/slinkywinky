"""R872: execute the exact inline Python acceptance verifier in R861 shell.

This is synthetic-log contract testing, not live Minecraft acceptance.
The real Forge/C++ JNI world test must independently pass.
"""
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import unittest

ROOT=Path(__file__).resolve().parents[1]
SCRIPT=ROOT/"tools/run_r861_real_item_esp.sh"

def checker():
 p=subprocess.run(["bash","-n",str(SCRIPT)],
                  capture_output=True,text=True,check=False)
 if p.returncode:
  raise AssertionError("R861 invalid bash syntax "+p.stderr)
 s=SCRIPT.read_text(encoding="utf-8")
 m=re.search(r"^python3 - <<'PY'\n(?P<body>.*?)^PY\s*$",s,re.M|re.S)
 if not m:raise AssertionError("R861 actual inline Python verifier absent")
 return m.group("body")

def valid(rows=1,draw=None):
 if draw is None:draw=rows
 return "\n".join((
  "R861_REAL_ITEM_CI_SOURCE_GATE_PASS",
  "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS",
  "R304_LOCAL_WORLD_REQUESTED",
  "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_REQUESTED",
  "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED",
  "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY nativeRows="+
      str(rows)+" rawDrops="+str(rows),
  "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS "+
      "positiveRows=1 maxQuantity=3 "+
      "source=real_R298_cpp nativeRowsVerified=1 "+
      "originalItemText=UNVERIFIED",
  "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS "+
      "frames=64 latestItemRows="+str(draw)+
      " nativeController=R298 glError=0 "+
      "integratedItemFixtureWrites=1 itemEspWorldWrites=0 "+
      "originalEvent18=UNVERIFIED "+
      "originalCommercialRenderer=UNVERIFIED",
 ))+"\n"

def run(log):
 with tempfile.TemporaryDirectory(prefix="slinky-r872-") as root:
  path=Path(root)/"minecraft.log"
  path.write_text(log,encoding="utf-8")
  env=dict(os.environ)
  env["R861_LOG"]=str(path)
  return subprocess.run([sys.executable,"-c",checker()],
                        env=env,capture_output=True,text=True,check=False)

class RealItemSourceReceipts(unittest.TestCase):
 def test_bash_syntax_and_actual_verifier(self):
  self.assertIn("R875_REAL_MINECRAFT_189_ITEM_ESP_NONEMPTY_JNI_GL_PASS",
                checker())
 def test_positive_real_item_fixture_accepted(self):
  for count in (1,2,7):
   result=run(valid(count))
   self.assertEqual(result.returncode,0,result.stderr)
   self.assertIn("R875_REAL_MINECRAFT_189_ITEM_ESP_NONEMPTY_JNI_GL_PASS",
                 result.stdout)
 def test_r965_real_jni_stack_quantity_three_mandatory(self):
  self.assertNotEqual(run(valid().replace(
   "positiveRows=1 maxQuantity=3","positiveRows=1 maxQuantity=2")).returncode,0)
 def test_r965_must_not_fake_original_item_text(self):
  self.assertNotEqual(run(valid().replace(
   "originalItemText=UNVERIFIED","originalItemText=VERIFIED")).returncode,0)
 def test_r965_requires_real_cpp_item_source(self):
  self.assertNotEqual(run(valid().replace(
   "source=real_R298_cpp nativeRowsVerified=1",
   "source=mock_java nativeRowsVerified=1")).returncode,0)
 def test_zero_native_items_refused(self):
  self.assertNotEqual(run(valid(0)).returncode,0)
 def test_zero_drawn_items_refused(self):
  self.assertNotEqual(run(valid(3,0)).returncode,0)
 def test_exact_r300_item_ci_profile_is_mandatory(self):
  self.assertNotEqual(run(valid().replace(
   "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS",
   "R880_EXACT_R300_ITEM_CI_ADMISSION status=REFUSED")).returncode,0)
 def test_missing_real_server_spawn_refused(self):
  self.assertNotEqual(run(valid().replace(
   "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED",
   "R861_FAKE_SPAWN")).returncode,0)
 def test_wrong_native_event_order_refused(self):
  old=("R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED\n"+
       "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY")
  revised=("R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY\n"+
           "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED")
  data=valid()
  self.assertIn(old,data)
  self.assertNotEqual(run(data.replace(old,revised)).returncode,0)
 def test_fake_native_controller_refused(self):
  self.assertNotEqual(run(valid().replace(
   "nativeController=R298","nativeController=MOCK")).returncode,0)
 def test_missing_error_free_gl_refused(self):
  self.assertNotEqual(run(valid().replace(
   "glError=0","glError=1280")).returncode,0)
 def test_item_esp_world_mutation_refused(self):
  self.assertNotEqual(run(valid().replace(
   "itemEspWorldWrites=0","itemEspWorldWrites=1")).returncode,0)
 def test_original_renderer_parity_claim_refused(self):
  self.assertNotEqual(run(valid().replace(
   "originalCommercialRenderer=UNVERIFIED",
   "originalCommercialRenderer=VERIFIED")).returncode,0)
 def test_abort_after_success_refused(self):
  self.assertNotEqual(run(valid()+"R862_REAL_ITEM_ESP_GL_ABORT\n").returncode,0)
 def test_wrong_original_event_priority_claim_refused(self):
  self.assertNotEqual(run(valid().replace(
   "originalEvent18=UNVERIFIED","originalEvent18=VERIFIED")).returncode,0)

if __name__=="__main__":
 unittest.main()
