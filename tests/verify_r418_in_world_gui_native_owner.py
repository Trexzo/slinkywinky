#!/usr/bin/env python3
"""R418 exact-head real Forge 1.8.9 title GL11->retained JNI world owner->
actual in-world Minecraft GuiScreen OFF/ON->real field effect acceptance.
Scripted Minecraft-owned callback != physically operated mouse.
Original Slinky event18 remains simulated, injector unverified.
"""
import argparse
import pathlib

TITLE="R405_REAL_MINECRAFT_GUIScreen_GL11_NATIVE_ACK "
WORLD="R418_REAL_MINECRAFT_IN_WORLD_GUIScreen_NATIVE_ACK "
MARKERS=(
    "R401_REAL_FORGE189_FOUR_NATIVE_GUIScreen_OPEN",
    "R411_SOURCE_FOCUS_LOSS_STALE_RELEASE_REFUSED_PASS ",
    TITLE+"id=1 canonical=Anti Debuff requested=true active=false source=painted",
    "R416_SAME_JNI_OWNER_GUI_SELECTED_PASS "
        "id=1 canonical=Anti Debuff selected=true active=false",
    "R416_ISOLATED_SINGLEPLAYER_REQUESTED",
    "R416_REAL_SINGLEPLAYER_WORLD_READY",
    "R416_SAME_JNI_OWNER_REAL_FIELDS_PASS "
        "gui_id=1 native_generation=1 event18=SIMULATED "
        "blindness=0 portal=0 previous_portal=0",
    "R416_REPLAYED_SOURCE_RECEIPT_DENIED_PASS",
    "R416_UNPERMITTED_WORLD_ACTION_DENIED_PASS",
    WORLD+"id=2 canonical=Anti Debuff requested=false active=false "
        "generation=1 source=vanilla_gui",
    "R418_CLOSED_WORLD_GUI_STALE_MOUSE_DENIED_PASS id=2",
    "R418_IN_WORLD_GUI_DISABLED_ACTION_DENIED_PASS",
    "R418_DUPLICATE_OR_FOREIGN_WORLD_REQUESTS_DENIED_PASS "
        "reused_id=2 foreign=Sprint native_state=OFF",
    WORLD+"id=3 canonical=Anti Debuff requested=true active=true "
        "generation=1 source=vanilla_gui",
    "R418_CLOSED_WORLD_GUI_STALE_MOUSE_DENIED_PASS id=3",
    "R418_IN_WORLD_GUI_REENABLED_REAL_FIELDS_PASS "
        "jni_owner=same generation=1 event18=SIMULATED",
    "R418_IN_WORLD_GUI_SAME_NATIVE_OWNER_PASS "
        "requests=3 native_generation=1 original_gui=PARTIAL",
    "R416_GUI_TO_REAL_WORLD_CLEAN_SHUTDOWN_PASS "
        "same_jni_owner=true original_event18=SIMULATED "
        "original_injector=NOT_TESTED",
    "BUILD SUCCESSFUL",
)
DENY=(
    "BUILD FAILED",
    "R418 stale/foreign in-world source GUI input",
    "R418 world GuiScreen gate absent",
    "R418 native world GuiScreen did not ACK",
    "R418 source screen JNI state drift",
    "R418 Minecraft source callback native ACK mismatch",
    "R418 in-world GUI reenable did not restore real action",
    "R418 native world toggle not acknowledged",
    "R418 stale or unacknowledged world owner generation",
    "R417 denied native event changed real fields or wrong gate",
    "R416 same JNI GUI-selected native real-world action failed",
    "R391_REAL_FORGE_189_NATIVE_OWNER_FIELD_ACCEPTANCE_PASS",
    "A fatal error has been detected by the Java Runtime Environment",
    "R405_REAL_FORGE189_GL11_PAIRED_FOUR_NATIVE_SWITCH_PASS",
)
def validate(text):
    if not text or len(text)>20_000_000:
        raise ValueError("R418 missing/unbounded actual Minecraft trace")
    for x in DENY:
        if x in text:raise ValueError("R418 forbidden runtime marker: "+x)
    if "R212GuiOffline" not in text or "slinkyguiinputproof" not in text:
        raise ValueError("R418 source game identity absent")
    if text.count(TITLE)!=1 or text.count(WORLD)!=2:
        raise ValueError("R418 requires 1 title GUI request and 2 world GUI callbacks")
    last=-1
    for mark in MARKERS:
        if text.count(mark)!=1:
            raise ValueError("R418 missing or duplicated: "+mark)
        at=text.index(mark)
        if at<=last:raise ValueError("R418 wrong ordered source: "+mark)
        last=at
    if text.count("BUILD SUCCESSFUL")!=1:
        raise ValueError("R418 ForgeGradle did not exit exactly once")
    return "R418_REAL_FORGE189_IN_WORLD_GUIScreen_SAME_JNI_OWNER_E2E_PASS"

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
    for mark in MARKERS:
        cases.append(ok.replace(mark,"INVALID_R418_SOURCE"))
        cases.append(ok.replace(mark,mark+"\n"+mark))
    cases.extend([
        ok.replace(MARKERS[9],MARKERS[13]),
        ok.replace("generation=1 source=vanilla_gui","generation=0 source=vanilla_gui"),
        ok.replace("source=vanilla_gui","source=preview"),
        ok.replace("id=3 canonical=Anti Debuff","id=2 canonical=Anti Debuff"),
        ok.replace("requested=false active=false","requested=true active=true"),
        ok.replace("original_gui=PARTIAL","original_gui=COMPLETE"),
        ok.replace("original_event18=SIMULATED","original_event18=ORIGINAL"),
        ok.replace("jni_owner=same","jni_owner=new"),
        ok.replace("same_jni_owner=true","same_jni_owner=false"),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED"),
        ok.replace("R212GuiOffline","ForeignAccount"),
        ok+"\nR391_REAL_FORGE_189_NATIVE_OWNER_FIELD_ACCEPTANCE_PASS",
    ])
    for i,bad in enumerate(cases):
        try:validate(bad)
        except ValueError:continue
        raise AssertionError("R418 parser accepted forged trace "+str(i))
    print("R418_REAL_IN_WORLD_GUI_PARSER_"+str(len(cases))+"_NEGATIVE_CONTROLS_PASS")

if __name__=="__main__":
    cli=argparse.ArgumentParser()
    group=cli.add_mutually_exclusive_group(required=True)
    group.add_argument("--selftest",action="store_true")
    group.add_argument("--log",type=pathlib.Path)
    parsed=cli.parse_args()
    if parsed.selftest:selftest()
    else:print(validate(parsed.log.read_text(encoding="utf-8",errors="replace")))
