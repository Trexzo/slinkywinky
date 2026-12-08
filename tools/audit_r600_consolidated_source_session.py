#!/usr/bin/env python3
"""R600: one pass over actual isolated Forge session source receipts.

This is consistency validation of text plus the R553 three-native
baseline, not original-client binary attestation or physical-key proof.
"""
import argparse
import json
import re
from pathlib import Path
import audit_r553_three_native_trial as three
import audit_r543_two_native_trial as legacy

LABELS={
    "armed":"R586_WORLD_INPUT_READONLY_ARMED",
    "frame":"R589_WORLD_INPUT_NATIVE_FAMILY_READONLY_RECEIPT",
    "retire":"R590_SOURCE_WORLD_FAMILY_READONLY_RETIRED",
    "render":"R581_NO_HURT_CAM_FORGE_RENDER_READ_ONLY_PASS",
    "effects":"R581_ANTI_DEBUFF_PLAYER_FIELDS_READ_ONLY_PASS",
    "sprintReady":"R620_SPRINT_NATIVE_READONLY_ARMED",
    "sprintPass":"R623_REAL_FORGE_SPRINT_NATIVE_READONLY_PASS",
    "sprintRetire":"R623_REAL_FORGE_SPRINT_NATIVE_READONLY_RETIRED",
}
ABORTS=(
    "R586_WORLD_INPUT_READONLY_ABORT",
    "R586_WORLD_INPUT_READONLY_CLEANUP_UNCERTAIN",
    "R581_TWO_SOURCE_OBSERVATION_ABORT",
    "R581_TWO_SOURCE_CLEANUP_UNCERTAIN",
    "R557_THREE_NATIVE_MENU_SOURCE_ABORT",
    "R623_SPRINT_NATIVE_READONLY_ABORT",
    "R623_SPRINT_NATIVE_CLEANUP_UNCERTAIN",
)
COUNTERS=(
    "motion","itemUse","entityTarget","blockTarget",
    "blindness","jumpCooldown","grounded","denied",
)
MASK_FIELDS={
    "motion":4,"itemUse":8,"blindness":16,
    "jumpCooldown":32,"grounded":64,
}
FNV_OFFSET=0xcbf29ce484222325
FNV_PRIME=0x100000001b3
MASK64=(1<<64)-1

def parse_masks(fields,expected_frames):
    """Independently verify bounded actual source category counts.

    Only low-entropy source categories are retained; a PASS here
    cannot establish physical input or commercial-client origin.
    """
    raw=fields.get("maskTrace","")
    if len(raw)!=2*expected_frames or not re.fullmatch(
            r"[0-9a-f]{2,256}",raw):
        raise ValueError("missing or malformed bounded source maskTrace")
    values=[int(raw[i:i+2],16) for i in range(0,len(raw),2)]
    if any((value&128) or (value&3)==3 for value in values):
        raise ValueError("unknown source family flags or target kind")
    digest=FNV_OFFSET
    for value in values:
        digest=((digest^value)*FNV_PRIME)&MASK64
    if fields.get("maskHash")!=format(digest,"x"):
        raise ValueError("bounded source maskHash mismatch")
    counts={key:sum(1 for value in values if value&bit)
            for key,bit in MASK_FIELDS.items()}
    counts["entityTarget"]=sum(1 for value in values if value&3==2)
    counts["blockTarget"]=sum(1 for value in values if value&3==1)
    counts["denied"]=0
    return raw,counts

def parse_sprint_mask(fields,world_mask,expected_frames):
    """Independently join per-tick C++ Sprint JNI to original Forge input.

    Bit0: vanilla sprint key memory; bit1: JNI proposed Sprint key;
    bit2: any Minecraft movement input; bit3: item-use phase.
    The latter two MUST match the separate world-input frame-by-frame.
    """
    raw=fields.get("sprintMaskTrace","")
    if len(raw)!=2*expected_frames or not re.fullmatch(
            r"[0-9a-f]{2,256}",raw):
        raise ValueError("missing/invalid bounded native Sprint maskTrace")
    values=[int(raw[i:i+2],16) for i in range(0,len(raw),2)]
    if any(value&~15 for value in values):
        raise ValueError("unknown real-source JNI Sprint mask flags")
    digest=FNV_OFFSET
    for value in values:
        digest=((digest^value)*FNV_PRIME)&MASK64
    if fields.get("sprintMaskHash")!=format(digest,"x"):
        raise ValueError("real Sprint JNI source maskHash mismatch")
    if len(world_mask)!=len(raw):
        raise ValueError("world input/Sprint JNI frame counts differ")
    world=[int(world_mask[i:i+2],16)
           for i in range(0,len(world_mask),2)]
    for index,(native,game) in enumerate(zip(values,world),1):
        if (native&12)!=(game&12):
            raise ValueError(
                "real native Sprint source diverged from Forge movement/item "+
                "at tick "+str(index))
    counts={
        "nativeProposed":sum(bool(v&2) for v in values),
        "sprintKeyMemory":sum(bool(v&1) for v in values),
        "proposalsDiffer":sum(bool(v&1)!=bool(v&2) for v in values),
        "motion":sum(bool(v&4) for v in values),
        "itemUse":sum(bool(v&8) for v in values),
    }
    for name,value in counts.items():
        if int_field(fields,name)!=value:
            raise ValueError(
                "Sprint native read-only receipt counter mismatch: "+name)
    return raw

