"""R1205 original two-class read-only admission source gates."""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[1]
P={
"agent":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
"trial":"loader/java/dev/slinkywinky/instrument/OriginalTwoClassMouseTrial.java",
"attach":"loader/java/dev/slinkywinky/attach/AttachMain.java",
"windows":"src/windows_loader.cpp",
"fixture":"tests/java/dev/slinkywinky/instrument/R1208OriginalTwoClassSourceSmoke.java",
"cmake":"CMakeLists.txt"
}
R={
"agent":('OriginalTwoClassMouseTrial.start(instrumentation)',
         'OriginalTwoClassMouseTrial.button(button)',
         'OriginalTwoClassMouseTrial.state(pressed)'),
"trial":('OriginalGuiLoadedClassPreflight.admitGui(inst,true)',
         'RendererLivePreflight.checkPinnedRuntimeInput(game,raw)',
         'RendererLivePreflight.checkPinnedRuntimeGuiScreen(gui,raw)',
         'inst.retransformClasses(game,gui);',
         'Throwable transformFailure=null;',
         'transformFailure=failure;',
         'if(transformFailure!=null||faults.get()!=0||',
         'InstrumentationProbe.finishRenderDiagnostic(restored)',
         's.done.await(8000L,TimeUnit.MILLISECONDS)',
         'physicalInput=UNVERIFIED moduleEnabled=0 gameWrites=0'),
"attach":('SLINKYWINKY_ORIGINAL_TWO_CLASS_READONLY',
          'minecraft-original-two-class-source-r1205'),
"windows":('--original-two-class-source-r1205',),
"fixture":('R1208_ORIGINAL_TWO_CLASS_SOURCE_JAVA8_PASS','sessions=256',
           'a[0]==1 && a[1]==0 && a[2]==0 && a[3]==3 && a[4]==1',
           'g[0]==0 && g[1]==1 && g[2]==1 && g[3]==2 && g[4]==2'),
"cmake":('r1210_java8_original_two_class_source',)
}
def audit(src):
    failures=[]
    for k,items in R.items():
        failures += [k+" missing "+i for i in items if i not in src[k]]
    if any('counterField.setInt(' in src[k] or
           'OriginalVanillaNoHitDelay189FieldTrial' in src[k]
           for k in ('agent','trial')):
        failures.append('gameplay field writer leaked')
    return failures
class R1205OriginalTwoClassSource(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8") for k,p in P.items()}
    def test_exact_repository_sources(self):self.assertEqual(audit(self.good),[])
    def mutate(self,k,needle):
        self.assertIn(needle,self.good[k])
        changed=dict(self.good)
        changed[k]=changed[k].replace(needle,'R1205_REMOVED',1)
        self.assertTrue(audit(changed),(k,needle))
    def test_two_class_restore(self):self.mutate('trial','inst.retransformClasses(game,gui);')
    def test_partial_retransform_exception_requires_restore(self):
        self.mutate('trial','if(transformFailure!=null||faults.get()!=0||')
    def test_original_gui_sha(self):self.mutate('trial','RendererLivePreflight.checkPinnedRuntimeGuiScreen(gui,raw)')
    def test_original_game_sha(self):self.mutate('trial','RendererLivePreflight.checkPinnedRuntimeInput(game,raw)')
    def test_finite_20_ticks(self):self.mutate('trial','s.done.await(8000L,TimeUnit.MILLISECONDS)')
    def test_no_hardware_claim(self):self.mutate('trial','physicalInput=UNVERIFIED moduleEnabled=0 gameWrites=0')
    def test_operator_consent(self):self.mutate('attach','SLINKYWINKY_ORIGINAL_TWO_CLASS_READONLY')
    def test_native_loader_option(self):self.mutate('windows','--original-two-class-source-r1205')
    def test_windows_ctest(self):self.mutate('cmake','r1210_java8_original_two_class_source')
    def test_fixture(self):self.mutate('fixture','sessions=256')
if __name__=="__main__":unittest.main()
