#!/usr/bin/env python3
"""R656: one read-only accepted-log gate for optional fourth Forge Sprint.

The underlying R606/R565 verifier must first validate exact hashes of
the reviewed TEMP staged JAR/DLL, three real native GUI/action receipts,
the 128-tick source/JNI provenance and 66-module inventory. R656 then
requires independent fourth-module consent and native GUI ON/OFF plus
one real C++-proposed Minecraft setSprinting(true) source receipt.
A PASS remains LOG CONSISTENCY, not original injected-client parity.
"""
import argparse
import json
import re
from pathlib import Path
import audit_r543_two_native_trial as field_source
import audit_r654_fourth_native_sprint_action as contract
import verify_r562_three_native_acceptance as artifact
import verify_r606_one_pass_isolated_acceptance as integrated

LABELS={
    "on":"R644_REAL_MINECRAFT_GUISCREEN_SPRINT_NATIVE_ACK",
    "write":"R645_REAL_FORGE_NATIVE_SPRINT_SOURCE_WRITE",
    "close":"R645_FOURTH_SPRINT_GAME_FIELD_OWNER_RETIRED",
}
ABORTS=(
    "R533_NATURAL_JUMP_LOCAL_ABORT",
    "R557_THREE_NATIVE_MENU_SOURCE_ABORT",
    "R548_NO_SLOW_SOURCE_ABORT",
    "R623_SPRINT_NATIVE_READONLY_ABORT",
)
PATTERN=r"(?<![A-Za-z0-9_]){}(?=\s|$)"
def parse_log(log):
    if len(log)>2_000_000 or "\x00" in log:
        raise ValueError("unbounded/binary fourth-native session trace")
    events={kind:[] for kind in LABELS}
    errors=[]
    for line_no,line in enumerate(log.splitlines(),1):
        for marker in ABORTS:
            if re.search(PATTERN.format(re.escape(marker)),line):
                errors.append("line %d aborted source: %s"%(line_no,marker))
        found=[]
        for kind,marker in LABELS.items():
            pos=re.search(PATTERN.format(re.escape(marker)),line)
            if pos:found.append((kind,pos))
        if len(found)>1:
            errors.append("line %d merged independent fourth-source event"%line_no)
        elif found:
            kind,pos=found[0]
            fields,dup=field_source.fields(line[pos.end():])
            if dup:errors.append("duplicate fourth source fields "+str(dup))
            events[kind].append((line_no,fields))
    return events,errors

def audit_text(log,preflight,original_world_epoch=None):
    events,errors=parse_log(log)
    props={}
    for line in preflight.splitlines():
        if "=" in line:
            key,value=line.split("=",1)
            if key in props:errors.append("duplicate preflight key "+key)
            props[key]=value
    for key,value in (
        ("R641_FOURTH_NATIVE_SPRINT_PROFILE","True"),
        ("R546_THREE_NATIVE_MODULE_LOCAL_PROFILE","True"),
        ("R565_NATIVE_JNI_TEMP_STAGED","True"),
        ("LOGIN","OFFLINE_DUMMY"),
        ("PROFILE","ISOLATED_TEMPORARY"),
    ):
        if props.get(key)!=value:
            errors.append("missing separately consented fourth profile "+key)
    ack=events["on"]
    if len(ack)!=2:
        errors.append("one source-authenticated Sprint ON and OFF GUI ACK required")
    generation=None
    if len(ack)==2:
        for i,(line,fields) in enumerate(ack):
            requested="1" if i==0 else "0"
            active=requested
            if (fields.get("requested")!=requested or
                fields.get("active")!=active or
                fields.get("clicks")!=str(i+1) or
                fields.get("source")!="vanilla_gui_actionPerformed" or
                fields.get("distinctConsent")!="1"):
                errors.append("fourth JNI gui requested/active ACK mismatch")
            value=fields.get("generation","")
            if not value.isdigit() or int(value)<=0:
                errors.append("fourth JNI GUI world epoch missing")
            elif generation is None:generation=int(value)
            elif int(value)!=generation:errors.append("fourth GUI world epoch changed")
        if ack[0][0]>=ack[1][0]:
            errors.append("fourth Sprint GUI ON must precede OFF")
    if generation is not None and original_world_epoch is not None and (
        generation!=original_world_epoch):
        errors.append("fourth JNI GUI epoch mismatched 128-frame source")
    writes=events["write"]
    if not writes:
        errors.append("no genuine native Sprint source gameplay effect recorded")
    for line,fields in writes:
        if len(ack)==2 and not ack[0][0]<line<ack[1][0]:
            errors.append("Sprint source write outside GUI-on authority")
        if (fields.get("source")!="Forge_PlayerTick_END" or
            fields.get("nativeActive")!="1" or
            fields.get("requested")!="1" or
            fields.get("beforeSprinting")!="0" or
            fields.get("afterSprinting")!="1" or
            fields.get("keyInjected")!="0" or
            fields.get("distinctConsent")!="1"):
            errors.append("source did not acknowledge a native-only Sprint field write")
        if (generation is not None and
            fields.get("generation")!=str(generation)):
            errors.append("Sprint game field write belongs to another world")
        source_ms=fields.get("sourceMs","")
        if not source_ms.isdigit() or int(source_ms)<=0:
            errors.append("Sprint proposal lacks monotonic source timestamp")
    ts=[int(f.get("sourceMs","0")) for _,f in writes
        if f.get("sourceMs","0").isdigit()]
    if ts!=sorted(set(ts)):
        errors.append("repeated/rewound fourth module source timestamps")
    closes=events["close"]
    if len(closes)!=1:
        errors.append("exactly one source-safe fourth module retirement required")
    else:
        line,fields=closes[0]
        if len(ack)==2 and line<=ack[1][0]:
            errors.append("fourth action owner retired before last native GUI ACK")
        if (not fields.get("writtenSprinting","").isdigit() or
            int(fields.get("writtenSprinting","0"))<len(writes) or
            fields.get("distinctConsent")!="1"):
            errors.append("fourth native action retirement count missing")
    return {
        "schema":1,
        "status":"PASS" if not errors else "FAIL",
        "checks":"R656_SEPARATELY_CONSENTED_FOURTH_SPRINT_NATIVE_FORGE_SOURCE",
        "errors":errors,
        "gui_ack_count":len(ack),
        "sprint_source_write_count":len(writes),
        "world_generation":generation,
        "original_game_client_parity_verified":False,
        "hardware_input_attested":False,
        "all_66_modules_reconstructed":False,
    }

