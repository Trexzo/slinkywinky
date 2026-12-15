#!/usr/bin/env python3
"""R679: optional fifth-native Forge Anti Debuff field-source acceptance.

This is STRICTLY log/artifact/source consistency. The 'event18'
selection in this Forge experiment is a documented PlayerTick.END
surrogate, NEVER proof of the private original SlinkyWinky event18 hook.
"""
import argparse
import json
import re
from pathlib import Path
import audit_r543_two_native_trial as events
import audit_r600_consolidated_source_session as unified
import verify_r606_one_pass_isolated_acceptance as base
import verify_r656_fourth_native_sprint_acceptance as four
import verify_r562_three_native_acceptance as artifact

MARKERS={
 "on":"R670_REAL_MINECRAFT_GUISCREEN_ANTIDEBUFF_NATIVE_ACK",
 "effects":"R671_REAL_FORGE_NATIVE_ANTIDEBUFF_FIELD_WRITE",
 "retire":"R671_FIFTH_ANTIDEBUFF_GAME_FIELD_OWNER_RETIRED",
}
BANNED=(
 "R533_NATURAL_JUMP_LOCAL_ABORT",
 "R557_THREE_NATIVE_MENU_SOURCE_ABORT",
 "R548_NO_SLOW_SOURCE_ABORT",
 "R671_ANTIDEBUFF_SOURCE_ABORT",
 "R671_ANTIDEBUFF_CLEANUP_UNCERTAIN",
)
REGEX=r"(?<![A-Za-z0-9_]){}(?=\s|$)"
def parse(text):
 if len(text)>2_000_000 or "\x00" in text:
  raise ValueError("unbounded/binary native effects trial")
 records={key:[] for key in MARKERS}
 errors=[]
 for line_no,line in enumerate(text.splitlines(),1):
  for bad in BANNED:
   if re.search(REGEX.format(re.escape(bad)),line):
    errors.append("line %d aborted effects native owner: %s"%(line_no,bad))
  found=[]
  for key,marker in MARKERS.items():
   match=re.search(REGEX.format(re.escape(marker)),line)
   if match:found.append((key,match))
  if len(found)>1:
   errors.append("line %d merged independent native effects markers"%line_no)
  elif found:
   key,match=found[0]
   fields,duplicates=events.fields(line[match.end():])
   if duplicates:errors.append("duplicate source effects fields "+str(duplicates))
   records[key].append((line_no,fields))
 return records,errors

def audit_text(text,preflight,world_epoch):
 rec,errors=parse(text)
 props={}
 for line in preflight.splitlines():
  if "=" in line:
   key,value=line.split("=",1)
   if key in props:errors.append("duplicate preflight key "+key)
   props[key]=value
 for key,value in (
  ("R665_FIFTH_NATIVE_ANTIDEBUFF_PROFILE","True"),
  ("R546_THREE_NATIVE_MODULE_LOCAL_PROFILE","True"),
  ("R565_NATIVE_JNI_TEMP_STAGED","True"),
  ("PROFILE","ISOLATED_TEMPORARY"),
  ("LOGIN","OFFLINE_DUMMY"),
 ):
  if props.get(key)!=value:
   errors.append("missing native fifth-source property "+key)
 acks=rec["on"]
 if len(acks)!=2:
  errors.append("fifth F7 native effects needs one ON then one OFF ACK")
 generation=None
 if len(acks)==2:
  for i,(line,fields) in enumerate(acks):
   desired=str(1-i)
   if any(fields.get(k)!=v for k,v in (
      ("requested",desired),("active",desired),
      ("clicks",str(i+1)),("source","vanilla_gui_actionPerformed"),
      ("originalEvent18","UNVERIFIED"),
      ("distinctConsent","1"))):
    errors.append("native fifth effects GUI ACK/consent mismatch")
   value=fields.get("generation","")
   if not value.isdigit() or int(value)<=0:
    errors.append("fifth effect native GUI missing generation")
   elif generation is None:generation=int(value)
   elif generation!=int(value):errors.append("effects GUI source epoch changed")
  if acks[0][0]>=acks[1][0]:
   errors.append("fifth native effects ON must precede OFF")
 if not generation or world_epoch!=generation:
  errors.append("fifth effects GUI source does not match R600 world epoch")
 writes=rec["effects"]
 if not writes:errors.append("no acknowledged native effects field mutation")
 blind_count=0;portal_count=0;timestamps=[]
 for line,fields in writes:
  if len(acks)==2 and not acks[0][0]<line<acks[1][0]:
   errors.append("fifth effects changed game fields outside GUI selected lease")
  for key,value in (
     ("generation",str(generation)),
     ("nativeActive","1"),("requested","1"),
     ("source","FML_PlayerTick_END"),
     ("originalEvent18","UNVERIFIED"),
     ("distinctConsent","1")):
   if fields.get(key)!=value:
    errors.append("native fifth effects write lacks source "+key)
  blind=fields.get("blindnessWritten","")
  portal=fields.get("portalWritten","")
  if blind not in ("0","1") or portal not in ("0","1") or (
      blind=="0" and portal=="0"):
   errors.append("fifth effects source no actual field effect")
  if blind=="1":blind_count+=1
  if portal=="1":portal_count+=1
  raw=fields.get("sourceMs","")
  if not raw.isdigit() or int(raw)<=0:
   errors.append("fifth effect has no numeric source-clock receipt")
  else:timestamps.append(int(raw))
 if len(timestamps)!=len(set(timestamps)) or timestamps!=sorted(timestamps):
  errors.append("fifth effects source clock replayed or rewound")
 retires=rec["retire"]
 if len(retires)!=1:
  errors.append("fifth effects owner has no single retirement receipt")
 else:
  line,fields=retires[0]
  if len(acks)==2 and line<=acks[1][0]:
   errors.append("fifth game action owner retired before last native GUI ACK")
  for key,value in (
     ("blindnessWrites",str(blind_count)),
     ("portalWrites",str(portal_count)),
     ("originalEvent18","UNVERIFIED"),
     ("distinctConsent","1")):
   if fields.get(key)!=value:
    errors.append("fifth owner retirement was inconsistent with field writes: "+key)
 return {
  "schema":1,"status":"PASS" if not errors else "FAIL",
  "checks":"R679_INDEPENDENT_FIFTH_NATIVE_EFFECTS_FORGE_SOURCE",
  "errors":errors,"world_generation":generation,
  "blindness_field_writes":blind_count,
  "portal_field_writes":portal_count,
  "original_event18_verified":False,
  "original_client_attested":False,
  "all_66_modules_reconstructed":False,
 }

