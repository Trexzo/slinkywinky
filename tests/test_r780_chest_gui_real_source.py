"""R780 adversarial source tests for actual Minecraft Chest GUI acceptance."""
import sys
import unittest
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parents[1]/"tools"))
import audit_r780_chest_gui_real_source as mod

class RealChestGuiRuntimeSource(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.good=mod.load(Path(__file__).resolve().parents[1])
 def test_sources_and_limits(self):
  r=mod.audit(self.good)
  self.assertEqual(r["status"],"PASS",r)
  self.assertFalse(r["original_commercial_gui_verified"])
  self.assertFalse(r["full_66_module_fidelity_verified"])
 def deny(self,key,old,new):
  src=self.good.copy()
  self.assertIn(old,src[key])
  src[key]=src[key].replace(old,new,1)
  report=mod.audit(src)
  self.assertEqual(report["status"],"FAIL",(key,old,new,report))
 def test_real_server_fixture_write(self):
  self.deny("fixture","dimension.setBlockState(",
            "dimension.fakeSetBlockState(")
 def test_vanilla_chest_block_required(self):
  self.deny("fixture","Blocks.chest.getDefaultState(),3",
            "Blocks.air.getDefaultState(),3")
 def test_server_thread_schedule_required(self):
  self.deny("fixture","server.addScheduledTask(new Runnable()",
            "onClientThread(new Runnable()")
 def test_actual_r300_r301_native_row_required(self):
  self.deny("preview",
            "nativeReceipt.chestRows>0 && !r766PositiveNativeRows",
            "nativeReceipt.chestRows<0 && !r766PositiveNativeRows")
 def test_real_positive_plan_before_gl(self):
  self.deny("preview","plan.draws==null || plan.draws.isEmpty()",
            "plan.draws==null || false")
 def test_64frame_receipt_required(self):
  self.deny("preview",
            "R768_REAL_MINECRAFT_189_CHEST_GUI_JNI_GL_CI_PASS",
            "R768_FAKE_CHEST_GUI_JNI_GL_CI_PASS")
 def test_ci_only_gradle_gate_mandatory(self):
  self.deny("gradle",
            "if (project.hasProperty('r766ChestEspGuiX11Ci')) {",
            "if (project.hasProperty('untrustedOsInputCi')) {")
 def test_ci_never_uses_user_game_dir(self):
  self.deny("gradle",
            "'slinkywinky-r303-independent-forge-R766CI'",
            "'slinkywinky-ordinary-profile'")
 def test_matching_real_cpp_jni_required(self):
  self.deny("gradle",
            "new File(nativeDir,'libslinkywinky_jni.so').isFile()",
            "new File(nativeDir,'fake_jni.so').isFile()")
 def test_pre_f4_ingame_focus_grab_required(self):
  self.deny("driver","xdotool click --clearmodifiers 3",
            "echo skipFocusGrab")
 def test_live_raw_f4_diagnostic_is_required(self):
  self.deny("preview","R895_REAL_MINECRAFT_CHEST_X11_INPUT_DIAGNOSTIC",
            "R895_FAKE_RAW_F4_DIAGNOSTIC")
 def test_actual_os_keyboard_event_required(self):
  self.deny("driver","xdotool keydown --clearmodifiers F4",
            "echo mockF4")
 def test_actual_os_mouse_click_required(self):
  self.deny("driver","xdotool click --clearmodifiers 1",
            "echo mockClick")
 def test_actual_visible_window_focus_required(self):
  self.deny("driver",'xdotool windowfocus --sync "$window"',
            'echo "mockFocus"')
 def test_live_positive_native_row_acceptance_required(self):
  self.deny("driver","int(positive.group(1))<1",
            "int(positive.group(1))<-1")
 def test_original_gui_parity_must_remain_unverified(self):
  self.deny("preview","originalCommercialGui=UNVERIFIED",
            "originalCommercialGui=VERIFIED")
 def test_nonempty_gl_requires_error_free_result(self):
  self.deny("preview",
            "ForgeChestEspDebugRenderer.drawVerified(plan)",
            "ForgeChestEspDebugRenderer.drawUnchecked(plan)")
 def test_gl_rows_must_match_native_plan(self):
  self.deny("driver",
            "int(verified.group(1))!=int(positive.group(1))",
            "int(verified.group(1))<0")
 def test_real_compile_cannot_be_mocked(self):
  self.deny("workflow",
            "cmake --build build-r766 --target slinkywinky_jni --parallel 2",
            "cmake --build build-r766 --target fake_jni --parallel 2")
 def test_real_game_launch_mandatory(self):
  self.deny("driver",
            "-Pr766ChestEspGuiX11Ci runClient --stacktrace",
            "-Pr766ChestEspGuiX11Ci fakeClient --stacktrace")
if __name__=="__main__":
 unittest.main()
