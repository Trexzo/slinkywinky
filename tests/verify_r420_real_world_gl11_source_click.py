#!/usr/bin/env python3
"""R420 actual Minecraft 1.8.9 GuiScreen callbacks -> paired source-stamped
native GL11 mouse edges -> SAME JNI module owner -> in-world actions.
Scripted callback invocation, not physical mouse. Original event18 simulated.
"""
import argparse
import pathlib
import verify_r419_real_world_gl11_source as r419
import verify_r418_in_world_gui_native_owner as r418

DEN2=("R420_ORPHAN_RELEASE_AND_OFF_SURFACE_PRESS_DENIED_PASS "
      "id=2 sequence=2")
DEN3=("R420_ORPHAN_RELEASE_AND_OFF_SURFACE_PRESS_DENIED_PASS "
      "id=3 sequence=3")
OFF=("R420_REAL_IN_WORLD_PAINTED_GL11_JNI_ACK "
     "id=2 native_id=1 sequence=2 generation=1 "
     "requested=false active=false source=paired_gl11_minecraft_callback")
ON=("R420_REAL_IN_WORLD_PAINTED_GL11_JNI_ACK "
    "id=3 native_id=1 sequence=3 generation=1 "
    "requested=true active=true source=paired_gl11_minecraft_callback")
ORDER=(
    r419.NEG2,DEN2,r419.PRE2,OFF,r419.POST2,
    r418.MARKERS[10],r418.MARKERS[12],
    r419.NEG3,DEN3,r419.PRE3,ON,r419.POST3,
    r418.MARKERS[14],r418.MARKERS[15],
    r418.MARKERS[16],r418.MARKERS[17],r418.MARKERS[18],
)
BAD=(
    "R420 invalid native source mouse down phase",
    "R420 invalid native source mouse release phase",
    "R420 real GL11 source mouse down refused",
    "R420 malformed source-origin world GL11 request",
    "R420 unmatched source click world epoch",
    "R420 source-painted GL11 request identity drift",
    "R420 native source ACK mismatched real JNI module owner",
    "R420 native GL11 source/game owner receipt identity mismatch",
    "R420 native source owner acknowledgement refused",
    "R420 orphan release or off-surface press admitted",
    "R420 rejected mouse changed native GL11 owner",
    "R420 source-painted world switch absent",
    "R420 vanilla GUI button action forbidden",
)
def validate(text):
    if any(bad in text for bad in BAD):
        raise ValueError("R420 unsafe JNI source input or event: "+
                         next(bad for bad in BAD if bad in text))
    if r418.MARKERS[9] in text or r418.MARKERS[13] in text or (
        "R418_REAL_MINECRAFT_IN_WORLD_GUIScreen_NATIVE_ACK " in text
    ):
        raise ValueError("R420 cannot substitute vanilla button source")
    if text.count("R420_REAL_IN_WORLD_PAINTED_GL11_JNI_ACK ")!=2:
        raise ValueError("R420 requires exactly two native GL11 mouse ACKs")
    if text.count("R420_ORPHAN_RELEASE_AND_OFF_SURFACE_PRESS_DENIED_PASS ")!=2:
        raise ValueError("R420 missing per-session GL11 mouse negative controls")
    last=-1
    for marker in ORDER:
        if text.count(marker)!=1:
            raise ValueError("R420 absent or duplicated source marker: "+marker)
        at=text.index(marker)
        if at<=last:
            raise ValueError("R420 mouse/game/native epoch order changed: "+marker)
        last=at
    normalized=text.replace(OFF,r418.MARKERS[9]).replace(
        ON,r418.MARKERS[13])
    r419.validate(normalized)
    return "R420_REAL_FORGE189_GL11_SOURCE_PAIRED_MOUSE_SAME_JNI_OWNER_E2E_PASS"

def fixture():
    x=r419.fixture().replace(r418.MARKERS[9],OFF).replace(
        r418.MARKERS[13],ON)
    x=x.replace(r419.PRE2,DEN2+"\n"+r419.PRE2)
    x=x.replace(r419.PRE3,DEN3+"\n"+r419.PRE3)
    return x

def selftest():
    ok=fixture()
    assert validate(ok).endswith("_PASS")
    cases=[]
    for marker in (DEN2,DEN3,OFF,ON):
        cases.append(ok.replace(marker,"INVALID_R420_EVIDENCE"))
        cases.append(ok.replace(marker,marker+"\n"+marker))
    cases += [
        ok.replace(OFF,ON),
        ok.replace(DEN2,DEN3),
        ok.replace("native_id=1 sequence=2","native_id=2 sequence=2"),
        ok.replace("native_id=1 sequence=3","native_id=2 sequence=3"),
        ok.replace("source=paired_gl11_minecraft_callback","source=vanilla_gui"),
        ok.replace("source=paired_gl11_minecraft_callback","source=preview"),
        ok.replace("requested=false active=false","requested=true active=true"),
        ok.replace("generation=1 requested=true","generation=0 requested=true"),
        ok.replace(ON,ON+"\n"+r418.MARKERS[13]),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED"),
        ok+"\nR420 native source owner acknowledgement refused",
    ]
    for i,bad in enumerate(cases):
        try:validate(bad)
        except ValueError:continue
        raise AssertionError("R420 forged source click accepted "+str(i))
    print("R420_GL11_PAIRED_SOURCE_MOUSE_PARSER_"+
          str(len(cases))+"_NEGATIVE_CONTROLS_PASS")

if __name__=="__main__":
    cli=argparse.ArgumentParser()
    arg=cli.add_mutually_exclusive_group(required=True)
    arg.add_argument("--selftest",action="store_true")
    arg.add_argument("--log",type=pathlib.Path)
    parsed=cli.parse_args()
    if parsed.selftest:selftest()
    else:print(validate(parsed.log.read_text(encoding="utf-8",errors="replace")))
