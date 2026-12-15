"""R1187 exact original 1.8.9 mouse source topology contract.

Requires independent game-tick and GUI-handler sites without pretending
that either a synthetic fixture or a static original JAR executes a live
original-client input callback.
"""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[1]
AUDIT=ROOT/"tests/java/dev/slinkywinky/attach/R526OriginalMousePollingChainAudit.java"
RUN=ROOT/"tests/official_189_render_audit.py"
AGENT=ROOT/"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java"

def verify(parts):
    a=parts["audit"]
    r=parts["run"]
    g=parts["agent"]
    needed=(
        'static int[] originalGameMouseValueSites(byte[] minecraft)',
        'static int[] originalGuiMouseValueSites(byte[] gui)',
        'originalGuiMouseValueSourceEligible(guiSites)',
        '"R1187_PINNED_MOJANG_SPLIT_MOUSE_VALUE_SOURCE_AUDITED "',
        '"R1187_SINGLE_METHOD_ORIGINAL_MOUSE_SHADOW_BLOCKED "',
        '"requires=source-pinned-axu.k-admission"',
        'originalGuiMouseValueSites(testGui(true,false,false))',
        'originalGuiMouseValueSites(testGui(false,false,true))',
    )
    if any(w not in a for w in needed):return False
    if 'R1187_PINNED_MOJANG_SPLIT_MOUSE_VALUE_SOURCE_AUDITED ' not in r:
        return False
    if 'original axu.k()V needs separate exact-source admission' not in g:
        return False
    if 'nativeR1130NoHitEvaluate(' not in g or 'counterField.setInt(' in g:
        return False
    return True

class R1187TopologyContract(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={
            "audit":AUDIT.read_text(encoding="utf-8"),
            "run":RUN.read_text(encoding="utf-8"),
            "agent":AGENT.read_text(encoding="utf-8"),
        }
    def test_current_real_source_audit_contract(self):
        self.assertTrue(verify(self.good))
    def mutation(self,key,old):
        self.assertIn(old,self.good[key])
        copy=dict(self.good)
        copy[key]=copy[key].replace(old,"R1187_REMOVED",1)
        self.assertFalse(verify(copy))
    def test_gui_handler_missing_denied(self):
        self.mutation("audit",'static int[] originalGuiMouseValueSites(byte[] gui)')
    def test_wrong_game_tick_mapping_denied(self):
        self.mutation("audit",'static int[] originalGameMouseValueSites(byte[] minecraft)')
    def test_missing_official_jar_attestation_denied(self):
        self.mutation("run",'R1187_PINNED_MOJANG_SPLIT_MOUSE_VALUE_SOURCE_AUDITED ')
    def test_false_shadow_eligibility_denied(self):
        self.mutation("audit",'"R1187_SINGLE_METHOD_ORIGINAL_MOUSE_SHADOW_BLOCKED "')
    def test_missing_loaded_source_admission_warning_denied(self):
        self.mutation("agent",'original axu.k()V needs separate exact-source admission')

if __name__=="__main__":
    unittest.main()
