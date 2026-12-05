#!/usr/bin/env python3
"""R437: require one-shot real first-party JNI E18 before field action."""
import argparse
from pathlib import Path
import re
import verify_r436_real_world_phase as r436
import verify_r435_world_callsite as r435

RECEIPT="R437_FIRST_PARTY_NATIVE_EVENT18_CONSUMED"
ADMISSION="R437_REAL_CALLSITE_EVENT18_EXTRA_FIELD_GATE_PASS"
NATIVE_POST="R436_NATIVE_WORLD_POST gen=1 tick=1 events=18"
RECEIPT_RE=re.compile(
 r"R437_FIRST_PARTY_NATIVE_EVENT18_CONSUMED gen=(\d+) tick=(\d+) original_hook=UNVERIFIED$")
ADMISSION_RE=re.compile(
 r"R437_REAL_CALLSITE_EVENT18_EXTRA_FIELD_GATE_PASS gen=(\d+) tick=(\d+)"
 r" replay=DENIED original_hook=UNVERIFIED fields_unchanged=true$")

def validate(log):
    r436.validate(log)
    if log.count(RECEIPT)!=1 or log.count(ADMISSION)!=1:
        raise ValueError("R437 one-shot event18 receipt or field gate missing")
    if log.count(r435.ACTION)!=1 or log.count(r435.WORLD)!=1:
        raise ValueError("R437 previous field-action evidence missing")
    if not (log.index(NATIVE_POST)<log.index(r435.WORLD)<
            log.index(RECEIPT)<log.index(ADMISSION)<
            log.index(r435.ACTION)<log.index(r435.CLEAN)):
        raise ValueError("R437 actual native post receipt did not precede field write")
    receipt=next(x for x in log.splitlines() if RECEIPT in x)
    admission=next(x for x in log.splitlines() if ADMISSION in x)
    if any("[Client thread/INFO]" not in line for line in (receipt,admission)):
        raise ValueError("R437 source not on actual Minecraft client thread")
    if ("[dev.slinkywinky.forgegui.R435RunTickAgent:" not in receipt or
        "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:" not in admission):
        raise ValueError("R437 event owner or field owner mismatched")
    first=RECEIPT_RE.search(receipt.strip())
    second=ADMISSION_RE.search(admission.strip())
    if not first or not second or first.groups()!=second.groups() or (
        first.group(1),first.group(2)) != ("1","1"):
        raise ValueError("R437 native event identity or replay evidence incorrect")
    if "event18=SIMULATED" not in log or "original_injector=NOT_TESTED" not in log:
        raise ValueError("R437 invalid original-client fidelity label")
    return "R437_REAL_NATIVE_EVENT18_FIELD_EXTRA_GATE_PASS generation=1 tick=1 replay=DENIED"

def fixture():
    source=r436.fixture()
    head=r435.WORLD+"\n"
    add=(
        "[16:53:15] [Client thread/INFO]: "
        "[dev.slinkywinky.forgegui.R435RunTickAgent:consumeEvent18ForWorld:190]: "
        +RECEIPT+" gen=1 tick=1 original_hook=UNVERIFIED\n"
        "[16:53:15] [Client thread/INFO]: "
        "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:560]: "
        +ADMISSION+" gen=1 tick=1 replay=DENIED original_hook=UNVERIFIED fields_unchanged=true\n"
    )
    if source.count(head)!=1:raise AssertionError("R437 fixture predecessor missing")
    return source.replace(head,head+add,1)

def selftest():
    ok=fixture()
    assert validate(ok).endswith("replay=DENIED")
    forged=[
        ok.replace(RECEIPT,"ABSENT",1),
        ok.replace(ADMISSION,"ABSENT",1),
        ok.replace(RECEIPT,RECEIPT+"\n"+RECEIPT,1),
        ok.replace(ADMISSION,ADMISSION+"\n"+ADMISSION,1),
        ok.replace("gen=1 tick=1 original_hook=UNVERIFIED",
                   "gen=1 tick=2 original_hook=UNVERIFIED",1),
        ok.replace("tick=1 replay=DENIED","tick=2 replay=DENIED",1),
        ok.replace("replay=DENIED","replay=ALLOWED",1),
        ok.replace("fields_unchanged=true","fields_unchanged=false",1),
        ok.replace("original_hook=UNVERIFIED","original_hook=VERIFIED",1),
        ok.replace("[Client thread/INFO]: [dev.slinkywinky.forgegui.R435RunTickAgent:consume",
                   "[Worker thread/INFO]: [dev.slinkywinky.forgegui.R435RunTickAgent:consume",1),
        ok.replace("R212ForgeGuiInputProof:r416WorldTick:560",
                   "UnrelatedSource:r416WorldTick:560",1),
        ok.replace(NATIVE_POST,"R436_NATIVE_WORLD_POST gen=1 tick=2 events=18",1),
        ok.replace(RECEIPT,"R437_FORGED_RECEIPT",1),
        ok.replace("event18=SIMULATED","event18=VERIFIED",1),
        ok.replace("original_injector=NOT_TESTED","original_injector=VERIFIED",1),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED",1),
    ]
    for n,bad in enumerate(forged):
        try:validate(bad)
        except ValueError:continue
        raise AssertionError("R437 forged event18 field admission accepted "+str(n))
    print("R437_EVENT18_FIELD_%d_NEGATIVE_CONTROLS_PASS"%len(forged))

if __name__=="__main__":
    cli=argparse.ArgumentParser()
    group=cli.add_mutually_exclusive_group(required=True)
    group.add_argument("--selftest",action="store_true")
    group.add_argument("--log",type=Path)
    opt=cli.parse_args()
    if opt.selftest:selftest()
    else:print(validate(opt.log.read_text(encoding="utf-8",errors="replace")))
