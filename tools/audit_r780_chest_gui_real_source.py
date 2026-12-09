#!/usr/bin/env python3
"""R780 source integrity for real isolated singleplayer Chest JNI/GL.

This audit checks genuine server fixture, X11 input and source receipts.
An actual Minecraft run is separately required. Automated OS input is
not proof of physical input or commercial SlinkyWinky visual parity.
"""
import json
from pathlib import Path
import re
FILES={
 "fixture":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR766ChestGuiCiFixture.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "gradle":"experimental/forge189/build.gradle",
 "driver":"tools/run_r766_chest_x11_input.sh",
 "workflow":".github/workflows/r780-real-forge-chest-x11.yml",
 "screen":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR752ChestEspGuiScreen.java",
 "gate":"java/dev/slinkywinky/R751ChestEspGuiLease.java",
}
REQUIRED={
 "fixture":(
  'Boolean.getBoolean(PROPERTY)',
  '"true".equals(System.getenv("GITHUB_ACTIONS"))',
  '"1".equals(System.getenv("SLINKYWINKY_R751_CHEST_GUI"))',
  '"R303Offline".equals(game.getSession().getUsername())',
  "game.isCallingFromMinecraftThread()",
  "server.addScheduledTask(new Runnable()",
  "server.worldServerForDimension(0)",
  "dimension.setBlockState(",
  "Blocks.chest.getDefaultState(),3",
  "placementConfirmed=true",
  "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_STAGED",
  "R766_REAL_CHEST_GUI_CI_FIXTURE_ABORT",
 ),
 "preview":(
  '"slinkywinky.r766ChestEspGuiX11Ci"',
  'new ForgeR766ChestGuiCiFixture(Minecraft.getMinecraft())',
  'r766PositiveNativeRows=true;',
  "R790R300CiWorldAdmission.check(",
  "R790_EXACT_R300_CHEST_CI_ADMISSION",
  "R801_CHEST_CI_LOST_FOCUS_PAUSE_DISABLED ciOnly=1",
  "R895_REAL_MINECRAFT_CHEST_X11_INPUT_DIAGNOSTIC",
  'nativeReceipt.chestRows>0 && !r766PositiveNativeRows',
  "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY",
  "plan.draws==null || plan.draws.isEmpty()",
  "r751ChestGate.begin(mc.theWorld,mc.thePlayer,",
  "r301EspNative.chestPlan(",
  "ForgeChestEspDebugRenderer.drawVerified(plan)",
  "r784VerifiedRows!=plan.draws.size()",
  "glError=0 verifiedGlRows=",
  "ForgeChestEspDebugRenderer.draw(plan);",
  "r751ChestGate.finish(mc.theWorld,mc.thePlayer,",
  "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS",
  "nativeController=R297 openGlSubmitted=1",
  "automatedX11Input=1 physicalClickVerified=0",
  "fixtureWorldWrite=1 chestModuleWorldWrites=0",
  "originalCommercialGui=UNVERIFIED",
  "R768_REAL_CHEST_GUI_JNI_GL_CI_ABORT",
 ),
 "gradle":(
  "if (project.hasProperty('r766ChestEspGuiX11Ci')) {",
  "System.getenv('GITHUB_ACTIONS') != 'true'",
  "System.getenv('SLINKYWINKY_R751_CHEST_GUI') != '1'",
  "project.hasProperty('r733NoHurtCamGuiCi')",
  "project.hasProperty('r738NoHurtCamOsInputCi')",
  "project.hasProperty('r381NoHurtCamCi')",
  "project.hasProperty('r386AntiDebuffCi')",
  "project.hasProperty('r391NativeAntiDebuffCi')",
  "'slinkywinky-r303-independent-forge-R766CI'",
  "if (trialRoot.exists())",
  "new File(nativeDir,'libslinkywinky_jni.so').isFile()",
  "'-Dslinkywinky.r300EspReadOnlyProbe=true'",
  "'-Dslinkywinky.r301NativeEspReadOnlyProbe=true'",
  "'-Dslinkywinky.r303ChestRenderProbe=true'",
  "'-Dslinkywinky.r303ChestLocalWorldTest=true'",
  "'-Dslinkywinky.r751ChestEspGuiTrial=true'",
  "'-Dslinkywinky.r766ChestEspGuiX11Ci=true'",
  "'-Djava.library.path='+nativeDir.absolutePath",
  "'R303Offline'",
 ),
 "driver":(
  '-Pr766ChestEspGuiX11Ci runClient --stacktrace',
  'await_marker "R790_EXACT_R300_CHEST_CI_ADMISSION status=PASS"',
  'await_marker "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_STAGED"',
  'await_marker "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY"',
  "R801_REAL_CHEST_X11_FOCUSED_BEFORE_NATIVE_ROWS",
  "R895_REAL_CHEST_X11_FOCUS_GRAB_REQUESTED",
  "xdotool click --clearmodifiers 3",
  "xdotool search --onlyvisible --name '[Mm]inecraft'",
  'xdotool windowfocus --sync "$window"',
  "xdotool keydown --clearmodifiers F4",
  "xdotool keyup --clearmodifiers F4",
  'await_marker "R752_REAL_MINECRAFT_CHEST_GUI_OPENED"',
  'xdotool mousemove --window "$window"',
  "xdotool click --clearmodifiers 1",
  'await_marker "R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK"',
  'await_marker "R754_REAL_FORGE_NATIVE_CHEST_GUI_64_FRAMES_PASS"',
  'await_marker "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS"',
  "R780_REAL_FORGE_CHEST_GUI_FAIL",
  "latestRows=(\\d+)",
  "int(positive.group(1))<1",
  "openGlSubmitted=1",
  "glError=0 verifiedGlRows=",
  "int(verified.group(1))!=int(positive.group(1))",
  "physicalClickVerified=0",
  "originalCommercialGui=UNVERIFIED",
 ),
 "workflow":(
  "name: R780 real Minecraft Chest ESP F4 X11 nonempty native GL acceptance",
  "java-version: '8'",
  "gradle-version: '2.14.1'",
  "cmake --build build-r766 --target slinkywinky_jni --parallel 2",
  "sudo apt-get install -y xvfb x11-xserver-utils xdotool",
  "bash tools/run_r766_chest_x11_input.sh",
  "python3 tools/audit_r780_chest_gui_real_source.py",
  "python3 -m unittest discover -s tests -p test_r780_chest_gui_real_source.py -v",
 ),
 "screen":(
  "extends GuiScreen",
  "void actionPerformed(GuiButton button)",
  "observer.r751ChestGuiClick(this,world,player,",
 ),
 "gate":(
  "MAX_FRAMES=64",
  "boolean finitePlan,boolean submittedToGl",
  "if(frames==MAX_FRAMES)",
 ),
}
def load(root):
 root=Path(root)
 return {k:(root/p).read_text(encoding="utf-8") for k,p in FILES.items()}

