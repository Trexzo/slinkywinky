#!/usr/bin/env python3
"""R453: explicitly opted-in Forge 1.8.9 GuiScreen paired original
Effects clicks, source WGL hit, SAME Java8 native owner ACK.
Scripted Minecraft game callback in CI; NOT an original injector/hook.
"""
import argparse
from pathlib import Path
import verify_r420_real_world_gl11_source_click as r420
import verify_r419_real_world_gl11_source as r419

PREFIX="R453_REAL_FORGE_189_GUI_INPUT_NATIVE_EFFECTS_ACK "
CLOSE="R453_ORIGINAL_EFFECTS_GAME_CALLBACK_ROUNDTRIP_PASS "
END=" source=paired_gl11_minecraft_callback"
def group(session):
    pre="id="+str(session)+" "
    return [
        PREFIX+pre+"setting=blindness enabled=false blindness=false nausea=true generation=1"+END,
        PREFIX+pre+"setting=blindness enabled=true blindness=true nausea=true generation=1"+END,
        PREFIX+pre+"setting=nausea enabled=false blindness=true nausea=false generation=1"+END,
        PREFIX+pre+"setting=nausea enabled=true blindness=true nausea=true generation=1"+END,
        CLOSE+pre+"clicks=4 settings=2 native_owner=SAME_JNI_SESSION original_hook=UNVERIFIED",
    ]
BAD=(
 "R453 malformed original Effects WGL request candidate",
 "R453 unowned or outstanding Effects mouse release",
 "R453 source Effects epoch/provenance mismatch",
 "R453 original Java8 native settings owner changed",
 "R453 duplicate Effects setting edit",
 "R453 missing original-game owner or paired Effects request",
 "R453 original Java8 JNI Effects owner ACK inconsistent",
 "R453 invalid native source mouse",
 "R453 source-painted Effects fixture point absent",
 "R453 original native options source missing",
 "R453 paired original options did not round-trip",
 "R453 owned Minecraft callback rejected",
 "R453 cannot retire a pending Effects owner proposal",
)
def validate(text):
    r420.validate(text)
    for reason in BAD:
        if reason in text:
            raise ValueError("R453 negative safety marker appeared: "+reason)
    if text.count(PREFIX)!=8 or text.count(CLOSE)!=2:
        raise ValueError("R453 missing or duplicate paired original Effects ACK")
    for session,pre,post in (
        (2,r419.PRE2,r420.OFF),
        (3,r419.PRE3,r420.ON)):
        last=text.index(pre)
        for marker in group(session):
            if text.count(marker)!=1:
                raise ValueError("R453 missing/duplicate exact owner ACK "+marker)
            at=text.index(marker)
            if at<=last:
                raise ValueError("R453 Effects source callback reordered "+marker)
            last=at
        if last>=text.index(post):
            raise ValueError("R453 Effects source callback outside Minecraft GUI lifetime")
    if "R453_ORIGINAL_EFFECTS_GAME_CALLBACK_ROUNDTRIP_PASS id=2" not in text or (
       "R453_ORIGINAL_EFFECTS_GAME_CALLBACK_ROUNDTRIP_PASS id=3" not in text):
        raise ValueError("R453 missing two independent world GUI sessions")
    return "R453_REAL_FORGE_189_PAIRED_EFFECTS_JAVA8_NATIVE_OWNER_PASS"
def fixture():
    x=r420.fixture()
    for session,after in ((2,r419.PRE2),(3,r419.PRE3)):
        x=x.replace(after,after+"\n"+"\n".join(group(session)),1)
    return x
def selftest():
    ok=fixture()
    assert validate(ok).endswith("_PASS")
    cases=[]
    for session in (2,3):
        for marker in group(session):
            cases.append(ok.replace(marker,"REMOVED_R453_PASS",1))
            cases.append(ok.replace(marker,marker+"\n"+marker,1))
    first=group(2)
    cases += [
        ok.replace(first[0],first[0].replace("generation=1","generation=2"),1),
        ok.replace(first[0],first[0].replace("paired_gl11_minecraft_callback","preview"),1),
        ok.replace(first[0],first[0].replace("blindness=false","blindness=true"),1),
        ok.replace(first[1],first[1].replace("nausea=true","nausea=false"),1),
        ok.replace(first[2],first[2].replace("setting=nausea","setting=blindness"),1),
        ok.replace(first[4],first[4].replace(
            "original_hook=UNVERIFIED","original_hook=VERIFIED"),1),
        ok.replace(first[4],first[4].replace("native_owner=SAME_JNI_SESSION","native_owner=FOREIGN"),1),
        ok+"\nR453 original Java8 JNI Effects owner ACK inconsistent",
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED",1),
    ]
    for n,bad in enumerate(cases):
        try:validate(bad)
        except ValueError:continue
        raise AssertionError("R453 forged input evidence accepted "+str(n))
    print("R453_PAIRED_EFFECTS_JAVA8_LOG_"+str(len(cases))+"_NEGATIVE_CONTROLS_PASS")
if __name__=="__main__":
    cli=argparse.ArgumentParser()
    group_=cli.add_mutually_exclusive_group(required=True)
    group_.add_argument("--selftest",action="store_true")
    group_.add_argument("--log",type=Path)
    opt=cli.parse_args()
    if opt.selftest:selftest()
    else:print(validate(opt.log.read_text(encoding="utf-8",errors="replace")))
