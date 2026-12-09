"""R842: execute the *actual* CI shell-driver log verifiers, offline.

R820 introduced real-client focus diagnostics, but a broken multiline echo
exited bash 127; the R780 GL receipt parser also had a doubly escaped digit
regex. This suite prevents both errors from surviving source-only audits.

Runs no Minecraft client, changes no game state and makes no live-fidelity
claim. Real Forge X11 acceptance remains a separate required workflow.
"""
import os
from pathlib import Path
import re
import subprocess
import sys
import tempfile
import unittest

ROOT=Path(__file__).resolve().parents[1]
SCRIPTS={
 "r738":ROOT/"tools/run_r738_x11_input.sh",
 "r780":ROOT/"tools/run_r766_chest_x11_input.sh",
}
LOG_ENV={"r738":"R738_LOG","r780":"R766_LOG"}
PASS_MARKER={
 "r738":"R738_REAL_MINECRAFT_189_X11_GUI_RENDER_PASS",
 "r780":"R780_REAL_MINECRAFT_189_CHEST_GUI_NONEMPTY_GL_PASS",
}

def bash_source_valid(profile):
 source=SCRIPTS[profile].read_text(encoding="utf-8")
 syntax=subprocess.run(["bash","-n",str(SCRIPTS[profile])],
                       capture_output=True,text=True,check=False)
 if syntax.returncode:
  raise AssertionError("invalid real-client bash syntax: "+syntax.stderr)
 return source

def verify_focus_source(profile,source):
 marker={
  "r738":"R801_REAL_MINECRAFT_X11_FOCUSED_BEFORE_READY",
  "r780":"R801_REAL_CHEST_X11_FOCUSED_BEFORE_NATIVE_ROWS",
 }[profile]
 ready={
  "r738":'await_marker "R738_REAL_FORGE_OS_INPUT_READY"',
  "r780":'await_marker "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY"',
 }[profile]
 key={"r738":"F6","r780":"F4"}[profile]
 # Source must have exactly one executable single-line atomic printf,
 # instead of a separate shell command containing a quoted "window=..."
 # value. The latter runs as a nonexistent binary and returns exit 127.
 match=re.findall(r"^printf '("+re.escape(marker)+
  r" window=%s automatedOsInput=1 physicalInputVerified=0\\n)' \"\$window\"$",
  source,re.M)
 if len(match)!=1:
  raise AssertionError("broken or split focus-marker shell command")
 if re.search(r'^\s*echo\s+"R801_[^\n]+"\s*\+\s*$',source,re.M):
  raise AssertionError("R801 echo is split into two shell commands")
 if re.search(r'^\s*"window=\$window ',source,re.M):
  raise AssertionError("quoted OS-input window data is an executable command")
 ordered=[
  'xdotool windowfocus --sync "$window"',
  "printf '"+marker,
  ready,
  "xdotool keydown --clearmodifiers "+key,
  "xdotool keyup --clearmodifiers "+key,
  "xdotool click --clearmodifiers 1",
 ]
 # F6 has *two* independently witnessed XTEST left clicks: one in the
 # world to acquire Minecraft 1.8.9 mouse focus and one later on the
 # genuine GuiScreen. Chest F4 keeps its previously proven right-click
 # focus handshake and single GUI left click.
 if profile=="r738":
  expected_left=2
  focus_grab="xdotool click --clearmodifiers 1"
  focus_receipt="R950_REAL_MINECRAFT_X11_INGAME_LEFT_FOCUS_REQUESTED"
  gui_receipt="R951_REAL_MINECRAFT_GUI_LEFT_CLICK_SENT"
 else:
  expected_left=1
  focus_grab="xdotool click --clearmodifiers 3"
  focus_receipt="R895_REAL_CHEST_X11_FOCUS_GRAB_REQUESTED"
  gui_receipt="R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK"
 if source.count("xdotool click --clearmodifiers 1")!=expected_left:
  raise AssertionError("missing or repeated distinct X11 left click")
 if source.count(focus_grab)!=(2 if profile=="r738" else 1):
  raise AssertionError("missing separately admitted OS focus-grab click")
 if focus_receipt not in source or gui_receipt not in source:
  raise AssertionError("missing exact OS source provenance receipts")
 # The *last* left click is the actual GuiScreen action, never the
 # CI-only in-world focus click.
 positions=[source.find(item) if item!="xdotool click --clearmodifiers 1"
            else source.rfind(item) for item in ordered]
 if any(pos<0 for pos in positions) or positions!=sorted(positions):
  raise AssertionError("actual LWJGL focus/ready/OS input order regressed")
 begin=source.find(ready)
 press=source.find("xdotool keydown --clearmodifiers "+key)
 grab=source.find(focus_grab)
 if not begin<grab<press:
  raise AssertionError("in-game focus must precede genuine X11 "+key)
 if profile=="r738" and not press<source.rfind(focus_grab):
  raise AssertionError("GUI click cannot occur before the F6 hotkey")
 if "physicalInputVerified=1" in source or "originalRenderer=VERIFIED" in source:
  raise AssertionError("physical/original commercial parity incorrectly claimed")

