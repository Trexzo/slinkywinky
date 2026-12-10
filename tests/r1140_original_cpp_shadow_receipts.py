#!/usr/bin/env python3
"""R1140 exact ORIGINAL source+real-C++ JNI event14 shadow receipt verifier.

Offline structural transcript parser ONLY. A user-supplied log could be
fabricated; process/PID/JAR provenance and physical input remain unverified.
No Minecraft launch, native attach or original game field write occurs.
"""
import argparse
from pathlib import Path
import re
from r1100_original_click_runtime_receipts import (
    PREFIX, VerificationError, verify as verify_source
)

SHADOW=(
  ("open",r"R1134_ORIGINAL_NOHIT_CPP_SHADOW_OPEN_PASS owner=original-client-thread nativeR536=REAL nativeRequested=1 gameplayEnabled=0 fieldWrites=0 inputOrigin=UNVERIFIED"),
  ("evaluate",r"R1134_ORIGINAL_AVE_AW_CPP_EVENT14_SHADOW_PASS cooldown=(\d{1,5}) nativeAdmitted=1 clearProposed=([01]) actualPrimaryMouse=UNVERIFIED gameplayEnabled=0 fieldWrites=0"),
  ("summary",r"R1135_ORIGINAL_CPP_SHADOW_SUMMARY nativeEvents=(\d{1,3}) nativeClearProposals=(\d{1,3}) closed=1 postCloseStateDenied=1 originalHardwareInput=UNVERIFIED gameplayEnabled=0 fieldWrites=0"),
  ("final",r"R1135_ORIGINAL_REAL_CPP_EVENT14_SHADOW_RESTORED_PASS ticks=20 events=(\d{1,3}) clearProposals=(\d{1,3}) nativeController=R536 postCloseStateDenied=1 originalHardware=UNVERIFIED gameplayEnabled=0 fieldWrites=0"),
)
PATTERNS={name:re.compile(r"^"+re.escape(PREFIX)+p+r"$") for name,p in SHADOW}

def verify_shadow(appended):
    source=verify_source(appended)
    lines=appended.splitlines()
    matched={}
    for i,line in enumerate(lines):
        for name,pattern in PATTERNS.items():
            found=pattern.fullmatch(line)
            if found:
                if name in matched:
                    raise VerificationError("R1140 duplicate native shadow "+name)
                matched[name]=(i,found)
        for name,pattern in PATTERNS.items():
            marker=SHADOW[[x[0] for x in SHADOW].index(name)][1].split(" ",1)[0]
            if marker in line and not pattern.fullmatch(line):
                raise VerificationError("R1140 malformed native shadow "+name)
    if set(matched)!=set(PATTERNS):
        raise VerificationError(
            "R1140 absent original-to-C++ native stage "+
            str(sorted(set(PATTERNS)-set(matched))))
    def where(marker):
        where=[i for i,line in enumerate(lines)
               if line.startswith(PREFIX+marker)]
        if len(where)!=1:
            raise VerificationError("R1140 ambiguous original source marker "+marker)
        return where[0]
    # The event14 JNI call runs after the original native e15 call, but
    # the R362 first-e15 *log* is printed after the C++ shadow log.
    ordered=(
      where("R1091_ORIGINAL_COOLDOWN_READONLY_SOURCE_BOUND"),
      matched["open"][0],
      matched["evaluate"][0],
      where("R1091_ORIGINAL_AVE_AW_COOLDOWN_RETURN_READONLY_PASS"),
      where("R362_REAL_ORIGINAL_CLICK_TO_NATIVE_E15"),
      matched["summary"][0],
      where("R1091_ORIGINAL_COUNTER_READONLY_SUMMARY"),
      where("R358_NATIVE_SOURCE_SUMMARY"),
      where("NATIVE_SESSION_CLOSE_PASS"),
      where("CLASS_BYTECODE_RESTORE_PASS"),
      where("GAME_THREAD_HOOK_CLEANUP_PASS"),
      where("R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS"),
      matched["final"][0]
    )
    if list(ordered)!=sorted(ordered) or len(set(ordered))!=len(ordered):
        raise VerificationError("R1140 native shadow/source/restore order violated")
    first,candidate=map(int,matched["evaluate"][1].groups())
    if not (0<=first<=10000 and candidate==(1 if first>0 else 0)):
        raise VerificationError("R1140 C++ proposal contradicts original cooldown")
    events,proposals=map(int,matched["summary"][1].groups())
    final_events,final_proposals=map(int,matched["final"][1].groups())
    if not (1<=events<=20 and candidate<=proposals<=events and
            (events,proposals)==(final_events,final_proposals) and
            events==source["reported_source_reads"] and
            events==source["reported_click_e15"]):
        raise VerificationError("R1140 original source and C++ event14 shadow counts differ")
    return {
        "reported_real_cpp_shadow_event14":events,
        "reported_cpp_clear_proposals":proposals,
        "original_game_runtime":"UNVERIFIED_BY_LOG_PARSER_ALONE",
        "original_hardware_mouse":"UNVERIFIED",
        "original_game_writes":0,
        "gameplay_module":"OFF",
    }

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target-stdout",required=True,type=Path)
    args=parser.parse_args()
    if args.target_stdout.stat().st_size>262144:
        raise SystemExit("R1140 target log exceeds original bounded output limit")
    try:
        log=args.target_stdout.read_bytes().decode("utf-8","strict")
        result=verify_shadow(log)
    except (UnicodeDecodeError,VerificationError) as failure:
        raise SystemExit("R1140 rejected "+str(failure))
    print("R1140_ORIGINAL_CPP_SHADOW_RECEIPTS_STRUCTURALLY_VALID "+
        "nativeEvent14="+str(result["reported_real_cpp_shadow_event14"])+
        " gameplayModule=OFF gameWrites=0 "+
        "runtimeTrust=REQUIRES_EXTERNAL_TARGET_PROVENANCE "+
        "originalHardwareMouse=UNVERIFIED")

if __name__=="__main__":
    main()
