#!/usr/bin/env python3
"""R737 exact-source audit of isolated real Minecraft 1.8.9 CI trial.

This audit DOES NOT treat a simulated GUI click as human input,
nor a Forge client as the authenticated original commercial renderer.
"""
import json
from pathlib import Path
import re

FILES={
 "trial":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiTrial.java",
 "screen":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiScreen.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "gradle":"experimental/forge189/build.gradle",
 "workflow":".github/workflows/r733-real-forge-no-hurt-cam-gui.yml",
 "existing":"tools/audit_r727_no_hurt_cam_gui_source.py",
 "effects":"tools/audit_r716_native_effects_source.py",
}
REQUIRED={
 "trial":(
  'Boolean.getBoolean("slinkywinky.r733NoHurtCamCi")',
  '"true".equals(System.getenv("GITHUB_ACTIONS"))',
  "mc.currentScreen instanceof GuiMainMenu",
  'mc.launchIntegratedServer(',
  'R733_CI?"R733-local-only":"R738-local-only",',
  "new WorldSettings(733L,WorldSettings.GameType.CREATIVE,",
  "screen.r733CiSimulatedClick();",
  "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED",
  "manualClickVerified=0 realGuiScreen=1",
  "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS",
  "R733_REAL_FORGE_GUI_EIGHT_RENDER_FRAMES_CI_PASS",
  "simulatedGuiClick=1 physicalClickVerified=0",
  "R733_REAL_FORGE_GUI_CI_ABORT",
  "R799_REAL_FORGE_RENDER_FAILURE_DETAIL",
  "error.printStackTrace(System.err);",
  "mc.shutdown();",
 ),
 "screen":(
  "void r733CiSimulatedClick()",
  'Boolean.getBoolean("slinkywinky.r733NoHurtCamCi")',
  '"true".equals(System.getenv("GITHUB_ACTIONS"))',
  '"R717Offline".equals(game.getSession().getUsername())',
  "game.currentScreen!=this || confirm==null",
  "actionPerformed(confirm);",
  "void actionPerformed(GuiButton clickedButton)",
 ),
 "preview":(
  'Boolean.getBoolean("slinkywinky.r717NoHurtCamGuiTrial")',
  "new ForgeR717NoHurtCamGuiTrial(Minecraft.getMinecraft())",
 ),
 "gradle":(
  "if (project.hasProperty('r733NoHurtCamGuiCi')) {",
  "System.getenv('SLINKYWINKY_R717_NO_HURT_GUI') != '1'",
  "project.hasProperty('r381NoHurtCamCi')",
  "project.hasProperty('r386AntiDebuffCi')",
  "project.hasProperty('r391NativeAntiDebuffCi')",
  "'slinkywinky-r717-independent-forge-R733CI'",
  "if (trialRoot.exists())",
  "'-Dslinkywinky.r717NoHurtCamGuiTrial=true'",
  "'-Dslinkywinky.r733NoHurtCamCi=true'",
  "client.args('--username', 'R717Offline'",
 ),
 "workflow":(
  "name: R733 real Minecraft 1.8.9 GUI/render eight-frame CI acceptance",
  "java-version: '8'",
  "gradle-version: '2.14.1'",
  "xvfb-run -a",
  'SLINKYWINKY_R717_NO_HURT_GUI: "1"',
  "-Pr733NoHurtCamGuiCi runClient --stacktrace",
  "timeout --signal=TERM 600s",
  "R717_NO_HURT_CAM_REAL_FORGE_GUI_TEMP_GATE_PASS",
  "R733_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED",
  "R718_REAL_FORGE_NO_HURT_CAM_GUI_CLICK_ACK",
  "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED",
  "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS",
  "R733_REAL_FORGE_GUI_EIGHT_RENDER_FRAMES_CI_PASS",
  "R723_REAL_FORGE_GUI_NO_HURT_CAM_FAIL",
  "R733_REAL_FORGE_GUI_CI_ABORT",
  "simulatedGuiClick=1 physicalClickVerified=0",
  "originalRenderer=UNVERIFIED",
  "python3 tools/audit_r737_real_forge_gui_ci.py",
  "python3 -m unittest discover -s tests -p test_r737_real_forge_gui_ci.py -v",
 ),
 "existing":(
  "if(event.phase!=TickEvent.Phase.END || !frameOpen)return;",
  'if(Boolean.getBoolean("slinkywinky.r379NoHurtCamForgeTrial"))',
 ),
 "effects":(
  'r711.count("R701NativeEffectsReenableJniSmoke.observe(")!=2',
  'files.get("r714","").count("gate.refused()==511")!=2',
 ),
}
def load(root):
 root=Path(root)
 return {k:(root/p).read_text(encoding="utf-8") for k,p in FILES.items()}