def embedded_receipt_checker(profile):
 source=bash_source_valid(profile)
 verify_focus_source(profile,source)
 # Execute the exact inline Python from the real .sh driver, rather than
 # implementing a second model of the acceptance rules in this test file.
 match=re.search(r"^python3 - <<'PY'\n(?P<body>.*?)^PY\s*$",
                 source,re.M|re.S)
 if match is None:
  raise AssertionError("real bash driver lost its Python receipt verifier")
 return match.group("body")

def check_receipt(profile,fixture):
 script=embedded_receipt_checker(profile)
 with tempfile.TemporaryDirectory(prefix="slinky-r842-") as root:
  log=Path(root)/"game.log"
  log.write_text(fixture,encoding="utf-8")
  env=dict(os.environ)
  env[LOG_ENV[profile]]=str(log)
  return subprocess.run([sys.executable,"-c",script],
                        env=env,capture_output=True,text=True,check=False)

def r738_good():
 rows=[
  "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED "+
  "originalF6=64 temporarilyDisabled=1 "+
  "nativeModuleKeyUnchanged=1 settingsSaved=0",
  "R717_NO_HURT_CAM_REAL_FORGE_GUI_TEMP_GATE_PASS",
  "R738_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED",
  "R738_REAL_FORGE_OS_INPUT_READY",
  "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED",
  "R718_REAL_FORGE_GUI_OPENED noFieldWrites=1",
  "R718_REAL_FORGE_NO_HURT_CAM_GUI_CLICK_ACK",
  "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK",
 ]
 for frame in range(1,9):
  rows.append("R799_REAL_FORGE_RENDER_START_SENTINEL frame="+str(frame)+
   " observedBefore=0 after=2147483647 originalRenderer=UNVERIFIED")
  rows.append("R799_REAL_FORGE_RENDER_END_CONFIRMED frame="+str(frame)+
   " originalRenderer=UNVERIFIED")
 rows.extend([
  "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED "+
  "restoredF6=64 nativeModuleKeyUnchanged=1 settingsSaved=0",
  "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS "+
  "frames=8 nativeRegistered=0 restoredValue=0 originalRenderer=UNVERIFIED",
  "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS "+
  "frames=8 x11Keyboard=1 x11Mouse=1 physicalClickVerified=0 "+
  "originalRenderer=UNVERIFIED",
 ])
 return "\n".join(rows)+"\n"

def r780_good(rows=2,gl_rows=None):
 if gl_rows is None:gl_rows=rows
 lines=[
  "R751_CHEST_GUI_TEMP_GATE_PASS",
  "R790_EXACT_R300_CHEST_CI_ADMISSION status=PASS",
  "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_REQUESTED",
  "R766_REAL_INTEGRATED_SERVER_CHEST_FIXTURE_STAGED",
  "R766_REAL_NATIVE_CHEST_SOURCE_ROWS_READY chestRows="+str(rows),
  "R752_REAL_MINECRAFT_CHEST_GUI_OPENED",
  "R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK",
  "R754_REAL_FORGE_NATIVE_CHEST_GUI_64_FRAMES_PASS",
  "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS "+
  "frames=64 latestRows="+str(rows)+
  " nativeController=R297 openGlSubmitted=1"+
  " glError=0 verifiedGlRows="+str(gl_rows)+
  " automatedX11Input=1 physicalClickVerified=0"+
  " fixtureWorldWrite=1 chestModuleWorldWrites=0"+
  " originalCommercialGui=UNVERIFIED",
 ]
 return "\n".join(lines)+"\n"

