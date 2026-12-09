#!/usr/bin/env python3
"""R750 exact-source integrity for the OS-delivered Forge GUI path.

This is not a GUI screenshot, human-input receipt or original client parity.
Executable CI tests in a real Forge client are separately required.
"""
import json
from pathlib import Path
import re
FILES={
 "trial":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiTrial.java",
 "screen":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiScreen.java",
 "gradle":"experimental/forge189/build.gradle",
 "driver":"tools/run_r738_x11_input.sh",
 "workflow":".github/workflows/r750-real-forge-x11-gui.yml",
 "r744":"tests/java/dev/slinkywinky/R744NoHurtCamGuiReentryStressSmoke.java",
 "cmake":"CMakeLists.txt",
 "r737":"tools/audit_r737_real_forge_gui_ci.py",
}
REQUIRED={
 "trial":(
  'Boolean.getBoolean("slinkywinky.r738NoHurtCamOsInputCi")',
  "(R733_CI && R738_OS_INPUT_CI)",
  "R738_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED",
  "R738_REAL_FORGE_OS_INPUT_READY",
  "R799_REAL_FORGE_RENDER_FAILURE_DETAIL",
  "R801_NO_HURT_GUI_CI_LOST_FOCUS_PAUSE_DISABLED",
  "R895_REAL_MINECRAFT_LWJGL_F6_RAW_OBSERVED",
  "R895_REAL_MINECRAFT_X11_INPUT_DIAGNOSTIC",
  "R958_REAL_FORGE_RENDER_INPUT_DIAGNOSTIC",
  "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED",
  "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED",
  "mc.gameSettings.keyBindStreamStartStop",
  "vanilla.setKeyCode(Keyboard.KEY_NONE)",
  "KeyBinding.resetKeyBindingArrayAndHash()",
  "if(R738_OS_INPUT_CI)restoreR990VanillaStreamF6()",
  '"GuiStreamUnavailable".equals(',
  "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED",
  "key.isPressed()",
  "new ForgeR717NoHurtCamGuiScreen(",
  "R741 X11 GUI click timed out or screen was dismissed",
  "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS",
  "x11Keyboard=1 x11Mouse=1 physicalClickVerified=0",
  "R738_REAL_FORGE_X11_GUI_CI_ABORT",
  "originalRenderer=UNVERIFIED",
 ),
 "screen":(
  "void actionPerformed(GuiButton clickedButton)",
  '"slinkywinky.r738NoHurtCamOsInputCi"',
  "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK",
  "source=GuiScreen_actionPerformed physicalClickVerified=0",
 ),
 "gradle":(
  "if (project.hasProperty('r738NoHurtCamOsInputCi')) {",
  "System.getenv('GITHUB_ACTIONS') != 'true'",
  "System.getenv('SLINKYWINKY_R717_NO_HURT_GUI') != '1'",
  "project.hasProperty('r733NoHurtCamGuiCi')",
  "project.hasProperty('r381NoHurtCamCi')",
  "project.hasProperty('r386AntiDebuffCi')",
  "project.hasProperty('r391NativeAntiDebuffCi')",
  "'slinkywinky-r717-independent-forge-R738CI'",
  "if (trialRoot.exists())",
  "'-Dslinkywinky.r717NoHurtCamGuiTrial=true'",
  "'-Dslinkywinky.r738NoHurtCamOsInputCi=true'",
  "client.args('--username', 'R717Offline'",
 ),
 "driver":(
  'timeout --signal=TERM 600s bash tools/run_r1055_gradle_network_retry.sh -- gradle --no-daemon',
  "-Pr738NoHurtCamOsInputCi runClient --stacktrace",
  'await_marker "R738_REAL_FORGE_OS_INPUT_READY"',
  "R801_REAL_MINECRAFT_X11_FOCUSED_BEFORE_READY",
  "R950_REAL_MINECRAFT_X11_INGAME_LEFT_FOCUS_REQUESTED",
  "R951_REAL_MINECRAFT_GUI_LEFT_CLICK_SENT",
  "R951_REAL_X11_F6_OS_ATTEMPT",
  "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED",
  "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED",
  "originalF6=64 temporarilyDisabled=1",
  "restoredF6=64 nativeModuleKeyUnchanged=1 settingsSaved=0",
  "for attempt in 1 2 3; do",
  "xdotool click --clearmodifiers 1",
  "xdotool search --onlyvisible --name '[Mm]inecraft'",
  'xdotool windowfocus --sync "$window"',
  "xdotool keydown --clearmodifiers F6",
  "xdotool keyup --clearmodifiers F6",
  'await_marker "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED"',
  'await_marker "R718_REAL_FORGE_GUI_OPENED noFieldWrites=1"',
  'xdotool mousemove --window "$window"',
  "xdotool click --clearmodifiers 1",
  'await_marker "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK"',
  'await_marker "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS"',
  "R738_REAL_CLIENT_ACCEPTANCE_FAIL",
  "physicalClickVerified=0",
  'if "originalRenderer=UNVERIFIED" not in data:',
  "originalRenderer=UNVERIFIED",
 ),
 "workflow":(
  "name: R750 actual Minecraft Forge X11 keyboard/mouse GUI-render acceptance",
  "python3 tools/audit_r750_real_forge_os_input.py",
  "python3 -m unittest discover -s tests -p test_r750_real_forge_os_input.py -v",
  "java-version: '8'",
  "gradle-version: '2.14.1'",
  "xvfb-run -a",
  "sudo apt-get install -y xvfb x11-xserver-utils xdotool",
  "bash tools/run_r738_x11_input.sh",
  "R950 hash-verify official Minecraft assets for CI-only F6 input",
  "tools/prefetch_r925_minecraft189_assets.py",
  "--profile r738",
  "R744NoHurtCamGuiReentryStressSmoke",
 ),
 "r744":(
  "for(int i=0;i<1024;i++)",
  "complete(i);",
  "interrupt(i);",
  "R744_JAVA8_NO_HURT_GUI_REENTRY_STRESS_PASS",
  "originalRenderer=UNVERIFIED",
 ),
 "cmake":(
  "R744NoHurtCamGuiReentryStressSmoke.java",
  "add_test(NAME r744_java8_gui_no_hurt_cam_reentry_stress",
 ),
 "r737":(
  'R733_CI?"R733-local-only":"R738-local-only",',
  "trial.count(\"mc.shutdown();\")!=2",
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
   if needle not in value:
    errors.append(key+" missing runtime source "+needle)
 for key in ("trial","screen","driver","workflow","gradle","r744"):
  value=files.get(key,"")
  for forbidden in (
     "physicalClickVerified=1","manualClickVerified=1",
     "originalRenderer=VERIFIED","fullOriginalParity=PASS",
     "all66Reconstructed=true",
  ):
   if forbidden in value:
    errors.append(key+" falsely promoted native/original fidelity "+forbidden)
 trial=files.get("trial","")
 if trial.count("screen.r733CiSimulatedClick();")!=1:
  errors.append("R733 direct callback is not uniquely isolated")
 if trial.find("if(R733_CI && ciWorldRequested && !ciGuiSubmitted)")<0 or (
    trial.find("if(R733_CI && ciWorldRequested && !ciGuiSubmitted)")>
    trial.find("screen.r733CiSimulatedClick();")):
  errors.append("R733 programmatic click not separately guarded")
 if (trial.find("R738_REAL_FORGE_OS_INPUT_READY") >
     trial.find("R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED")):
  errors.append("R738 hotkey observed before OS-input-ready state")
 if (trial.find("R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED") >
     trial.find("R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS")):
  errors.append("R738 render success can precede keyboard input")
 gradle=files.get("gradle","")
 profile=gradle.split("if (project.hasProperty('r738NoHurtCamOsInputCi')) {")
 if len(profile)!=2:
  errors.append("R738 unique Gradle CI input profile missing")
 else:
  active=profile[1].split("\n}\n",1)[0]
  for gate in (
    "project.hasProperty('r733NoHurtCamGuiCi')",
    "project.hasProperty('r381NoHurtCamCi')",
    "project.hasProperty('r386AntiDebuffCi')",
    "project.hasProperty('r391NativeAntiDebuffCi')",
    "System.getenv('SLINKYWINKY_R717_NO_HURT_GUI') != '1'",
  ):
   if gate not in active:
    errors.append("R738 missing exclusive profile gate "+gate)
 if files.get("cmake","").count(
     "add_test(NAME r744_java8_gui_no_hurt_cam_reentry_stress")!=1:
  errors.append("R744 executable Java8 CTest absent or duplicated")
 driver=files.get("driver","")
 actions=(
  'await_marker "R738_REAL_FORGE_OS_INPUT_READY"',
  "xdotool keydown --clearmodifiers F6",
  "xdotool keyup --clearmodifiers F6",
  'await_marker "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED"',
  "xdotool click --clearmodifiers 1",
  'await_marker "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK"',
  'await_marker "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS"',
 )
 positions=[driver.rfind(p) if p=="xdotool click --clearmodifiers 1"
            else driver.find(p) for p in actions]
 if any(p<0 for p in positions) or positions!=sorted(positions):
  errors.append("X11 input and real Forge receipts not source-ordered")
 if driver.count("xdotool click --clearmodifiers 1")!=2:
  errors.append("exactly two distinct OS left clicks required (focus and GUI)")
 focus=driver.find("R950_REAL_MINECRAFT_X11_INGAME_LEFT_FOCUS_REQUESTED")
 first=driver.find("xdotool click --clearmodifiers 1")
 hotkey=driver.find("xdotool keydown --clearmodifiers F6")
 second=driver.rfind("xdotool click --clearmodifiers 1")
 gui=driver.find("R951_REAL_MINECRAFT_GUI_LEFT_CLICK_SENT")
 if min(first,focus,hotkey,second,gui)<0 or not(
    first<focus<hotkey<second<gui):
  errors.append("real in-world focus click and later GUI click provenance lost")
 if driver.count("for attempt in 1 2 3; do")!=1 or (
    driver.find("for attempt in 1 2 3; do")>
    driver.find("xdotool keydown --clearmodifiers F6")):
  errors.append("bounded actual OS keyboard retries not enforced")
 release=driver.find('await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED"')
 key=driver.find("xdotool keydown --clearmodifiers F6")
 gui=driver.find('await_marker "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK"')
 restore=driver.find('await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED"')
 success=driver.find('await_marker "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS"')
 if min(release,key,gui,restore,success)<0 or not(
    release<key<gui<restore<success):
  errors.append("vanilla streaming F6 must be released before OS key and restored after GUI")
 if "GuiStreamUnavailable" not in driver or "GuiStreamUnavailable" not in trial:
  errors.append("R990 old vanilla Twitch streaming UI must fail closed")
 if trial.count("KeyBinding.resetKeyBindingArrayAndHash()")!=2:
  errors.append("R990 legacy streaming key hash must rebuild at release and restore")
 wf=files.get("workflow","")
 if not wf.find("R950 hash-verify official Minecraft assets") < wf.find(
    "Send real X11 F6 and button events"):
  errors.append("R950 official HTTPS assets must be ready before real F6")
 r744=files.get("r744","")
 main=re.search(r"public static void main\(String\[\] args\)[^{]*\{(.*)\}\s*\}\s*$",r744,re.S)
 if not main or not all(t in main.group(1) for t in (
   "for(int i=0;i<1024;i++)",
   "complete(i);","interrupt(i);")):
  errors.append("R744 stress must execute actual complete+interrupt")
 return {"schema":1,"status":"PASS" if not errors else "FAIL",
         "errors":errors,"actual_forge_x11_input_ci_pending":True,
         "os_input_automated_not_human":True,
         "original_commercial_renderer_verified":False,
         "all_66_reconstructed":False}
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
