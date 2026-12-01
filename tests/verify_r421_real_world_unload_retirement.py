#!/usr/bin/env python3
"""R421: actual vanilla singleplayer world unload after a native GL11
source-controlled session, followed by stale player/game-field refusal,
forced native disable and closed JNI/source receipts on client owner thread.
A synthetic event-18 is still used and original injector remains unverified.
"""
import argparse
import pathlib
import verify_r420_real_world_gl11_source_click as r420
import verify_r418_in_world_gui_native_owner as r418

UNLOAD=("R421_REAL_SINGLEPLAYER_WORLD_UNLOADED_PASS "
        "old_generation=1 client_world=null player=null")
PORT=("R421_STALE_WORLD_AND_PLAYER_FIELD_OWNER_DENIED_PASS "
      "world=denied player=denied")
DISABLE=("R421_NATIVE_MODULE_DEACTIVATED_ON_UNLOAD_PASS "
         "generation=1 requested=false active=false")
RETIRED=("R421_UNLOADED_WORLD_SESSION_FULLY_RETIRED_PASS "
         "stale_jni=denied stale_event18=denied native_release=1")
ORDER=(
    r420.OFF,
    r420.ON,
    r418.MARKERS[15],  # actual 1.8.9 post-re-enable field action
    r418.MARKERS[16],  # exact same JNI owner still selected
    UNLOAD,PORT,DISABLE,RETIRED,
    r418.MARKERS[17],  # cleanup/shutdown after native retirement
    r418.MARKERS[18],  # Gradle real client success
)
BAD=(
    "R421 vanilla world/player unload not complete",
    "R421 unowned, incomplete or premature world retirement",
    "R421 unloaded player/world accepted stale field Port",
    "R421 pre-unload native lease not in expected world epoch",
    "R421 abandoned native control remained enabled",
    "R421 closed JNI or original-source fixture accepted stale use",
    "R421 native cleanup lease absent",
)
def validate(text):
    r420.validate(text)
    for marker in BAD:
        if marker in text:
            raise ValueError("R421 failed retirement gate: "+marker)
    last=-1
    for marker in ORDER:
        if text.count(marker)!=1:
            raise ValueError("R421 missing/repeated lifecycle evidence: "+marker)
        at=text.index(marker)
        if at<=last:
            raise ValueError("R421 lifecycle source chronology changed: "+marker)
        last=at
    return "R421_REAL_FORGE189_WORLD_UNLOAD_CLOSED_NATIVE_OWNER_E2E_PASS"

def fixture():
    x=r420.fixture()
    x=x.replace(r418.MARKERS[17],
                "\n".join((UNLOAD,PORT,DISABLE,RETIRED,r418.MARKERS[17])))
    return x

def selftest():
    ok=fixture()
    assert validate(ok).endswith("_PASS")
    cases=[]
    for marker in (UNLOAD,PORT,DISABLE,RETIRED):
        cases.append(ok.replace(marker,"MISSING_R421_EVIDENCE"))
        cases.append(ok.replace(marker,marker+"\n"+marker))
    cases.extend([
        ok.replace(UNLOAD,RETIRED),
        ok.replace("old_generation=1","old_generation=0"),
        ok.replace("client_world=null","client_world=live"),
        ok.replace("player=null","player=live"),
        ok.replace("world=denied player=denied",
                   "world=allowed player=denied"),
        ok.replace("requested=false active=false\n"
                   "R421_UNLOADED_WORLD_SESSION",
                   "requested=true active=true\nR421_UNLOADED_WORLD_SESSION"),
        ok.replace("stale_jni=denied","stale_jni=allowed"),
        ok.replace("stale_event18=denied","stale_event18=allowed"),
        ok.replace("native_release=1","native_release=0"),
        ok.replace("original_injector=NOT_TESTED",
                   "original_injector=VERIFIED"),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED"),
        ok+"\nR421 closed JNI or original-source fixture accepted stale use",
    ])
    for index,bad in enumerate(cases):
        try:validate(bad)
        except ValueError:continue
        raise AssertionError("R421 forged world retirement accepted "+str(index))
    print("R421_WORLD_UNLOAD_NATIVE_RETIRE_PARSER_"+
          str(len(cases))+"_NEGATIVE_CONTROLS_PASS")

if __name__=="__main__":
    cli=argparse.ArgumentParser()
    group=cli.add_mutually_exclusive_group(required=True)
    group.add_argument("--selftest",action="store_true")
    group.add_argument("--log",type=pathlib.Path)
    parsed=cli.parse_args()
    if parsed.selftest:selftest()
    else:print(validate(parsed.log.read_text(encoding="utf-8",errors="replace")))
