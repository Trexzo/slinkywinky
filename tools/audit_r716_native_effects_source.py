#!/usr/bin/env python3
"""R716 source-lifetime acceptance, not original Slinky event-18 parity.

Audit executable Java8/JNI registrations and key call ordering, not only
string occurrences. All tests are offline/isolated Forge surrogates.
"""
from pathlib import Path
import json
import re

FILES={
 "owner":"java/dev/slinkywinky/R666OwnedAntiDebuffSourceActions.java",
 "profile":"java/dev/slinkywinky/R665FifthNativeAntiDebuffProfile.java",
 "field":"java/dev/slinkywinky/AntiDebuffFieldActions.java",
 "r709":"tests/java/dev/slinkywinky/R709EffectsStickyWorldLineageSmoke.java",
 "r710":"tests/java/dev/slinkywinky/R710EffectsPrewriteValidationSmoke.java",
 "r711":"tests/java/dev/slinkywinky/R711NativeEffectsWorldLineageJniSmoke.java",
 "r712":"tests/java/dev/slinkywinky/R712EffectsLongSessionStressSmoke.java",
 "r713":"tests/java/dev/slinkywinky/R713CrossModuleOldWorldCleanupSmoke.java",
 "r714":"tests/java/dev/slinkywinky/R714NativeEffectsAdmissionMatrixSmoke.java",
 "cmake":"CMakeLists.txt",
 "workflow":".github/workflows/r697-effects-quarantine.yml",
}
NAMES=(
 "r709_java8_effects_sticky_world_lineage",
 "r710_java8_effects_atomic_preflight",
 "r711_java8_real_cpp_effects_world_lineage",
 "r712_java8_effects_long_session_stress",
 "r713_java8_cross_module_old_world_cleanup",
 "r714_java8_effects_nine_flag_admission",
)
CALLS={
 "r709":("changedIdentity(\"world\");",
         "changedIdentity(\"player\");",
         "changedIdentity(\"input\");",
         "stableIdentityAllowsNewTick();",
         "noProposalStillPinsIdentity();"),
 "r710":("negativeBlindnessDuration();",
         "invalidCurrentPortal();",
         "invalidPreviousPortal();",
         "changedOwnerDuringFieldRead();",
         "zeroDurationCanClearPortalOnly();",
         "disabledEffectDoesNotReadInvalidField();"),
 "r712":("long a=session(),b=session();",),
 "r714":("for(int mask=0;mask<511;mask++)",),
}
def load(root):
 root=Path(root)
 return {k:(root/p).read_text(encoding="utf-8") for k,p in FILES.items()}

def before(content,early,later):
 first=content.find(early)
 second=content.find(later)
 return first>=0 and second>=0 and first<second

def audit(files):
 errors=[]
 owner=files.get("owner","")
 for guard in (
     "lineageWorld!=nextWorld", "lineagePlayer!=nextPlayer",
     "lineageInput!=realMovementInput",
     "lineageWorld=nextWorld;", "lineagePlayer=nextPlayer;",
     "lineageInput=realMovementInput;",
     "next.tick<=highWaterTick",
     "R710 invalid negative blindness duration",
     "R710 nonfinite portal distortion preflight",
     "if(Float.isNaN(current) || Float.isInfinite(current) ||",
     "port.playerIdentity()!=nextPlayer",
     "++lineageRefusals;",
 ):
  if guard not in owner:errors.append("owner guard missing "+guard)
 for early,later in (
     ("lineageWorld!=nextWorld","lastTick=next.tick"),
     ("highWaterTick=next.tick","fields.apply("),
     ("R710 invalid negative blindness duration","fields.apply("),
     ("R710 nonfinite portal distortion preflight","fields.apply("),
 ):
  if not before(owner,early,later):
   errors.append("owner prewrite order broken "+early)
 # The source owner may release its active JNI lease, NOT its highwater
 # or game identity. A closed owner clears identity, never grants a new one.
 release=re.search(r"public void release\(\)\s*\{(.*?)\n    \}",owner,re.S)
 if not release:
  errors.append("release method absent")
 else:
  body=release.group(1)
  for forbidden in ("lineageWorld=", "lineagePlayer=", "lineageInput=",
                    "highWaterTick=", "leasedGeneration="):
   if forbidden in body:
    errors.append("release erases accepted source lineage "+forbidden)
 profile=files.get("profile","")
 for source in ('"1".equals(consent)',
                "R546ThreeNativeProfile.current(username,directory)"):
  if source not in profile:errors.append("independent fifth consent lost")
 for key,calls in CALLS.items():
  content=files.get(key,"")
  main=re.search(r"public static void main\(String\[\] args\)[^{]*\{(.*)\}\s*\}\s*$",content,re.S)
  if not main:
   errors.append(key+" missing executable main")
   continue
  body=main.group(1)
  for call in calls:
   if call not in body:errors.append(key+" main missing execution "+call)
 # A native decision is required for BOTH the first and second observed
 # world generations. Merely leaving the second call in place must not
 # satisfy a mutation that removes the first one.
 r711=files.get("r711","")
 if ("new SprintObservationProbe()" not in r711 or
     r711.count("R701NativeEffectsReenableJniSmoke.observe(")!=2):
  errors.append("R711 requires exactly two first-party C++ JNI decisions")
 if "hurt.release(oldHurtPort,19,true)" not in files.get("r713",""):
  errors.append("R713 missing old-player No Hurt Cam restoration")
 if "oldOwner.lineageRefusals()==1" not in files.get("r711",""):
  errors.append("R711 cross-world JNI refusal not asserted")
 # Assert both BEFORE and AFTER the positive mask; the first assertion
 # cannot be removed while the second one masks an audit failure.
 if files.get("r714","").count("gate.refused()==511")!=2:
  errors.append("R714 unauthorized matrix needs both count assertions")
 cmake=files.get("cmake","")
 for name in NAMES:
  if cmake.count("add_test(NAME "+name)!=1:
   errors.append("missing/duplicate executable CTest "+name)
 workflow=files.get("workflow","")
 for source in (
   "python3 tools/audit_r716_native_effects_source.py",
   "python3 -m unittest discover -s tests -p test_r716_native_effects_source.py -v",
   "^(r69[345]|r70[0149]|r71[0-4])_java8_",
   "cmake --build build-r697 --parallel 4",
 ):
  if source not in workflow:errors.append("workflow admission missing "+source)
 for key in ("owner","r709","r710","r711","r712","r713","r714"):
  content=files.get(key,"")
  for forbidden in ("originalEvent18=VERIFIED","originalEvent18=AUTHENTIC",
                    "originalClientParity=PASS","all66Implemented=true"):
   if forbidden in content:errors.append(key+" falsely claims original parity")
 return {
  "schema":1,"status":"PASS" if not errors else "FAIL",
  "errors":errors,"java8_ctest_registrations":len(NAMES),
  "fifth_native_forge_surrogate":True,
  "original_event18_verified":False,
  "all_66_reconstructed":False,
 }
if __name__=="__main__":
 r=audit(load(Path(__file__).resolve().parents[1]))
 print(json.dumps(r,sort_keys=True,indent=2))
 raise SystemExit(0 if r["status"]=="PASS" else 2)
