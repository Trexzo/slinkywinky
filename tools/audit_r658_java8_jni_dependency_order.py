#!/usr/bin/env python3
"""R658: prevent R640 Windows javac failed-build-order regression.

A source-only CMake dependency auditor. The compiled first-party JNI
wrapper and ALL JNI-dependent real-owner tests must be in the same,
SECOND javac invocation, never in the pure source-lease javac command.
"""
from pathlib import Path
import json

WRAPPER="java/dev/slinkywinky/SprintObservationProbe.java"
DEPENDENT=(
    "tests/java/dev/slinkywinky/R622NativeSprintJniRealOwnerSmoke.java",
    "tests/java/dev/slinkywinky/R653RealNativeSprintGamePortSmoke.java",
    "tests/java/dev/slinkywinky/R677RealNativeAntiDebuffPortSmoke.java",
    "tests/java/dev/slinkywinky/R540TwoNativeOwnersOneJvmSmoke.java",
    "tests/java/dev/slinkywinky/R554ThreeNativeOwnersOneJvmSmoke.java",
    "tests/java/dev/slinkywinky/R561FiveNativeModulesOneJvmSmoke.java",
)
EARLY=(
    "java/dev/slinkywinky/R539UnifiedLocalProfile.java",
    "java/dev/slinkywinky/R546ThreeNativeProfile.java",
    "java/dev/slinkywinky/R620NativeSprintSourceLease.java",
    "java/dev/slinkywinky/R641FourthNativeSprintProfile.java",
    "java/dev/slinkywinky/R642OwnedSprintActions.java",
    "tests/java/dev/slinkywinky/R642OwnedSprintActionsSmoke.java",
    "tests/java/dev/slinkywinky/R646OptionalFourthNativeMenuSmoke.java",
    "java/dev/slinkywinky/R665FifthNativeAntiDebuffProfile.java",
    "java/dev/slinkywinky/R666OwnedAntiDebuffSourceActions.java",
    "tests/java/dev/slinkywinky/R666OwnedAntiDebuffSourceActionsSmoke.java",
    "tests/java/dev/slinkywinky/R674FifthNativeEffectsMenuLeaseSmoke.java",
)
def audit(source):
    errors=[]
    start=source.find("# R539: one isolated TEMP/dummy game profile")
    middle=source.find("# R540: compile the full first-party SprintObservationProbe JNI")
    end=source.find("# R532: compile pure original-target policy tests")
    if min(start,middle,end)<0 or not start<middle<end:
        errors.append("missing/incorrect first-party javac source stage order")
        early,late="",""
    else:
        early=source[start:middle]
        late=source[middle:end]
    for path in EARLY:
        if path not in early:
            errors.append("missing pure Java8 prereq before JNI stage: "+path)
    if WRAPPER in early:
        errors.append("Sprint JNI Java wrapper slipped into prerequisite stage")
    if WRAPPER not in late:
        errors.append("first-party Sprint JNI wrapper absent at dependency stage")
    for path in DEPENDENT:
        if path in early:
            errors.append("JNI-dependent smoke compiled before real wrapper: "+path)
        if path not in late:
            errors.append("JNI-dependent smoke missing from JNI compile: "+path)
    positions=[late.find(x) for x in (WRAPPER,)+DEPENDENT]
    if all(i>=0 for i in positions) and any(
            x<=positions[0] for x in positions[1:]):
        errors.append("JNI-dependent smoke must follow real wrapper source")
    if late.count('COMMAND "${Java_JAVAC_EXECUTABLE}"')!=1:
        errors.append("multiple or absent Java8 JNI compilation transactions")
    for name in (
      "r622_java8_real_cpp_sprint_readonly_jni_policy",
      "r642_java8_fourth_native_sprint_gui_action_gate",
      "r646_java8_fourth_native_source_gui_lease",
      "r653_java8_real_cpp_sprint_native_game_port",
      "r666_java8_fifth_native_effects_field_owner",
      "r674_java8_fifth_native_effects_gui_lease",
      "r677_java8_real_cpp_native_effects_to_field_port",
    ):
        if source.count("add_test(NAME "+name)!=1:
            errors.append("missing/duplicated actual native/JVM regression test: "+name)
    return {
        "schema":1,"status":"PASS" if not errors else "FAIL",
        "checks":"R658_SOURCE_ORDER_FIRSTPARTY_JAVA8_JNI_DEPENDENCY_GATE",
        "errors":errors,
        "original_game_client_verified":False,
        "all_66_modules_reconstructed":False,
    }
if __name__=="__main__":
    root=Path(__file__).resolve().parents[1]
    result=audit((root/"CMakeLists.txt").read_text(encoding="utf-8"))
    print(json.dumps(result,sort_keys=True,indent=2))
    raise SystemExit(0 if result["status"]=="PASS" else 2)
