#!/usr/bin/env python3
"""R419: real 1.8.9 world GL11 source state from SAME native JNI owner.
Confirms requested vs active, positive world generation, and exact sequence
before/after two in-world R418 native requests. Never original injector proof.
"""
import argparse
import pathlib
import verify_r418_in_world_gui_native_owner as base

NEG2=("R419_REPLAY_FOREIGN_GENERATION_AND_FORGED_ACTIVE_DENIED_PASS "
      "id=2 sequence=2")
PRE2=("R419_REAL_IN_WORLD_GL11_SNAPSHOT_PASS "
      "id=2 phase=before requested=true active=true "
      "generation=1 sequence=2 source=jni_world_snapshot")
POST2=("R419_REAL_IN_WORLD_GL11_SNAPSHOT_PASS "
       "id=2 phase=after requested=false active=false "
       "generation=1 sequence=3 source=jni_world_snapshot")
NEG3=("R419_REPLAY_FOREIGN_GENERATION_AND_FORGED_ACTIVE_DENIED_PASS "
      "id=3 sequence=3")
PRE3=("R419_REAL_IN_WORLD_GL11_SNAPSHOT_PASS "
      "id=3 phase=before requested=false active=false "
      "generation=1 sequence=3 source=jni_world_snapshot")
POST3=("R419_REAL_IN_WORLD_GL11_SNAPSHOT_PASS "
       "id=3 phase=after requested=true active=true "
       "generation=1 sequence=4 source=jni_world_snapshot")

# All four first-party GL11 state observations must occur inside the
# already-authenticated R418 same-manager GUI/gameplay event chronology.
ORDER=(
    base.MARKERS[8], # denied unpermitted world operation, still gen=1
    NEG2,PRE2,base.MARKERS[9],POST2,base.MARKERS[10],
    base.MARKERS[12],NEG3,PRE3,base.MARKERS[13],
    POST3,base.MARKERS[14],base.MARKERS[15],
    base.MARKERS[16],base.MARKERS[17],base.MARKERS[18],
)
BAD=(
    "R419 malformed native world snapshot",
    "R419 GL11 world source open failed",
    "R419 GL11 real world paint refused",
    "R419 GL11 source state does not match JNI owner",
    "R419 native world publication refused",
    "R419 real in-world GL11 source state mismatch",
    "R419 painted world switch differs from native JNI owner",
    "R419 stale/forged world snapshot was accepted",
    "R419 rejected world receipt mutated rendered owner",
    "R419 native GL11 world ACK publication drift",
    "R419 native world UI close refused",
)
def validate(text):
    base.validate(text)
    for bad in BAD:
        if bad in text:
            raise ValueError("R419 unsafe native world UI: "+bad)
    if text.count("R419_REAL_IN_WORLD_GL11_SNAPSHOT_PASS ")!=4:
        raise ValueError("R419 must have exactly four source-painted world observations")
    if text.count("R419_REPLAY_FOREIGN_GENERATION_AND_FORGED_ACTIVE_DENIED_PASS ")!=2:
        raise ValueError("R419 requires two verified world-epoch refusal triples")
    last=-1
    for marker in ORDER:
        if text.count(marker)!=1:
            raise ValueError("R419 missing/duplicate native world evidence: "+marker)
        at=text.index(marker)
        if at<=last:
            raise ValueError("R419 source chronology changed: "+marker)
        last=at
    return "R419_REAL_FORGE189_GL11_WORLD_SOURCE_NATIVE_OWNER_E2E_PASS"

def fixture():
    good=base.fixture()
    good=good.replace(base.MARKERS[9],
        "\n".join((NEG2,PRE2,base.MARKERS[9],POST2)))
    good=good.replace(base.MARKERS[13],
        "\n".join((NEG3,PRE3,base.MARKERS[13],POST3)))
    return good

def selftest():
    ok=fixture()
    assert validate(ok).endswith("_PASS")
    cases=[]
    for marker in (NEG2,PRE2,POST2,NEG3,PRE3,POST3):
        cases.append(ok.replace(marker,"REMOVED_R419_MARKER"))
        cases.append(ok.replace(marker,marker+"\n"+marker))
    cases.extend([
        ok.replace(PRE2,POST3),
        ok.replace("generation=1 sequence=2","generation=0 sequence=2"),
        ok.replace("generation=1 sequence=4","generation=2 sequence=4"),
        ok.replace("sequence=3 source=jni_world_snapshot",
                   "sequence=2 source=jni_world_snapshot"),
        ok.replace("source=jni_world_snapshot","source=preview"),
        ok.replace("phase=before requested=true active=true",
                   "phase=before requested=true active=false"),
        ok.replace("phase=after requested=false active=false",
                   "phase=after requested=false active=true"),
        ok.replace("phase=after requested=true active=true",
                   "phase=after requested=true active=false"),
        ok.replace("id=3 sequence=3","id=2 sequence=3"),
        ok.replace("R418_IN_WORLD_GUI_SAME_NATIVE_OWNER_PASS",
                   "R419 native world publication refused\n"
                   "R418_IN_WORLD_GUI_SAME_NATIVE_OWNER_PASS"),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED"),
        ok+"\nR419 native world UI close refused",
    ])
    for index,bad in enumerate(cases):
        try:validate(bad)
        except ValueError:continue
        raise AssertionError("R419 forged native-world frame accepted "+str(index))
    print("R419_GL11_WORLD_SOURCE_PARSER_"+
          str(len(cases))+"_NEGATIVE_CONTROLS_PASS")

if __name__=="__main__":
    cli=argparse.ArgumentParser()
    opts=cli.add_mutually_exclusive_group(required=True)
    opts.add_argument("--selftest",action="store_true")
    opts.add_argument("--log",type=pathlib.Path)
    parsed=cli.parse_args()
    if parsed.selftest:selftest()
    else:print(validate(parsed.log.read_text(encoding="utf-8",errors="replace")))
