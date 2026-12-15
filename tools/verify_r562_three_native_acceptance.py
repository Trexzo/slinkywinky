#!/usr/bin/env python3
"""R562: one read-only receipt and file-integrity gate for R546 Forge trials.

This command cannot attest human physical input, a commercial original
SlinkyWinky executable, or completion of any of the 66 target modules.
It NEVER launches a game, mutates installation files, reads credentials,
contacts the network or invokes JNI.
"""
import argparse
import hashlib
import json
import re
import tempfile
from pathlib import Path

import audit_r553_three_native_trial as combined

MAX_LOG=2_000_000
PREFIX="slinkywinky-r539-independent-forge-"
REQUIRED_PREFLIGHT={
    "R546_THREE_NATIVE_MODULE_LOCAL_PROFILE":"True",
    "R546_EXPLICIT_POST_SLOW_AGENT":"True",
    "R539_TWO_NATIVE_MODULE_LOCAL_PROFILE":"False",
    "R565_NATIVE_JNI_TEMP_STAGED":"True",
    "PROFILE":"ISOLATED_TEMPORARY",
    "LOGIN":"OFFLINE_DUMMY",
}

def read_text(path):
    if not path.is_file() or path.stat().st_size>MAX_LOG:
        raise ValueError("missing or oversized evidence: "+path.name)
    return path.read_text(encoding="utf-8",errors="replace")

def check_sha(path, expected):
    value=hashlib.sha256()
    if not path.is_file() or path.stat().st_size>64_000_000:
        raise ValueError("missing or unbounded reviewed Forge JAR")
    with path.open("rb") as reader:
        for chunk in iter(lambda:reader.read(262144),b""):
            value.update(chunk)
    return value.hexdigest()==expected.lower()

def verify(root, expected_sha, repository_root=None):
    errors=[]
    if not isinstance(expected_sha,str) or not re.fullmatch(
            r"[0-9a-fA-F]{64}",expected_sha):
        raise ValueError("reviewed Forge JAR SHA256 must be exactly 64 hex")
    root=Path(root).resolve()
    temp=Path(tempfile.gettempdir()).resolve()
    name=root.name
    if (root.parent!=temp or not name.startswith(PREFIX) or
        not re.fullmatch(r"[A-Za-z0-9_-]{8,80}",name[len(PREFIX):])):
        raise ValueError("R562 accepts only one direct TEMP R539 dummy profile")
    if not root.is_dir():
        raise ValueError("isolated trial directory absent")
    try:
        # Never follow symlinks out of this isolated evidence tree.
        relative=(
            "mods/slinkywinky-preview-r207-reobf.jar",
            "natives/slinkywinky_jni.dll",
            "R207_INDEPENDENT_FORGE_PREFLIGHT.txt",
            "r207-forge-stdout.log",
            "r207-forge-stderr.log",
        )
        for path in relative:
            target=root/path
            if target.is_symlink() or not target.resolve().is_relative_to(root):
                errors.append("unsafe evidence target "+path)
        if errors:raise ValueError("; ".join(errors))
        jar=root/relative[0]
        if not check_sha(jar,expected_sha):
            errors.append("staged Forge JAR SHA256 mismatch")
        props={}
        # R655: relative[1] is the staged DLL, not text. Adding the
        # native artifact shifted the old preflight/stdout/stderr slots.
        for line in read_text(root/relative[2]).splitlines():
            if "=" in line:
                key,val=line.split("=",1)
                if key in props:
                    errors.append("duplicate preflight key "+key)
                props[key]=val
        for key,value in REQUIRED_PREFLIGHT.items():
            if props.get(key)!=value:
                errors.append("preflight admission mismatch: "+key)
        if props.get("REOBF_SHA256","").lower()!=expected_sha.lower() or (
            props.get("R546_EXPECTED_SOURCE_JAR_SHA256","").lower()!=
            expected_sha.lower()):
            errors.append("JAR digest not bound to preflight record")
        native_sha=props.get("NATIVE_JNI_SHA256","")
        if not re.fullmatch(r"[0-9a-fA-F]{64}",native_sha):
            errors.append("missing native DLL digest witness")
        elif not check_sha(root/relative[1],native_sha):
            errors.append("staged native JNI DLL SHA256 does not match preflight")
        if not any((root/"saves").glob("*/level.dat")):
            errors.append("no isolated local-world save evidence")
        source=read_text(root/relative[3])
        stderr=read_text(root/relative[4]) if (
            root/relative[4]).exists() else ""
        for bad in (
            "R548_NO_SLOW_SOURCE_ABORT",
            "R548_NO_SLOW_CLEANUP_UNCERTAIN",
            "R533_NATURAL_JUMP_LOCAL_ABORT",
            "R537_NO_HIT_DELAY_CLIENT_SOURCE_ABORT",
            "R537_NO_HIT_DELAY_MOUSE_SOURCE_ABORT",
            "R214_TRANSFORM_REFUSED",
            "R557_THREE_NATIVE_MENU_SOURCE_ABORT",
        ):
            if bad in source or bad in stderr:
                errors.append("explicit source or cleanup refusal: "+bad)
        # R545 two-native and R553 three-native audits share the same source.
        trace=combined.audit(source)
        if trace["status"]!="PASS":
            errors.extend(trace["errors"])
        code_root=(Path(repository_root).resolve() if repository_root else
                   Path(__file__).resolve().parents[1])
        import audit_r560_three_native_menu_contract as menu
        check=menu.audit(menu.load(code_root))
        if check["status"]!="PASS":
            errors.append("checked out GUI source contract incomplete")
    except (OSError,ValueError,UnicodeError) as problem:
        errors.append(str(problem))
    return {
        "schema":1,
        "status":"PASS" if not errors else "FAIL",
        "checks":"R565_SHA_BOUND_THREE_NATIVE_READ_ONLY_ACCEPTANCE",
        "profile":name,
        "sha256_expected":expected_sha.lower(),
        "native_modules_in_trial":["No Jump Delay","No Slow","No Hit Delay"],
        "log_consistency":("PASS" if not errors else "UNVERIFIED"),
        "errors":errors,
        "original_client_attested":False,
        "physical_input_proven":False,
        "all_66_modules_reconstructed":False,
        "installation_performed":False,
    }

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance-root",required=True,type=Path)
    parser.add_argument("--expected-jar-sha256",required=True)
    parser.add_argument("--json-out",type=Path)
    args=parser.parse_args()
    result=verify(args.instance_root,args.expected_jar_sha256)
    payload=json.dumps(result,sort_keys=True,indent=2)
    print(payload)
    if args.json_out: args.json_out.write_text(
        payload+"\n",encoding="utf-8")
    if result["status"]!="PASS":raise SystemExit(2)

if __name__=="__main__":main()
