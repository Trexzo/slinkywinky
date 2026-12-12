#!/usr/bin/env python3
"""R685 check a fifth native Forge-only effects write path, not original e18."""
from pathlib import Path
import json

FILES={
 "profile":"java/dev/slinkywinky/R665FifthNativeAntiDebuffProfile.java",
 "effect":"java/dev/slinkywinky/R666OwnedAntiDebuffSourceActions.java",
 "field":"java/dev/slinkywinky/AntiDebuffFieldActions.java",
 "jump":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR533NaturalJumpTrial.java",
 "gui":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR556CombinedNativeMenu.java",
 "lease":"java/dev/slinkywinky/R556ThreeNativeMenuLease.java",
 "port":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeAntiDebuffFieldPort.java",
 "launcher":"tools/run_r207_independent_forge_loader.ps1",
 "cmake":"CMakeLists.txt",
}
REQUIRED={
 "profile":(
  'slinkywinky.r665FifthNativeAntiDebuffTrial',
  'SLINKYWINKY_R665_FIFTH_NATIVE_ANTIDEBUFF_ACTION',
  'R546ThreeNativeProfile.current(username,directory)',
  'requested && "1".equals(consent) && threeNativeSource',
 ),
 "effect":(
  'Thread owner=Thread.currentThread()',
  'next.nativeGeneration!=next.generation',
  '!next.consented || !next.guiSelected || !next.sourceReady',
  '!next.clientThread || !next.localSingleplayer',
  '!next.nativeRequested || !next.nativeActive',
  '!next.nativeAdmitted || !next.nativeWorldReady',
  'world!=nextWorld || player!=nextPlayer',
  'next.tick<=lastTick',
  'fields.apply(',
  'AntiDebuffFieldActions.SOURCE_EVENT',
  'if(result.blindnessDurationCleared)',
  'if(result.portalFieldsCleared)',
  'void release()',
 ),
 "field":(
  'port.setBlindnessDuration(0)',
  'port.setTimeInPortal(0.0F)',
  'port.setPrevTimeInPortal(0.0F)',
  'sourceEvent!=SOURCE_EVENT',
  'void retire()',
 ),
 "jump":(
  'r665Fifth=Boolean.getBoolean(R665FifthNativeAntiDebuffProfile.PROPERTY)',
  'R665FifthNativeAntiDebuffProfile.current(username,home)',
  'r665Actions=new R666OwnedAntiDebuffSourceActions()',
  'nativeOwner.setAntiDebuffSettings(true,true)',
  'r665AntiRequestFromMenu(',
  'nativeOwner.setModuleEnabled(SprintObservationProbe.ANTI_DEBUFF,',
  'nativeOwner.observeFourModules(',
  'new int[]{18,1,1,1,',
  'effects.clearBlindnessDuration',
  'effects.clearPortalFields',
  'r665Actions.apply(',
  'new ForgeAntiDebuffFieldPort(mc)',
  'R670_REAL_MINECRAFT_GUISCREEN_ANTIDEBUFF_NATIVE_ACK',
  'R671_REAL_FORGE_NATIVE_ANTIDEBUFF_FIELD_WRITE',
  'source=FML_PlayerTick_END',
  'originalEvent18=UNVERIFIED distinctConsent=1',
 ),
 "gui":(
  'r665Fifth=movementOwner.r665FifthEffectsEnabled()',
  'antiGate=r665Fifth?new R534JumpGuiRequestGate(',
  'new GuiButton(560,',
  'movementOwner.r665AntiNativeMenuState(',
  'lease.admitOptionalFifthRows(',
  'movementOwner.r665AntiRequestFromMenu(this,antiGate',
  'clicked.id==560 && antiGate!=null',
  'antiGate!=null && !antiGate.isClosed()',
  'event18 unverified',
 ),
 "lease":(
  'boolean admitOptionalFifthRows(',
  '!effectsSeparatelyConsented',
  '(!sprintSeparatelyConsented &&',
  '(sprintActive && !sprintRequested)',
  '(antiActive && !antiRequested)',
  'boolean admitDormantRows(',
  'antiRequested || antiActive',
 ),
 "port":(
  'implements AntiDebuffFieldActions.Port',
  'mc.isSingleplayer()',
  'mc.isCallingFromMinecraftThread()',
  'PotionEffect.class.getDeclaredField(name)',
  'field.setAccessible(true)',
  'DURATION.setInt(effect,0)',
  'player.timeInPortal=0.0F',
  'player.prevTimeInPortal=0.0F',
 ),
 "launcher":(
  '[switch]$R665FifthNativeAntiDebuffTrial',
  '$env:SLINKYWINKY_R665_FIFTH_NATIVE_ANTIDEBUFF_ACTION',
  '-not $R546TripleNativeModuleTrial',
  "'-Dslinkywinky.r665FifthNativeAntiDebuffTrial=true'",
  'R665_FIFTH_NATIVE_ANTIDEBUFF_PROFILE=',
  'R675_FIFTH_NATIVE_EFFECTS_PREFLIGHT_PASS',
  'originalEvent18=UNVERIFIED',
 ),
 "cmake":(
  'R665FifthNativeAntiDebuffProfile.java',
  'R666OwnedAntiDebuffSourceActions.java',
  'R666OwnedAntiDebuffSourceActionsSmoke.java',
  'R674FifthNativeEffectsMenuLeaseSmoke.java',
  'R677RealNativeAntiDebuffPortSmoke.java',
  'add_test(NAME r666_java8_fifth_native_effects_field_owner',
  'add_test(NAME r674_java8_fifth_native_effects_gui_lease',
  'add_test(NAME r677_java8_real_cpp_native_effects_to_field_port',
 ),
}
FORBIDDEN=(
 'System.setProperty("slinkywinky.r665FifthNativeAntiDebuffTrial"',
 'KeyBinding.setKeyBindState(',
 'seedBlindness(',
 'new PotionEffect(',
 'originalEvent18=VERIFIED',
 'originalEvent18=AUTHENTIC',
 'originalInjector=VERIFIED',
)
def load(root):
 root=Path(root)
 return {k:(root/p).read_text(encoding="utf-8") for k,p in FILES.items()}

