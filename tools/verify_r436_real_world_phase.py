#!/usr/bin/env python3
"""R436 exact Minecraft 1.8.9 -> first-party native phase JNI receipts."""
import argparse
from pathlib import Path
import re
import verify_r435_world_callsite as r435

LOAD="R436_CI_ONLY_NATIVE_PHASE_LIBRARY_LOADED"
PRE="R436_NATIVE_WORLD_PRE gen="
POST="R436_NATIVE_WORLD_POST gen="
RETIRE="R436_NATIVE_WORLD_PHASE_RETIRED gen="
SUPPRESS="R436_AFTER_REVOKE_SUPPRESSED"
ORIGIN="[Client thread/INFO]"
OWNER="dev.slinkywinky.forgegui.R435RunTickAgent"
PRE_RE=re.compile(r"R436_NATIVE_WORLD_PRE gen=(\d+) tick=(\d+) events=16,17 callbacks=2$")
POST_RE=re.compile(r"R436_NATIVE_WORLD_POST gen=(\d+) tick=(\d+) events=18 skip13=1 callbacks=(2|3)$")
SYNC_RE=re.compile(r"R441_NATIVE_GUI_SELECTION_SYNC_PASS gen=(\d+) tick=(\d+) enabled=(true|false) subscribers=([01]) original_owner=UNVERIFIED$")
PREWORLD_RE=re.compile(r"R442_PREWORLD_GUI_SELECTION_STAGED_PASS enabled=(true|false) native_event18_initial=(true|false) original_callback=UNVERIFIED$")
RETIRE_RE=re.compile(r"R436_NATIVE_WORLD_PHASE_RETIRED gen=(\d+) ticks=(\d+) native_owner=closed$")

