"""R1196-R1204 verify independent original axu.k LWJGL value copy.

Source-only verification: the original Minecraft class axu is never
transformed, enabled or used for gameplay in this batch.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
  "gui_weaver":"loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiMouseValueWeaver.java",
  "java_smoke":"tests/java/dev/slinkywinky/instrument/R1199OriginalGuiMouseValueWeaverSmoke.java",
  "agent":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
  "source_audit":"tests/java/dev/slinkywinky/attach/R526OriginalMousePollingChainAudit.java",
  "cmake":"CMakeLists.txt",
  "workflow":".github/workflows/r1130-original-nohit-cpp-shadow.yml",
}
REQUIRED={
  "gui_weaver":(
    '"k".equals(method) && "()V".equals(descriptor)',
    'Opcodes.ACC_STATIC|Opcodes.ACC_ABSTRACT|',
    '"org/lwjgl/input/Mouse"',
    '"getEventButton".equals(method) && "()I".equals(descriptor)',
    '"getEventButtonState".equals(method)',
    'super.visitMethodInsn(opcode,owner,method,descriptor,itf);',
    'super.visitInsn(Opcodes.DUP);',
    'callback="onOriginalMouseButton";signature="(I)V";',
    'callback="onOriginalMouseButtonState";signature="(Z)V";',
    'super.visitMethodInsn(Opcodes.INVOKESTATIC,PROBE,',
  ),
  "java_smoke":(
    'OriginalVanillaGuiMouseValueWeaver.wrap(',
    'OriginalVanillaGuiMouseValueWeaver.matches(',
    'mouseCalls(original).equals(mouseCalls(woven))',
    'mouseCalls(woven).size()==5',
    'copied.get()==2 && unrecognized.get()==0',
    'onOriginalMouseButton(I)V',
    'onOriginalMouseButtonState(Z)V',
    'R1199_ORIGINAL_AXU_GUI_MOUSE_VALUE_ASM5_JAVA8_PASS',
    'twoClassRuntime=DISABLED physicalInput=UNVERIFIED',
    'gameWrites=0 moduleEnabled=0',
  ),
  "source_audit":(
    'originalGuiMouseValueSites(byte[] gui)',
    'originalGuiMouseValueSourceEligible(guiSites)',
    'R1187_PINNED_MOJANG_SPLIT_MOUSE_VALUE_SOURCE_AUDITED',
  ),
  "cmake":(
    'r1204_java8_original_gui_mouse_source_weave',
    'R1199OriginalGuiMouseValueWeaverSmoke.java',
  ),
  "workflow":(
    'R1199OriginalGuiMouseValueWeaverSmoke.java',
    'dev.slinkywinky.instrument.R1199OriginalGuiMouseValueWeaverSmoke',
    'test_r1196_original_gui_value_bridge.py',
  )
}

def audit(contents):
    failures=[]
    for key,strings in REQUIRED.items():
        for string in strings:
            if string not in contents.get(key,""):
                failures.append(key+" missing "+string)
    w=contents["gui_weaver"]
    agent=contents["agent"]
    cm=contents["cmake"]
    if w.count('super.visitInsn(Opcodes.DUP);')!=1:
        failures.append("GUI stack must be duplicated exactly once in common adapter")
    if w.count('super.visitMethodInsn(opcode,owner,method,descriptor,itf);')!=1:
        failures.append("original GUI invocation must remain before callback copy")
    if 'OriginalVanillaGuiMouseValueWeaver.wrap(' in agent:
        failures.append("GUI value adapter was mounted in original game before loaded-source admission")
    if 'OriginalVanillaNoHitDelay189FieldTrial' in agent or 'counterField.setInt(' in agent:
        failures.append("original gameplay field writer became accessible from agent")
    if ('Mouse.next();' in w or 'Mouse.getEventButton();' in w):
        failures.append("second original LWJGL queue consumption added")
    if cm.count('loader/java/dev/slinkywinky/instrument/OriginalVanillaGuiMouseValueWeaver.java')!=2:
        failures.append("GUI source adapter missing from one of the production Java8 builds")
    return failures

class R1196OriginalGuiValueBridge(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={key:(ROOT/path).read_text(encoding="utf-8")
                  for key,path in P.items()}
    def test_exact_repository_sources(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,key,old,replacement):
        s=self.good[key]
        self.assertIn(old,s)
        other=dict(self.good)
        # Replace ALL repeated source references. In particular CMake test
        # names occur in both add_test and set_tests_properties.
        other[key]=s.replace(old,replacement)
        self.assertTrue(audit(other),(key,old,replacement))
    def test_original_gui_method_only(self):
        self.mutate("gui_weaver",'"k".equals(method)', '"s".equals(method)')
    def test_no_loss_of_original_handler_stack(self):
        self.mutate("gui_weaver",'super.visitInsn(Opcodes.DUP);',
                    'super.visitInsn(Opcodes.POP);')
    def test_no_fake_gui_button_source(self):
        self.mutate("gui_weaver",'"getEventButton".equals(method)',
                    '"getButtonDown".equals(method)')
    def test_no_fake_gui_state_source(self):
        self.mutate("gui_weaver",'"getEventButtonState".equals(method)',
                    '"isButtonDown".equals(method)')
    def test_java8_original_callsite_parity(self):
        self.mutate("java_smoke",
                    'mouseCalls(original).equals(mouseCalls(woven))',
                    'true')
    def test_unmatched_original_class_refuses_registration(self):
        self.mutate("source_audit",
                    'originalGuiMouseValueSourceEligible(guiSites)',
                    'false')
    def test_windows_ctest_mandatory(self):
        self.mutate("cmake",
                    'r1204_java8_original_gui_mouse_source_weave',
                    'r1204_original_gui_disabled')
    def test_linux_ci_exec_mandatory(self):
        self.mutate("workflow",
                    'dev.slinkywinky.instrument.R1199OriginalGuiMouseValueWeaverSmoke',
                    'dev.slinkywinky.instrument.R1199Disabled')
    def test_cannot_mount_into_live_game_unreviewed(self):
        other=dict(self.good)
        other["agent"]+='\nOriginalVanillaGuiMouseValueWeaver.wrap(input,button,state);'
        self.assertTrue(audit(other))
    def test_cannot_enable_game_field_writer(self):
        other=dict(self.good)
        other["agent"]+='\ncounterField.setInt(game,0);'
        self.assertTrue(audit(other))

if __name__=="__main__":
    unittest.main()
