#!/usr/bin/env python3
"""R553: log consistency only for one isolated R546 three-module session.

This cannot attest physical input or original-client identity; it never
launches Minecraft, performs JNI operations, or writes game files.
"""
import argparse
import json
import re
from pathlib import Path
import audit_r543_two_native_trial as two

AGENT="R546_THREE_NATIVE_AGENT_ADMITTED"
GUI="R549_REAL_MINECRAFT_GUISCREEN_NO_SLOW_NATIVE_ACK"
WRITE="R548_REAL_MINECRAFT_PRECONSUME_NO_SLOW_NATIVE_WRITE"
RETIRE="R546_THREE_MODULE_NO_SLOW_OWNER_RETIRED"
OPENED="R549_REAL_NO_SLOW_GUI_OPENED"
ABORTS=("R548_NO_SLOW_SOURCE_ABORT","R548_NO_SLOW_CLEANUP_UNCERTAIN",
        "R549_NO_SLOW_NATIVE_GUI_DENIED")
LABELS=(AGENT,GUI,WRITE,RETIRE,OPENED)

def parse(text):
    if len(text)>2_000_000 or "\x00" in text:
        raise ValueError("unbounded or binary session")
    events=[]
    errors=[]
    for number,line in enumerate(text.splitlines(),1):
        for label in ABORTS:
            if re.search(r"(?<![A-Za-z0-9_])"+re.escape(label)+r"(?=\s|$)",line):
                errors.append("line %d includes abort: %s"%(number,label))
        found=[]
        for label in LABELS:
            match=re.search(
                r"(?<![A-Za-z0-9_])"+re.escape(label)+r"(?=\s|$)",line)
            if match:
                found.append((label,match))
        if len(found)>1:
            errors.append("line %d merges distinct source receipts"%number)
        elif found:
            label,marker=found[0]
            values,duplicates=two.fields(line[marker.end():])
            if duplicates:
                errors.append("line %d contains duplicate fields"%number)
            events.append((number,label,values))
    return events,errors

def audit(text):
    baseline=two.audit(text)
    events,errors=parse(text)
    if baseline["status"]!="PASS":
        errors.append("underlying two-native R545 session inconsistent")
    by=lambda label:[v for v in events if v[1]==label]
    for name in (AGENT,RETIRE):
        if len(by(name))!=1:
            errors.append("%s must occur exactly once"%name)
    if len(by(OPENED))<1:
        errors.append("No Slow source GUI not opened")
    if len(by(GUI))!=2:
        errors.append("No Slow requires one native ON and one OFF GUI receipt")
    if not by(WRITE):
        errors.append("no pre-consumption native movement action observed")

    def get_ack(flag):
        chosen=[e for e in by(GUI) if e[2].get("requested")==flag]
        if len(chosen)!=1:
            errors.append("No Slow missing/duplicated requested="+flag)
            return None
        e=chosen[0]
        if e[2].get("active")!=flag or (
            e[2].get("source")!="vanilla_gui_actionPerformed"):
            errors.append("No Slow native GUI source or active flag invalid")
        return e

    on=get_ack("1")
    off=get_ack("0")
    native_epoch=None
    if on and off:
        native_epoch=on[2].get("generation")
        if (not native_epoch or not native_epoch.isdigit() or
            int(native_epoch)<=0 or off[2].get("generation")!=native_epoch):
            errors.append("No Slow owner source world epoch inconsistent")
        if on[0]>=off[0]:
            errors.append("No Slow OFF before ON")
    if by(AGENT) and on and by(AGENT)[0][0]>=on[0]:
        errors.append("source Javaagent not armed before GUI ON")
    if by(OPENED) and on and min(x[0] for x in by(OPENED))>=on[0]:
        errors.append("No Slow GUI callback precedes original GUI open")

    # Must agree with BOTH other first-party JNI owners, not only itself.
    jump_on=re.search(
        r"(?<![A-Za-z0-9_])"+re.escape(two.JUMP_ACK)+r"\s+([^\n]*)",
        text)
    hit_on=re.search(
        r"(?<![A-Za-z0-9_])"+re.escape(two.HIT_ACK)+r"\s+([^\n]*)",
        text)
    if on and (not jump_on or not hit_on):
        errors.append("no independent source owner epoch references")
    elif on:
        for match in (jump_on,hit_on):
            props,_=two.fields(match.group(1))
            if props.get("generation")!=native_epoch:
                errors.append("three JNI module world epochs diverged")

    last_ms=0
    for line,_,fields in by(WRITE):
        if on and off and not (on[0]<line<off[0]):
            errors.append("No Slow gameplay field action outside ON/OFF lifetime")
        if fields.get("worldEpoch")!=native_epoch:
            errors.append("No Slow source write belongs to another world")
        if fields.get("source")!="EntityPlayerSP_onLivingUpdate_postSlow":
            errors.append("No Slow lacks exact pre-consumption source")
        ms=fields.get("sourceMs","")
        if not ms.isdigit() or int(ms)<=last_ms:
            errors.append("No Slow source time repeated, missing or unordered")
        else:
            last_ms=int(ms)
        try:
            before=float(fields.get("beforeForward","nan"))
            after=float(fields.get("afterForward","nan"))
            before_strafe=float(fields.get("beforeStrafe","nan"))
            after_strafe=float(fields.get("afterStrafe","nan"))
            import math
            axes=(before,after,before_strafe,after_strafe)
            if (not all(math.isfinite(x) and abs(x)<=32 for x in axes) or
                (abs(before-after)<1e-5 and
                 abs(before_strafe-after_strafe)<1e-5)):
                errors.append("No Slow two-axis movement outcome unsupported")
        except ValueError:
            errors.append("No Slow movement field receipt malformed")

    if by(RETIRE):
        line,_,fields=by(RETIRE)[0]
        count=fields.get("preConsumeWrites","")
        if not count.isdigit() or int(count)!=len(by(WRITE)):
            errors.append("No Slow retirement field-write count diverges")
        if off and line<=off[0]:
            errors.append("No Slow owner retired before native OFF")
        if by(WRITE) and line<=max(e[0] for e in by(WRITE)):
            errors.append("No Slow owner retired before final game action")
    return {
        "schema":1,"status":"PASS" if not errors else "FAIL",
        "checks":"R553_THREE_NATIVE_FORGE_SOURCE_LOG_CONSISTENCY",
        "two_native_baseline_status":baseline["status"],
        "no_slow_source_writes":len(by(WRITE)),
        "no_slow_native_gui_acks":len(by(GUI)),
        "errors":errors,
        "original_minecraft_attested":False,
        "physical_input_proven":False,
        "original_runtime_parity_verified":False,
        "all_66_modules_reconstructed":False,
        "user_supervised_session_required":True
    }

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
