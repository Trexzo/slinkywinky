#!/usr/bin/env python3
"""R654: check actual fourth-module real JNI -> Minecraft field-action path.

Source inspection only; not a Minecraft launch, physical input audit,
original injected-client verification or 66-module reconstruction.
"""
from pathlib import Path
import json

FILES={
 "profile":"java/dev/slinkywinky/R641FourthNativeSprintProfile.java",
 "action":"java/dev/slinkywinky/R642OwnedSprintActions.java",
 "jump":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR533NaturalJumpTrial.java",
 "gui":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR556CombinedNativeMenu.java",
 "lease":"java/dev/slinkywinky/R556ThreeNativeMenuLease.java",
 "launcher":"tools/run_r207_independent_forge_loader.ps1",
 "cmake":"CMakeLists.txt",
}
REQUIRED={
 "profile":(
  'slinkywinky.r641FourthNativeSprintTrial',
  'SLINKYWINKY_R641_FOURTH_NATIVE_SPRINT_ACTION',
  'R546ThreeNativeProfile.current(username,directory)',
  'fourth && "1".equals(sprintConsent) && baseApproved',
 ),
 "action":(
  'private final Thread owner=Thread.currentThread()',
  'nativeGeneration!=next.generation',
  '!next.consented || !next.guiSelected || !next.sourceReady',
  '!next.clientThread || !next.localSingleplayer',
  '!next.nativeRequested || !next.nativeActive',
  '!next.nativeAdmitted || !next.nativeWorldReady',
  'next.tick<=lastTick',
  'world!=w || player!=p || movement!=m',
  'if(!next.proposeSetSprinting || !next.proposedSprinting)',
  'if(port.readSprinting())',
  'port.writeSprinting(true)',
  'if(!port.readSprinting())',
  'world=player=movement=null;epoch=lastTick=0',
 ),
 "jump":(
  'r641Fourth=Boolean.getBoolean(R641FourthNativeSprintProfile.PROPERTY)',
  'R641FourthNativeSprintProfile.current(username,home)',
  'r641Actions=new R642OwnedSprintActions()',
  'nativeOwner.setSettings(false,true,true,true)',
  'nativeOwner.setModuleEnabled(SprintObservationProbe.MODULE_NAME,',
  'r641SprintNativeMenuState(',
  'r641SprintRequestFromMenu(',
  'if(!gate.begin(', 'if(!gate.acknowledge(',
  'R644_REAL_MINECRAFT_GUISCREEN_SPRINT_NATIVE_ACK',
  'r641Actions.apply(new R642OwnedSprintActions.Input(',
  'decision.sprint.proposeSetSprinting',
  'local.setSprinting(true)',
  'R645_REAL_FORGE_NATIVE_SPRINT_SOURCE_WRITE',
  'keyInjected=0 distinctConsent=1',
 ),
 "gui":(
  'r641Fourth=movementOwner.r641FourthSprintEnabled()',
  'sprintGate=r641Fourth?new R534JumpGuiRequestGate(',
  'if(r641Fourth) {',
  'new GuiButton(559,',
  'movementOwner.r641SprintNativeMenuState(',
  'lease.admitOptionalSprintRow(',
  'else if(!lease.admitDormantRows(',
  'movementOwner.r641SprintRequestFromMenu(this,sprintGate',
  'clicked.id==559 && sprintGate!=null',
  'sprintGate!=null && !sprintGate.isClosed()',
 ),
 "lease":(
  'boolean admitOptionalSprintRow(',
  '!separatelyConsented',
  'sprintNativeGeneration!=generation',
  'antiNativeGeneration!=generation',
  '(sprintActive && !sprintRequested)',
  'antiRequested || antiActive',
  'boolean admitDormantRows(',
  'sprintRequested || sprintActive',
 ),
 "launcher":(
  '[switch]$R641FourthNativeSprintTrial',
  'if(-not $R546TripleNativeModuleTrial -or',
  '$env:SLINKYWINKY_R641_FOURTH_NATIVE_SPRINT_ACTION',
  "'-Dslinkywinky.r641FourthNativeSprintTrial=true'",
  'R641_FOURTH_NATIVE_SPRINT_PROFILE=',
  'R650_FOURTH_NATIVE_SPRINT_PREFLIGHT_PASS',
  'R546_EXPECTED_SOURCE_JAR_SHA256=',
  'NATIVE_JNI_SHA256=',
 ),
 "cmake":(
  'R642OwnedSprintActionsSmoke.java',
  'R646OptionalFourthNativeMenuSmoke.java',
  'R653RealNativeSprintGamePortSmoke.java',
  'add_test(NAME r642_java8_fourth_native_sprint_gui_action_gate',
  'add_test(NAME r646_java8_fourth_native_source_gui_lease',
  'add_test(NAME r653_java8_real_cpp_sprint_native_game_port',
 )
}
FORBIDDEN=(
 'KeyBinding.setKeyBindState(',
 '.setKeyBindState(',
 '.sendPacket(',
 '.writeForward(',
 '.writeStrafe(',
 '.writeJumpTicks(',
 '.setPlayerWalkSpeed(',
 'writeSprinting(false)',
)
def load(root):
 root=Path(root)
 return {k:(root/p).read_text(encoding="utf-8") for k,p in FILES.items()}

