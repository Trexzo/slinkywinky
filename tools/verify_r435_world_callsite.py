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
    if len(phases)<10 or len(phases)>2000 or len(phases)%2:
        raise ValueError("R435 callsite pair count")
    for i,line in enumerate(phases):
        expected=PRE if i%2==0 else POST
        if not line.endswith(expected):
            raise ValueError("R435 callsite pair order")
    if log.index(PRE)<log.index(WOVEN) or log.rindex(POST)>log.index(CLEAN):
        raise ValueError("R435 callsite outside admitted source lifetime")
    if "event18=SIMULATED" not in log or "original_injector=NOT_TESTED" not in log:
        raise ValueError("R435 false original-runtime provenance")
    if "BUILD SUCCESSFUL" not in log:
        raise ValueError("R435 real Forge launch did not finish")
    return "R435_REAL_FORGE_189_RUN_TICK_WORLD_CALLSITE_PASS pairs="+str(len(phases)//2)
def fixture():
    return "\n".join((AGENT,WOVEN,WORLD,
                      PRE,POST,ACTION,PRE,POST,PRE,POST,
                      PRE,POST,PRE,POST,PRE,POST,CLEAN,
                      "event18=SIMULATED","original_injector=NOT_TESTED",
                      "BUILD SUCCESSFUL"))
def selftest():
    ok=fixture()
    assert validate(ok).endswith("pairs=6")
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
        ok.replace(PRE+"\n"+POST,POST+"\n"+PRE,1),
        ok.replace(CLEAN,CLEAN+"\n"+PRE+"\n"+POST),
        ok.replace(PRE+"\n"+POST,"",4),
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
