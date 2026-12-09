#!/usr/bin/env python3
"""R697 source/CI contract for real Java8 and first-party JNI fault gates.

This intentionally cannot attest original commercial event 18 or live parity.
"""
from pathlib import Path
import json

FILES = {
    "owner": "java/dev/slinkywinky/R666OwnedAntiDebuffSourceActions.java",
    "field": "java/dev/slinkywinky/AntiDebuffFieldActions.java",
    "r693": "tests/java/dev/slinkywinky/R693AntiDebuffFailureQuarantineSmoke.java",
    "r694": "tests/java/dev/slinkywinky/R694NativeAntiDebuffFaultQuarantineSmoke.java",
    "r695": "tests/java/dev/slinkywinky/R695AntiDebuffTemporalStressSmoke.java",
    "r700": "tests/java/dev/slinkywinky/R700EffectsReenableFenceSmoke.java",
    "r701": "tests/java/dev/slinkywinky/R701NativeEffectsReenableJniSmoke.java",
    "r704": "tests/java/dev/slinkywinky/R704CrossModuleFieldOwnerSmoke.java",
    "r709": "tests/java/dev/slinkywinky/R709EffectsStickyWorldLineageSmoke.java",
    "r710": "tests/java/dev/slinkywinky/R710EffectsPrewriteValidationSmoke.java",
    "r711": "tests/java/dev/slinkywinky/R711NativeEffectsWorldLineageJniSmoke.java",
    "r712": "tests/java/dev/slinkywinky/R712EffectsLongSessionStressSmoke.java",
    "r713": "tests/java/dev/slinkywinky/R713CrossModuleOldWorldCleanupSmoke.java",
    "r714": "tests/java/dev/slinkywinky/R714NativeEffectsAdmissionMatrixSmoke.java",
    "cmake": "CMakeLists.txt",
    "workflow": ".github/workflows/r697-effects-quarantine.yml",
}
REQUIRED = {
    "owner": (
        "try {", "catch (RuntimeException | Error failure)",
        "++writeFailures;", "close();", "throw failure;",
        "public int writeFailures()", "next.tick<=lastTick",
        "next.nativeGeneration!=next.generation",
        "new Receipt(true,result.blindnessDurationCleared",
        "next.tick<=highWaterTick",
        "next.generation!=leasedGeneration",
        "port.playerIdentity()!=nextPlayer",
        "lineageWorld!=nextWorld", "lineagePlayer!=nextPlayer",
        "lineageInput!=realMovementInput",
        "R710 nonfinite portal distortion preflight",
        "R710 invalid negative blindness duration",
        "port.worldIdentity()!=nextWorld",
    ),
    "field": (
        "port.setBlindnessDuration(0)", "port.setTimeInPortal(0.0F)",
        "port.setPrevTimeInPortal(0.0F)", "void retire()",
    ),
    "r693": (
        "\n        partialPortalWrite();", "falseBlindAck()", "failedSourceRead()",
        "failedBlindRead()", "invalidPortalValue()",
        "rejectedAdmissionCanRecover()", "releaseAndReenableWithoutRollback()",
        "worldDriftRetires()", "foreignThreadRefused()",
        "R693_JAVA8_ANTIDEBUFF_FIELD_FAILURE_QUARANTINE_PASS",
    ),
    "r694": (
        "new SprintObservationProbe()", "nativeOwner.observeFourModules(",
        "decision.clearBlindnessDuration", "decision.clearPortalFields",
        "action.writeFailures()==1", "action.closed()",
        "R694_REAL_CPP_JNI_PARTIAL_EFFECT_QUARANTINE_PASS",
        "originalEvent18=UNVERIFIED",
    ),
    "r695": (
        "final int ticks=4096", "gate.refused()==ticks*4",
        "gate.blindnessWrites()==1", "gate.portalWrites()==1",
        "R695_JAVA8_ANTIDEBUFF_TEMPORAL_STRESS_PASS",
    ),
    "r700": (
        "manyReenables()", "epochChangeNeedsNewOwner()",
        "identityDriftAfterWriteQuarantines()",
        "noProposalStillConsumesTick()",
        "R700_JAVA8_EFFECTS_REENABLE_FENCE_PASS",
        "originalEvent18=UNVERIFIED",
    ),
    "r701": (
        "new SprintObservationProbe()",
        "owner.observeFourModules(",
        "action.release()",
        "action.lastAcceptedSourceTick()==2",
        "R701_REAL_CPP_JNI_EFFECTS_REENABLE_FENCE_PASS",
    ),
    "r704": (
        "new NoHurtCamFieldActions()",
        "new R666OwnedAntiDebuffSourceActions()",
        "\n        failedEffectsMustNotStrandRenderer();",
        "R704_CROSS_MODULE_FIELD_OWNER_JAVA8_PASS",
        "originalRenderer=NOT_EXECUTED",
    ),
    "r709": (
        "changedIdentity(\"world\")", "changedIdentity(\"player\")",
        "changedIdentity(\"input\")", "stableIdentityAllowsNewTick()",
        "noProposalStillPinsIdentity()",
        "R709_EFFECTS_STICKY_WORLD_LINEAGE_JAVA8_PASS",
    ),
    "r710": (
        "negativeBlindnessDuration()", "invalidCurrentPortal()",
        "invalidPreviousPortal()", "changedOwnerDuringFieldRead()",
        "zeroDurationCanClearPortalOnly()",
        "R710_EFFECTS_ATOMIC_PREFLIGHT_JAVA8_PASS",
    ),
    "r711": (
        "nativeOwner.setModuleEnabled(",
        "R701NativeEffectsReenableJniSmoke.observe(",
        "oldOwner.lineageRefusals()==1",
        "R711_REAL_CPP_JNI_EFFECTS_LINEAGE_PASS",
    ),
    "r712": (
        "final int samples=8192", "owner.refused()==samples*4",
        "R712_EFFECTS_LONG_SESSION_STRESS_JAVA8_PASS",
    ),
    "r713": (
        "hurt.release(oldHurtPort,19,true)",
        "effects.lineageRefusals()==1",
        "R713_CROSS_MODULE_OLD_WORLD_CLEANUP_JAVA8_PASS",
    ),
    "r714": (
        "for(int mask=0;mask<511;mask++)",
        "gate.refused()==511",
        "R714_NATIVE_EFFECTS_ADMISSION_MATRIX_JAVA8_PASS",
    ),
    "cmake": (
        "R693AntiDebuffFailureQuarantineSmoke.java",
        "R694NativeAntiDebuffFaultQuarantineSmoke.java",
        "R695AntiDebuffTemporalStressSmoke.java",
        "R700EffectsReenableFenceSmoke.java",
        "R701NativeEffectsReenableJniSmoke.java",
        "R704CrossModuleFieldOwnerSmoke.java",
        "R709EffectsStickyWorldLineageSmoke.java",
        "R710EffectsPrewriteValidationSmoke.java",
        "R711NativeEffectsWorldLineageJniSmoke.java",
        "R712EffectsLongSessionStressSmoke.java",
        "R713CrossModuleOldWorldCleanupSmoke.java",
        "R714NativeEffectsAdmissionMatrixSmoke.java",
        "add_test(NAME r700_java8_effects_reenable_replay_fence",
        "add_test(NAME r701_java8_real_cpp_effects_reenable_replay_fence",
        "add_test(NAME r704_java8_cross_module_field_owner",
        "add_test(NAME r709_java8_effects_sticky_world_lineage",
        "add_test(NAME r710_java8_effects_atomic_preflight",
        "add_test(NAME r711_java8_real_cpp_effects_world_lineage",
        "add_test(NAME r712_java8_effects_long_session_stress",
        "add_test(NAME r713_java8_cross_module_old_world_cleanup",
        "add_test(NAME r714_java8_effects_nine_flag_admission",
        "add_test(NAME r693_java8_effects_failure_quarantine",
        "add_test(NAME r694_java8_real_cpp_effects_failure_quarantine",
        "add_test(NAME r695_java8_effects_temporal_stress",
    ),
    "workflow": (
        "python3 tools/audit_r697_effects_quarantine_source.py",
        "python3 -m unittest discover -s tests -p test_r697_effects_quarantine_source.py",
        "cmake --build build-r697 --parallel 4",
        "^(r69[345]|r70[0149]|r71[0-4])_java8_",
        "ctest --test-dir build-r697",
        "original event18 remains unverified",
    ),
}
FORBIDDEN = (
    "originalEvent18=VERIFIED", "originalEvent18=AUTHENTIC",
    "all_66_modules_reconstructed=True",
    "System.setProperty(\"slinkywinky.r665FifthNativeAntiDebuffTrial\"",
)
def load(root):
    root=Path(root)
    return {key:(root/path).read_text(encoding="utf-8")
            for key,path in FILES.items()}

