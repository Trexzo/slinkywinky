"""R785 deterministic crash-artifact handling; no external client."""
import hashlib
import sys
import tempfile
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
from collect_r785_minecraft_forensics import summarize,PROFILE_DIRS

class Forensics(unittest.TestCase):
 def test_game_crash_preserved_with_exact_cause(self):
  with tempfile.TemporaryDirectory() as root:
   base=Path(root)
   game=base/PROFILE_DIRS["r780"]
   (game/"crash-reports").mkdir(parents=True)
   (game/"logs").mkdir()
   crash=game/"crash-reports"/"crash-2026-01-01.txt"
   crash.write_text("---- Minecraft Crash Report ----\n"+
     "Description: Initializing game\n"+
     "java.lang.IllegalStateException: unknown original owner\n"+
     "Caused by: java.lang.NullPointerException\n",encoding="utf-8")
   stdout=base/"gradle.out"
   stdout.write_text("R751_CHEST_GUI_TEMP_GATE_PASS\n"+
      "BUILD FAILED\n",encoding="utf-8")
   manifest=summarize("r780",game,stdout,base/"collected")
   self.assertEqual(len(manifest["files"]),2)
   self.assertTrue(any("NullPointerException" in
      x["excerpt"] for x in manifest["exception_excerpts"]))
   self.assertFalse(manifest["acceptance_verified"])
   self.assertFalse(manifest["original_commercial_parity_verified"])
   self.assertIn("R751_CHEST_GUI_TEMP_GATE_PASS",manifest["runtime_markers"])
   for entry in manifest["files"]:
    data=(base/"collected"/entry["name"]).read_bytes()
    self.assertEqual(hashlib.sha256(data).hexdigest(),entry["sha256"])
 def test_disallows_wrong_profile_and_regular_game_dir(self):
  with tempfile.TemporaryDirectory() as root:
   base=Path(root)
   (base/"My Minecraft Saves").mkdir()
   with self.assertRaises(ValueError):
    summarize("r780",base/"My Minecraft Saves",
              base/"log",base/"out")
   with self.assertRaises(ValueError):
    summarize("r733",base/PROFILE_DIRS["r780"],
              base/"log",base/"out")
 def test_r861_item_ci_source_is_strictly_isolated(self):
  with tempfile.TemporaryDirectory() as root:
   base=Path(root)
   game=base/PROFILE_DIRS["r861"]
   (game/"logs").mkdir(parents=True)
   (game/"logs"/"latest.log").write_text(
     "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED\n"+
     "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS\n",
     encoding="utf-8")
   manifest=summarize("r861",game,base/"absent.log",base/"results")
   self.assertEqual(len(manifest["files"]),1)
   self.assertFalse(manifest["acceptance_verified"])
   self.assertFalse(manifest["original_commercial_parity_verified"])
   self.assertIn("R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS",
                 manifest["runtime_markers"])
 def test_r1050_hang_stack_is_bounded_hashed_and_ci_scoped(self):
  with tempfile.TemporaryDirectory() as root:
   base=Path(root)
   game=base/PROFILE_DIRS["r1027"]
   game.mkdir()
   stdout=base/"r1050.log"
   stdout.write_text("R1043_REAL_MINECRAFT_189_NETWORK_CLOSE_REQUESTED\\n",
                     encoding="utf-8")
   stack=base/"r1050-world-unload-jvm-thread-dump.txt"
   stack.write_text("R1050_WORLD_UNLOAD_DIAGNOSTIC status=captured\\n"+
                    "\"Client thread\" RUNNABLE\\n" +
                    " at net.minecraft.client.Minecraft.loadWorld\\n",
                    encoding="utf-8")
   out=base/"evidence"
   manifest=summarize("r1027",game,stdout,out,stack)
   record=next(x for x in manifest["files"] if x["name"]==stack.name)
   copied=(out/stack.name).read_bytes()
   self.assertEqual(hashlib.sha256(copied).hexdigest(),
                    record["sha256"])
   self.assertEqual(copied,stack.read_bytes())
   self.assertFalse(manifest["acceptance_verified"])
   outside=base/"outside"
   outside.mkdir()
   with self.assertRaises(ValueError):
    summarize("r1027",game,stdout,out,outside/stack.name)
   with self.assertRaises(ValueError):
    summarize("r780",base/PROFILE_DIRS["r780"],stdout,out,stack)

 def test_missing_game_files_does_not_invent_success(self):
  with tempfile.TemporaryDirectory() as root:
   base=Path(root)
   game=base/PROFILE_DIRS["r738"]
   game.mkdir()
   m=summarize("r738",game,base/"absent.log",base/"results")
   self.assertEqual(m["files"],[])
   self.assertFalse(m["acceptance_verified"])
 def test_traversal_symlink_not_read(self):
  with tempfile.TemporaryDirectory() as root:
   base=Path(root)
   game=base/PROFILE_DIRS["r733"]
   (game/"crash-reports").mkdir(parents=True)
   secret=base/"secret.txt"
   secret.write_text("NEVER_COPY_SECRET",encoding="utf-8")
   try:(game/"crash-reports"/"external.txt").symlink_to(secret)
   except OSError:return
   out=base/"results"
   m=summarize("r733",game,base/"absent.log",out)
   self.assertEqual(m["files"],[])
   self.assertNotIn("NEVER_COPY_SECRET",
     (out/"manifest.json").read_text(encoding="utf-8"))
if __name__=="__main__":
 unittest.main()
