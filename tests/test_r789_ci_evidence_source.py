"""R789 contract: failing Minecraft must preserve actual crash evidence.

The audit checks real Actions always() semantics and bounded artifact
collection. The diagnostic collector never turns a crash into PASS.
"""
import unittest
from pathlib import Path
ROOT=Path(__file__).resolve().parents[1]
FILES={
 "r733":ROOT/".github/workflows/r733-real-forge-no-hurt-cam-gui.yml",
 "r738":ROOT/".github/workflows/r750-real-forge-x11-gui.yml",
 "r780":ROOT/".github/workflows/r780-real-forge-chest-x11.yml",
 "collector":ROOT/"tools/collect_r785_minecraft_forensics.py",
 "driver":ROOT/"tools/run_r766_chest_x11_input.sh",
 "renderer":ROOT/"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeChestEspDebugRenderer.java",
 "preview":ROOT/"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
}
DIRS={
 "r733":"slinkywinky-r717-independent-forge-R733CI",
 "r738":"slinkywinky-r717-independent-forge-R738CI",
 "r780":"slinkywinky-r303-independent-forge-R766CI",
}
LOGS={
 "r733":"r733-real-forge-gui.log",
 "r738":"r738-real-minecraft-x11.log",
 "r780":"r766-real-minecraft-chest-gui.log",
}
def audit(sources):
 errors=[]
 for name in ("r733","r738","r780"):
  s=sources.get(name,"")
  requirements=[
   "R785 collect exact Minecraft crash report and gameplay logs",
   "R785 bounded crash evidence for exact commit",
   "--profile "+name,
   DIRS[name],
   LOGS[name],
   "python3 tools/collect_r785_minecraft_forensics.py",
   "uses: actions/upload-artifact@v4",
   "if-no-files-found: warn",
   "retention-days: 7",
  ]
  for needle in requirements:
   if needle not in s:errors.append(name+" missing "+needle)
  if s.count("if: always()")<2:
   errors.append(name+" missing both always() forensic/report guards")
  if s.find("R785 collect exact Minecraft crash report")>s.find(
      "Upload R785 bounded crash evidence"):
   errors.append(name+" missing in-order failure collection")
 collector=sources.get("collector","")
 for needle in (
  "PROFILE_DIRS={","MAX_SINGLE=6*1024*1024",
  "if game_dir.name!=PROFILE_DIRS[profile]:",
  "if not path.is_file()",
  "hashlib.sha256(dest.read_bytes()).hexdigest()",
  '"acceptance_verified":False',
  '"original_commercial_parity_verified":False',
  "forensic_only",
  "exception_excerpts",
 ):
  if needle not in collector:errors.append("collector missing "+needle)
 driver=sources.get("driver","")
 for needle in (
  "int(positive.group(1))<1",
  'glError=0 verifiedGlRows=',
  "int(verified.group(1))!=int(positive.group(1))",
  "originalCommercialGui=UNVERIFIED",
 ):
  if needle not in driver:errors.append("R780 driver missing "+needle)
 render=sources.get("renderer","")
 if render.count("GL11.glGetError()")!=2:
  errors.append("GL verification requires both pre-draw and post-draw checks")
 for needle in (
   "int drawVerified(",
   "GL11.glGetError()",
   "draw(plan);",
   "return plan.draws.size();",
 ):
  if needle not in render:errors.append("GL verification missing "+needle)
 preview=sources.get("preview","")
 for needle in (
   "R781_CHEST_CI_FORGE_INIT_PRE_FIXTURE",
   "R781_CHEST_CI_FORGE_INIT_PRE_R751_GUI",
   "R781_CHEST_CI_FORGE_INIT_PRE_R300_SOURCE",
   "R781_CHEST_CI_FORGE_R300_SOURCE_GATE_PASS",
   "R781_CHEST_CI_FORGE_INITIALIZATION_FINISHED",
   "ForgeChestEspDebugRenderer.drawVerified(plan)",
   "glError=0 verifiedGlRows=",
 ):
  if needle not in preview:errors.append("Forge runtime missing "+needle)
 if "originalCommercialGui=VERIFIED" in preview:
  errors.append("commercial GUI parity incorrectly asserted")
 return errors

class CrashAndGlEvidence(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.sources={k:p.read_text(encoding="utf-8") for k,p in FILES.items()}
 def test_exact_head_evidence_contract(self):
  self.assertEqual(audit(self.sources),[])
 def deny(self,key,old,new):
  src=self.sources.copy()
  self.assertIn(old,src[key])
  src[key]=src[key].replace(old,new,1)
  self.assertTrue(audit(src),(key,old,new))
 def test_r733_failure_always_upload(self):
  self.deny("r733","if: always()","if: success()")
 def test_r738_failure_always_upload(self):
  self.deny("r738","if: always()","if: success()")
 def test_r780_failure_always_upload(self):
  self.deny("r780","if: always()","if: success()")
 def test_real_gl_error_witness(self):
  self.deny("renderer","GL11.glGetError()",
            "GL11.GL_NO_ERROR")
 def test_real_forge_client_init_stage(self):
  self.deny("preview","R781_CHEST_CI_FORGE_INITIALIZATION_FINISHED",
            "R781_CHEST_CI_FAKE_INITIALIZATION_FINISHED")
 def test_crash_evidence_cannot_be_promoted_to_success(self):
  self.deny("collector",'"acceptance_verified":False',
            '"acceptance_verified":True')
 def test_actual_native_positive_rows_match_gl(self):
  self.deny("driver",
            "int(verified.group(1))!=int(positive.group(1))",
            "int(verified.group(1))<0")
 def test_original_client_parity_never_approved(self):
  self.deny("driver","originalCommercialGui=UNVERIFIED",
            "originalCommercialGui=VERIFIED")
if __name__=="__main__":
 unittest.main()