class RealMinecraftDriverReceiptTests(unittest.TestCase):
 def test_both_bash_drivers_are_valid_shell(self):
  for profile in SCRIPTS:
   self.assertTrue(bash_source_valid(profile).startswith("#!/usr/bin/env bash"))
 def test_both_x11_focus_sequences_are_atomic(self):
  for profile in SCRIPTS:
   verify_focus_source(profile,bash_source_valid(profile))
 def test_r738_real_hurt_camera_fixture_receipt_accepted(self):
  r=check_receipt("r738",r738_good())
  self.assertEqual(r.returncode,0,r.stdout+r.stderr)
  self.assertIn(PASS_MARKER["r738"],r.stdout)
 def test_r780_real_nonempty_gl_fixture_receipt_accepted(self):
  r=check_receipt("r780",r780_good())
  self.assertEqual(r.returncode,0,r.stdout+r.stderr)
  self.assertIn(PASS_MARKER["r780"],r.stdout)
 def test_r780_multiple_positive_rows_accepted(self):
  for count in (1,3,7):
   r=check_receipt("r780",r780_good(count))
   self.assertEqual(r.returncode,0,(count,r.stdout,r.stderr))
 def test_r780_nonmatching_gl_rows_refused(self):
  r=check_receipt("r780",r780_good(2,3))
  self.assertNotEqual(r.returncode,0)
  self.assertIn("R784_REAL_FORGE_CHEST_GL_ERROR_OR_ROWS_MISMATCH",r.stderr)
 def test_r780_zero_rows_refused(self):
  r=check_receipt("r780",r780_good(0))
  self.assertNotEqual(r.returncode,0)
 def test_r780_missing_x11_gui_callback_refused(self):
  r=check_receipt("r780",r780_good().replace(
   "R752_REAL_MINECRAFT_CHEST_GUI_CLICK_ACK","MISSING_ACTUAL_GUI_CALLBACK"))
  self.assertNotEqual(r.returncode,0)
 def test_r780_forged_physical_click_refused(self):
  r=check_receipt("r780",r780_good().replace(
   "physicalClickVerified=0","physicalClickVerified=1"))
  self.assertNotEqual(r.returncode,0)
 def test_r780_crash_or_failure_receipt_refused(self):
  r=check_receipt("r780",r780_good()+
   "R768_REAL_CHEST_GUI_JNI_GL_CI_ABORT\n")
  self.assertNotEqual(r.returncode,0)
 def test_r990_vanilla_f6_conflict_must_be_released(self):
  log=r738_good().replace(
   "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED",
   "R990_FAKE_TWITCH_STREAM_OVERRIDE")
  self.assertNotEqual(check_receipt("r738",log).returncode,0)
 def test_r990_vanilla_stream_key_must_be_restored(self):
  log=r738_good().replace(
   "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED",
   "R990_FAKE_STREAM_RESTORE")
  self.assertNotEqual(check_receipt("r738",log).returncode,0)
 def test_r990_streaming_ui_cannot_be_accepted(self):
  self.assertNotEqual(check_receipt("r738",
      r738_good()+"GuiStreamUnavailable\n").returncode,0)
 def test_r990_wrong_original_f6_key_is_refused(self):
  self.assertNotEqual(check_receipt("r738",
      r738_good().replace("originalF6=64","originalF6=65")).returncode,0)
 def test_r738_missing_interior_render_end_refused(self):
  r=check_receipt("r738",r738_good().replace(
   "R799_REAL_FORGE_RENDER_END_CONFIRMED frame=5",
   "R799_FAKE_END frame=5"))
  self.assertNotEqual(r.returncode,0)
 def test_r738_render_source_reorder_refused(self):
  log=r738_good()
  old=("R799_REAL_FORGE_RENDER_START_SENTINEL frame=3 "+
       "observedBefore=0 after=2147483647 originalRenderer=UNVERIFIED"+
       chr(10)+"R799_REAL_FORGE_RENDER_END_CONFIRMED frame=3")
  changed=("R799_REAL_FORGE_RENDER_END_CONFIRMED frame=3"+
           chr(10)+"R799_REAL_FORGE_RENDER_START_SENTINEL frame=3 "+
           "observedBefore=0 after=2147483647 originalRenderer=UNVERIFIED")
  self.assertIn(old,log)
  r=check_receipt("r738",log.replace(old,changed))
  self.assertNotEqual(r.returncode,0)
 def test_r738_missing_end_receipt_refused(self):
  # R738 driver requires the eight-frame acceptance marker itself. A
  # frame-END trace alone is useful diagnostics, not acceptance authority.
  r=check_receipt("r738",r738_good().replace(
   "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS",
   "R724_FALSE_EIGHT_FRAME_PASS"))
  self.assertNotEqual(r.returncode,0)
 def test_r738_synthetic_callback_refused(self):
  r=check_receipt("r738",r738_good()+
   "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED\n")
  self.assertNotEqual(r.returncode,0)
 def test_r738_external_writer_or_abort_refused(self):
  r=check_receipt("r738",r738_good()+
   "R723_REAL_FORGE_GUI_NO_HURT_CAM_FAIL\n")
  self.assertNotEqual(r.returncode,0)
 def test_r738_wrong_order_refused(self):
  source=r738_good()
  original="R738_REAL_FORGE_OS_INPUT_READY\nR738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED"
  modified="R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED\nR738_REAL_FORGE_OS_INPUT_READY"
  self.assertIn(original,source)
  r=check_receipt("r738",source.replace(original,modified))
  self.assertNotEqual(r.returncode,0)
 def test_ci_only_ingame_focus_grab_precedes_f6(self):
  source=bash_source_valid("r738")
  self.assertIn("R950_REAL_MINECRAFT_X11_INGAME_LEFT_FOCUS_REQUESTED",source)
  with self.assertRaises(AssertionError):
   verify_focus_source("r738",source.replace(
    "xdotool click --clearmodifiers 1","echo skipFocusGrab",1))
 def test_r950_gui_click_separately_required(self):
  source=bash_source_valid("r738")
  needle="xdotool click --clearmodifiers 1"
  self.assertEqual(source.count(needle),2)
  at=source.rfind(needle)
  with self.assertRaises(AssertionError):
   verify_focus_source("r738",source[:at]+"echo fakeGuiClick"+source[at+len(needle):])
 def test_r951_genuine_f6_retries_required(self):
  source=bash_source_valid("r738")
  self.assertIn("for attempt in 1 2 3; do",source)
  self.assertIn('if grep -Fq "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED"',source)
  executable="\n".join(line for line in source.splitlines()
     if not line.lstrip().startswith("#"))
  self.assertNotIn("KeyBinding.onTick(",executable)
  self.assertNotIn("GuiScreen.actionPerformed(",executable)
 def test_ci_only_chest_focus_grab_precedes_f4(self):
  source=bash_source_valid("r780")
  self.assertIn("R895_REAL_CHEST_X11_FOCUS_GRAB_REQUESTED",source)
  with self.assertRaises(AssertionError):
   verify_focus_source("r780",source.replace(
    "xdotool click --clearmodifiers 3","echo skipFocusGrab"))
 def test_split_echo_regression_refused_by_source(self):
  for profile in SCRIPTS:
   source=bash_source_valid(profile)
   marker={
    "r738":"R801_REAL_MINECRAFT_X11_FOCUSED_BEFORE_READY",
    "r780":"R801_REAL_CHEST_X11_FOCUSED_BEFORE_NATIVE_ROWS",
   }[profile]
   start=("printf '"+marker+
     " window=%s automatedOsInput=1 physicalInputVerified=0\\n' \"$window\"")
   self.assertIn(start,source)
   broken=('echo "'+marker+'" +'+chr(10)+
     '     "window=$window automatedOsInput=1 physicalInputVerified=0"')
   with self.assertRaises(AssertionError):
    verify_focus_source(profile,source.replace(start,broken))

if __name__=="__main__":
 unittest.main()
