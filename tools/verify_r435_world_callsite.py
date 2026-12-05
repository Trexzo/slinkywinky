#!/usr/bin/env python3
"""R435 real Minecraft runTick callsite log evidence, not original Slinky."""
import argparse
from pathlib import Path
AGENT="R435_ISOLATED_JAVA8_AGENT_ADMITTED"
WOVEN="R435_EXACT_RUN_TICK_WORLD_UPDATE_CALLSITE_WOVEN"
PRE="R435_WORLD_UPDATE_CALLSITE_PRE"
POST="R435_WORLD_UPDATE_CALLSITE_POST"
WORLD="R416_REAL_SINGLEPLAYER_WORLD_READY"
ACTION="R416_SAME_JNI_OWNER_REAL_FIELDS_PASS"
CLEAN="R416_GUI_TO_REAL_WORLD_CLEAN_SHUTDOWN_PASS"
BAD=("R435_RUN_TICK_CALLSITE_REFUSED","BUILD FAILED",
     "original_event18=VERIFIED","original_injector=VERIFIED")
def validate(log):
    for bad in BAD:
        if bad in log:raise ValueError("R435 refused "+bad)
    for marker in (AGENT,WOVEN,WORLD,ACTION,CLEAN):
        if log.count(marker)!=1:raise ValueError("R435 missing/duplicate "+marker)
    if not (log.index(AGENT)<log.index(WOVEN)<log.index(WORLD)<
            log.index(ACTION)<log.index(CLEAN)):
        raise ValueError("R435 admission/owner/clean lifecycle misordered")
    phases=[line.strip() for line in log.splitlines()
            if PRE in line or POST in line]
    # R460: the four actual native world-phase ticks can be terminal.
    # Require four complete source-origin pairs, not a fifth tick after
    # Minecraft has already shut down cleanly.
    if len(phases)<8 or len(phases)>2000 or len(phases)%2:
        raise ValueError("R435 callsite pair count")
    for i,line in enumerate(phases):
        expected=PRE if i%2==0 else POST
        if not (line.endswith(expected) and
                "[Client thread/INFO]" in line and
                "[net.minecraft.client.Minecraft:runTick:" in line):
            raise ValueError("R435 non-client/non-runTick or misordered call pair")
    # Minecraft's clientTick.END can perform in-world actions and request
    # shutdown, while the enclosing runTick is still finishing. Do NOT
    # assume a marker after that request means a stale world or JNI owner.
    if log.index(PRE)<log.index(WOVEN) or log.rindex(POST)>log.index("BUILD SUCCESSFUL"):
        raise ValueError("R435 callsite outside actual JVM build/launch")
    if not (log.index(PRE)<log.index(ACTION)<log.rindex(POST)):
        raise ValueError("R435 no callsite activity around local world action")
    if "event18=SIMULATED" not in log or "original_injector=NOT_TESTED" not in log:
        raise ValueError("R435 false original-runtime provenance")
    if "BUILD SUCCESSFUL" not in log:
        raise ValueError("R435 real Forge launch did not finish")
    return "R435_REAL_FORGE_189_RUN_TICK_WORLD_CALLSITE_PASS pairs="+str(len(phases)//2)
def fixture():
    hit=lambda v:"[16:53:15] [Client thread/INFO]: [net.minecraft.client.Minecraft:runTick:2089]: "+v
    return "\n".join((AGENT,WOVEN,
        hit(PRE),hit(POST),WORLD,ACTION,
        hit(PRE),hit(POST),hit(PRE),hit(POST),hit(PRE),hit(POST),
        CLEAN,hit(PRE),hit(POST),hit(PRE),hit(POST),hit(PRE),hit(POST),
        "event18=SIMULATED","original_injector=NOT_TESTED",
        "BUILD SUCCESSFUL"))
def selftest():
    ok=fixture()
    assert validate(ok).endswith("pairs=7")
    # Four complete pairs suffice when the world closes at tick four.
    seen=0
    terminal_lines=[]
    for line in ok.splitlines():
        if PRE in line or POST in line:
            seen+=1
            if seen>8:continue
        terminal_lines.append(line)
    terminal="\n".join(terminal_lines)
    assert seen==14 and validate(terminal).endswith("pairs=4")
    # Three complete pairs still cannot establish native four-tick action.
    incomplete="\n".join(line for line in terminal_lines
        if not (PRE in line or POST in line)) + "\nBUILD SUCCESSFUL"
    try:validate(incomplete)
    except ValueError:pass
    else:raise AssertionError("R460 accepted missing callsite pairs")
    bad=[
        ok.replace(AGENT,"ABSENT"),
        ok.replace(WOVEN,"ABSENT"),
        ok.replace(WORLD,"ABSENT"),
        ok.replace(ACTION,"ABSENT"),
        ok.replace(CLEAN,"ABSENT"),
        ok.replace(WOVEN,WOVEN+"\n"+WOVEN),
        ok.replace(PRE,POST,1),
        ok.replace(POST,PRE,1),
        ok.replace(ACTION,ACTION+"\n"+ACTION),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED"),
        ok.replace("event18=SIMULATED","original_event18=VERIFIED"),
        ok.replace("original_injector=NOT_TESTED","original_injector=VERIFIED"),
        ok.replace("BUILD SUCCESSFUL",""),
        ok.replace(PRE+"\n",POST+"\n",1),
        ok.replace(CLEAN,CLEAN+"\n"+PRE+"\n"+POST),
        ok.replace("[Client thread/INFO]","[Worker thread/INFO]",1),
        ok.replace("[net.minecraft.client.Minecraft:runTick:",
                   "[other.Forged:runTick:",1),
        ok.replace("BUILD SUCCESSFUL","BUILD SKIPPED"),
        ok.replace(PRE,"R435_UNRELATED_PRE",1),
        ok.replace(POST,"R435_UNRELATED_POST",1),
    ]
    for i,forged in enumerate(bad):
        try:validate(forged)
        except ValueError:continue
        raise AssertionError("R435 forged evidence accepted "+str(i))
    print("R435_RUN_TICK_EVIDENCE_%d_NEGATIVE_CONTROLS_PASS"%len(bad))
if __name__=="__main__":
    cmd=argparse.ArgumentParser()
    args=cmd.add_mutually_exclusive_group(required=True)
    args.add_argument("--selftest",action="store_true")
    args.add_argument("--log",type=Path)
    p=cmd.parse_args()
    if p.selftest:selftest()
    else:print(validate(p.log.read_text(encoding="utf-8",errors="replace")))