def audit(contents):
 errors=[]
 for key,reqs in REQUIRED.items():
  source=contents.get(key,"")
  for needle in reqs:
   if needle not in source:
    errors.append(key+" missing exact source "+needle)
 for key in ("fixture","preview","driver","workflow","gradle"):
  source=contents.get(key,"")
  for forbidden in ("physicalClickVerified=1","originalCommercialGui=VERIFIED",
                     "originalClient=VERIFIED","fullOriginalParity=PASS"):
   if forbidden in source:
    errors.append(key+" promoted unverifiable source "+forbidden)
 profile=contents.get("gradle","").split(
     "if (project.hasProperty('r766ChestEspGuiX11Ci')) {")
 if len(profile)!=2:
  errors.append("R766 CI Gradle source profile is not unique")
 else:
  section=profile[1].split("\n}\n",1)[0]
  # R885: the R861 Item ESP profile uses the same legitimate JNI
  # filename. A *global* required-string search is not sufficient:
  # audit each R766 source boundary within its own Gradle block.
  for entry in REQUIRED["gradle"][1:]:
   if entry not in section:
    errors.append("R766 CI Gradle source profile lost exact boundary "+entry)
  for gate in (
   "System.getenv('GITHUB_ACTIONS') != 'true'",
   "System.getenv('SLINKYWINKY_R751_CHEST_GUI') != '1'",
   "project.hasProperty('r733NoHurtCamGuiCi')",
   "project.hasProperty('r738NoHurtCamOsInputCi')",
   "project.hasProperty('r391NativeAntiDebuffCi')",
  ):
   if gate not in section:
    errors.append("R766 CI source profile lost gate "+gate)
 preview=contents.get("preview","")
 method=preview.split("@SubscribeEvent public void onR303ChestWorldRender(",1)
 if len(method)!=2:
  errors.append("R766 missing actual Forge world draw callback")
 else:
  src=method[1]
  calls=[
   "plan.draws==null || plan.draws.isEmpty()",
   "ForgeChestEspDebugRenderer.draw(plan);",
   "r751ChestGate.finish(mc.theWorld,mc.thePlayer,",
   "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS",
  ]
  pos=[src.find(q) for q in calls]
  if any(k<0 for k in pos) or pos!=sorted(pos):
   errors.append("nonempty/native GL/finite receipt not source-ordered")
 driver=contents.get("driver","")
 actions=[
  'await_marker "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY"',
  "xdotool keydown --clearmodifiers F4",
  "xdotool keyup --clearmodifiers F4",
  'await_marker "R752_REAL_MINECRAFT_CHEST_GUI_OPENED"',
  "xdotool click --clearmodifiers 1",
  'await_marker "R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK"',
  'await_marker "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS"',
 ]
 loc=[driver.find(q) for q in actions]
 if any(k<0 for k in loc) or loc!=sorted(loc):
  errors.append("client native-positive source and actual X11 GUI order missing")
 if driver.count("xdotool click --clearmodifiers 1")!=1:
  errors.append("R766 actual X11 driver must press button exactly once")
 if "int(positive.group(1))<1" not in driver:
  errors.append("R766 acceptance must reject zero native rows")
 return {"schema":1,"status":"PASS" if not errors else "FAIL",
         "errors":errors,"actual_minecraft_ci_pending":True,
         "ci_fixture_world_mutation_explicit":True,
         "os_input_automated_not_human":True,
         "original_commercial_gui_verified":False,
         "full_66_module_fidelity_verified":False}
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
