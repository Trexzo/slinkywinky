"""R1232 exact original LWJGL F7 stop/restore entry and negative tests."""
from pathlib import Path
import unittest
BASE=Path(__file__).resolve().parents[1]
P={
"trial":"loader/java/dev/slinkywinky/instrument/OriginalNoHurtCam189RenderTrial.java",
"fixture":"tests/java/dev/slinkywinky/instrument/R482OriginalEightFrameSmoke.java",
"workflow":".github/workflows/native-attach.yml",
}
REQUIRED={
"trial":(
    'Class.forName("org.lwjgl.input.Keyboard",false,loader)',
    'keyboard.getField("KEY_F7")',
    'keyboard.getMethod("isKeyDown",Integer.TYPE)',
    'if(!down)sawReleasedF7=true;',
    'if(down && sawReleasedF7 && !previousF7Down)',
    'hotkeyStopped=true;',
    'hotkeyFaulted=true;',
    'stopKey=frameLimit==36000 ? bindOriginalF7Stop(loader) : null;',
    'OriginalNoHurtCam189RenderHooks.requestStop();',
    'cause="+(trial.hotkeyStopped?"F7_HOTKEY":',
),
"fixture":(
    'R1232_F7_ORIGINAL_RENDERER_STOP_JAVA8_PASS',
    'heldBefore=ignored released=armed risingEdge=stopped',
    'trial.sawReleasedF7',
    'trial.hotkeyStopped',
    'trial.hotkeyFaulted',
    'trial.safeToRestoreSource() && trial.restored',
),
"workflow":('test_r1232_original_hotkey_source.py',)
}
def audit(source):
    errors=[k+":"+needle for k,items in REQUIRED.items()
            for needle in items if needle not in source[k]]
    t=source['trial']
    if t.count('stopKey.down()')!=1:
        errors.append("exactly one original key status read per admitted renderer")
    if t.count('OriginalNoHurtCam189RenderHooks.requestStop();')<5:
        errors.append("owner restoration request missing")
    if 'counterField.setInt(' in t:
        errors.append("foreign owner direct game field writer")
    return errors
class R1232OriginalF7(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.src={k:(BASE/p).read_text(encoding="utf-8") for k,p in P.items()}
    def test_full_source(self):self.assertEqual(audit(self.src),[])
    def mutate(self,key,term):
        self.assertIn(term,self.src[key])
        x=dict(self.src);x[key]=x[key].replace(term,"R1232_REMOVED",1)
        self.assertTrue(audit(x),(key,term))
    def test_symbolic_lwjgl_constant(self):self.mutate("trial",'keyboard.getField("KEY_F7")')
    def test_read_only_key(self):self.mutate("trial",'keyboard.getMethod("isKeyDown",Integer.TYPE)')
    def test_release_before_activation(self):self.mutate("trial",'if(!down)sawReleasedF7=true;')
    def test_fresh_rising_edge(self):self.mutate("trial",'if(down && sawReleasedF7 && !previousF7Down)')
    def test_fail_safe_on_key_fault(self):self.mutate("trial",'hotkeyFaulted=true;')
    def test_only_long_session(self):
        self.mutate("trial",'stopKey=frameLimit==36000 ? bindOriginalF7Stop(loader) : null;')
    def test_java8_owner_fixture(self):self.mutate("fixture",'R1232_F7_ORIGINAL_RENDERER_STOP_JAVA8_PASS')
    def test_primary_windows_ctest(self):self.mutate("workflow",'test_r1232_original_hotkey_source.py')
if __name__=="__main__":unittest.main()
