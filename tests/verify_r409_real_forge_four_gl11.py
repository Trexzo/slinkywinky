#!/usr/bin/env python3
"""R409 real Minecraft 1.8.9 isolated title-screen, four-control GUI proof.

This validator NEVER substitutes for a real game launch. --selftest checks
only the receipt parser. --log accepts only an actual same-run Forge trace.
No original Slinky injected client or in-world gameplay parity is implied.
"""
import argparse
import pathlib
import re
import sys

NAMES=("No Jump Delay","No Slow","Sprint","Anti Debuff")
START="R401_REAL_FORGE189_FOUR_NATIVE_GUIScreen_OPEN"
FOCUS="R411_SOURCE_FOCUS_LOSS_STALE_RELEASE_REFUSED_PASS "
ACK="R405_REAL_MINECRAFT_GUIScreen_GL11_NATIVE_ACK "
PASS="R405_REAL_FORGE189_GL11_PAIRED_FOUR_NATIVE_SWITCH_PASS"
STOP="R401_ISOLATED_CLIENT_CLEAN_SHUTDOWN"
ACK_RE=re.compile(
    r"R405_REAL_MINECRAFT_GUIScreen_GL11_NATIVE_ACK "
    r"id=(\d+) canonical=(No Jump Delay|No Slow|Sprint|Anti Debuff) "
    r"requested=(true|false) active=(true|false) source=painted"
)
REQUIRED=(START,FOCUS,PASS,STOP)
DANGEROUS=(
    "R405 native painted identity/ordering mismatch",
    "R405 source ACK publication drift",
    "R405 unowned native mouse release",
    "R405 real GUI source input rejected",
    "Exception in thread",
    "FMLSecurityManager$ExitTrappedException",
    "BUILD FAILED",
    "A fatal error has been detected by the Java Runtime Environment",
)

def validate(log):
    if not log or len(log)>20_000_000:
        raise ValueError("R409 missing/unbounded Forge output")
    for marker in DANGEROUS:
        if marker in log:
            raise ValueError("R409 runtime failure marker: "+marker)
    for marker in REQUIRED:
        if log.count(marker)!=1:
            raise ValueError("R409 marker must occur exactly once: "+marker)
    begin,focus,passed,shutdown=[log.index(v) for v in REQUIRED]
    if not begin<focus<passed<shutdown:
        raise ValueError("R409 GUI lifecycle markers out of order")
    if "R212GuiOffline" not in log or "slinkyguiinputproof" not in log:
        raise ValueError("R409 wrong Minecraft account or test mod")
    if log.count("BUILD SUCCESSFUL")!=1 or log.index("BUILD SUCCESSFUL")<shutdown:
        raise ValueError("R409 ForgeGradle must complete after clean GUI shutdown")
    receipts=list(ACK_RE.finditer(log))
    if len(receipts)!=8 or log.count(ACK)!=8:
        raise ValueError("R409 must contain exactly 8 source-owner JNI acknowledgements")
    focus_line=next((line for line in log.splitlines() if FOCUS in line),"")
    for term in (
        "held_cancel=1","inactive_down_denied=1",
        "stale_up_denied=2","native_ack_added=0",
    ):
        if term not in focus_line:
            raise ValueError("R411 missing lost-focus native-owner denial: "+term)
    last=focus
    for i,rec in enumerate(receipts):
        seq,canonical,requested,active=rec.groups()
        expected=(str(i+1),NAMES[i%4],
                  "true" if i<4 else "false","false")
        if (seq,canonical,requested,active)!=expected:
            raise ValueError("R409 wrong ID/canonical/requested/active at "+str(i+1))
        if not last<rec.start()<passed:
            raise ValueError("R409 source-owner JNI receipts unordered")
        last=rec.start()
    proof_line=next(
        (line for line in log.splitlines() if PASS in line),""
    )
    for term in (
        "controls=4","paired_source_mouse=8","native_jni_ack=8",
        "game_writes=0","original_injector=UNVERIFIED","restore=1",
    ):
        if term not in proof_line:
            raise ValueError("R409 absent final contract: "+term)
    if "R401_REAL_FORGE189_FOUR_GUI_BUTTONS_NATIVE_JNI_ACK_PASS" in log:
        raise ValueError("R409 legacy button-only proof wrongly substituted")
    return "R409_ACTUAL_FORGE189_FOUR_SOURCE_GL11_JNI_E2E_PASS"