def verify(root,expected_sha,repository_root=None):
    root=Path(root).resolve()
    repo=(Path(repository_root).resolve() if repository_root else
          Path(__file__).resolve().parents[1])
    baseline=integrated.verify(root,expected_sha,repo)
    preflight=artifact.read_text(root/"R207_INDEPENDENT_FORGE_PREFLIGHT.txt")
    source=artifact.read_text(root/"r207-forge-stdout.log")
    probe=audit_text(source,preflight)
    native_contract=contract.audit(contract.load(repo))
    errors=list(baseline["errors"])
    errors.extend("R656: "+problem for problem in probe["errors"])
    errors.extend("R654: "+problem for problem in native_contract["errors"])
    if baseline["status"]!="PASS":
        errors.append("three-module and read-only source baseline incomplete")
    if native_contract["status"]!="PASS":
        errors.append("fourth source/GUI/JNI/game action source contract incomplete")
    epoch=baseline.get("subchecks",{}).get("three_native_and_world_source_receipts")
    # Do NOT infer epoch from a generic PASS string. The strict R600
    # audit is invoked again here for the numeric native source epoch.
    import audit_r600_consolidated_source_session as full_source
    source_proof=full_source.audit(source)
    if source_proof["status"]!="PASS":
        errors.append("failed original-world source epoch review")
    observed_epoch=source_proof.get("world_input_generation")
    if observed_epoch is None or probe["world_generation"]!=observed_epoch:
        errors.append("fourth module GUI epoch not tied to same source world")
    return {
        "schema":1,
        "status":"PASS" if not errors else "FAIL",
        "checks":"R656_ONE_PASS_FOURTH_NATIVE_SPRINT_LOCAL_SOURCE_ACCEPTANCE",
        "subchecks":{
            "r606_base_integrated":baseline["status"],
            "r654_fourth_source_contract":native_contract["status"],
            "r656_extra_consent_sprint_field_effect":probe["status"],
        },
        "errors":errors,
        "source_sprint_writes":probe["sprint_source_write_count"],
        "trial_native_action_modules":4,
        "original_gameplay_modules_verified":0,
        "original_client_attested":False,
        "physical_input_proven":False,
        "all_66_modules_reconstructed":False,
        "installation_performed":False,
    }

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance-root",type=Path,required=True)
    parser.add_argument("--expected-jar-sha256",required=True)
    parser.add_argument("--repository-root",type=Path)
    parser.add_argument("--json-out",type=Path)
    args=parser.parse_args()
    result=verify(
        args.instance_root,args.expected_jar_sha256,args.repository_root)
    text=json.dumps(result,sort_keys=True,indent=2)
    if args.json_out:args.json_out.write_text(text+"\n",encoding="utf-8")
    print(text)
    if result["status"]!="PASS":raise SystemExit(2)
if __name__=="__main__":main()
