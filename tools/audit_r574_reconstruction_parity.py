#!/usr/bin/env python3
"""R574: evidence inventory for 66 target native modules, never a parity claim.

The canonical MODULE_MATRIX remains authoritative. Source files and JNI
tests are integration candidates only. This gate intentionally refuses to
promote *any* candidate to original-gameplay parity automatically.
"""
import argparse
import hashlib
import json
import re
from collections import Counter
from pathlib import Path

TARGET_COUNT=66
DESCRIPTOR_COUNT=67
CATEGORIES={"block":7,"combat":17,"move":10,"utility":18,"visual":15}
EXCLUDED={"chest_stealer"}
# Representative source/gameplay integration candidates, not validated
# original-Slinky runtime functionality. Each must reference real files.
SOURCE_CANDIDATES={
    "no_jump_delay":(
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR533NaturalJumpTrial.java",
        "java/dev/slinkywinky/R533NaturalJumpLease.java",
    ),
    "no_slow":(
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/R214NoSlowHook.java",
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR533NaturalJumpTrial.java",
    ),
    "no_hit_delay":(
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR537NoHitDelayTrial.java",
        "java/dev/slinkywinky/R536NoHitDelayNative.java",
    ),
    "anti_debuff":(
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR391NativeAntiDebuffWorldTrial.java",
        "java/dev/slinkywinky/NativeAntiDebuffFieldBridge.java",
        "java/dev/slinkywinky/R665FifthNativeAntiDebuffProfile.java",
        "java/dev/slinkywinky/R666OwnedAntiDebuffSourceActions.java",
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeAntiDebuffFieldPort.java",
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR581TwoSourceReadOnlyTrial.java",
    ),
    "no_hurt_cam":(
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeNoHurtCamRenderTrial.java",
        "loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderTrial.java",
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR581TwoSourceReadOnlyTrial.java",
    ),
    "sprint":(
        "loader/java/dev/slinkywinky/instrument/OriginalVanillaSprintMovementReader.java",
        "java/dev/slinkywinky/SprintObservationProbe.java",
        "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR623RealSprintNativeReadOnlyTrial.java",
        "java/dev/slinkywinky/R620NativeSprintSourceLease.java",
    ),
}
# These modules have only original client WORLD SIGNALS now. Such data
# is useful for source discovery but it is NOT a module action, JNI
# implementation, live reconstruction, or original-behavior parity.
EXPECTED_SOURCE_CANDIDATES=frozenset(SOURCE_CANDIDATES)
# Mutating the ledger's source-candidate inventory cannot add gameplay
# integration status to an unverified read-only module.
READ_ONLY_WORLD_SIGNALS={
    "aim_assist":("entity_target_ray","position","health"),
    "reach":("entity_target_ray","target_distance","position"),
    "weapons":("held_item_id","item_use","entity_target_ray"),
    "clutch":("block_target_ray","position","on_ground"),
    "strafe":("movement_forward","movement_strafe","on_ground"),
    "auto_tool":("held_item_id","block_target_ray","item_use"),
    "ghost_hand":("block_target_ray","target_distance"),
    "fast_place":("block_target_ray","held_item_id","item_use"),
}
READ_ONLY_WORLD_SOURCE=(
    "experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR586WorldSourceObserver.java",
    "java/dev/slinkywinky/R586WorldSourceTimeline.java",
)
ROW=re.compile(
    r"^\|\s*([a-z]+)\s*\|\s*`([a-z][a-z0-9_]*)`\s*\|\s*([^|]*)\|\s*([^|]*)\|\s*$"
)

