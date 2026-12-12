#!/usr/bin/env python3
"""R606: one read-only isolated acceptance for real R546 source evidence.

Authenticates profile/JAR/DLL byte identity and log consistency only.
Does NOT establish original standalone Slinky client/runtime parity,
physical key ownership, human interaction, or 66 gameplay modules.
Never launches Minecraft, imports JNI, reads credentials or writes game files.
"""
import argparse
import json
from pathlib import Path
import audit_r574_reconstruction_parity as parity
import audit_r600_consolidated_source_session as source
import verify_r562_three_native_acceptance as artifact

def verify(root,expected_sha,repository_root=None):
    repository_root=(Path(repository_root).resolve() if repository_root
                     else Path(__file__).resolve().parents[1])
    root=Path(root).resolve()
    profile=artifact.verify(root,expected_sha,repository_root)
    trace_path=root/"r207-forge-stdout.log"
    if not trace_path.is_file() or trace_path.stat().st_size>2_000_000:
        raise ValueError("missing or oversized original-world stdout")
    transcript=trace_path.read_text(encoding="utf-8",errors="replace")
    observed=source.audit(transcript)
    inventory=parity.audit(
        repository_root,
        (repository_root/"docs/MODULE_MATRIX.md").read_text(
            encoding="utf-8"))
    errors=[]
    if profile["status"]!="PASS":
        errors.extend("profile: "+message
                      for message in profile["errors"])
    if observed["status"]!="PASS":
        errors.extend("world: "+message
                      for message in observed["errors"])
    if inventory["status"]!="PASS":
        errors.extend("ledger: "+message
                      for message in inventory["errors"])
    return {
        "schema":1,
        "status":"PASS" if not errors else "FAIL",
        "checks":"R606_ISOLATED_THREE_ACTION_PLUS_WORLD_SOURCE_EVIDENCE",
        "subchecks":{
            "artifact_byte_identity":profile["status"],
            "three_native_and_world_source_receipts":observed["status"],
            "66_module_inventory_consistency":inventory["status"],
        },
        "errors":errors,
        "checked_modules_with_live_action_source_candidates":3,
        "original_gameplay_modules_verified":0,
        "original_client_attested":False,
        "physical_input_proven":False,
        "all_66_modules_reconstructed":False,
        "game_installation_performed":False,
        "user_supervised_original_game_trial_still_required":True,
    }

def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--instance-root",type=Path,required=True)
    parser.add_argument("--expected-jar-sha256",required=True)
    parser.add_argument("--repository-root",type=Path)
    parser.add_argument("--json-out",type=Path)
    args=parser.parse_args()
    result=verify(
        args.instance_root,args.expected_jar_sha256,args.repository_root)
    payload=json.dumps(result,sort_keys=True,indent=2)
    if args.json_out:args.json_out.write_text(
        payload+"\n",encoding="utf-8")
    print(payload)
    if result["status"]!="PASS":raise SystemExit(2)

if __name__=="__main__":main()