def validate(log):
    r435.validate(log)
    # R460: a final Minecraft tick can retire the world and exit before
    # any subsequent callback exists. An explicit suppress receipt remains
    # mandatory whenever post-retirement runTick callbacks are observed.
    if (log.count(LOAD)!=1 or log.count(RETIRE)!=1 or
        log.count(SUPPRESS)>1):
        raise ValueError("R436 missing/duplicate native library or retirement")
    if not (log.index(LOAD)<log.index(r435.WOVEN)<log.index(PRE)<
            log.index(RETIRE)<log.index(r435.CLEAN)<
            log.index("BUILD SUCCESSFUL")):
        raise ValueError("R436 native owner lifecycle order")
    if SUPPRESS in log and not (log.index(r435.CLEAN)<
                                log.index(SUPPRESS)<
                                log.index("BUILD SUCCESSFUL")):
        raise ValueError("R436 post-retire suppression out of order")
    sequence=[]
    for line in log.splitlines():
        # Markers occur only on Minecraft client-thread log output.
        event=None
        if r435.PRE in line:event="mc_pre"
        elif r435.POST in line:event="mc_post"
        elif PRE in line:event="native_pre"
        elif POST in line:event="native_post"
        elif RETIRE in line:event="retire"
        elif SUPPRESS in line:event="suppress"
        if event is None:continue
        if ORIGIN not in line:
            raise ValueError("R436 foreign event owner thread")
        if event.startswith("native_") or event in ("retire","suppress"):
            if OWNER not in line:raise ValueError("R436 forged native phase origin")
        if event.startswith("mc_") and "[net.minecraft.client.Minecraft:runTick:" not in line:
            raise ValueError("R436 forged Minecraft runTick origin")
        sequence.append((event,line.strip()))
    native_pre=[line for event,line in sequence if event=="native_pre"]
    native_post=[line for event,line in sequence if event=="native_post"]
    if len(native_pre)<2 or len(native_pre)>100 or len(native_pre)!=len(native_post):
        raise ValueError("R436 native tick pair count")
    for number,(first,last) in enumerate(zip(native_pre,native_post),1):
        a,b=PRE_RE.search(first),POST_RE.search(last)
        if not a or not b or a.groups()!=b.groups()[:2] or a.groups()!=("1",str(number)):
            raise ValueError("R436 native generation/tick or callback sequence")
        # A registered event18 subscriber is mandatory until an exact
        # native-owner sync explicitly disables it. Subsequent phase
        # dispatch may still complete with only the 16/17 observers.
        earlier=log[:log.index(last)]
        sync_lines=[line for line in earlier.splitlines()
                    if "R441_NATIVE_GUI_SELECTION_SYNC_PASS" in line]
        selected=True
        stages=[line for line in earlier.splitlines()
                if "R442_PREWORLD_GUI_SELECTION_STAGED_PASS" in line]
        if stages:
            staged=PREWORLD_RE.search(stages[-1])
            if (len(stages)!=1 or not staged or
                staged.group(1)!=staged.group(2) or
                ORIGIN not in stages[-1] or
                "["+OWNER+":stageAntiDebuffSelection:" not in stages[-1]):
                raise ValueError("R442 preworld selection provenance mismatch")
            selected=staged.group(1)=="true"
        if sync_lines:
            last_sync=sync_lines[-1]
            found=SYNC_RE.search(last_sync)
            if (not found or ORIGIN not in last_sync or
                "["+OWNER+":syncAntiDebuffSelection:" not in last_sync or
                found.group(1)!="1" or int(found.group(2))>=number or
                found.group(4)!=("1" if found.group(3)=="true" else "0")):
                raise ValueError("R441 native selection origin/state mismatch")
            selected=found.group(3)=="true"
        if int(b.group(3))!=(3 if selected else 2):
            raise ValueError("R441 native callback count differs from selected module")
    retired_line=next((line for event,line in sequence if event=="retire"),"")
    match=RETIRE_RE.search(retired_line)
    if not match or match.groups()!=("1",str(len(native_pre))):
        raise ValueError("R436 incomplete world retirement")
    # Require the JNI pre/post receivers to bracket the same real vanilla
    # runTick call; any callbacks after native retirement are forbidden.
    names=[event for event,_ in sequence]
    cursor=0
    for _ in native_pre:
        if names[cursor:cursor+4]!=["mc_pre","native_pre","native_post","mc_post"]:
            raise ValueError("R436 native dispatch not between vanilla callsite edges")
        cursor+=4
    if names[cursor:cursor+4]==["retire","mc_pre","suppress","mc_post"]:
        cursor+=4
        suffix=names[cursor:]
        if len(suffix)%2 or suffix!=["mc_pre","mc_post"]*(len(suffix)//2):
            raise ValueError("R436 stale or extra native dispatch after retirement")
    elif names[cursor:]==["retire"] and SUPPRESS not in log:
        # Valid terminal world shutdown: no post-retirement runTick occurred.
        # Do NOT claim that a suppressed callback was observed.
        pass
    else:
        raise ValueError("R436 post-retirement callback not suppressed")
    return "R436_REAL_MINECRAFT_NATIVE_EVENT_PHASES_PASS ticks="+str(len(native_pre))

def fixture(extra_ticks=2,disable_before_last=False,
            preworld_disabled=False,terminal=False):
    mc=lambda v:"[16:53:15] [Client thread/INFO]: [net.minecraft.client.Minecraft:runTick:2089]: "+v
    bridge=lambda v:"[16:53:15] [Client thread/INFO]: ["+OWNER+":beforeWorldUpdate:88]: "+v
    lines=[LOAD,r435.AGENT,r435.WOVEN]
    if preworld_disabled:
        lines.append("[16:53:15] [Client thread/INFO]: ["+
                     OWNER+":stageAntiDebuffSelection:166]: "+
                     "R442_PREWORLD_GUI_SELECTION_STAGED_PASS "+
                     "enabled=false native_event18_initial=false "+
                     "original_callback=UNVERIFIED")
    for i in range(1,5):
        lines.extend([mc(r435.PRE),
                      bridge(PRE+"1 tick="+str(i)+" events=16,17 callbacks=2"),
                      bridge(POST+"1 tick="+str(i)+" events=18 skip13=1 callbacks="+
                             ("2" if preworld_disabled or
                                   (disable_before_last and i==4) else "3")),
                      mc(r435.POST)])
        if i==1:lines.extend([r435.WORLD,r435.ACTION])
        if disable_before_last and i==3:
            lines.append("[16:53:15] [Client thread/INFO]: ["+
                         OWNER+":syncAntiDebuffSelection:240]: "+
                         "R441_NATIVE_GUI_SELECTION_SYNC_PASS "+
                         "gen=1 tick=3 enabled=false subscribers=0 "+
                         "original_owner=UNVERIFIED")
    lines.extend([bridge(RETIRE+"1 ticks=4 native_owner=closed"),
        r435.CLEAN])
    if terminal:
        if extra_ticks:raise ValueError("R460 terminal cannot contain later ticks")
    else:
        lines.extend([mc(r435.PRE),bridge(SUPPRESS),mc(r435.POST)])
    for _ in range(extra_ticks):
        lines.extend([mc(r435.PRE),mc(r435.POST)])
    lines.extend(["event18=SIMULATED","original_injector=NOT_TESTED",
                  "BUILD SUCCESSFUL"])
    return "\n".join(lines)

def selftest():
    ok=fixture()
    for extra_ticks in (0,1,2):
        assert validate(fixture(extra_ticks)).endswith("ticks=4")
    terminal=fixture(extra_ticks=0,terminal=True)
    assert validate(terminal).endswith("ticks=4")
    disabled=fixture(disable_before_last=True)
    assert validate(disabled).endswith("ticks=4")
    cold=fixture(preworld_disabled=True)
    assert validate(cold).endswith("ticks=4")
    forged=[
      # A fifth unsuppressed original tick after terminal retirement is NOT
      # equivalent to a clean shutdown. Strictly reject both edge shapes.
      terminal.replace("BUILD SUCCESSFUL",
          "[16:53:15] [Client thread/INFO]: "
          "[net.minecraft.client.Minecraft:runTick:2089]: "+
          r435.PRE+"\n[16:53:15] [Client thread/INFO]: "
          "[net.minecraft.client.Minecraft:runTick:2089]: "+
          r435.POST+"\nBUILD SUCCESSFUL",1),
      terminal.replace("BUILD SUCCESSFUL",
          "[16:53:15] [Client thread/INFO]: "
          "[net.minecraft.client.Minecraft:runTick:2089]: "+
          r435.PRE+"\nBUILD SUCCESSFUL",1),
      cold.replace("native_event18_initial=false",
                   "native_event18_initial=true",1),
      cold.replace("R435RunTickAgent:stageAntiDebuffSelection:",
                   "ForeignAgent:stageAntiDebuffSelection:",1),
      cold.replace("tick=1 events=18 skip13=1 callbacks=2",
                   "tick=1 events=18 skip13=1 callbacks=3",1),
      disabled.replace("enabled=false subscribers=0",
                       "enabled=true subscribers=1",1),
      disabled.replace("tick=4 events=18 skip13=1 callbacks=2",
                       "tick=4 events=18 skip13=1 callbacks=3",1),
      disabled.replace("syncAntiDebuffSelection:240",
                       "fakeOwner:240",1),
      # Unpaired vanilla callsite after retirement must still fail.
      ok.replace("BUILD SUCCESSFUL",
                 "[16:53:15] [Client thread/INFO]: "+
                 "[net.minecraft.client.Minecraft:runTick:2089]: "+
                 r435.PRE+"\nBUILD SUCCESSFUL"),
      ok.replace(LOAD,"ABSENT",1),ok.replace(PRE,"ABSENT",1),
      ok.replace(POST,"ABSENT",1),ok.replace(RETIRE,"ABSENT",1),
      ok.replace(SUPPRESS,"ABSENT",1),ok.replace(LOAD,LOAD+"\n"+LOAD,1),
      ok.replace("events=16,17","events=17,16",1),
      ok.replace("events=18 skip13=1","events=13 skip13=0",1),
      ok.replace("callbacks=3","callbacks=2",1),
      ok.replace("tick=2","tick=1",1),
      ok.replace("gen=1 tick=3","gen=2 tick=3",1),
      ok.replace("ticks=4","ticks=3",1),
      ok.replace(ORIGIN,"[Worker thread/INFO]",1),
      ok.replace(OWNER,"forged.external.Class",1),
      ok.replace(r435.PRE,r435.POST,1),
      ok.replace("original_injector=NOT_TESTED","original_injector=VERIFIED"),
      ok.replace("BUILD SUCCESSFUL","BUILD FAILED"),
      ok.replace(r435.CLEAN,"CLEAN_FAIL"),
      ok.replace(RETIRE+"1",RETIRE+"2",1),
      ok.replace("native_owner=closed","native_owner=open",1),
      ok.replace(SUPPRESS,SUPPRESS+"\n"+SUPPRESS,1),
    ]
    for n,bad in enumerate(forged):
        try:validate(bad)
        except ValueError:continue
        raise AssertionError("R436 forged native phase accepted "+str(n))
    print("R436_REAL_WORLD_PHASE_%d_NEGATIVE_CONTROLS_PASS"%len(forged))

if __name__=="__main__":
    cli=argparse.ArgumentParser()
    args=cli.add_mutually_exclusive_group(required=True)
    args.add_argument("--selftest",action="store_true")
    args.add_argument("--log",type=Path)
    opt=cli.parse_args()
    if opt.selftest:selftest()
    else:print(validate(opt.log.read_text(encoding="utf-8",errors="replace")))