def fixture():
    rows=[
        "Minecraft Forge 1.8.9",
        "user=R212GuiOffline",
        "mod=slinkyguiinputproof",
        START,
        FOCUS+"held_cancel=1 inactive_down_denied=1 "+
        "stale_up_denied=2 native_ack_added=0",
    ]
    for i in range(8):
        rows.append(
            ACK+f"id={i+1} canonical={NAMES[i%4]} "
            f"requested={'true' if i<4 else 'false'} "
            "active=false source=painted"
        )
    rows.extend([
        PASS+" controls=4 paired_source_mouse=8 native_jni_ack=8 "+
        "game_writes=0 original_injector=UNVERIFIED restore=1",
        STOP,
        "BUILD SUCCESSFUL",
    ])
    return "\n".join(rows)

def selftest():
    ok=fixture()
    assert validate(ok).endswith("_PASS")
    cases=[
        ok.replace(START,"R409_MISSING_OPEN"),
        ok.replace(FOCUS,"R411_MISSING_FOCUS_REVOKE"),
        ok.replace("held_cancel=1","held_cancel=0"),
        ok.replace("inactive_down_denied=1","inactive_down_denied=0"),
        ok.replace("stale_up_denied=2","stale_up_denied=1"),
        ok.replace("native_ack_added=0","native_ack_added=1"),
        ok.replace(FOCUS+"held_cancel=1",ACK+
                   "id=1 canonical=No Jump Delay requested=true "+
                   "active=false source=painted\\n"+FOCUS+"held_cancel=1"),
        ok.replace(PASS,"R409_MISSING_PASS"),
        ok.replace(STOP,"R409_MISSING_EXIT"),
        ok.replace("R212GuiOffline","R409UnknownAccount"),
        ok.replace("slinkyguiinputproof","untrusted"),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED"),
        ok.replace("id=2","id=1"),
        ok.replace("canonical=No Slow","canonical=Sprint"),
        ok.replace("requested=false","requested=true"),
        ok.replace("active=false","active=true"),
        ok.replace("source=painted","source=preview"),
        ok.replace("native_jni_ack=8","native_jni_ack=7"),
        ok.replace("original_injector=UNVERIFIED","original_injector=VERIFIED"),
        ok.replace("game_writes=0","game_writes=1"),
        ok.replace("restore=1","restore=0"),
        ok.replace(START+"\n", ""),
        ok.replace(ACK+"id=5", "notACK id=5"),
        ok+("\n"+ACK+"id=9 canonical=Sprint requested=false active=false source=painted"),
        ok+"\nException in thread 'Minecraft'",
        ok.replace(PASS,"BUILD SUCCESSFUL\n"+PASS),
        ok.replace(STOP,"FMLSecurityManager$ExitTrappedException\n"+STOP),
        ok.replace(STOP+"\nBUILD SUCCESSFUL","BUILD SUCCESSFUL\n"+STOP),
    ]
    for i,bad in enumerate(cases):
        try:
            validate(bad)
        except ValueError:
            continue
        raise AssertionError("R409 mutation accepted "+str(i))
    print("R409_REAL_FORGE_FOUR_NATIVE_RECEIPT_PARSER_"+str(len(cases))+"_NEGATIVE_CONTROLS_PASS")

if __name__=="__main__":
    parser=argparse.ArgumentParser()
    group=parser.add_mutually_exclusive_group(required=True)
    group.add_argument("--selftest",action="store_true")
    group.add_argument("--log",type=pathlib.Path)
    args=parser.parse_args()
    if args.selftest:
        selftest()
    else:
        print(validate(args.log.read_text(encoding="utf-8",errors="replace")))
