#!/usr/bin/env python3
"""R1161 exact source-queued Mouse candidate → REAL C++ shadow log verifier.

Synthetic transcript format checks are NOT proof of a real hardware mouse,
a real Minecraft process, game actions, original Slinky parity or 66 modules.
"""
import argparse
from pathlib import Path
import re
from r1100_original_click_runtime_receipts import (
    PREFIX, VerificationError
)
from r1140_original_cpp_shadow_receipts import verify_shadow

SOURCE=(
  ("correlated",r"R1155_ORIGINAL_LWJGL_PRIMARY_CANDIDATE_CORRELATED sameClientTick=1 priorMouseQueuePress=1 hardwareInput=UNVERIFIED nativeAction=0 gameWrites=0"),
  ("summary",r"R1157_ORIGINAL_MOUSE_QUEUE_CORRELATION_SUMMARY polls=(\d{1,3}) primaryCandidates=(\d{1,3}) correlatedClicks=(\d{1,3}) retired=1 hardwareInput=UNVERIFIED gameplayEnabled=0 fieldWrites=0"),
  ("restored",r"R1157_ORIGINAL_MOUSE_QUEUE_CPP_SHADOW_RESTORED_PASS ticks=20 mouseCorrelations=(\d{1,3}) mousePolls=(\d{1,3}) cppEvent14=(\d{1,3}) hardwareInput=UNVERIFIED gameplayEnabled=0 fieldWrites=0"),
)
PATTERNS={name:re.compile("^"+re.escape(PREFIX)+expr+"$") for name,expr in SOURCE}

def verify_mouse_shadow(appended):
    shadow=verify_shadow(appended)
    lines=appended.splitlines()
    matched={}
    for i,line in enumerate(lines):
        for name,pattern in PATTERNS.items():
            token="R1155_ORIGINAL_LWJGL_PRIMARY_CANDIDATE_CORRELATED" if name=="correlated" else (
                "R1157_ORIGINAL_MOUSE_QUEUE_CORRELATION_SUMMARY" if name=="summary" else
                "R1157_ORIGINAL_MOUSE_QUEUE_CPP_SHADOW_RESTORED_PASS")
            if token in line and not pattern.fullmatch(line):
                raise VerificationError("R1161 malformed original mouse source "+name)
            item=pattern.fullmatch(line)
            if item:
                if name in matched:
                    raise VerificationError("R1161 duplicate original mouse source "+name)
                matched[name]=(i,item)
    if set(matched)!=set(PATTERNS):
        raise VerificationError("R1161 missing exact original queued source stages "+
            str(sorted(set(PATTERNS)-set(matched))))
    def where(marker):
        indices=[i for i,line in enumerate(lines)
                 if line.startswith(PREFIX+marker)]
        if len(indices)!=1:
            raise VerificationError("R1161 ambiguous stage "+marker)
        return indices[0]
    # A first accepted ave.aw click may precede the *first correlated*
    # LWJGL primary candidate; R1134 emits its one-shot first-event
    # marker before R1155 in that case. Do NOT impose false cross-event
    # ordering. Instead enforce common lifecycle and per-source bounds.
    open_at=where("R1134_ORIGINAL_NOHIT_CPP_SHADOW_OPEN_PASS")
    cpp_at=where("R1134_ORIGINAL_AVE_AW_CPP_EVENT14_SHADOW_PASS")
    click_at=where("R1091_ORIGINAL_AVE_AW_COOLDOWN_RETURN_READONLY_PASS")
    summary_at=matched["summary"][0]
    native_summary_at=where("R1135_ORIGINAL_CPP_SHADOW_SUMMARY")
    native_close_at=where("NATIVE_SESSION_CLOSE_PASS")
    class_restored_at=where("CLASS_BYTECODE_RESTORE_PASS")
    first_final_at=where("R1135_ORIGINAL_REAL_CPP_EVENT14_SHADOW_RESTORED_PASS")
    last_at=matched["restored"][0]
    if not (open_at<cpp_at<summary_at and
            open_at<click_at<summary_at and
            open_at<matched["correlated"][0]<summary_at and
            summary_at<native_summary_at<native_close_at<
            class_restored_at<first_final_at<last_at):
        raise VerificationError("R1161 mouse→C++→cleanup→bytecode lifecycle order broken")
    polls,presses,correlated=map(int,matched["summary"][1].groups())
    final_matches,final_polls,final_events=map(
        int,matched["restored"][1].groups())
    if not (1<=correlated<=presses<=polls<=256 and
            (final_matches,final_polls)==(correlated,polls) and
            1<=correlated<=shadow["reported_real_cpp_shadow_event14"] and
            final_events==shadow["reported_real_cpp_shadow_event14"]):
        raise VerificationError("R1161 source queued candidates and native events disagree")
    return dict(
        lwjgl_queue_primaries_correlated=correlated,
        original_queued_events=polls,
        reported_real_cpp_event14=final_events,
        physical_mouse="UNVERIFIED",
        original_game="UNVERIFIED_BY_LOG_PARSER_ALONE",
        module_enabled=False,
        game_writes=0
    )

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--target-stdout",required=True,type=Path)
    args=parser.parse_args()
    if args.target_stdout.stat().st_size>262144:
        raise SystemExit("R1161 target transcript too large")
    try:
        log=args.target_stdout.read_bytes().decode("utf-8","strict")
        report=verify_mouse_shadow(log)
    except (UnicodeDecodeError,VerificationError) as failure:
        raise SystemExit("R1161 rejected "+str(failure))
    print("R1161_ORIGINAL_MOUSE_QUEUE_CPP_SHADOW_TRANSCRIPT_STRUCTURAL_PASS "+
          "correlations="+str(report["lwjgl_queue_primaries_correlated"])+
          " nativeEvent14="+str(report["reported_real_cpp_event14"])+
          " originalHardwareInput=UNVERIFIED gameWrites=0 "+
          "realGameJVM=NOT_PROVEN_BY_PARSER")

if __name__=="__main__":
    main()
