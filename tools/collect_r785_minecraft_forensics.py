#!/usr/bin/env python3
"""R785: bounded, reproducible CI diagnostics for failed real Minecraft 1.8.9.

Never interprets build-only success as gameplay acceptance. Reads only the
explicit CI dummy gameDir and explicit Gradle stdout log. No network, secrets,
GitHub write access, or user profile inspection. Uploaded artifacts are
forensic evidence rather than claims of original commercial client parity.
"""
import argparse
import hashlib
import json
from pathlib import Path
import re
import shutil

PROFILE_DIRS={
 "r733":"slinkywinky-r717-independent-forge-R733CI",
 "r738":"slinkywinky-r717-independent-forge-R738CI",
 "r780":"slinkywinky-r303-independent-forge-R766CI",
 "r861":"slinkywinky-r304-independent-forge-R861CI",
 "r1022":"slinkywinky-r304-independent-forge-R1022CI",
 "r1027":"slinkywinky-r307-independent-forge-R1027CI",
}
ACCEPTED={
 "r733":"R733_REAL_FORGE_GUI_EIGHT_RENDER_FRAMES_CI_PASS",
 "r738":"R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS",
 "r780":"R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS",
 "r861":"R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS",
 "r1022":"R1024_REAL_MINECRAFT_189_PLAYER_ESP_JNI_GL_CI_PASS",
 "r1027":"R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS",
}
MARKER=re.compile(r"R(?:[3-9]\d{2}|1\d{3})_[A-Z0-9_]+")
ROOT_ERROR=re.compile(
 r"(?i)(?:^|\b)(?:Caused by:|java\.lang\.[A-Za-z]+(?:Exception|Error)|"
 r"modloadingexception|NoClassDefFoundError|NoSuchMethodError|"
 r"Exception in thread|Exception while|crash report|fatal error|BUILD FAILED)"
)
MAX_SINGLE=6*1024*1024
MAX_SOURCES=32
MAX_EXCERPT=24

def read_tail(path,limit=MAX_SINGLE):
 with path.open("rb") as f:
  size=path.stat().st_size
  if size>limit:f.seek(size-limit)
  raw=f.read(limit)
 return raw.decode("utf-8","replace")

def summarize(profile,game_dir,stdout_log,out_dir,thread_dump=None):
 if profile not in PROFILE_DIRS:raise ValueError("unknown CI profile")
 game_dir=Path(game_dir).resolve()
 stdout_log=Path(stdout_log).resolve()
 out_dir=Path(out_dir).resolve()
 if game_dir.name!=PROFILE_DIRS[profile]:
  raise ValueError("refusing non-dummy or wrong-profile Minecraft gameDir")
 if out_dir==game_dir or game_dir in out_dir.parents:
  raise ValueError("do not place diagnostic files inside Minecraft gameDir")
 out_dir.mkdir(parents=True,exist_ok=True)
 sources=[]
 # Names are always relative to the explicit, known isolated gameDir.
 for folder,pattern in (("crash-reports","*.txt"),
                        ("logs","latest.log"),
                        ("logs","fml-client-latest.log"),
                        ("logs","fml-client-*.log"),
                        ("","fml-client-latest.log")):
  parent=game_dir/folder if folder else game_dir
  if not parent.is_dir():continue
  for path in sorted(parent.glob(pattern),reverse=True):
   if len(sources)>=MAX_SOURCES:break
   canonical=path.resolve()
   if not path.is_file() or (canonical!=game_dir and
       game_dir not in canonical.parents):
    continue
   if canonical not in sources:sources.append(canonical)
 if stdout_log.is_file() and stdout_log not in sources:
  sources.append(stdout_log)
 summary={
  "schema":1,"profile":profile,
  "expected_receipt":ACCEPTED[profile],
  "acceptance_verified":False,
  "forensic_only":True,
  "original_commercial_parity_verified":False,
  "files":[],"exception_excerpts":[],"runtime_markers":[],
 }
 observed=set()
 for num,src in enumerate(sources):
  data=read_tail(src)
  if not data:continue
  # The source log remains useful even if the CI process terminated before
  # its first gameplay receipt; do not print every huge ForgeGradle line.
  if src==stdout_log:
   name="driver-stdout.log"
  else:
   name="game-%02d-%s"%(num,src.name)
  dest=out_dir/name
  dest.write_text(data,encoding="utf-8")
  digest=hashlib.sha256(dest.read_bytes()).hexdigest()
  summary["files"].append({"name":name,
    "source_name":src.name,"sha256":digest,
    "bytes":dest.stat().st_size,"truncated":src.stat().st_size>MAX_SINGLE})
  lines=data.splitlines()
  for i,line in enumerate(lines):
   if ROOT_ERROR.search(line):
    lo=max(0,i-2);hi=min(len(lines),i+4)
    excerpt="\n".join(lines[lo:hi])[-3000:]
    if excerpt not in observed and len(summary["exception_excerpts"])<MAX_EXCERPT:
     summary["exception_excerpts"].append({
       "file":name,"line":i+1,"excerpt":excerpt})
     observed.add(excerpt)
   for match in MARKER.finditer(line):
    value=match.group(0)
    if value not in summary["runtime_markers"]:
     summary["runtime_markers"].append(value)
 # Preserve a bounded, separately produced live JVM stack capture, if any.
 # Only the explicit R1050 diagnostic in the same runner-temp directory
 # as stdout is admitted. No arbitrary local files or linked paths.
 if thread_dump is not None:
  diag=Path(thread_dump)
  if (profile!="r1027" or
      diag.name!="r1050-world-unload-jvm-thread-dump.txt" or
      diag.is_symlink() or
      diag.parent.resolve()!=stdout_log.parent):
   raise ValueError("unscoped R1050 thread diagnostic")
  if diag.is_file():
   data=read_tail(diag,384*1024+512)
   dest=out_dir/"r1050-world-unload-jvm-thread-dump.txt"
   dest.write_text(data,encoding="utf-8")
   summary["files"].append({"name":dest.name,
     "source_name":diag.name,
     "sha256":hashlib.sha256(dest.read_bytes()).hexdigest(),
     "bytes":dest.stat().st_size,
     "truncated":diag.stat().st_size>384*1024+512})
 # A CI acceptance can never be inferred from mere text grep: the dedicated
 # exact-head workflow separately checks process exit and ordered receipts.
 summary["runtime_markers"]=summary["runtime_markers"][:80]
 (out_dir/"manifest.json").write_text(
   json.dumps(summary,indent=2,sort_keys=True)+"\n",encoding="utf-8")
 print("R785_FORENSICS_COLLECTED profile="+profile+
       " files="+str(len(summary["files"]))+
       " exceptions="+str(len(summary["exception_excerpts"]))+
       " gameplayAcceptance=NOT_ASSERTED")
 for item in summary["exception_excerpts"][:6]:
  print("R785_EXCEPTION "+item["file"]+" line="+str(item["line"]))
  print(item["excerpt"][-1400:])
 return summary

if __name__=="__main__":
 parser=argparse.ArgumentParser()
 parser.add_argument("--profile",choices=sorted(PROFILE_DIRS),required=True)
 parser.add_argument("--game-dir",required=True)
 parser.add_argument("--stdout-log",required=True)
 parser.add_argument("--out",required=True)
 parser.add_argument("--thread-dump")
 args=parser.parse_args()
 summarize(args.profile,args.game_dir,args.stdout_log,args.out,args.thread_dump)
