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
"transaction":"tests/java/dev/slinkywinky/instrument/R1220TwoClassInstrumentationTransactionSmoke.java",
"workflow":".github/workflows/r1205-original-two-class.yml",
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
         'synchronized void arm(){',
         'if(!ready || owner==null)return;',
         'try{s.arm();}',
         'if(!restored||n[6]!=0||n[1]!=20||n[5]<1)',
         'Throwable transformFailure=null;',
         'transformFailure=failure;',
         'if(transformFailure!=null||faults.get()!=0||',
         'InstrumentationProbe.finishRenderDiagnostic(restored)',
         's.done.await(8000L,TimeUnit.MILLISECONDS)',
         'physicalInput=UNVERIFIED moduleEnabled=0 gameWrites=0'),
"attach":('SLINKYWINKY_ORIGINAL_TWO_CLASS_READONLY',
          'minecraft-original-two-class-source-r1205'),
"windows":('--original-two-class-source-r1205',),
"transaction":(
    'R1220_ORIGINAL_TWO_CLASS_INSTRUMENTATION_TRANSACTION_JAVA8_PASS',
    'normalPairRestored=1 partialJvmFailureRestored=1',
    'FakeJVM partiallyChanged=new FakeJVM(true)',
    'partiallyChanged.retransformCalls==2',
    'partiallyChanged.gameSeen==2',
    'partiallyChanged.guiSeen==1',
    'InstrumentationProbe.lastRestored',
    'originalHashes=STUBBED',
),
"workflow":(
    'R1220TwoClassInstrumentationTransactionSmoke.java',
    'dev.slinkywinky.instrument.R1220TwoClassInstrumentationTransactionSmoke',
    'build-r1211/stubs/ave.java build-r1211/stubs/axu.java',
),
"fixture":('R1208_ORIGINAL_TWO_CLASS_SOURCE_JAVA8_PASS','sessions=256',
           'preArmIgnored=1 midTickIgnored=1',
           'duplicateArmDenied=1',
           'a[0]==1 && a[1]==0 && a[2]==0 && a[3]==3 && a[4]==1',
           'g[0]==0 && g[1]==1 && g[2]==1 && g[3]==2 && g[4]==2'),
"cmake":('r1210_java8_original_two_class_source',)
}
def audit(src):
    failures=[]
    for k,items in R.items():
        failures += [k+" missing "+i for i in items if i not in src[k]]
    if src['trial'].count('inst.retransformClasses(game,gui);')!=2:
        failures.append('both dual-class weave and dual-class restore required')
    if src['trial'].count('RendererLivePreflight.checkPinnedRuntimeInput(game,raw)')!=2:
        failures.append('original game hash/shape required before weave and restore')
    if src['trial'].count('RendererLivePreflight.checkPinnedRuntimeGuiScreen(gui,raw)')!=2:
        failures.append('original GUI hash/shape required before weave and restore')
    if src['trial'].count('if(!ready || owner==null)return;')!=4:
        failures.append('pre-arm and mid-tick GUI callbacks admitted')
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
    def test_no_pre_arm_event_admission(self):self.mutate('trial','synchronized void arm(){')
    def test_not_armed_before_both_transforms(self):self.mutate('trial','try{s.arm();}')
    def test_need_an_actual_source_event(self):
        self.mutate('trial','if(!restored||n[6]!=0||n[1]!=20||n[5]<1)')
    def test_mid_tick_source_cannot_establish_owner(self):
        self.mutate('trial','if(!ready || owner==null)return;')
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
    def test_transaction_partial_failure_restores_both_classes(self):
        self.mutate('transaction','partiallyChanged.guiSeen==1')
    def test_actual_transaction_executes_in_ci(self):
        self.mutate('workflow','dev.slinkywinky.instrument.R1220TwoClassInstrumentationTransactionSmoke')
    def test_disposable_java8_original_shaped_owners(self):
        self.mutate('workflow','build-r1211/stubs/ave.java build-r1211/stubs/axu.java')
if __name__=="__main__":unittest.main()