def verify(root,expected_sha,repository_root=None):
 root=Path(root).resolve()
 repository_root=(Path(repository_root).resolve() if repository_root
     else Path(__file__).resolve().parents[1])
 preflight=artifact.read_text(root/"R207_INDEPENDENT_FORGE_PREFLIGHT.txt")
 fourth=("R641_FOURTH_NATIVE_SPRINT_PROFILE=True" in
         preflight.splitlines())
 baseline=(four.verify(root,expected_sha,repository_root) if fourth
           else base.verify(root,expected_sha,repository_root))
 source=artifact.read_text(root/"r207-forge-stdout.log")
 result=unified.audit(source)
 observed=audit_text(source,preflight,result.get("world_input_generation"))
 errors=list(baseline["errors"])
 errors.extend("R679: "+x for x in observed["errors"])
 errors.extend("R600: "+x for x in result["errors"])
 if baseline["status"]!="PASS":
  errors.append("prior 3/4-module native source acceptance did not pass")
 if result["status"]!="PASS":
  errors.append("actual source owner timeline and JNI world witness missing")
 return {
   "schema":1,"status":"PASS" if not errors else "FAIL",
   "checks":"R679_ONE_PASS_FIFTH_NATIVE_EFFECTS_LOCAL_SOURCE",
   "subchecks":{
    "reviewed_artifact_and_previous_native_sources":baseline["status"],
    "fifth_native_effects_field_source":observed["status"],
    "world_source_epoch":result["status"],
   },
   "errors":errors,
   "local_trial_native_action_modules":5 if fourth else 4,
   "blindness_field_writes":observed["blindness_field_writes"],
   "portal_field_writes":observed["portal_field_writes"],
   "original_event18_verified":False,
   "original_client_attested":False,
   "original_gameplay_modules_verified":0,
   "physical_input_proven":False,
   "all_66_modules_reconstructed":False,
   "installation_performed":False,
 }

def main():
 parser=argparse.ArgumentParser(description=__doc__)
 parser.add_argument("--instance-root",type=Path,required=True)
 parser.add_argument("--expected-jar-sha256",required=True)
 parser.add_argument("--repository-root",type=Path)
 parser.add_argument("--json-out",type=Path)
 args=parser.parse_args()
 result=verify(args.instance_root,args.expected_jar_sha256,
               args.repository_root)
 payload=json.dumps(result,sort_keys=True,indent=2)
 if args.json_out:args.json_out.write_text(payload+"\n",encoding="utf-8")
 print(payload)
 if result["status"]!="PASS":raise SystemExit(2)
if __name__=="__main__":main()
