#!/usr/bin/env python3
"""R1100: strict offline verifier of opt-in ORIGINAL vanilla click diagnostic.

A PASS on fabricated fixture text is NOT an original JVM run. The operator
must provide untouched fresh target-JVM stdout separately; never attach,
download game bytes, emit field values outside the verifier or change a game.
"""
import argparse
import pathlib
import re

PREFIX="[SlinkyWinkyInstrument] "
ORIGINAL_AVE_SHA256="430a17aa1911bcd0251aa4dcecb013b6c5b251bb5d0122c7305de0e36dc33e82"
MAX_LOG_BYTES=262144
class VerificationError(ValueError):
    pass

# Each stage is an entire, anchored target-agent line, in actual source order.
STAGES=(
 ("preflight",r"NATIVE_CXX_PREFLIGHT_PASS"),
 ("hook",r"GAME_THREAD_HOOK_INSTALLED class=ave"),
 ("native_open",r"NATIVE_SESSION_OPEN_PASS"),
 ("source",r"R1091_ORIGINAL_COOLDOWN_READONLY_SOURCE_BOUND owner=ave\.ag fieldWrites=0 originalModule=OFF"),
 ("click",r"R1091_ORIGINAL_AVE_AW_COOLDOWN_RETURN_READONLY_PASS source=ave\.aw normalReturn=1 cooldown=(\d{1,5}) sameOwner=1 nativeAction=0 gameWrites=0 originalPhysicalMouse=UNVERIFIED"),
 ("event15",r"R362_REAL_ORIGINAL_CLICK_TO_NATIVE_E15 normalReturn=1 timestampMatched=1 gameWrites=0 packetWrites=0"),
 ("summary",r"R1091_ORIGINAL_COUNTER_READONLY_SUMMARY reads=(\d{1,3}) ownerTicks=(\d{1,3}) fieldWrites=0 nativeActivation=0 sourceClosed=1"),
 ("native_summary",r"R358_NATIVE_SOURCE_SUMMARY executed=(\d{1,3}) candidateTargets=(\d{1,3}) attackPhaseCandidates=(\d{1,3}) clickReturns=(\d{1,3}) clickEvidenceNativeE15=(\d{1,3}) nativeClosed=1 gameWrites=0"),
 ("release",r"OBSERVATION_RELEASE_PASS"),
 ("native_close",r"NATIVE_SESSION_CLOSE_PASS"),
 ("bounded",r"GAME_THREAD_TICK_20_PASS ticks=20"),
 ("restore",r"CLASS_BYTECODE_RESTORE_PASS sha256="+ORIGINAL_AVE_SHA256),
 ("cleanup",r"GAME_THREAD_HOOK_CLEANUP_PASS"),
 ("witness",r"R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS ticks=20 sourceReads=(\d{1,3}) ownerTicks=(\d{1,3}) nativeClickE15=(\d{1,3}) fieldWrites=0 originalPhysicalMouse=UNVERIFIED moduleEnabled=0"),
)
PATTERNS={name:re.compile(r"^"+re.escape(PREFIX)+expression+r"$") for name,expression in STAGES}
NEGATIVE=("NATIVE_GAME_THREAD_PROBE_FAIL","GAME_THREAD_HOOK_ABORT",
          "R362_CLICK_CALLBACK_ABORT","NATIVE_SESSION_CLOSE_REJECTED",
          "NATIVE_SESSION_CLOSE_FAIL","R1091_ORIGINAL_COUNTER_RETIRE_FAILED",
          "GAME_THREAD_HOOK_CLEANUP_FAIL","HOOK_REATTACH_LOCKED_AFTER_RESTORE_FAILURE",
          "NoClassDefFoundError","Exception in thread",
          "originalPhysicalMouse=VERIFIED","fullOriginalParity=PASS")

def verify(appended):
    if not isinstance(appended,str) or len(appended.encode("utf-8"))>MAX_LOG_BYTES:
        raise VerificationError("R1100 bounded target output required")
    if any(term in appended for term in NEGATIVE):
        raise VerificationError("R1100 target reported an abort or invalid parity")
    lines=appended.splitlines()
    if not lines or len(lines)>8192:
        raise VerificationError("R1100 no bounded original target log")
    admitted={}
    for index,line in enumerate(lines):
        for label,pat in PATTERNS.items():
            match=pat.fullmatch(line)
            if match:
                if label in admitted:
                    raise VerificationError("R1100 duplicate "+label)
                admitted[label]=(index,match)
        # Reject forged near-PASS variants of the required source receipts.
        for label,source in (
            ("click","R1091_ORIGINAL_AVE_AW_COOLDOWN_RETURN_READONLY_PASS"),
            ("summary","R1091_ORIGINAL_COUNTER_READONLY_SUMMARY"),
            ("restore","CLASS_BYTECODE_RESTORE_PASS"),
            ("native_summary","R358_NATIVE_SOURCE_SUMMARY"),
            ("witness","R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS")):
            if source in line and not PATTERNS[label].fullmatch(line):
                raise VerificationError("R1100 malformed "+label)
    if set(admitted)!=set(PATTERNS):
        raise VerificationError(
            "R1100 missing exact stages: "+str(sorted(set(PATTERNS)-set(admitted))))
    positions=[admitted[k][0] for k,_ in STAGES]
    if positions!=sorted(positions) or len(set(positions))!=len(positions):
        raise VerificationError("R1100 original client lifecycle order changed")
    cooldown=int(admitted["click"][1].group(1))
    reads,ticks=map(int,admitted["summary"][1].groups())
    executed,targets,attacks,clicks,native=map(
        int,admitted["native_summary"][1].groups())
    if not (0<=cooldown<=10000 and 1<=reads<=20 and
            1<=ticks<=20 and 1<=native<=clicks<=20 and
            executed>=1 and executed<=20 and
            targets<=20 and attacks<=20):
        raise VerificationError("R1100 source/native tick counts outside bounds")
    if reads>clicks or native!=clicks or reads!=native:
        raise VerificationError("R1100 original tick/click/native counts diverged")
    witness_reads,witness_ticks,witness_e15=map(
        int,admitted["witness"][1].groups())
    if (witness_reads,witness_ticks,witness_e15)!=(reads,ticks,native):
        raise VerificationError("R1106 post-restoration target counts diverged")
    # These are *reported* receipts, not an independent hardware input witness.
    return dict(reported_source_reads=reads,reported_owner_ticks=ticks,
                reported_click_e15=native,cooldown_on_first_click=cooldown,
                original_game_runtime="UNVERIFIED_BY_PARSER_ALONE",
                original_hardware_mouse="UNVERIFIED",gameplay_actions=0)

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target-stdout",required=True,type=pathlib.Path)
    args=parser.parse_args()
    size=args.target_stdout.stat().st_size
    if size>MAX_LOG_BYTES:
        raise SystemExit("R1100 target stdout exceeds size limit")
    try:
        log=args.target_stdout.read_bytes().decode("utf-8","strict")
        report=verify(log)
    except (UnicodeDecodeError,VerificationError) as error:
        raise SystemExit("R1100 refused: "+str(error))
    print("R1100_ORIGINAL_CLICK_RECEIPTS_STRUCTURALLY_VALID "+
          "nativeE15="+str(report["reported_click_e15"])+
          " fieldWrites=0 runtimeTrust=REQUIRES_EXTERNAL_TARGET_PROVENANCE "+
          "originalPhysicalMouse=UNVERIFIED")

if __name__=="__main__":
    main()
