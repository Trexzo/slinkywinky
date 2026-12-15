"""R1012: real 1.8.9 vanilla Twitch F6 key collision and lease restoration.

Source checks distinguish a temporary CI-only vanilla-key release from
a forged No Hurt Cam GUI activation or permanent game setting write.
Real game acceptance still requires the separate R750 X11 workflow.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
 "trial":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiTrial.java",
 "driver":"tools/run_r738_x11_input.sh",
 "workflow":".github/workflows/r750-real-forge-x11-gui.yml",
}
def audit(source):
 issues=[]
 trial=source.get("trial","")
 driver=source.get("driver","")
 wf=source.get("workflow","")
 ctor=trial.split("public ForgeR717NoHurtCamGuiTrial(Minecraft client) {",1)
 if len(ctor)!=2:issues.append("original R717 Forge owner constructor missing")
 else:
  section=ctor[1].split("private void restoreR990VanillaStreamF6()",1)[0]
  keys=[
   "if(R738_OS_INPUT_CI) {",
   "mc.gameSettings.keyBindStreamStartStop",
   "if(vanilla==null || vanilla.getKeyCode()!=Keyboard.KEY_F6)",
   "r990VanillaStreamOriginal=vanilla.getKeyCode()",
   "vanilla.setKeyCode(Keyboard.KEY_NONE)",
   "KeyBinding.resetKeyBindingArrayAndHash()",
   "r990VanillaStreamLeased=true",
   "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED",
   "ClientRegistry.registerKeyBinding(key);",
  ]
  loc=[section.find(x) for x in keys]
  if any(k<0 for k in loc) or loc!=sorted(loc):
   issues.append("R990 CI-only real vanilla F6 release must precede custom registration")
  if section.count("if(R738_OS_INPUT_CI) {")!=1:
   issues.append("vanilla stream key release must be separately CI-scoped")
 restore=trial.split("private void restoreR990VanillaStreamF6(){",1)
 if len(restore)!=2:issues.append("R990 explicit restore method absent")
 else:
  section=restore[1].split("private void ownerOnly()",1)[0]
  for needed in (
   "if(!r990VanillaStreamLeased)return;",
   "if(vanilla==null || vanilla.getKeyCode()!=Keyboard.KEY_NONE)",
   "vanilla.setKeyCode(r990VanillaStreamOriginal)",
   "KeyBinding.resetKeyBindingArrayAndHash()",
   "r990VanillaStreamLeased=false",
   "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED",
   "settingsSaved=0",
  ):
   if needed not in section:issues.append("R990 restoration missing "+needed)
 for needed in (
  "if(R738_OS_INPUT_CI)restoreR990VanillaStreamF6();",
  "restoreR990VanillaStreamF6();",
  '"GuiStreamUnavailable".equals(',
  "R990 unexpected vanilla Twitch F6 consumed OS input",
 ):
  if needed not in trial:issues.append("R990 real Forge fail-closed witness missing "+needed)
 fail_body=trial.split("private void fail(Throwable error){",1)
 if len(fail_body)!=2 or (
    "try {\n                restoreR990VanillaStreamF6();" not in fail_body[1]):
  issues.append("R990 must restore the vanilla F6 binding during failed render cleanup")
 if trial.count("KeyBinding.resetKeyBindingArrayAndHash()")!=2:
  issues.append("R990 must refresh vanilla key map before and after original F6 lease")
 if "mc.gameSettings.saveOptions(" in trial or "KeyBinding.onTick(" in trial:
  issues.append("R990 tried persisting settings or synthesizing input")
 marker_order=[
  'await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED"',
  "xdotool keydown --clearmodifiers F6",
  'await_marker "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK"',
  'await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED"',
  'await_marker "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS"',
 ]
 loc=[driver.find(x) for x in marker_order]
 if any(k<0 for k in loc) or loc!=sorted(loc):
  issues.append("R990 real X11 release/key/GUI/restore/finish order wrong")
 if ("if \"GuiStreamUnavailable\" in data:" not in driver or
     'if ("originalF6=64 temporarilyDisabled=1" not in data or' not in driver or
     '"restoredF6=64 nativeModuleKeyUnchanged=1 settingsSaved=0" not in data' not in driver):
  issues.append("driver must refuse vanilla Twitch F6 takeover or failed restoration")
 if "GuiStreamUnavailable" not in driver:
  issues.append("R990 unrecognized streaming screen must fail")
 if "SLINKYWINKY_R717_NO_HURT_GUI: \"1\"" not in wf or (
    "bash tools/run_r738_x11_input.sh" not in wf):
  issues.append("real Minecraft exclusive F6 CI job absent")
 return issues

class VanillaF6StreamCollision(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.content={k:(ROOT/p).read_text(encoding="utf-8")
               for k,p in P.items()}
 def test_exact_f6_twitch_collision_fix_and_restoration(self):
  self.assertEqual(audit(self.content),[])
 def deny(self,k,old,new):
  f=self.content.copy()
  self.assertIn(old,f[k])
  f[k]=f[k].replace(old,new,1)
  self.assertNotEqual(audit(f),[],(k,old,new))
 def test_vanilla_twitch_key_cannot_remain_f6(self):
  self.deny("trial","vanilla.setKeyCode(Keyboard.KEY_NONE)",
            "vanilla.setKeyCode(Keyboard.KEY_F6)")
 def test_stream_key_mapping_must_rebuild(self):
  self.deny("trial","KeyBinding.resetKeyBindingArrayAndHash()",
            "unsafeNoopKeyMapRefresh()")
 def test_exact_stock_stream_field_required(self):
  self.deny("trial","mc.gameSettings.keyBindStreamStartStop",
            "mc.gameSettings.keyBindStreamPauseUnpause")
 def test_r738_ci_consent_cannot_be_removed(self):
  self.deny("trial","if(R738_OS_INPUT_CI) {",
            "if(true) {")
 def test_restore_cannot_be_omitted_from_success(self):
  self.deny("trial","if(R738_OS_INPUT_CI)restoreR990VanillaStreamF6();",
            "if(R738_OS_INPUT_CI)fakeRestore();")
 def test_restore_cannot_be_omitted_from_abort(self):
  self.deny("trial","                restoreR990VanillaStreamF6();",
            "                fakeRestore();")
 def test_driver_requires_restoration_before_acceptance(self):
  self.deny("driver",
            'await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED"',
            'await_marker "FAKE_R990_RESTORE"')
 def test_vanilla_stream_screen_must_never_pass(self):
  self.deny("driver",'if "GuiStreamUnavailable" in data:',
            'if "GuiFake" in data:')
 def test_read_only_normal_settings_not_saved(self):
  f=self.content.copy()
  f["trial"]+='\nmc.gameSettings.saveOptions();\n'
  self.assertNotEqual(audit(f),[])
 def test_vanilla_key_lease_must_be_restored_to_same_key(self):
  self.deny("trial","vanilla.setKeyCode(r990VanillaStreamOriginal)",
            "vanilla.setKeyCode(Keyboard.KEY_NONE)")

if __name__=="__main__":
 unittest.main()
