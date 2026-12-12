#!/usr/bin/env python3
"""R765 source integrity for independently consented Forge Chest ESP GUI.

The real original SlinkyWinky JNI/module/UI mapping and visual parity
are NOT authenticated by a source audit. Real C++ JNI tests are separate.
"""
import json
from pathlib import Path
import re

FILES={
 "gate":"java/dev/slinkywinky/R751ChestEspGuiLease.java",
 "screen":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR752ChestEspGuiScreen.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "r758":"tests/java/dev/slinkywinky/R758ChestEspGuiLeaseSmoke.java",
 "r760":"tests/java/dev/slinkywinky/R760ChestEspGuiLifetimeStressSmoke.java",
 "native":"tests/java/dev/slinkywinky/EspNativeReadOnlyPreviewSmoke.java",
 "jni_runner":"tests/run_r301_esp_native_jni.cmake",
 "cmake":"CMakeLists.txt",
 "workflow":".github/workflows/r765-chest-esp-gui.yml",
}
REQUIRED={
 "gate":(
  "public static final int MAX_FRAMES=64",
  "sourceScreen!=currentScreen",
  "!separatelyConsented || !genuineButton",
  "worldToken==wt && playerToken==pt",
  "generation==g && tick>=lastTick",
  "boolean finitePlan,boolean submittedToGl",
  "if(frames==MAX_FRAMES)",
  "completed=true;",
  "public void abort()",
 ),
 "screen":(
  "extends GuiScreen",
  "void actionPerformed(GuiButton button)",
  "button!=confirm || button.id!=752",
  "game.currentScreen!=this",
  "game.theWorld!=world || game.thePlayer!=player",
  "observer.r751ChestGuiClick(this,world,player,",
  "game.displayGuiScreen(null)",
 ),
 "preview":(
  'Boolean.getBoolean("slinkywinky.r751ChestEspGuiTrial")',
  '"1".equals(System.getenv("SLINKYWINKY_R751_CHEST_GUI"))',
  "!R303_CHEST_LOCAL_WORLD_TEST || !R303_CHEST_RENDER",
  "new R751ChestEspGuiLease()",
  "Keyboard.KEY_F4",
  "new ForgeR752ChestEspGuiScreen(",
  "void r751ChestGuiClick(ForgeR752ChestEspGuiScreen screen,",
  "r751ChestGate.arm(screen,mc.currentScreen,",
  "r751ChestGate.begin(mc.theWorld,mc.thePlayer,",
  "r301EspNative.chestPlan(",
  "ForgeChestEspDebugRenderer.draw(plan);",
  "r751ChestGate.finish(mc.theWorld,mc.thePlayer,",
  "R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK",
  "R754_REAL_FORGE_NATIVE_CHEST_GUI_64_FRAMES_PASS",
  "stop(); // native world observer retired at frame cap",
  "originalGui=UNVERIFIED",
 ),
 "r758":(
  "pass();",
  "denyTransition(kind);",
  "missingFinishMustClose();",
  "foreignThreadCannotRender();",
  "R758_JAVA8_CHEST_ESP_GUI_NATIVE_GL_LEASE_PASS",
 ),
 "r760":(
  "for(int i=0;i<4096;i++)one(i);",
  "final boolean interrupt=(index&1)==1;",
  "completed=2048 interrupted=2048",
  "R760_JAVA8_CHEST_ESP_GUI_4096_SESSION_STRESS_PASS",
 ),
 "native":(
  "new EspNativeReadOnlyPreview()",
  "new R751ChestEspGuiLease()",
  "for(int frame=0;frame<64;frame++)",
  "EspNativeReadOnlyPreview.ChestPlan nativePlan=\n                nativePreview.chestPlan(result,0.25,1.0,2.0);",
  "guiLease.finish(f.world,f.player,",
  "R762_REAL_CPP_JNI_CHEST_GUI_64_PLAN_GATE_PASS",
  "glSubmission=NOT_EXECUTED",
 ),
 "jni_runner":(
  "R751ChestEspGuiLease.java",
  "EspNativeReadOnlyPreviewSmoke.java",
  'NOT OUT MATCHES "R762_REAL_CPP_JNI_CHEST_GUI_64_PLAN_GATE_PASS"',
 ),
 "cmake":(
  "R751ChestEspGuiLease.java",
  "R758ChestEspGuiLeaseSmoke.java",
  "R760ChestEspGuiLifetimeStressSmoke.java",
  "add_test(NAME r758_java8_chest_esp_gui_native_gl_lease",
  "add_test(NAME r760_java8_chest_esp_gui_lifetime_stress",
 ),
 "workflow":(
  "python3 tools/audit_r765_chest_esp_gui_source.py",
  "python3 -m unittest discover -s tests -p test_r765_chest_esp_gui_source.py -v",
  "R760ChestEspGuiLifetimeStressSmoke",
  "R758ChestEspGuiLeaseSmoke",
  "cmake --build build-r765 --target slinkywinky_jni --parallel 2",
  "r301_java8_real_native_three_esp_controllers",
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
    errors.append(key+" missing source contract "+needle)
 for key in ("gate","screen","preview","r758","r760","native"):
  source=contents.get(key,"")
  for forbidden in (
      "originalGui=VERIFIED", "originalEvent0=VERIFIED",
      "originalCommercialRenderer=PASS","all66Reconstructed=true"):
   if forbidden in source:
    errors.append(key+" falsely claimed original parity "+forbidden)
 render=contents.get("preview","").split(
       "@SubscribeEvent public void onR303ChestWorldRender(",1)
 if len(render)!=2:
  errors.append("real Forge RenderWorldLastEvent handler missing")
 else:
  section=render[1]
  calls=[
    "r751ChestGate.begin(mc.theWorld,mc.thePlayer,",
    "r301EspNative.chestPlan(",
    "ForgeChestEspDebugRenderer.draw(plan);",
    "r751ChestGate.finish(mc.theWorld,mc.thePlayer,",
    "stop(); // native world observer retired at frame cap",
  ]
  indices=[section.find(x) for x in calls]
  if any(k<0 for k in indices) or indices!=sorted(indices):
   errors.append("real native R297 field/GL draw not source-ordered")
 # R765.1: consent must remain at all three independent source
 # boundaries (R766 CI fixture, R751 manual GUI, R790 CI-world
 # authorization and actual GuiButton callback). Changing even one
 # must be refused; this is a source contract, not gameplay proof.
 if contents.get("preview","").count(
     '"1".equals(System.getenv("SLINKYWINKY_R751_CHEST_GUI"))')!=4:
  errors.append("R751 all four independent native Chest GUI consent checks required")
 if contents.get("preview","").count(
     "void r751ChestGuiClick(ForgeR752ChestEspGuiScreen screen,")!=1:
  errors.append("Chest GUI action must have unique Forge source callback")
 if contents.get("screen","").count(
     "observer.r751ChestGuiClick(this,world,player,")!=1:
  errors.append("Chest GUI must arm only through actual GUI actionPerformed")
 for name in (
     "r758_java8_chest_esp_gui_native_gl_lease",
     "r760_java8_chest_esp_gui_lifetime_stress",
 ):
  if contents.get("cmake","").count("add_test(NAME "+name)!=1:
   errors.append("missing/duplicate executable Java8 CTest "+name)
 for key in ("r758","r760"):
  src=contents.get(key,"")
  main=re.search(r"public static void main\(String\[\] args\)[^{]*\{(.*)\}\s*\}\s*$",src,re.S)
  if not main:
   errors.append(key+" executable main absent")
  else:
   for call in (("pass();","missingFinishMustClose();","foreignThreadCannotRender();")
        if key=="r758" else ("for(int i=0;i<4096;i++)one(i);",)):
    if call not in main.group(1):
     errors.append(key+" source test not actually executed "+call)
 return {
  "schema":1,"status":"PASS" if not errors else "FAIL",
  "errors":errors,"real_cpp_jni_ctest_wired":True,
  "real_forge_gui_build_wired":True,
  "manual_f4_click_verified":False,
  "original_gui_parity_verified":False,
  "all_66_reconstructed":False,
 }
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
