#!/usr/bin/env python3
"""R875 source contract for first-party Item ESP in genuine Forge 1.8.9.

Does not claim commercial SlinkyWinky event-18/render/GUI parity.
The distinct exact-head real-client C++ JNI/GL workflow must pass too.
"""
from pathlib import Path
import json

FILES={
 "fixture":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR861RealItemEspFixture.java",
 "itemgate":"java/dev/slinkywinky/R880R300ItemCiAdmission.java",
 "itemsmoke":"tests/java/dev/slinkywinky/R884R300ItemCiAdmissionSmoke.java",
 "cmake":"CMakeLists.txt",
 "renderer":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeEntityEspDebugRenderer.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "gradle":"experimental/forge189/build.gradle",
 "driver":"tools/run_r861_real_item_esp.sh",
 "workflow":".github/workflows/r875-real-item-esp-jni-gl.yml",
 "collector":"tools/collect_r785_minecraft_forensics.py",
}
REQUIRED={
 "itemgate":(
  'public static final String NAME="slinkywinky-r304-independent-forge-R861CI"',
  'public static final String USER="R304Offline"',
  'if(!githubActions || !separatelyConsented || !r861Selected)',
  'if(!sprintObservation || !r300Sampler || !r301Native ||',
  'if(overlappingProfile)',
  'getCanonicalFile()',
  'tmp.equals(game.getParentFile())',
  '!game.isDirectory()',
 ),
 "itemsmoke":(
  'R884_EXACT_R861_ITEM_WORLD_CI_ADMISSION_PASS',
  'must(refused==16,',
 ),
 "cmake":(
  'R880R300ItemCiAdmission.java',
  'R884R300ItemCiAdmissionSmoke.java',
  'add_test(NAME r884_java8_exact_item_ci_world_admission',
 ),
 "fixture":(
  '"slinkywinky.r861RealItemEspCi"',
  '"true".equals(System.getenv("GITHUB_ACTIONS"))',
  '"1".equals(System.getenv("SLINKYWINKY_R861_ITEM_CI"))',
  '"R304Offline".equals(client.getSession().getUsername())',
  '"slinkywinky-r304-independent-forge-R861CI".equals(game.getName())',
  'temp.equals(game.getParentFile())',
  "server.addScheduledTask(new Runnable()",
  "server.worldServerForDimension(0)",
  "new ItemStack(Items.diamond,3)",
  "world.spawnEntityInWorld(drop)",
  "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED",
  "R861_REAL_ITEM_SOURCE_ABORT",
 ),
 "renderer":(
  "int drawVerifiedItems(",
  "plan.items.size()>100",
  "if(positive<1 || positive>100)",
  "GL11.glGetError()",
  "draw(plan,false);",
  "return positive;",
 ),
 "preview":(
  'Boolean.getBoolean("slinkywinky.r861RealItemEspCi")',
  '"true".equals(System.getenv("GITHUB_ACTIONS"))',
  '"1".equals(System.getenv("SLINKYWINKY_R861_ITEM_CI"))',
  "new ForgeR861RealItemEspFixture(Minecraft.getMinecraft())",
  "R861_REAL_ITEM_CI_SOURCE_GATE_PASS",
  "R880R300ItemCiAdmission.check(",
  "R880_EXACT_R300_ITEM_CI_ADMISSION",
  "nativeReceipt.itemRows>0 &&",
  "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY",
  "r301EspNative.entityPlan(",
  "ForgeEntityEspDebugRenderer.drawVerifiedItems(",
  "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS",
  "maxQuantity!=3",
  "if(r861NonemptyGlFrames==64)",
  "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS",
  "R862_REAL_ITEM_ESP_GL_ABORT",
  "mc.shutdown();",
  "originalCommercialRenderer=UNVERIFIED",
 ),
 "gradle":(
  "if (project.hasProperty('r861RealItemEspCi')) {",
  "System.getenv('GITHUB_ACTIONS') != 'true'",
  "System.getenv('SLINKYWINKY_R861_ITEM_CI') != '1'",
  "project.hasProperty('r766ChestEspGuiX11Ci')",
  "'slinkywinky-r304-independent-forge-R861CI'",
  "if (trialRoot.exists())",
  "new File(nativeDir,'libslinkywinky_jni.so').isFile()",
  "'-Dslinkywinky.r300EspReadOnlyProbe=true'",
  "'-Dslinkywinky.r301NativeEspReadOnlyProbe=true'",
  "'-Dslinkywinky.r303ChestRenderProbe=true'",
  "'-Dslinkywinky.r304EntityRenderProbe=true'",
  "'-Dslinkywinky.r304EntityLocalWorldTest=true'",
  "'-Dslinkywinky.r861RealItemEspCi=true'",
  "'R304Offline'",
 ),
 "driver":(
  "-Pr861RealItemEspCi runClient --stacktrace",
  'await_marker "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS"',
  'await_marker "R304_LOCAL_WORLD_REQUESTED"',
  'await_marker "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED"',
  'await_marker "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY"',
  'await_marker "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS"',
  'await_marker "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS"',
  'native=re.search(r"R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY nativeRows=(\\d+) rawDrops=(\\d+)"',
  'render=re.search(r"R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS frames=64 latestItemRows=(\\d+)"',
  "originalCommercialRenderer=UNVERIFIED",
 ),
 "workflow":(
  "java-version: '8'",
  "gradle-version: '2.14.1'",
  "cmake --build build-r861 --target slinkywinky_jni --parallel 2",
  "xvfb-run -a",
  "bash tools/run_r861_real_item_esp.sh",
  "python3 tools/audit_r875_real_item_esp_source.py",
  "python3 -m unittest discover -s tests -p test_r875_real_item_esp_source.py -v",
  "python3 -m unittest discover -s tests -p test_r872_item_ci_receipts_exec.py -v",
  "dev.slinkywinky.R884R300ItemCiAdmissionSmoke",
  "--profile r861",
  "uses: actions/upload-artifact@v4",
 ),
 "collector":(
  '"r861":"slinkywinky-r304-independent-forge-R861CI"',
  '"r861":"R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS"',
  '"acceptance_verified":False',
 ),
}
def load(root):
 root=Path(root)
 return {k:(root/p).read_text(encoding="utf-8") for k,p in FILES.items()}

