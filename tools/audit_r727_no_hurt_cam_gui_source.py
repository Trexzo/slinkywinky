#!/usr/bin/env python3
"""R727 verify genuine Forge GUI/RenderTick source and bounded field lease.

Source-only verification cannot confirm a live user's original game.
The actual Forge 1.8.9 JAR build separately compiles the new subscriber.
"""
import json
from pathlib import Path
import re

FILES={
 "trial":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiTrial.java",
 "screen":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiScreen.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "gate":"java/dev/slinkywinky/R717NoHurtCamGuiAdmission.java",
 "r720":"tests/java/dev/slinkywinky/R720NoHurtCamGuiAdmissionSmoke.java",
 "r721":"tests/java/dev/slinkywinky/R721NoHurtCamGuiFieldTransactionSmoke.java",
 "lease":"java/dev/slinkywinky/NoHurtCamRenderLease.java",
 "port":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeNoHurtCamFieldPort.java",
 "workflow":".github/workflows/r727-no-hurt-cam-gui.yml",
 "cmake":"CMakeLists.txt",
}
REQUIRED={
 "trial":(
  'Boolean.getBoolean(PROPERTY)',
  '"R717Offline".equals(client.getSession().getUsername())',
  '"1".equals(System.getenv(ENV))',
  'home.getName().matches(',
  "ClientRegistry.registerKeyBinding(key)",
  "Keyboard.KEY_F6",
  "new ForgeR717NoHurtCamGuiScreen(",
  "void armFromRealGui(",
  "gate.arm(menu,mc.currentScreen,world,player,input,generation,",
  "public void onRenderTick(TickEvent.RenderTickEvent event)",
  "event.phase==TickEvent.Phase.START",
  "if(event.phase!=TickEvent.Phase.END || !frameOpen)return;",
  "new ForgeNoHurtCamFieldPort(mc)",
  "live.restorationOnly()",
  "lease.start(live,old,epoch,true,true)",
  "lease.end(true)",
  "lease.hasPendingRestore()",
  "cleanupPort.readMaxHurtTime()!=originalMax",
  "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS",
  "originalRenderer=UNVERIFIED",
 ),
 "screen":(
  "extends GuiScreen", "void actionPerformed(GuiButton clickedButton)",
  "clickedButton!=confirm", "clickedButton.id!=717",
  "trial.armFromRealGui(this,clickedButton,world,player,input,generation)",
  "game.displayGuiScreen(null)",
 ),
 "preview":(
  'Boolean.getBoolean("slinkywinky.r717NoHurtCamGuiTrial")',
  'if(Boolean.getBoolean("slinkywinky.r379NoHurtCamForgeTrial"))\n                throw new IllegalStateException(',
  "new ForgeR717NoHurtCamGuiTrial(Minecraft.getMinecraft())",
 ),
 "gate":(
  "FRAME_LIMIT=8",
  "clickedScreen==null",
  "currentScreen!=clickedScreen",
  "!genuineButtonClick",
  "gameWorld==world && gamePlayer==player",
  "movementInput==input",
  "starts!=ends",
  "starts!=ends+1",
  "completed=true;closed=true;armed=false",
 ),
 "r720":(
  "happyEightFrames();",
  "denyTransition(kind);",
  "missingEndRefused();",
  "wrongThreadDenied();",
  "R720_JAVA8_REAL_GUI_NO_HURT_CAM_ADMISSION_PASS",
 ),
 "r721":(
  "eightActualFieldTransactions();",
  "worldLossRestoresOldPlayer();",
  "foreignWriterValueNeverOverwritten();",
  "R721_JAVA8_GUI_NO_HURT_CAM_FIELD_ACTION_PASS",
 ),
 "lease":(
  "actions.preRender(", "actions.release(",
  "if (ends==limit) close();",
 ),
 "port":(
  "player.maxHurtTime", "RestorationOnlyPort",
 ),
 "cmake":(
  "R717NoHurtCamGuiAdmission.java",
  "R720NoHurtCamGuiAdmissionSmoke.java",
  "R721NoHurtCamGuiFieldTransactionSmoke.java",
  "add_test(NAME r720_java8_genuine_gui_no_hurt_cam_admission",
  "add_test(NAME r721_java8_gui_no_hurt_cam_field_transactions",
 ),
 "workflow":(
  "python3 tools/audit_r727_no_hurt_cam_gui_source.py",
  "python3 -m unittest discover -s tests -p test_r727_no_hurt_cam_gui_source.py -v",
  "java dev",  # harmless run-stage label required in updated workflow
  "R720NoHurtCamGuiAdmissionSmoke",
  "R721NoHurtCamGuiFieldTransactionSmoke",
 ),
}
def load(root):
 root=Path(root)
 return {k:(root/p).read_text(encoding="utf-8") for k,p in FILES.items()}

def audit(contents):
 errors=[]
 for key,requirements in REQUIRED.items():
  text=contents.get(key,"")
  for requirement in requirements:
   if requirement not in text:errors.append(key+" missing source "+requirement)
 for key in ("trial","screen","preview","gate","r720","r721"):
  for denied in ("originalRenderer=VERIFIED",
                 "originalEvent18=VERIFIED",
                 "nativeSixthModule=ENABLED",
                 "all66Reconstructed=true"):
   if denied in contents.get(key,""):
    errors.append(key+" false parity claim "+denied)
 trial=contents.get("trial","")
 if trial.find("gate.arm(menu,mc.currentScreen")>trial.find(
           "lease.start(live,old,epoch,true,true)"):
  errors.append("GUI click did not precede render field write")
 if trial.find("lease.start(live,old,epoch,true,true)")>trial.find(
           "lease.end(true)"):
  errors.append("render START field action after END")
 if trial.find("lease.end(true)")>trial.find(
           "cleanupPort.readMaxHurtTime()!=originalMax"):
  errors.append("missing final old-field readback after END")
 for test in ("r720","r721"):
  src=contents.get(test,"")
  main=re.search(r"public static void main\(String\[\] args\)[^{]*\{(.*)\}\s*\}\s*$",src,re.S)
  if not main:errors.append(test+" not executable")
  else:
   if test=="r720":
    for part in ("happyEightFrames();","missingEndRefused();","wrongThreadDenied();"):
     if part not in main.group(1):errors.append("r720 main does not call "+part)
   else:
    for part in ("eightActualFieldTransactions();","worldLossRestoresOldPlayer();","foreignWriterValueNeverOverwritten();"):
     if part not in main.group(1):errors.append("r721 main does not call "+part)
 cmake=contents.get("cmake","")
 for name in ("r720_java8_genuine_gui_no_hurt_cam_admission",
              "r721_java8_gui_no_hurt_cam_field_transactions"):
  if cmake.count("add_test(NAME "+name)!=1:
   errors.append("missing or duplicate CTest "+name)
 return {"schema":1,"status":"PASS" if not errors else "FAIL",
         "errors":errors,"source":"manual independent Forge GUI/render trial",
         "real_forge_gameplay_verified":False,
         "original_commercial_renderer_verified":False,
         "sixth_native_module_registered":False,
         "all_66_reconstructed":False}
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