def audit(contents):
    errors=[]
    for key,pieces in REQUIRED.items():
        data=contents.get(key,"")
        for piece in pieces:
            if piece not in data:
                errors.append(key+" missing contract: "+piece)
        for bad in FORBIDDEN:
            if bad in data:
                errors.append(key+" incorrectly promotes original parity: "+bad)
    # R716 uses both a PRE-WRITE and a POST-WRITE owner identity check.
    # A mutation of the first matching expression cannot pass merely
    # because a second identical expression remains elsewhere.
    owner=contents.get("owner","")
    if owner.count("port.playerIdentity()!=nextPlayer")!=2:
        errors.append("owner needs both prewrite and postwrite player identity checks")
    for name in (
        "r693_java8_effects_failure_quarantine",
        "r694_java8_real_cpp_effects_failure_quarantine",
        "r695_java8_effects_temporal_stress",
        "r700_java8_effects_reenable_replay_fence",
        "r701_java8_real_cpp_effects_reenable_replay_fence",
        "r704_java8_cross_module_field_owner",
        "r709_java8_effects_sticky_world_lineage",
        "r710_java8_effects_atomic_preflight",
        "r711_java8_real_cpp_effects_world_lineage",
        "r712_java8_effects_long_session_stress",
        "r713_java8_cross_module_old_world_cleanup",
        "r714_java8_effects_nine_flag_admission",
    ):
        if contents.get("cmake","").count("add_test(NAME "+name)!=1:
            errors.append("missing or duplicate CTest: "+name)
    return {
        "schema":1,"status":"PASS" if not errors else "FAIL",
        "errors":errors,"source":"isolated Forge surrogate",
        "real_cpp_jni_fault_gate_registered":True if not errors else False,
        "original_event18_verified":False,
        "original_66_module_parity":False,
    }

if __name__=="__main__":
    report=audit(load(Path(__file__).resolve().parents[1]))
    print(json.dumps(report,indent=2,sort_keys=True))
    raise SystemExit(0 if report["status"]=="PASS" else 2)
