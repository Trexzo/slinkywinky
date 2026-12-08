#!/usr/bin/env python3
"""R545: conservative audit of a user-supplied R539 isolated Forge 1.8.9 log.

A PASS certifies only log consistency, never hardware provenance or
reconstruction parity. This tool cannot launch Minecraft or attach.
"""
import argparse
import json
import re
from pathlib import Path

JUMP_READY="R533_NATURAL_JUMP_LOCAL_ISOLATION_GATE_PASS"
HIT_READY="R537_NO_HIT_DELAY_REAL_FORGE_MOUSE_SOURCE_READY"
JUMP_ACK="R534_REAL_MINECRAFT_GUISCREEN_JUMP_NATIVE_ACK"
HIT_ACK="R538_REAL_MINECRAFT_GUISCREEN_NO_HIT_NATIVE_ACK"
JUMP_HOPS="R533_NATURAL_JUMP_LOCAL_REPEATED_HOPS_OBSERVED"
HIT_CLEAR="R537_REAL_MINECRAFT_CLICK_COOLDOWN_NATIVE_CLEAR"
JUMP_CLOSE="R533_NATURAL_JUMP_LOCAL_OWNER_RETIRED"
HIT_CLOSE="R537_NO_HIT_DELAY_NATIVE_SOURCE_RETIRED"
ABORTS=(
    "R533_NATURAL_JUMP_LOCAL_ABORT",
    "R533_NATIVE_JUMP_OWNER_CLEANUP_UNCERTAIN",
    "R537_NO_HIT_DELAY_CLIENT_SOURCE_ABORT",
    "R537_NO_HIT_DELAY_MOUSE_SOURCE_ABORT",
    "R537_NATIVE_CLEANUP_UNCERTAIN",
    "R537_MOUSE_OWNER_CLEANUP_UNCERTAIN",
)
KNOWN=(JUMP_READY,HIT_READY,JUMP_ACK,HIT_ACK,JUMP_HOPS,
       HIT_CLEAR,JUMP_CLOSE,HIT_CLOSE)

def fields(line):
    """Parse only the receipt suffix; duplicate keys are never authoritative."""
    parsed={}
    duplicated=[]
    for match in re.finditer(r"\b([A-Za-z][A-Za-z0-9]*)=([^\s]+)",line):
        key=match.group(1)
        if key in parsed:
            duplicated.append(key)
        else:
            parsed[key]=match.group(2)
    return parsed,duplicated

