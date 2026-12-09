"""R750 source mutation tests for actual X11 F6 and Minecraft GUI click."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r750_real_forge_os_input as mod

class RealForgeX11InputContract(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=mod.load(Path(__file__).resolve().parents[1])
 def test_exact_x11_and_runtime_nonclaim(self):
  r=mod.audit(self.good)
  self.assertEqual(r["status"],"PASS",r)
  self.assertTrue(r["os_input_automated_not_human"])
  self.assertFalse(r["original_commercial_renderer_verified"])
  self.assertFalse(r["all_66_reconstructed"])
 def deny(self,key,old,new):
  files=self.good.copy()
  self.assertIn(old,files[key])
  files[key]=files[key].replace(old,new,1)
  r=mod.audit(files)
  self.assertEqual(r["status"],"FAIL",(key,old,new,r))
 def test_r990_stock_minecraft_189_twitch_f6_conflict_release_required(self):
  self.deny("trial","vanilla.setKeyCode(Keyboard.KEY_NONE)",
            "vanilla.setKeyCode(Keyboard.KEY_F6)")
 def test_r990_stream_key_restored_on_success(self):
  self.deny("trial","if(R738_OS_INPUT_CI)restoreR990VanillaStreamF6();",
            "if(R738_OS_INPUT_CI)fakeRestoration();")
 def test_r990_legacy_stream_screen_cannot_pass(self):
  self.deny("trial",'"GuiStreamUnavailable".equals(',
            '"GuiFakeStreamScreen".equals(')
 def test_r990_restore_witness_mandatory_in_actual_x11_driver(self):
  self.deny("driver",
            'await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED"',
            'await_marker "R990_FAKE_STREAM_RESTORE"')
 def test_r990_stock_keymap_hash_rebuilt_before_input(self):
  self.deny("trial","KeyBinding.resetKeyBindingArrayAndHash()",
            "fakeRebuildVanillaKeyHash()")
 def test_r990_stream_release_receipt_before_real_f6(self):
  self.deny("driver",
            'await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED"',
            'await_marker "R990_FAKE_STREAM_RELEASE"')
 def test_actual_lwjgl_focus_mandatory(self):
  self.deny("driver",
    'xdotool windowfocus --sync "$window"',
    'echo "mock focus"')
 def test_real_x11_focus_grab_mandatory(self):
  self.deny("driver","xdotool click --clearmodifiers 1",
            "echo skipFocusGrab")
 def test_f6_gui_click_is_distinct_from_focus(self):
  src=self.good["driver"]
  needle="xdotool click --clearmodifiers 1"
  self.assertEqual(src.count(needle),2)
  at=src.rfind(needle)
  payload=self.good.copy()
  payload["driver"]=src[:at]+"echo fakeGuiClick"+src[at+len(needle):]
  self.assertEqual(mod.audit(payload)["status"],"FAIL")
 def test_f6_retries_are_genuine_and_bounded(self):
  self.deny("driver","for attempt in 1 2 3; do",
            "for attempt in 1 2 300; do")
 def test_real_forge_render_keyboard_diagnostics_required(self):
  self.deny("trial","R958_REAL_FORGE_RENDER_INPUT_DIAGNOSTIC",
            "R958_MOCKED_RENDER_KEYBOARD_PROBE")
 def test_https_assets_required_before_real_x11(self):
  self.deny("workflow","R950 hash-verify official Minecraft assets for CI-only F6 input",
            "R950 skipped downloading assets")
 def test_real_lwjgl_f6_diagnostic_mandatory(self):
  self.deny("trial","R895_REAL_MINECRAFT_X11_INPUT_DIAGNOSTIC",
            "R895_FAKE_RAW_KEY_DIAGNOSTIC")
 def test_actual_x11_f6_down_required(self):
  self.deny("driver","xdotool keydown --clearmodifiers F6",
    "echo fakeF6")
 def test_actual_x11_f6_up_required(self):
  self.deny("driver","xdotool keyup --clearmodifiers F6",
    "echo fakeRelease")
 def test_real_os_mouse_must_click(self):
  self.deny("driver","xdotool click --clearmodifiers 1",
    "echo fakeMouse")
 def test_os_input_ready_witness(self):
  self.deny("trial","R738_REAL_FORGE_OS_INPUT_READY",
    "R738_UNVERIFIED_OS_INPUT_READY")
 def test_native_gui_callback_witness(self):
  self.deny("screen","R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK",
    "R738_FAKE_GUI_BUTTON_CALLBACK_ACK")
 def test_old_synthetic_gui_handler_cannot_be_shared(self):
  self.deny("trial","if(R733_CI && ciWorldRequested && !ciGuiSubmitted)",
    "if((R733_CI || R738_OS_INPUT_CI) && ciWorldRequested && !ciGuiSubmitted)")
 def test_distinct_ci_gradle_profile(self):
  self.deny("gradle","if (project.hasProperty('r738NoHurtCamOsInputCi')) {",
    "if (project.hasProperty('untrustedOsInputCi')) {")
 def test_no_r381_overlapping_writer(self):
  self.deny("gradle",
    "        project.hasProperty('r733NoHurtCamGuiCi') ||\n        project.hasProperty('r381NoHurtCamCi') ||",
    "        project.hasProperty('r733NoHurtCamGuiCi') ||\n        project.hasProperty('unsafeHurtCamWriter') ||")
 def test_real_java8_2048_session_stress_required(self):
  self.deny("r744","for(int i=0;i<1024;i++)",
    "for(int i=0;i<0;i++)")
 def test_java8_ctest_cannot_be_removed(self):
  self.deny("cmake",
    "add_test(NAME r744_java8_gui_no_hurt_cam_reentry_stress",
    "add_test(NAME fake_r744")
 def test_real_forge_workflow_has_xdotool(self):
  self.deny("workflow",
    "sudo apt-get install -y xvfb x11-xserver-utils xdotool",
    "sudo apt-get install -y xvfb x11-xserver-utils fakeMouse")
 def test_os_click_not_human_claim(self):
  self.deny("trial","x11Keyboard=1 x11Mouse=1 physicalClickVerified=0",
    "x11Keyboard=1 x11Mouse=1 physicalClickVerified=1")
 def test_ci_requires_real_gradle_runclient(self):
  self.deny("driver","-Pr738NoHurtCamOsInputCi runClient --stacktrace",
    "-Pr738NoHurtCamOsInputCi fakeClient --stacktrace")
 def test_original_commercial_renderer_nonclaim_is_checked(self):
  self.deny("driver",
    'if "originalRenderer=UNVERIFIED" not in data:',
    'if "originalRenderer=VERIFIED" not in data:')
 def test_ci_ready_before_x11_key(self):
  self.deny("driver",
    'await_marker "R738_REAL_FORGE_OS_INPUT_READY"',
    'await_marker "UNVERIFIED_OS_INPUT_READY"')
if __name__=="__main__":
 unittest.main()