def int_field(data,key):
    value=data.get(key,"")
    if not re.fullmatch(r"[0-9]+",value):
        raise ValueError("missing/invalid unsigned source field "+key)
    return int(value)
def parse(text):
    if len(text)>2_000_000 or "\x00" in text:
        raise ValueError("binary/oversized source log refused")
    events={kind:[] for kind in LABELS}
    errors=[]
    for number,line in enumerate(text.splitlines(),1):
        for abort in ABORTS:
            if re.search(r"(?<![A-Za-z0-9_])"+re.escape(abort)+r"(?=\s|$)",line):
                errors.append("line %d source failure: %s"%(number,abort))
        found=[]
        for kind,marker in LABELS.items():
            pos=re.search(
                r"(?<![A-Za-z0-9_])"+re.escape(marker)+r"(?=\s|$)",
                line)
            if pos:found.append((kind,pos))
        if len(found)>1:
            errors.append("line %d merges independent source markers"%number)
        elif found:
            kind,pos=found[0]
            values,duplicates=legacy.fields(line[pos.end():])
            if duplicates:
                errors.append("line %d duplicate fields"%number)
            events[kind].append((number,values))
    return events,errors

def audit(text):
    baseline=three.audit(text)
    events,errors=parse(text)
    if baseline["status"]!="PASS":
        errors.append("R553 three-native original GUI/source log incomplete")
    for kind in ("armed","retire","render","effects",
                 "sprintReady","sprintPass","sprintRetire"):
        if len(events[kind])!=1:
            errors.append(kind+" must have exactly one source receipt")
    frames=events["frame"]
    if len(frames)!=4:
        errors.append("bounded world timeline must have four receipts")
    counts=[]
    previous_trace=""
    epoch=None
    previous=-1
    for line,fields in frames:
        try:
            n=int_field(fields,"frames")
            generation=int_field(fields,"generation")
            if epoch is None:epoch=generation
            if generation<=0 or epoch!=generation:
                errors.append("world source generation diverged")
            if n not in (32,64,96,128) or n<=previous:
                errors.append("bounded source window out of order")
            if fields.get("source")!="Forge_PlayerTick_END" or (
                fields.get("gameplayWrites")!="0" or
                fields.get("physicalKeysAttested")!="0"):
                errors.append("source callback or read-only flags incorrect")
            if not re.fullmatch(r"[0-9a-f]{8,16}",fields.get("digest","")):
                errors.append("missing deterministic bounded source digest")
            counter={key:int_field(fields,key) for key in COUNTERS}
            trace,recomputed=parse_masks(fields,n)
            if trace[:len(previous_trace)]!=previous_trace:
                errors.append("bounded source mask prefix changed between windows")
            previous_trace=trace
            if any(counter[key]!=recomputed[key] for key in COUNTERS):
                errors.append("source family counter disagrees with frame masks")
            if counter["denied"]!=0:
                errors.append("source sampler accepted prior refused events")
            if any(value>n for value in counter.values()):
                errors.append("source witness counters exceed admitted frames")
            if counts and any(counter[key]<counts[-1][key] for key in COUNTERS):
                errors.append("source counter regressed across snapshots")
            counts.append(counter)
            previous=n
        except ValueError as bad:errors.append(str(bad))
    if [int(v[1].get("frames","-1")) for v in frames]!=[32,64,96,128]:
        errors.append("source observation windows must be 32,64,96,128")
    if events["armed"] and frames:
        line,fields=events["armed"][0]
        if (line>=frames[0][0] or
            fields.get("nativeModuleWrites")!="0" or
            fields.get("source")!="Forge_PlayerTick_END"):
            errors.append("untrusted world observation bootstrap")
    if events["retire"]:
        line,fields=events["retire"][0]
        try:
            end=int_field(fields,"frames")
            final_generation=int_field(fields,"generation")
            if (end!=128 or final_generation!=epoch or
                fields.get("reason")!="bounded_128_source_ticks" or
                fields.get("gameFieldWrites")!="0" or
                fields.get("originalNativeModuleParity")!="UNVERIFIED"):
                errors.append("source retirement incorrectly attested")
            if frames and line<=frames[-1][0]:
                errors.append("world observer retired before final receipt")
            if counts and any(int_field(fields,key)!=counts[-1][key]
                              for key in COUNTERS):
                errors.append("world observer retirement counters drift")
            trace,recomputed=parse_masks(fields,end)
            if trace!=previous_trace or any(
                    int_field(fields,key)!=recomputed[key]
                    for key in COUNTERS):
                errors.append("retired source mask does not match final window")
        except ValueError as bad:errors.append(str(bad))
    for name,key,value,minimum in (
        ("render","source","FML_RenderTick_START_END",8),
        ("effects","source","FML_PlayerTick_END",8),
    ):
        for line,fields in events[name]:
            number="renderPairs" if name=="render" else "playerTicks"
            try:
                if int_field(fields,number)<minimum:
                    errors.append(name+" original source under-sampled")
            except ValueError as bad:errors.append(str(bad))
            if fields.get(key)!=value or fields.get("gameplayWrites")!="0":
                errors.append(name+" original source/write flags invalid")
            original="originalHook" if name=="render" else "originalEvent18"
            if fields.get(original)!="UNVERIFIED":
                errors.append(name+" falsely attests original module hook")
    sprintReady=events["sprintReady"]
    sprintPass=events["sprintPass"]
    sprintRetire=events["sprintRetire"]
    if sprintReady and sprintPass and sprintRetire:
        if not (sprintReady[0][0]<sprintPass[0][0]<
                sprintRetire[0][0]):
            errors.append("real C++ Sprint owner admission must precede proposals/retirement")
        ready=sprintReady[0][1]
        if (ready.get("nativePolicyRequested")!="1" or
            ready.get("gameWrites")!="0" or
            ready.get("source")!="Forge_PlayerTick_END"):
            errors.append("native Sprint source bootstrap invalid")
        _,observed=sprintPass[0]
        _,retired=sprintRetire[0]
        try:
            n=int_field(observed,"samples")
            generation=int_field(observed,"generation")
            proposed=int_field(observed,"nativeProposed")
            key=int_field(observed,"sprintKeyMemory")
            differs=int_field(observed,"proposalsDiffer")
            denied=int_field(observed,"denied")
            sprint_mask=parse_sprint_mask(observed,previous_trace,n)
            if n!=128 or generation!=epoch or denied!=0:
                errors.append("native Sprint source frames/epoch incorrect")
            if (proposed>n or key>n or
                differs<abs(proposed-key) or
                differs>min(proposed+key,2*n-proposed-key) or
                (proposed+key-differs)%2):
                errors.append("native Sprint proposal/key-memory comparison impossible")
            for name in ("generation","samples","nativeProposed",
                         "sprintKeyMemory","proposalsDiffer","denied",
                         "motion","itemUse","sprintMaskTrace",
                         "sprintMaskHash"):
                if retired.get(name)!=observed.get(name):
                    errors.append("Sprint JNI source retirement state mismatch: "+name)
            if (observed.get("readOnly")!="1" or
                observed.get("gameAction")!="0" or
                observed.get("originalSprintParity")!="UNVERIFIED" or
                observed.get("source")!="Forge_PlayerTick_END"):
                errors.append("native Sprint source falsely asserts original gameplay")
            if (retired.get("reason")!="bounded_128_native_sources" or
                retired.get("nativeOwnerClosed")!="1" or
                retired.get("gameWrites")!="0"):
                errors.append("Sprint read-only C++ JNI owner not safely retired")
        except ValueError as bad:errors.append(str(bad))
    return {
        "schema":1,"status":"PASS" if not errors else "FAIL",
        "checks":"R600_CONSOLIDATED_THREE_NATIVE_PLUS_WORLD_SOURCES",
        "three_native_baseline":baseline["status"],
        "world_input_frames_verified":len(frames),
        "world_input_generation":epoch,
        "read_only_observers":["renderer","potion_fields",
                               "world_input","real_cpp_sprint_policy"],
        "errors":errors,
        "physical_input_proven":False,
        "commercial_original_client_attested":False,
        "additional_gameplay_modules_reconstructed":0,
        "all_66_modules_reconstructed":False,
    }

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--log",required=True,type=Path)
    parser.add_argument("--json-out",type=Path)
    args=parser.parse_args()
    result=audit(args.log.read_text(encoding="utf-8",errors="replace"))
    payload=json.dumps(result,sort_keys=True,indent=2)
    if args.json_out:args.json_out.write_text(payload+"\n",encoding="utf-8")
    print(payload)
    if result["status"]!="PASS":raise SystemExit(2)

if __name__=="__main__":main()