def audit(text):
    # Bound input; direct stdout lines and no opaque network dependence.
    if len(text)>2_000_000 or "\x00" in text:
        raise ValueError("unbounded or binary trace")
    events=[]
    aborts=[]
    errors=[]
    for number,line in enumerate(text.splitlines(),1):
        # Forge stdout may prepend timestamps, but a label must be a whole
        # token. Never parse field-like metadata before the actual receipt.
        matching=[]
        for label in ABORTS:
            if re.search(r"(?<![A-Za-z0-9_])"+re.escape(label)+r"(?=\\s|$)",line):
                aborts.append({"line":number,"label":label})
        for label in KNOWN:
            marker=re.search(
                r"(?<![A-Za-z0-9_])"+re.escape(label)+r"(?=\\s|$)",line)
            if marker is not None:
                matching.append((label,marker))
        if len(matching)>1:
            errors.append("line "+str(number)+" contains multiple receipt labels")
            continue
        if matching:
            label,marker=matching[0]
            values,duplicates=fields(line[marker.end():])
            if duplicates:
                errors.append("line "+str(number)+" duplicate receipt keys: "+
                              ",".join(duplicates))
            events.append((number,label,values))
    if aborts:errors.append("source abort/uncertain cleanup recorded")
    for label in (JUMP_READY,HIT_READY,JUMP_HOPS,JUMP_CLOSE,HIT_CLOSE):
        matches=[e for e in events if e[1]==label]
        if len(matches)!=1:
            errors.append(label+" expected exactly once, got "+str(len(matches)))
    by_label=lambda label:[e for e in events if e[1]==label]
    if not by_label(HIT_CLEAR):
        errors.append('no original-source click cooldown clear recorded')
    def ack_cycle(label):
        items=by_label(label)
        accepted=[]
        for value in ("1","0"):
            choices=[entry for entry in items
                     if entry[2].get("requested")==value and
                        entry[2].get("source")=="vanilla_gui_actionPerformed"]
            if len(choices)!=1:
                errors.append(label+" needs exactly one GUI ACK requested="+value)
            else:accepted.extend(choices)
        if len(items)!=2:
            errors.append(label+" unexpected extra GUI ACK count="+str(len(items)))
        if len(accepted)==2 and not accepted[0][0]<accepted[1][0]:
            errors.append(label+" enable must precede disable")
        if len(accepted)==2:
            if accepted[0][2].get("active")!="1":
                errors.append(label+" enabled state not active")
            if accepted[1][2].get("active")!="0":
                errors.append(label+" disabled state still active")
            if accepted[0][2].get("generation")!=accepted[1][2].get("generation"):
                errors.append(label+" GUI world epoch changed")
        return accepted
    jump=ack_cycle(JUMP_ACK)
    hit=ack_cycle(HIT_ACK)
    for label,requirements in (
        (JUMP_READY,{"unifiedR539":"1","nativeControls":"1",
                     "injectedKeys":"0","userMustToggleF10":"1"}),
        (HIT_READY,{"unifiedR539":"1","nativeOwner":"R536",
                    "mode":"0","defaultEnabled":"0",
                    "syntheticMouse":"0","physicalInput":"notProven"})):
        ready=by_label(label)
        if len(ready)==1:
            for field,value in requirements.items():
                if ready[0][2].get(field)!=value:
                    errors.append(label+" invalid source admission "+field)
    # Both GUI owners must be admitted by the same live isolated world.
    if len(jump)==2 and len(hit)==2:
        epochs=[entry[2].get("generation") for entry in jump+hit]
        if (any(not value or not value.isdigit() or int(value)<=0
                for value in epochs) or len(set(epochs))!=1):
            errors.append("two native GUI owners have inconsistent world epochs")
    for ready_label,ack in ((JUMP_READY,jump),(HIT_READY,hit)):
        ready=by_label(ready_label)
        if len(ready)==1 and len(ack)==2 and ready[0][0]>=ack[0][0]:
            errors.append(ready_label+" emitted after native GUI activation")

    def order(label,ack,close):
        sample=by_label(label)
        retired=by_label(close)
        if len(ack)==2 and sample and len(retired)==1:
            if any(not (ack[0][0]<item[0]<ack[1][0]<retired[0][0])
                   for item in sample):
                errors.append(label+" outside enabled original-owner lifetime")
    order(JUMP_HOPS,jump,JUMP_CLOSE)
    order(HIT_CLEAR,hit,HIT_CLOSE)

    if by_label(JUMP_HOPS):
        j=by_label(JUMP_HOPS)[0][2]
        for k,v in (("sameHeldKey","1"),("nativeOwnerActive","1"),
                    ("source","Forge_PlayerTick_END")):
            if j.get(k)!=v:errors.append("jump witness missing "+k)
        if not (j.get("hops","").isdigit() and int(j["hops"])>=2 and
                j.get("writes","").isdigit() and int(j["writes"])>0):
            errors.append("jump witness must contain repeated hops and writes")
    clicks=by_label(HIT_CLEAR)
    last_event=0
    for _,_,h in clicks:
        for k,v in (("after","0"),("JNIrequested","1"),
                    ("JNIactive","1"),("source","FML_MouseInputEvent")):
            if h.get(k)!=v:errors.append("hit witness missing "+k)
        if not (h.get("before","").isdigit() and int(h["before"])>0 and
                h.get("event","").isdigit() and int(h["event"])>last_event):
            errors.append("hit source event ID missing, repeated or out of order")
        if h.get("event","").isdigit():
            last_event=int(h["event"])
        if len(hit)==2 and h.get("worldEpoch")!=hit[0][2].get("generation"):
            errors.append("hit input source event belongs to another world epoch")
    if by_label(JUMP_CLOSE) and by_label(JUMP_HOPS):
        done=by_label(JUMP_CLOSE)[0][2]
        if not(done.get("hops","").isdigit() and
               done.get("ownedCooldownWrites","").isdigit() and
               int(done["hops"])>=int(by_label(JUMP_HOPS)[0][2].get("hops","0")) and
               int(done["ownedCooldownWrites"])>0):
            errors.append("jump owner retirement counters invalid")
    if by_label(HIT_CLOSE):
        done=by_label(HIT_CLOSE)[0][2]
        if not(done.get("mousePresses","").isdigit() and
               done.get("exactClears","").isdigit() and
               done.get("denied","").isdigit() and
               int(done["exactClears"])==len(clicks) and
               int(done["mousePresses"])==int(done["exactClears"])+int(done["denied"]) and
               (not clicks or int(done["mousePresses"])>=last_event)):
            errors.append("hit owner retirement counters invalid")
    return {"schema":1,"status":"PASS" if not errors else "FAIL",
            "checks":"R545_R539_TWO_NATIVE_SOURCE_SESSION_INTEGRITY",
            "log_line_count":len(text.splitlines()),
            "events_seen":len(events),"distinct_click_clears":len(clicks),
            "abort_count":len(aborts),"errors":errors,
            "original_minecraft_attested":False,
            "physical_input_proven":False,"original_runtime_parity_verified":False,
            "user_supervised_session_required":True}

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--log",required=True,type=Path)
    parser.add_argument("--json-out",type=Path)
    args=parser.parse_args()
    result=audit(args.log.read_text(encoding="utf-8",errors="replace"))
    payload=json.dumps(result,indent=2,sort_keys=True)
    print(payload)
    if args.json_out:args.json_out.write_text(payload+"\n",encoding="utf-8")
    if result["status"]!="PASS":raise SystemExit(2)

if __name__=="__main__":main()
