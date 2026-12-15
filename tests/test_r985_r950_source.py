"""R985: real Item ESP count-3 acceptance and bounded F6 OS input provenance.

Executes against the actual repository source, not a copied fixture or
synthetic game. The fast contracts are not substitutes for the separate
real Minecraft 1.8.9 native JNI/GL workflow acceptance.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
PATHS={
 "f6":"tools/run_r738_x11_input.sh",
 "f4":"tools/run_r766_chest_x11_input.sh",
 "trial":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR717NoHurtCamGuiTrial.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "item":"tools/run_r861_real_item_esp.sh",
 "assets":"tools/prefetch_r925_minecraft189_assets.py",
 "f6wf":".github/workflows/r750-real-forge-x11-gui.yml",
 "itemwf":".github/workflows/r875-real-item-esp-jni-gl.yml",
}
def audit(source):
 errors=[]
 f6=source.get("f6","")
 f4=source.get("f4","")
 if f6.count("xdotool click --clearmodifiers 1")!=2:
  errors.append("F6 must have exactly two distinct real OS left click events")
 if f6.count("xdotool click --clearmodifiers 3")!=0:
  errors.append("F6 must not fall back to ineffective right focus click")
 if f4.count("xdotool click --clearmodifiers 1")!=1 or (
    f4.count("xdotool click --clearmodifiers 3")!=1):
  errors.append("previously verified Chest F4 exact focus and GUI clicks changed")
 ordered=[
  'await_marker "R738_REAL_FORGE_OS_INPUT_READY"',
  "xdotool click --clearmodifiers 1",
  "R950_REAL_MINECRAFT_X11_INGAME_LEFT_FOCUS_REQUESTED",
  "for attempt in 1 2 3; do",
  "xdotool keydown --clearmodifiers F6",
  "xdotool keyup --clearmodifiers F6",
  'await_marker "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED"',
  "R951_REAL_MINECRAFT_GUI_LEFT_CLICK_SENT",
  'await_marker "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK"',
 ]
 positions=[f6.find(x) for x in ordered]
 if any(pos<0 for pos in positions) or positions!=sorted(positions):
  errors.append("F6 OS-click, bounded key events and GUI callback order incorrect")
 if f6.rfind("xdotool click --clearmodifiers 1")>f6.find(
       "R951_REAL_MINECRAFT_GUI_LEFT_CLICK_SENT"):
  errors.append("second real left click is not the final GUI click")
 if "if grep -Fq \"R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED\"" not in f6:
  errors.append("F6 retries must stop on actual real game key binding")
 if "R951_REAL_X11_F6_OS_ATTEMPT" not in f6:
  errors.append("missing genuine OS keyboard attempt receipts")
 release=f6.find('await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED"')
 key=f6.find("xdotool keydown --clearmodifiers F6")
 restore=f6.find('await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED"')
 success=f6.find('await_marker "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS"')
 if min(release,key,restore,success)<0 or not release<key<restore<success:
  errors.append("vanilla streaming binding not restored around real F6 GUI test")
 trial=source.get("trial","")
 for witness in (
  "R958_REAL_FORGE_RENDER_INPUT_DIAGNOSTIC",
  "Keyboard.isKeyDown(Keyboard.KEY_F6)",
  "r958RenderInputFrames%40==0",
  "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED",
  "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED",
  "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED",
  "mc.gameSettings.keyBindStreamStartStop",
  "vanilla.setKeyCode(Keyboard.KEY_NONE)",
  "if(R738_OS_INPUT_CI)restoreR990VanillaStreamF6()",
  "key.isPressed()",
 ):
  if witness not in trial:
   errors.append("actual game keyboard provenance missing "+witness)
 if "KeyBinding.onTick(" in "\n".join(
     x for x in trial.splitlines() if not x.lstrip().startswith("//")):
  errors.append("forbidden fake Java hotkey activation")
 assets=source.get("assets","")
 for witness in (
  'parser.add_argument("--profile",choices=("r861","r738","r1022","r1027"),default="r861")',
  'if args.profile=="r738":',
  '"SLINKYWINKY_R717_NO_HURT_GUI"',
  'if root!=expected:',
  'sha1(payload)!=digest',
 ):
  if witness not in assets:errors.append("F6 asset prefetch guard missing "+witness)
 wf=source.get("f6wf","")
 stage=[
  "R950 hash-verify official Minecraft assets for CI-only F6 input",
  "Send real X11 F6 and button events, verify original Forge render and restoration",
 ]
 if any(wf.find(x)<0 for x in stage) or wf.find(stage[0])>wf.find(stage[1]):
  errors.append("official HTTPS prefetch must precede real F6 Minecraft")
 if "--profile r738" not in wf or "SLINKYWINKY_R717_NO_HURT_GUI" not in wf:
  errors.append("separate consent/profile must scope new F6 asset download")
 preview=source.get("preview","")
 p=[
  "ForgeEntityEspDebugRenderer.drawVerifiedItems(entities)",
  "if(r861NonemptyGlFrames==0)",
  "maxQuantity!=3",
  "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS",
  "++r861NonemptyGlFrames",
  "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS",
 ]
 where=[preview.find(x,preview.find("onR303ChestWorldRender(")) for x in p]
 if any(x<0 for x in where) or where!=sorted(where):
  errors.append("positive native ItemDraw must prove count 3 before 64 GL frames")
 item=source.get("item","")
 item_markers=[
  'await_marker "R861_REAL_CPP_JNI_ITEM_SOURCE_ROWS_READY"',
  'await_marker "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS"',
  'await_marker "R862_REAL_MINECRAFT_189_ITEM_ESP_JNI_GL_CI_PASS"',
 ]
 im=[item.find(x) for x in item_markers]
 if any(x<0 for x in im) or im!=sorted(im):
  errors.append("R965 native stack quantity source acceptance order missing")
 if "int(quantity.group(2))!=3" not in item:
  errors.append("R965 count=3 evidence not enforced in real game parser")
 if "nativeController=R298 glError=0" not in item:
  errors.append("R298 first-party native GL acceptance lost")
 if "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS" not in source.get("itemwf","") and (
    "tools/run_r861_real_item_esp.sh" not in source.get("itemwf","")):
  errors.append("Item ESP CI no longer uses the actual verified driver")
 for k in ("trial","preview","item","f6","f4"):
  for false_claim in ("originalRenderer=VERIFIED",
                      "originalItemText=VERIFIED",
                      "all66Reconstructed=true"):
   if false_claim in source.get(k,""):
    errors.append(k+" falsely attests original commercial parity")
 return errors

class OriginalSourceInputAndItemCount(unittest.TestCase):
 @classmethod
 def setUpClass(cls):
  cls.sources={k:(ROOT/p).read_text(encoding="utf-8")
               for k,p in PATHS.items()}
 def test_exact_f6_and_native_item_count_source(self):
  self.assertEqual(audit(self.sources),[])
 def deny(self,k,old,new):
  values=self.sources.copy()
  self.assertIn(old,values[k])
  values[k]=values[k].replace(old,new,1)
  self.assertNotEqual(audit(values),[],(k,old,new))
 def test_stock_twitch_f6_binding_must_be_disabled_in_ci(self):
  self.deny("trial","vanilla.setKeyCode(Keyboard.KEY_NONE)",
            "vanilla.setKeyCode(Keyboard.KEY_F6)")
 def test_stock_streaming_binding_restored_before_success(self):
  self.deny("f6",
    'await_marker "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED"',
    'await_marker "R990_FAKE_STREAM_RESTORE"')
 def test_world_focus_is_distinct_from_gui_click(self):
  self.deny("f6","R950_REAL_MINECRAFT_X11_INGAME_LEFT_FOCUS_REQUESTED",
            "R950_FAKE_WORLD_FOCUS")
 def test_bounded_key_attempts_mandatory(self):
  self.deny("f6","for attempt in 1 2 3; do",
            "for attempt in 1 2 3 4 5 6 7 8 9; do")
 def test_no_fake_gui_approval(self):
  self.deny("f6",'await_marker "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK"',
            'await_marker "R738_FAKE_GUI_ACK"')
 def test_actual_game_render_diagnostics_mandatory(self):
  self.deny("trial","R958_REAL_FORGE_RENDER_INPUT_DIAGNOSTIC",
            "R958_MOCKED_RENDER_PHASE")
 def test_item_quantity_three_verified_from_real_native_plan(self):
  self.deny("preview","maxQuantity!=3","maxQuantity!=0")
 def test_native_count_receipt_required_before_gl(self):
  self.deny("item",
            'await_marker "R965_REAL_JNI_ITEM_ESP_COUNT_THREE_PASS"',
            'await_marker "R965_FAKE_COUNT_PASS"')
 def test_separate_r738_asset_consent_required(self):
  self.deny("assets",'if args.profile=="r738":',
            'if args.profile=="anyUser":')
 def test_item_native_gl_not_replaced_with_forged_receipt(self):
  self.deny("item","nativeController=R298 glError=0",
            "nativeController=FAKE glError=0")
 def test_existing_real_chest_f4_route_not_regressed(self):
  self.deny("f4","xdotool click --clearmodifiers 3",
            "echo mockF4Focus")
if __name__=="__main__":
 unittest.main()
