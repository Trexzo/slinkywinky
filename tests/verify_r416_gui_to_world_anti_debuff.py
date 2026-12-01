#!/usr/bin/env python3
"""R416: real isolated Minecraft 1.8.9 GL11 GUI -> SAME JNI owner ->
real local-world Anti Debuff player fields. The original source event18 is
SIMULATED and production injection remains UNVERIFIED.
"""
import argparse
import pathlib

MARKERS = (
    "R401_REAL_FORGE189_FOUR_NATIVE_GUIScreen_OPEN",
    "R411_SOURCE_FOCUS_LOSS_STALE_RELEASE_REFUSED_PASS ",
    "R405_REAL_MINECRAFT_GUIScreen_GL11_NATIVE_ACK "
        "id=1 canonical=Anti Debuff requested=true active=false source=painted",
    "R416_SAME_JNI_OWNER_GUI_SELECTED_PASS "
        "id=1 canonical=Anti Debuff selected=true active=false",
    "R416_ISOLATED_SINGLEPLAYER_REQUESTED",
    "R416_REAL_SINGLEPLAYER_WORLD_READY",
    "R416_SAME_JNI_OWNER_REAL_FIELDS_PASS "
        "gui_id=1 native_generation=1 event18=SIMULATED "
        "blindness=0 portal=0 previous_portal=0",
    "R416_REPLAYED_SOURCE_RECEIPT_DENIED_PASS",
    "R416_UNPERMITTED_WORLD_ACTION_DENIED_PASS",
    "R416_DISABLED_NATIVE_OWNER_DENIED_PASS",
    "R416_GUI_TO_REAL_WORLD_CLEAN_SHUTDOWN_PASS "
        "same_jni_owner=true original_event18=SIMULATED "
        "original_injector=NOT_TESTED",
    "BUILD SUCCESSFUL",
)
DENY = (
    "BUILD FAILED",
    "R405 unowned native mouse release",
    "R416 world gate or thread refused",
    "R416 same JNI GUI-selected native real-world action failed",
    "R416 stale Minecraft world/player",
    "R416 replay mutated real fields",
    "R416 denied world mutated fields",
    "R416 disabled JNI mutated fields",
    "R405_REAL_FORGE189_GL11_PAIRED_FOUR_NATIVE_SWITCH_PASS",
    "R391_REAL_FORGE_189_NATIVE_OWNER_FIELD_ACCEPTANCE_PASS",
    "A fatal error has been detected by the Java Runtime Environment",
)
def validate(text):
    if not text or len(text)>20_000_000:
        raise ValueError("unbounded or missing real Forge log")
    for marker in DENY:
        if marker in text:
            raise ValueError("R416 forbidden marker: "+marker)
    if "R212GuiOffline" not in text or "slinkyguiinputproof" not in text:
        raise ValueError("R416 isolated account/game mod missing")
    if text.count("R405_REAL_MINECRAFT_GUIScreen_GL11_NATIVE_ACK ")!=1:
        raise ValueError("R416 requires one painted GUI JNI acknowledgement")
    last=-1
    for marker in MARKERS:
        if text.count(marker)!=1:
            raise ValueError("R416 missing/duplicate marker: "+marker)
        pos=text.index(marker)
        if pos<=last:
            raise ValueError("R416 GUI/world source order drift: "+marker)
        last=pos
    if "game_writes=0 original_injector=UNVERIFIED restore=1" in text:
        raise ValueError("R416 title-screen-only proof substituted")
    return "R416_REAL_FORGE189_GUI_SAME_NATIVE_OWNER_WORLD_FIELDS_E2E_PASS"

def fixture():
    return "\n".join((
        "Minecraft Forge 1.8.9 user=R212GuiOffline mod=slinkyguiinputproof",
        MARKERS[0],
        MARKERS[1]+"held_cancel=1 inactive_down_denied=1 stale_up_denied=2 native_ack_added=0",
        *MARKERS[2:],
    ))
def selftest():
    ok=fixture()
    assert validate(ok).endswith("_PASS")
    cases=[]
    for marker in MARKERS:
        cases.append(ok.replace(marker,"MISSING_R416_MARKER"))
        cases.append(ok.replace(marker,marker+"\n"+marker))
    cases += [
        ok.replace(MARKERS[3],MARKERS[6]), # reorder
        ok.replace("canonical=Anti Debuff","canonical=Sprint"),
        ok.replace("native_generation=1","native_generation=0"),
        ok.replace("event18=SIMULATED","event18=ORIGINAL"),
        ok.replace("same_jni_owner=true","same_jni_owner=false"),
        ok.replace("original_injector=NOT_TESTED","original_injector=VERIFIED"),
        ok.replace("requested=true active=false","requested=true active=true"),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED"),
        ok.replace("R212GuiOffline","UnknownAccount"),
        ok+"\nR391_REAL_FORGE_189_NATIVE_OWNER_FIELD_ACCEPTANCE_PASS",
    ]
    for index,bad in enumerate(cases):
        try:validate(bad)
        except ValueError:continue
        raise AssertionError("R416 false-positive receipt accepted "+str(index))
    print("R416_RECEIPT_PARSER_"+str(len(cases))+"_NEGATIVE_CONTROLS_PASS")

if __name__=="__main__":
    cli=argparse.ArgumentParser()
    args=cli.add_mutually_exclusive_group(required=True)
    args.add_argument("--selftest",action="store_true")
    args.add_argument("--log",type=pathlib.Path)
    parsed=cli.parse_args()
    if parsed.selftest:selftest()
    else:print(validate(parsed.log.read_text(encoding="utf-8",errors="replace")))