def audit(files):
 errors=[]
 for key,reqs in REQUIRED.items():
  value=files.get(key,"")
  for needle in reqs:
   if needle not in value:errors.append(key+" missing exact source "+needle)
 for key in ("trial","screen","preview","gradle","workflow"):
  source=files.get(key,"")
  for forbidden in ("physicalClickVerified=1","manualClickVerified=1",
                    "originalRenderer=VERIFIED","fullOriginalParity=PASS",
                    "all66Reconstructed=true"):
   if forbidden in source:
    errors.append(key+" incorrectly promotes original parity "+forbidden)
 trial=files.get("trial","")
 if trial.find('R733_CI?"R733-local-only":"R738-local-only",')>trial.find(
          "screen.r733CiSimulatedClick();"):
  errors.append("real integrated world request must precede CI GUI action")
 if trial.find("screen.r733CiSimulatedClick();")>trial.find(
          "R733_REAL_FORGE_GUI_EIGHT_RENDER_FRAMES_CI_PASS"):
  errors.append("CI GUI must precede actual render acceptance")
 if trial.count("mc.shutdown();")!=2:
  errors.append("CI must shut down after BOTH success and failure")
 screen=files.get("screen","")
 if screen.find("void r733CiSimulatedClick()")>screen.find(
          "actionPerformed(confirm);"):
  errors.append("CI-only callsite outside simulated button entry")
 gradle=files.get("gradle","")
 active=gradle.split("if (project.hasProperty('r733NoHurtCamGuiCi')) {")
 if len(active)!=2:
  errors.append("CI Gradle profile not unique")
 else:
  section=active[1].split("\n}\n",1)[0]
  for denial in ("System.getenv('GITHUB_ACTIONS') != 'true'",
                 "System.getenv('SLINKYWINKY_R717_NO_HURT_GUI') != '1'",
                 "project.hasProperty('r381NoHurtCamCi')",
                 "project.hasProperty('r386AntiDebuffCi')",
                 "project.hasProperty('r391NativeAntiDebuffCi')"):
   if denial not in section:
    errors.append("R733 profile lost exclusive CI protection "+denial)
 workflow=files.get("workflow","")
 start=workflow.find("receipts=[")
 stop=workflow.find("offset=0",start)
 if start<0 or stop<start:
  errors.append("workflow missing ordered real-world markers")
 else:
  markers=[
   "R717_NO_HURT_CAM_REAL_FORGE_GUI_TEMP_GATE_PASS",
   "R733_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED",
   "R718_REAL_FORGE_NO_HURT_CAM_GUI_CLICK_ACK",
   "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED",
   "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS",
   "R733_REAL_FORGE_GUI_EIGHT_RENDER_FRAMES_CI_PASS",
  ]
  receipt_window=workflow[start:stop]
  indices=[receipt_window.find('"'+marker+'"') for marker in markers]
  if any(k<0 for k in indices) or indices!=sorted(indices):
   errors.append("workflow receipts not ordered across real world")
 return {
  "schema":1,"status":"PASS" if not errors else "FAIL",
  "errors":errors,"actual_forge_game_acceptance_pending":True,
  "ci_synthetic_click_not_human":True,
  "original_commercial_renderer_verified":False,
  "all_66_reconstructed":False,
 }
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
