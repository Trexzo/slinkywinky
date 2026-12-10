"""R1151–R1158 original queued mouse candidate source contracts.

These are deliberately SOURCE/SYNTHETIC-only. No original runtime, actual
physical mouse, field writer or native gameplay action has been admitted.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
  "agent":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
  "weaver":"loader/java/dev/slinkywinky/instrument/Vanilla189MousePollValueWeaver.java",
  "lease":"loader/java/dev/slinkywinky/instrument/OriginalVanillaMousePressCandidate189.java",
  "java_candidate":"tests/java/dev/slinkywinky/instrument/R1153OriginalMousePressCandidateSmoke.java",
  "java_weaver":"tests/java/dev/slinkywinky/instrument/R1154OriginalMouseValueWeaverSmoke.java",
  "java_consistency":"tests/java/dev/slinkywinky/instrument/R1172OriginalMouseEventConsistencySmoke.java",
  "java_release":"tests/java/dev/slinkywinky/instrument/R1181OriginalMouseReleaseOrderSmoke.java",
  "workflow":".github/workflows/r1130-original-nohit-cpp-shadow.yml",
  "cmake":"CMakeLists.txt",
}
REQUIRED={
  "agent":(
    "r1130NoHitShadowReadOnly &&",
    "Vanilla189MousePollValueWeaver.matches(",
    "Vanilla189MousePollValueWeaver.wrap(",
    "r1156PollNext.get()!=1",
    "r1156PollButton.get()<1",
    "r1156PollState.get()<1",
    "onOriginalMouseNext(boolean available)",
    "onOriginalMouseButton(int button)",
    "onOriginalMouseButtonState(boolean pressed)",
    "source.next(available)",
    "source.button(button)",
    "source.state(pressed)",
    "queued.correlateClick(ticks.get())",
    "r1151MouseMatchedClickReturns",
    "r1151MouseCandidate.beginTick(n,true,true)",
    "r1151MouseCandidate.retire();",
    "R1155_ORIGINAL_LWJGL_PRIMARY_CANDIDATE_CORRELATED",
    "R1157_ORIGINAL_MOUSE_QUEUE_CORRELATION_SUMMARY",
    "R1157_ORIGINAL_MOUSE_QUEUE_CPP_SHADOW_RESTORED_PASS",
    "r1151MouseRetired &&",
    "r1157CapturedMouseMatches<=r1135CapturedShadowEvents",
    "hardwareInput=UNVERIFIED",
    "gameplayEnabled=0 fieldWrites=0",
  ),
  "weaver":(
    '"s".equals(name)',
    '"()V".equals(descriptor)',
    "Opcodes.ACC_NATIVE",
    'private static final String MOUSE="org/lwjgl/input/Mouse"',
    '"next".equals(method) && "()Z".equals(descriptor)',
    '"getEventButton".equals(method)',
    '"getEventButtonState".equals(method)',
    "super.visitMethodInsn(opcode,owner,method,descriptor,itf);",
    "super.visitInsn(Opcodes.DUP);",
    "callback=\"onOriginalMouseNext\";signature=\"(Z)V\";",
    "callback=\"onOriginalMouseButton\";signature=\"(I)V\";",
    "callback=\"onOriginalMouseButtonState\";signature=\"(Z)V\";",
    "super.visitMethodInsn(Opcodes.INVOKESTATIC,TARGET,",
  ),
  "lease":(
    "MAX_TICKS=20,MAX_EVENTS=256",
    "private final Thread owner=Thread.currentThread()",
    "void beginTick(long nextTick,boolean worldAndPlayer,boolean noGui)",
    "nextTick!=lastTick+1",
    "!worldAndPlayer || !noGui",
    "void next(boolean eventAvailable)",
    "void button(int observedButton)",
    "buttonKnown && button!=observedButton",
    "buttonKnown=true;button=observedButton;",
    "        cancelPendingOnRelease();",
    "eventActive && stateKnown && !down && button==0",
    "pressSequence>usedSequence",
    "++releasedPendingPresses;",
    "int releasedPendingPresses(){owner();return releasedPendingPresses;}",
    "stateKnown && down!=observedDown",
    "retired=true;",
    "buttonKnown=false;stateKnown=false;down=false;button=-2;",
    "void state(boolean observedDown)",
    "eventActive && stateKnown && down && button==0",
    "pressSequence<sequence",
    "boolean correlateClick(long currentTick)",
    "currentTick!=tick || pressSequence<=usedSequence",
    "usedSequence=pressSequence;",
    "Thread.currentThread()!=owner",
    "void retire()",
  ),
  "java_candidate":(
    "sample.next(true);",
    "sample.button(0);",
    "sample.state(true);",
    "sample.next(false);",
    "sample.correlateClick(1)",
    "stale.beginTick(2,true,true)",
    "gui.beginTick(1,true,false)",
    "empty.beginTick(1,false,true)",
    "malformed.button(100)",
    "foreignRejected.get()",
    "for(int i=0;i<256;i++)",
    "hardwareInput=UNVERIFIED gameWrites=0 moduleEnabled=0",
  ),
  "java_weaver":(
    "ClassWriter.COMPUTE_MAXS",
    "Vanilla189MousePollValueWeaver.matches(",
    "Vanilla189MousePollValueWeaver.wrap(",
    "originalCalls.get()==4 && injected.get()==3 &&",
    "copiedStackValues.get()==3 && other.get()==0",
    "sourceCallsPreserved=4 callbacks=3",
    "normalStackDUP=3 noMouseConsume=1",
  ),
  "java_consistency":(
    "for(int i=0;i<512;i++)",
    "buttonFlip.button(1)",
    "stateFlip.state(false)",
    "beforeCandidate.button(0)",
    "reverseState.state(true)",
    "R1172_ORIGINAL_MOUSE_EVENT_CONSISTENCY_JAVA8_PASS",
    "gameWrites=0 moduleEnabled=0",
  ),
  "java_release":(
    "for(int i=0;i<1024;i++)",
    "queued(s,0,false,!reverse)",
    "s.releasedPendingPresses()==1",
    "!s.correlateClick(1)",
    "queued(s,0,true,!reverse)",
    "other.releasedPendingPresses()==0",
    "queueEnd.next(false)",
    "R1181_ORIGINAL_MOUSE_PRIMARY_RELEASE_FENCE_JAVA8_PASS",
    "gameWrites=0 moduleEnabled=0",
  ),
  "workflow":(
    "R1172OriginalMouseEventConsistencySmoke.java",
    "dev.slinkywinky.instrument.R1172OriginalMouseEventConsistencySmoke",
    "dev.slinkywinky.instrument.R1181OriginalMouseReleaseOrderSmoke",
  ),
  "cmake":(
    "r1158_java8_original_mouse_queue_candidate",
    "r1158_java8_original_mouse_value_asm5_weave",
    "r1183_java8_original_mouse_primary_release_fence",
    "r1183_java8_original_mouse_event_consistency",
    "R1153OriginalMousePressCandidateSmoke.java",
    "R1154OriginalMouseValueWeaverSmoke.java",
  )
}

def audit(src):
    failures=[]
    for key,words in REQUIRED.items():
        for word in words:
            if word not in src.get(key,""):
                failures.append(key+" missing "+word)
    a=src.get("agent","")
    w=src.get("weaver","")
    lease=src.get("lease","")
    cm=src.get("cmake","")
    if w.count("super.visitInsn(Opcodes.DUP);")!=1:
        failures.append("original mouse result stack must be duplicated exactly once in common dispatcher")
    for term in ("OriginalVanillaMousePressCandidate189.java",
                 "Vanilla189MousePollValueWeaver.java"):
        if cm.count("loader/java/dev/slinkywinky/instrument/"+term)!=2:
            failures.append("missing production Java8 source and build dependency "+term)
    if a.count("Vanilla189MousePollValueWeaver.wrap(")!=1:
        failures.append("original mouse queue may be instrumented only on a single source method")
    if a.count("r1151MouseCandidate.retire();")!=1:
        failures.append("original mouse queued source not retired on client game thread")
    if a.count("r1151MouseCandidate.beginTick(n,true,true)")!=1:
        failures.append("mouse source not opened on same admitted original game tick")
    if "OriginalVanillaNoHitDelay189FieldTrial" in a or (
            "counterField.setInt(" in a):
        failures.append("original queued mouse candidate enabled dormant field writer")
    # Distinguish documentation naming an LWJGL call from executable
    # code invoking it. Only the original transformed ave.s()V may poll.
    if ("Mouse.next();" in a or "Mouse.getEventButton();" in a or
        "org.lwjgl.input.Mouse.next(" in a):
        failures.append("agent consumed a second LWJGL source event")
    if any("setInt(" in src.get(k,"") for k in ("weaver","lease")):
        failures.append("original mouse value weaver wrote game fields")
    if "hardwareInput=VERIFIED" in a or "originalHardware=VERIFIED" in a:
        failures.append("mouse queue candidate falsely certified physical input")
    callback=a.split("public static void onOriginalClickReturn(){",1)
    callback=callback[1].split("public static void onOriginalMouseNext(",1)[0] if len(callback)==2 else ""
    if not callback or (
            "queued.correlateClick(ticks.get())" not in callback) or (
            "nativeR1130NoHitEvaluate(" not in callback):
        failures.append("original mouse candidate was not correlated with true native event14 callback")
    elif callback.index("queued.correlateClick(ticks.get())")<(
            callback.index("nativeR1130NoHitEvaluate(")):
        failures.append("unverified mouse candidate bypassed C++ JNI proposal")
    if lease.count("buttonKnown=false;stateKnown=false;down=false;button=-2;")!=2:
        failures.append("R1170 original button/state observation must reset at tick AND queue event")
    if "pressSequence=usedSequence;" not in lease or (
            "usedSequence=pressSequence;" not in lease):
        failures.append("cross-tick/replayed mouse candidate remained usable")
    return failures

class R1151OriginalMouseQueueSource(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={key:(ROOT/path).read_text(encoding="utf-8")
                  for key,path in P.items()}
    def test_exact_repository_sources(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,key,old,new):
        text=self.good[key]
        self.assertIn(old,text)
        item=dict(self.good)
        # Replace ALL repeated source expressions. In particular CMake
        # mentions a test name in both add_test and set_tests_properties.
        item[key]=text.replace(old,new)
        self.assertTrue(audit(item),(key,old,new))
    def test_no_second_lwjgl_mouse_poll(self):
        self.mutate("weaver",
                    "super.visitInsn(Opcodes.DUP);",
                    "super.visitInsn(Opcodes.POP);")
    def test_no_wrong_original_method(self):
        self.mutate("weaver",
                    '"s".equals(name)',
                    '"aw".equals(name)')
    def test_no_fake_queued_button_value(self):
        self.mutate("weaver",
                    '"getEventButton".equals(method)',
                    '"getDifferentButton".equals(method)')
    def test_no_false_pressed_state(self):
        self.mutate("weaver",
                    '"getEventButtonState".equals(method)',
                    '"getButtonDown".equals(method)')
    def test_exact_method_count_required(self):
        self.mutate("agent",
                    "r1156PollNext.get()!=1",
                    "r1156PollNext.get()<0")
    def test_no_unverified_mouse_input_claim(self):
        self.mutate("agent",
                    "hardwareInput=UNVERIFIED",
                    "hardwareInput=VERIFIED")
    def test_no_mouse_replay(self):
        self.mutate("lease",
                    "currentTick!=tick || pressSequence<=usedSequence",
                    "false")
    def test_no_old_tick_press_reuse(self):
        self.mutate("lease",
                    "pressSequence=usedSequence;",
                    "pressSequence=sequence;")
    def test_no_foreign_thread_queued_input(self):
        self.mutate("lease",
                    "Thread.currentThread()!=owner",
                    "false")
    def test_no_gui_source_mouse_candidates(self):
        self.mutate("lease",
                    "!worldAndPlayer || !noGui",
                    "!worldAndPlayer || false")
    def test_no_nonprimary_queued_button(self):
        self.mutate("lease",
                    "eventActive && stateKnown && down && button==0",
                    "eventActive && stateKnown && down")
    def test_no_unbounded_mouse_poll(self):
        self.mutate("lease","MAX_TICKS=20,MAX_EVENTS=256",
                    "MAX_TICKS=20,MAX_EVENTS=999999")
    def test_cpp_must_evaluate_first(self):
        self.mutate("agent",
                    "queued.correlateClick(ticks.get())",
                    "source.fakeClick(ticks.get())")
    def test_no_mouse_owner_lifetime_leak(self):
        self.mutate("agent",
                    "r1151MouseCandidate.retire();",
                    "r1151MouseCandidate.polls();")
    def test_original_gui_correlation_fixture_mandatory(self):
        self.mutate("java_candidate",
                    "gui.beginTick(1,true,false)",
                    "gui.beginTick(1,true,true)")
    def test_asm5_original_stack_preservation_test(self):
        self.mutate("java_weaver",
                    "sourceCallsPreserved=4 callbacks=3",
                    "sourceCallsUnverified=4 callbacks=3")
    def test_copied_original_primitive_values_counted(self):
        self.mutate("java_weaver",
                    "copiedStackValues.get()==3 && other.get()==0",
                    "copiedStackValues.get()==99 && other.get()==0")
    def test_no_contradictory_button_getter_after_first_press(self):
        self.mutate("lease","buttonKnown && button!=observedButton",
                    "false")
    def test_no_contradictory_state_getter_after_first_press(self):
        self.mutate("lease","stateKnown && down!=observedDown",
                    "false")
    def test_reset_button_observation_for_new_queued_event(self):
        self.mutate("lease",
                    "buttonKnown=false;stateKnown=false;down=false;button=-2;",
                    "stateKnown=false;down=false;button=-2;")
    def test_required_512_session_consistency_smoke(self):
        self.mutate("java_consistency",
                    "for(int i=0;i<512;i++)",
                    "for(int i=0;i<1;i++)")
    def test_no_missing_java8_workflow_exec(self):
        self.mutate("workflow",
                    "dev.slinkywinky.instrument.R1172OriginalMouseEventConsistencySmoke",
                    "dev.slinkywinky.instrument.R1172DisabledSmoke")

    def test_pending_primary_release_must_cancel(self):
        self.mutate("lease",
                    "        cancelPendingOnRelease();",
                    "        // release fence removed")
    def test_primary_release_only_may_cancel(self):
        self.mutate("lease",
                    "eventActive && stateKnown && !down && button==0",
                    "eventActive && stateKnown && button==0")
    def test_pending_candidate_must_exist_before_release_cancel(self):
        self.mutate("lease",
                    "pressSequence>usedSequence",
                    "pressSequence>=usedSequence")
    def test_release_count_accounting_mandatory(self):
        self.mutate("lease",
                    "++releasedPendingPresses;",
                    "releasedPendingPresses+=0;")
    def test_1024_session_release_smoke_mandatory(self):
        self.mutate("java_release",
                    "for(int i=0;i<1024;i++)",
                    "for(int i=0;i<1;i++)")
    def test_windows_ctest_release_registration_mandatory(self):
        self.mutate("cmake",
                    "r1183_java8_original_mouse_primary_release_fence",
                    "r1183_java8_original_mouse_primary_release_removed")

    def test_no_accidental_original_writes(self):
        other=dict(self.good)
        other["agent"]+="\ncounterField.setInt(game,0);"
        self.assertTrue(audit(other))

if __name__=="__main__":
    unittest.main()