def audit(contents):
 issues=[]
 for key,reqs in REQUIRED.items():
  s=contents.get(key,"")
  for needle in reqs:
   if needle not in s:issues.append(key+" missing source "+needle)
 for key in ("fixture","itemgate","renderer","preview","driver"):
  s=contents.get(key,"")
  for forbidden in ("originalCommercialRenderer=VERIFIED",
                    "originalEvent18=VERIFIED",
                    "all66Reconstructed=true"):
   if forbidden in s:issues.append(key+" false parity "+forbidden)
 render=contents.get("preview","").split(
  "@SubscribeEvent public void onR303ChestWorldRender(",1)
 if len(render)!=2:
  issues.append("R861 no actual Forge RenderWorldLastEvent callback")
 else:
  section=render[1]
  signals=[
   "r301EspNative.entityPlan(",
   "ForgeEntityEspDebugRenderer.drawVerifiedItems(",
   "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS",
   "if(r861NonemptyGlFrames==64)",
   "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS",
  ]
  positions=[section.find(x) for x in signals]
  if any(k<0 for k in positions) or positions!=sorted(positions):
   issues.append("real native Item ESP -> GL -> finite source receipt missing")
 renderer=contents.get("renderer","")
 item_section=renderer.split("public static int drawVerifiedItems(",1)
 if len(item_section)!=2 or item_section[1].split("public static int drawVerifiedPlayers(",1)[0].count("GL11.glGetError()")!=2:
  issues.append("R862 GL error must be checked before AND after draw")
 profile=contents.get("gradle","").split(
  "if (project.hasProperty('r861RealItemEspCi')) {")
 if len(profile)!=2:
  issues.append("R861 exact Gradle profile not unique")
 else:
  scoped=profile[1].split("\n}\n",1)[0]
  for required in ("GITHUB_ACTIONS","SLINKYWINKY_R861_ITEM_CI",
     "r766ChestEspGuiX11Ci","r733NoHurtCamGuiCi",
     "libslinkywinky_jni.so"):
   if required not in scoped:
    issues.append("R861 Gradle profile lost "+required)
 # Independently pin the exactly scoped R861 native-profile admission
 # before any legacy R300 fallback. Duplicate symbols in other profiles
 # are not sufficient proof of the R861 gate.
 preview=contents.get("preview","")
 prefix=preview.split("if(R300_ESP_READONLY) {",1)
 if len(prefix)!=2:
  issues.append("R880 missing R300 source admission branch")
 else:
  section=prefix[1].split('if(R237_CLUTCH_READONLY)',1)[0]
  r880=section.find("if(R861_REAL_ITEM_CI) {")
  r790=section.find("} else if(R766_CHEST_GUI_X11_CI)")
  legacy=section.find("} else if(!SPRINT_OBSERVATION||R212_ACTION_TEST")
  if min(r880,r790,legacy)<0 or not r880<r790<legacy:
   issues.append("R880 must run before Chest and legacy R300 guards")
 driver=contents.get("driver","")
 signals=[
  'await_marker "R880_EXACT_R300_ITEM_CI_ADMISSION status=PASS"',
  'await_marker "R304_LOCAL_WORLD_REQUESTED"',
  'await_marker "R861_REAL_INTEGRATED_SERVER_ITEM_FIXTURE_SPAWNED"',
  'await_marker "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY"',
  'await_marker "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS"',
  'await_marker "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS"',
 ]
 loc=[driver.find(x) for x in signals]
 if any(k<0 for k in loc) or loc!=sorted(loc):
  issues.append("R861 server fixture/native item/GL 64 frame source order")
 if "int(native.group(1))<1" not in driver or "int(render.group(1))<1" not in driver:
  issues.append("R861 driver must reject zero JNI/GL Item counts")
 return {
  "schema":1,"status":"PASS" if not issues else "FAIL",
  "errors":issues,
  "first_party_cpp_item_esp_required":True,
  "actual_singleplayer_gl_ci_required":True,
  "original_66_module_fidelity_verified":False,
  "commercial_renderer_pixel_parity_verified":False,
 }
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