def audit(root, text):
    root=Path(root)
    rows=[]
    errors=[]
    for number,line in enumerate(text.splitlines(),1):
        if line.startswith("| ") and "`" in line:
            match=ROW.fullmatch(line)
            if not match:
                errors.append("line %d malformed module inventory entry"%number)
                continue
            category,name,implementation,next_check=match.groups()
            implementation=implementation.strip()
            next_check=next_check.strip()
            if not implementation or not next_check:
                errors.append("module %s has missing implementation or next gate"%name)
            rows.append((category,name,implementation,next_check))
    names=[row[1] for row in rows]
    duplicates=sorted(x for x,n in Counter(names).items() if n>1)
    if duplicates:errors.append("duplicate descriptors: "+",".join(duplicates))
    if len(rows)!=DESCRIPTOR_COUNT:
        errors.append("descriptor count %d (expected 67)"%len(rows))
    by_category=Counter(row[0] for row in rows)
    if dict(by_category)!=CATEGORIES:
        errors.append("native candidate categories drift: "+
                      repr(dict(sorted(by_category.items()))))
    if not EXCLUDED.issubset(names):
        errors.append("descriptor-only chest_stealer missing")
    for category,name,description,next_check in rows:
        if name=="chest_stealer":
            if category!="utility" or description!="Not implemented":
                errors.append("excluded descriptor unexpectedly promoted")
        elif description=="Not implemented":
            errors.append("target module not reconstructed even offline: "+name)
        if re.search(r"(?i)\b(100% reconstructed|original runtime parity pass|full gameplay parity verified)\b",
                     description):
            errors.append("unsupported completed-parity claim: "+name)
    native=[r for r in rows if r[1] not in EXCLUDED]
    if len(native)!=TARGET_COUNT:
        errors.append("native target count %d (expected 66)"%len(native))
    if set(SOURCE_CANDIDATES)!=EXPECTED_SOURCE_CANDIDATES:
        errors.append("unauthorized source candidate promotion/demotion")
    if set(READ_ONLY_WORLD_SIGNALS)&set(SOURCE_CANDIDATES):
        errors.append("read-only world source cannot also count as gameplay integration")
    if len(READ_ONLY_WORLD_SIGNALS)!=8:
        errors.append("unexpected read-only source classification drift")
    for module,proof in SOURCE_CANDIDATES.items():
        if module not in names:
            errors.append("known source candidate missing: "+module)
        for path in proof:
            if not (root/path).is_file():
                errors.append("missing candidate implementation: "+path)
    for module,signals in READ_ONLY_WORLD_SIGNALS.items():
        if module not in names:
            errors.append("read-only source candidate not in target inventory: "+module)
        if not signals:
            errors.append("read-only candidate lacks source signal: "+module)
        for path in READ_ONLY_WORLD_SOURCE:
            if not (root/path).is_file():
                errors.append("missing read-only source code: "+path)
    output=[]
    for category,name,description,next_check in native:
        output.append({
            "category":category,"module":name,
            "stage":("source_integration_candidate"
                     if name in SOURCE_CANDIDATES else
                     "world_source_observation_only"
                     if name in READ_ONLY_WORLD_SIGNALS else
                     "offline_or_experimental_unverified"),
            "source_paths":list(
                SOURCE_CANDIDATES.get(name,
                    READ_ONLY_WORLD_SOURCE if name in READ_ONLY_WORLD_SIGNALS
                    else ())),
            "read_only_world_signals":list(
                READ_ONLY_WORLD_SIGNALS.get(name,())),
            "next_fidelity_gate":next_check,
            "original_gameplay_parity_verified":False,
            "original_runtime_hook_attested":False,
            "source_files_not_sufficient_for_acceptance":True
        })
    digest=hashlib.sha256("\n".join(
        "|".join(row) for row in rows).encode("utf-8")).hexdigest()
    return {
        "schema":1,
        "status":"PASS" if not errors else "FAIL",
        "checks":"R574_CANONICAL_66_NATIVE_MODULE_PARITY_ACCOUNTING",
        "canonical_matrix_sha256":digest,
        "descriptor_candidates":len(rows),
        "excluded_descriptor_only":sorted(EXCLUDED),
        "native_targets":len(native),
        "by_category":dict(sorted(by_category.items())),
        "source_integration_candidates":len(SOURCE_CANDIDATES),
        "world_source_observation_only_candidates":len(READ_ONLY_WORLD_SIGNALS),
        "world_source_observation_only_modules":sorted(READ_ONLY_WORLD_SIGNALS),
        "source_linked_not_original_verified":sorted(SOURCE_CANDIDATES),
        "original_gameplay_parity_verified_count":0,
        "all_66_modules_reconstructed":False,
        "errors":errors,
        "modules":output
    }

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--root",type=Path,default=Path(__file__).resolve().parents[1])
    parser.add_argument("--json-out",type=Path)
    args=parser.parse_args()
    root=args.root.resolve()
    result=audit(root,(root/"docs/MODULE_MATRIX.md").read_text(
        encoding="utf-8"))
    payload=json.dumps(result,sort_keys=True,indent=2)
    if args.json_out:args.json_out.write_text(payload+"\n",encoding="utf-8")
    print(json.dumps({k:v for k,v in result.items() if k!="modules"},
                     indent=2,sort_keys=True))
    raise SystemExit(0 if result["status"]=="PASS" else 2)

if __name__=="__main__":main()