def audit(files):
 errors=[]
 for key,required in REQUIRED.items():
  content=files.get(key,"")
  for piece in required:
   if piece not in content:errors.append(key+" missing native source "+piece)
 for key in ("jump","gui"):
  data=files.get(key,"")
  for piece in FORBIDDEN:
   if piece in data:
    errors.append(key+" falsely claimed original hook or spoofed source "+piece)
 if files.get("jump","").count('nativeOwner.observeFourModules(')!=1:
  errors.append("fifth must use exactly one original-game JNI four-owner dispatch")
 if files.get("jump","").count('r665Actions.apply(')!=1:
  errors.append("effects action source must have one field mutation ingress")
 if files.get("gui","").count("new GuiButton(560,")!=1:
  errors.append("fifth effects GUI source button missing/duplicated")
 if files.get("gui","").count('movementOwner.r665AntiRequestFromMenu(')!=1:
  errors.append("fifth effects requires exactly one original GUI callback")
 if files.get("gui","").count("lease.admitDormantRows(")!=1:
  errors.append("default three native GUI OFF-only gate lost")
 # The original combined-GUI lease applies epoch ownership in three
 # independently gated modes: dormant OFF rows, optional Sprint,
 # and explicitly consented Anti Debuff. Missing ANY one epoch check
 # must not be hidden by the two remaining identical source strings.
 lease=files.get("lease","")
 if lease.count("antiNativeGeneration!=generation")!=3:
  errors.append("missing or duplicate Anti Debuff JNI epoch ownership guard")
 if lease.count("sprintNativeGeneration!=generation")!=3:
  errors.append("missing or duplicate Sprint JNI epoch ownership guard")
 for name in (
  "r666_java8_fifth_native_effects_field_owner",
  "r674_java8_fifth_native_effects_gui_lease",
  "r677_java8_real_cpp_native_effects_to_field_port",
 ):
  if files.get("cmake","").count("add_test(NAME "+name)!=1:
   errors.append("missing or duplicate native effects CTest "+name)
 return {
  "schema":1,"status":"PASS" if not errors else "FAIL",
  "checks":"R685_REAL_FORGE_SOURCE_NATIVE_EFFECTS_JNI_FIELD_ACTION",
  "errors":errors,
  "original_event18_verified":False,
  "fifth_gameplay_source_only_in_Forge_temp":True,
  "all_66_modules_reconstructed":False,
 }
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
