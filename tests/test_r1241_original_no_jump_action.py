"""Executable source gates for original vanilla 1.8.9 No Jump Delay."""
from pathlib import Path
import unittest
BASE=Path(__file__).resolve().parents[1]
P={
"port":"loader/java/dev/slinkywinky/instrument/OriginalVanillaJumpTicks189Port.java",
"trial":"loader/java/dev/slinkywinky/instrument/OriginalVanillaNoJumpDelay189Trial.java",
"fixture":"tests/java/dev/slinkywinky/instrument/R1241OriginalNoJumpDelaySourceSmoke.java",
"probe":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
"attach":"loader/java/dev/slinkywinky/attach/AttachMain.java",
"loader":"src/windows_loader.cpp",
"build":"CMakeLists.txt",
"archive":"tools/build_injector_preview_zip.ps1",
"ci":".github/workflows/native-attach.yml",
}
REQUIRED={
"port":('Class.forName("pr",false,originalLoader)',
        'getDeclaredField("bn")',
        "jump.getType()==Integer.TYPE",
        "livingType.isAssignableFrom(playerType)",
        "worldField.get(game)==world",
        "playerField.get(game)==player",
        "screenField.get(game)==null",
        "jumpField.setInt(player,0)",
        "jumpField.getInt(player)==0",
        "gameOrigin.equals(origin(livingType))"),
"trial":('"ave".equals(reader.getClassName())',
         '"s".equals(name)',
         '"onR1241JumpTick","()V"',
         "RendererLivePreflight.checkPinnedRuntimeInput(game,raw)",
         "OriginalGuiLoadedClassPreflight.admitGui(inst,true)",
         'keyboard.getField("KEY_F8")',
         "if(down && released && !previousDown)",
         "InstrumentationProbe.finishRenderDiagnostic(restored)",
         "R1241_ORIGINAL_NO_JUMP_ACTION_SUMMARY"),
"fixture":("R1241_ORIGINAL_NO_JUMP_JAVA8_FIELD_ACTION_PASS",
           "world change kept stale original action lease",
           "fresh F8 rising edge did not stop original write",
           "wrong inherited field type admitted"),
"probe":('minecraft-original-no-jump-delay-r1241',
         'OriginalVanillaNoJumpDelay189Trial.start(instrumentation)',
         'OriginalVanillaNoJumpDelay189Trial.onOriginalTick()'),
"attach":('--original-no-jump-delay=36000',
          "SLINKYWINKY_ORIGINAL_NO_JUMP_ACTION",
          "SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE",
          "R1241_ORIGINAL_NO_JUMP_ATTACH_RETURNED"),
"loader":("--original-no-jump-delay=36000","original_jump_option"),
"build":("OriginalVanillaJumpTicks189Port.java",
         "OriginalVanillaNoJumpDelay189Trial.java",
         "R1241OriginalNoJumpDelaySourceSmoke.java",
         "r1241_java8_original_no_jump_delay_action"),
"archive":("slinkywinky_no_jump_delay.ps1",
           "slinkywinky_no_hurt_cam.ps1",
           "R1242_ONE_ZIP_VERIFIED_SHA256"),
"ci":("test_r1241_original_no_jump_action.py",)
}
def audit(source):
    return [k+":"+n for k,required in REQUIRED.items()
            for n in required if n not in source[k]]
class R1241OriginalAction(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(BASE/v).read_text(encoding="utf-8") for k,v in P.items()}
    def test_all_sources(self):self.assertEqual(audit(self.good),[])
    def mutate(self,key,term):
        self.assertIn(term,self.good[key])
        x=dict(self.good);x[key]=x[key].replace(term,"R1241_MUTATED")
        self.assertTrue(audit(x),(key,term))
    def test_exact_original_field(self):self.mutate("port",'getDeclaredField("bn")')
    def test_gui_refuses_write(self):self.mutate("port","screenField.get(game)==null")
    def test_restore_lock(self):
        self.mutate("trial","InstrumentationProbe.finishRenderDiagnostic(restored)")
    def test_inherited_type_gate(self):
        self.mutate("port","jump.getType()==Integer.TYPE")
    def test_windows_option(self):self.mutate("loader","original_jump_option")
    def test_explicit_consent(self):
        self.mutate("attach","SLINKYWINKY_ORIGINAL_NO_JUMP_ACTION")
    def test_java8_gameplay_fixture(self):
        self.mutate("build","r1241_java8_original_no_jump_delay_action")
    def test_one_zip_signed_controls(self):
        self.mutate("archive","R1242_ONE_ZIP_VERIFIED_SHA256")
    def test_packaging_no_duplicate_or_truncated_script(self):
        script=self.good["archive"]
        self.assertEqual(script.count("Compress-Archive -LiteralPath $items"),1)
        self.assertEqual(script.count("Expand-Archive -LiteralPath $archive"),1)
        self.assertIn("slinkywinky_no_hurt_cam.ps1",script)
        self.assertIn("slinkywinky_no_jump_delay.ps1",script)
if __name__=="__main__":unittest.main()