def audit(contents):
 errors=[]
 for name,pieces in REQUIRED.items():
  text=contents.get(name,"")
  for piece in pieces:
   if piece not in text:errors.append(name+" missing "+piece)
 for name in ("action","gui"):
  data=contents.get(name,"")
  for forbidden in FORBIDDEN:
   if forbidden in data:
    errors.append(name+" unexpectedly writes game state: "+forbidden)
 jump=contents.get("jump","")
 source=jump[jump.find('r641Actions.apply(new R642OwnedSprintActions.Input('):]
 source=source[:source.find('// Genuine client player positions')]
 for fragment in ('mc.isCallingFromMinecraftThread()',
                  'R641FourthNativeSprintProfile.current(',
                  'sprint.requestedEnabled,guiClosed,',
                  'sprint.activeInWorld,decision.sprint.admitted,',
                  'decision.sprint.worldReady,',
                  'decision.sprint.proposeSetSprinting,'):
  if fragment not in source:
   errors.append("fourth JNI action missing live runtime gate "+fragment)
 if source.count('decision.sprint.proposeSetSprinting')!=2:
  errors.append("fourth action must consume ONLY C++ lateral movement proposal")
 if jump.count('R644_REAL_MINECRAFT_GUISCREEN_SPRINT_NATIVE_ACK')!=1:
  errors.append("fourth module missing one native GUI receipt")
 # Retain exactly three ordinary buttons in the default R546 source GUI
 gui=contents.get("gui","")
 # A Minecraft-owned GuiScreen may request a native module ACK only;
 # it must NEVER write a player field directly (including setSprinting).
 # Keep the actual R642 source-owned action separate from the GUI.
 if "setSprinting(" in gui:
  errors.append("GUI directly wrote Minecraft sprint field")
 if gui.count("new GuiButton(559,")!=1 or (
     gui.count("buttonList.add(sprintButton)")!=1):
  errors.append("fourth native button not exactly conditional")
 if gui.count("if(r641Fourth) {")!=3:
  errors.append("fourth native GUI lost one of its independent opt-in gates")
 if contents.get("lease","").count("antiRequested || antiActive")!=2:
  errors.append("Anti Debuff must remain hard OFF in both GUI modes")
 if gui.count('movementOwner.r641SprintRequestFromMenu(')!=1:
  errors.append("fourth game action requires one actual GuiScreen callback")
 for marker in ('add_test(NAME r642_java8_fourth_native_sprint_gui_action_gate',
                'add_test(NAME r646_java8_fourth_native_source_gui_lease',
                'add_test(NAME r653_java8_real_cpp_sprint_native_game_port'):
  if contents.get("cmake","").count(marker)!=1:
   errors.append("fourth JNI module executable CTest registration drift")
 return {
  "schema":1,"checks":"R654_CONSENTED_FOURTH_NATIVE_SPRINT_ACTUAL_GAME_FIELD_SOURCE",
  "status":"PASS" if not errors else "FAIL",
  "errors":errors,
  "default_three_native_profile_unchanged":not errors,
  "fourth_sprint_requires_extra_consent":True,
  "original_game_client_parity_verified":False,
  "physical_input_proven":False,
  "all_66_modules_reconstructed":False,
 }
if __name__=="__main__":
 result=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(result,sort_keys=True,indent=2))
 raise SystemExit(0 if result["status"]=="PASS" else 2)
