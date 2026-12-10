"""R1090-R1093: independent original click-return read-only source contracts.

These are deliberately *not* full live-game tests. They block accidental
unconsented use, actions, synthetic hooks and source-owner downgrades.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
    "launch":"loader/java/dev/slinkywinky/attach/AttachMain.java",
    "agent":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
    "reader":"loader/java/dev/slinkywinky/instrument/OriginalVanillaClickCounter189Port.java",
    "weaver":"loader/java/dev/slinkywinky/instrument/Vanilla189ClickExitWeaver.java",
    "cmake":"CMakeLists.txt",
    "loader":"src/windows_loader.cpp",
}
REQUIRED={
    "launch":(
        '"--original-click-counter-readonly-r1090".equals(requestedOption)',
        "SLINKYWINKY_ORIGINAL_CLICK_COUNTER_READONLY",
        "SLINKYWINKY_EXPERIMENTAL_HOOK",
        "SLINKYWINKY_SOURCE_NATIVE_READONLY",
        "SLINKYWINKY_SOURCE_CLICK_READONLY",
        "sourceHook||clickHook||networkHook||originalCounterReadOnly",
        '"minecraft-original-click-counter-readonly-r1090"',
        "if (sourceDiagnostic && test)",
    ),
    "agent":(
        '"minecraft-original-click-counter-readonly-r1090".equals(mode)',
        '"minecraft-click-source-readonly".equals(mode)||packetMode||counterMode',
        "r1090OriginalCounterReadOnly=counterMode;",
        "if(counterMode && requestedLimit!=DEFAULT_TICK_LIMIT)",
        "Vanilla189ClickExitWeaver.matches(method,descriptor,access)",
        "Vanilla189ClickExitWeaver.wrap(downstream,clickReturns)",
        "public static void onOriginalClickReturn()",
        "if(Thread.currentThread()!=r362OwnerThread)",
        "ObservedState.captureOnOriginalClickReturn()",
        "r362ClickFence.onClick(",
        "r358Source.observe(",
        "attack.sourceEvent!=15",
        "OriginalVanillaClickCounter189Port.bind(",
        "gameType,gameType.getClassLoader());",
        "r1090CounterSource",
        "r1090CounterSource.read();",
        "r1090CounterTickReads;",
        "r1090LastCounterSequence=tickSource.sequence;",
        "source.read();",
        "r1090LastCounterSequence=sample.sequence;",
        "R1091_ORIGINAL_AVE_AW_COOLDOWN_RETURN_READONLY_PASS",
        "R1091_ORIGINAL_COUNTER_READONLY_SUMMARY",
        "r1105CapturedClicks>=1",
        "r1105CapturedTicks>=1",
        "r1105CapturedClicks==r1105CapturedE15",
        "r1105Candidate=",
        "closed && nativeSessionCloseOk",
        "r358Executed==n",
        "R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS",
        "r1090CounterSource.retire();",
        "r1090OriginalCounterReadOnly=false",
        "r1090CounterSource=null;",
        "R1091 original counter bounded to 20 game ticks",
    ),
    "reader":(
        'getDeclaredField("ag")',
        "counterField.getInt(game)",
        "worldField.get(game)!=world",
        "playerField.get(game)!=player",
        "screenField.get(game)!=null",
        "Thread.currentThread()!=owner",
        "MAX_SAMPLES=128",
        "void retire()",
    ),
    "weaver":(
        '"onOriginalClickReturn"',
        '"()V"',
    ),
    "cmake":(
        "OriginalVanillaClickCounter189Port.java",
        "InstrumentationProbe.java",
    ),
    "loader":(
        'option == L"--original-click-counter-readonly-r1090"',
        "const bool hook_option = source_option ||",
        'folder / L"slinkywinky_jni.dll"',
        'dev.slinkywinky.attach.AttachMain',
    ),
}

def audit(sources):
    issues=[]
    for key,words in REQUIRED.items():
        for word in words:
            if word not in sources.get(key,""):
                issues.append(key+" missing "+word)
    a=sources.get("agent","")
    launch=sources.get("launch","")
    reader=sources.get("reader","")
    native_loader=sources.get("loader","")
    if a.count("OriginalVanillaClickCounter189Port.bind(")!=1:
        issues.append("unexpected original counter binding count")
    if a.count("source.read();")!=1:
        issues.append("unexpected click return read count")
    if a.count("r1090CounterSource.read();")!=1:
        issues.append("original source drift not checked on each game tick")
    if a.find("r1090CounterSource.read();")<a.find("public static void onGameTick()"):
        issues.append("tick source proof not on real original game tick")
    if "counterField.setInt(" in reader or "gameWrites=1" in reader:
        issues.append("original source reader wrote game field")
    admission=reader.split("static OriginalVanillaClickCounter189Port bind(",1)
    bind=admission[1].split("Sample read()",1)[0] if len(admission)==2 else ""
    scope=reader.split("Sample read() {",1)
    read=scope[1].split("void retire()",1)[0] if len(scope)==2 else ""
    if not bind or "screenField.get(game)!=null" not in bind or (
        "worldField.get(game)" not in bind) or (
        "playerField.get(game)" not in bind):
        issues.append("initial source bind must reject GUI/world/player absence")
    if not read or "Thread.currentThread()!=owner" not in read:
        issues.append("original field reads must be owner-thread fenced")
    if "worldField.get(game)!=world" not in read or (
        "playerField.get(game)!=player" not in read) or (
        "screenField.get(game)!=null" not in read):
        issues.append("original field reads must revoke on source epoch drift")
    if a.count("r1090CounterSource.retire();")!=1:
        issues.append("source did not retire on owner")
    if a.count("r1090CounterSource=null;")<2:
        issues.append("stale source persisted over reattachment")
    if launch.count('"minecraft-original-click-counter-readonly-r1090"')!=1:
        issues.append("unbounded/ambiguous agent selection")
    if native_loader.count(
            'option == L"--original-click-counter-readonly-r1090"')!=1:
        issues.append("standalone native loader omitted exact original read-only mode")
    if "if (sourceDiagnostic && test)" not in launch:
        issues.append("synthetic attach target was admitted")
    if a.find("source.read();")<a.find("public static void onOriginalClickReturn()"):
        issues.append("original source reader not reachable from real callback")
    if "counterField.setInt(" in a:
        issues.append("original agent writes left-click counter")
    post=a.find("R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS")
    restore=a.find('System.out.println(PREFIX + "GAME_THREAD_HOOK_CLEANUP_PASS");')
    if post<0 or restore<0 or post<=restore:
        issues.append("post-restoration target witness cannot precede original cleanup")
    gate=a.find("final boolean r1105Candidate=")
    gateBody=a[gate:a.find("ObservedState.release();",gate)] if gate>=0 else ""
    for guard in ("r1105CapturedClicks>=1","r1105CapturedTicks>=1",
                  "r1105CapturedClicks==r1105CapturedE15",
                  "nativeSessionCloseOk","r358Executed==n",
                  "r1105CounterSource==null"):
        # The original field-port variable is named r1090CounterSource.
        checked="r1090CounterSource==null" if guard=="r1105CounterSource==null" else guard
        if checked not in gateBody:
            issues.append("post-restoration original source gate missing "+checked)
    if "r1090OriginalCounterReadOnly=counterMode;" not in a:
        issues.append("separate consent does not reach original agent")
    # Important distinction: original normal-return != real hardware press.
    if "originalPhysicalMouse=VERIFIED" in a or "fullOriginalParity=PASS" in a:
        issues.append("false physical game-client claim")
    return issues

class R1090OriginalCallbackSource(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/p).read_text(encoding="utf-8") for k,p in P.items()}
    def test_exact_repository_sources(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,key,old,new):
        self.assertIn(old,self.good[key])
        item=dict(self.good)
        item[key]=item[key].replace(old,new,1)
        self.assertTrue(audit(item),(key,old,new))
    def test_native_loader_routes_original_operator_option(self):
        self.mutate("loader",
                    'option == L"--original-click-counter-readonly-r1090"',
                    'option == L"--unknown-source"')
    def test_only_exact_option_can_enable(self):
        self.mutate("launch",
            '"--original-click-counter-readonly-r1090".equals(requestedOption)',
            '"--source-click-readonly".equals(requestedOption)')
    def test_explicit_extra_consent_cannot_disappear(self):
        self.mutate("launch","SLINKYWINKY_ORIGINAL_CLICK_COUNTER_READONLY",
                    "SLINKYWINKY_OLD_GENERIC_CONSENT")
    def test_original_click_hook_required(self):
        self.mutate("agent","Vanilla189ClickExitWeaver.wrap(downstream,clickReturns)",
                    "downstream")
    def test_real_game_tick_bound_source_required(self):
        self.mutate("agent","OriginalVanillaClickCounter189Port.bind(",
                    "UnverifiedClientCounter.bind(")
    def test_tick_lifecycle_must_be_rechecked_without_clicks(self):
        self.mutate("agent","r1090CounterSource.read();",
                    "r1090CounterSource.skipRead();")
    def test_tick_proof_sequence_cannot_be_forged(self):
        self.mutate("agent","r1090LastCounterSequence=tickSource.sequence;",
                    "r1090LastCounterSequence=0;")
    def test_source_has_to_be_read_at_accepted_click(self):
        self.mutate("agent","source.read();","source.fakeRead();")
    def test_20_tick_cap_cannot_be_removed(self):
        self.mutate("agent","if(counterMode && requestedLimit!=DEFAULT_TICK_LIMIT)",
                    "if(false)")
    def test_source_owner_game_thread_required(self):
        self.mutate("reader","Thread.currentThread()!=owner","false")
    def test_gui_revokes_original_source(self):
        self.mutate("reader","screenField.get(game)!=null","false")
    def test_bind_screen_must_be_closed_separate_from_read(self):
        self.mutate("reader",
            "screenField.get(game)!=null",
            "false")
    def test_world_replacement_revokes_original_source(self):
        self.mutate("reader","worldField.get(game)!=world","false")
    def test_game_field_writer_cannot_be_added(self):
        self.mutate("reader","counterField.getInt(game)",
                    "counterField.setInt(game,0)")
    def test_source_closed_before_recovery(self):
        self.mutate("agent","r1090CounterSource.retire();",
                    "r1090CounterSource.read();")
    def test_no_completion_without_actual_source_click(self):
        self.mutate("agent","r1105CapturedClicks>=1",
                    "r1105CapturedClicks>=0")
    def test_no_completion_without_complete_jni_cleanup(self):
        self.mutate("agent","closed && nativeSessionCloseOk",
                    "closed && true")
    def test_no_completion_without_full_native_source_ticks(self):
        self.mutate("agent","r358Executed==n","true")
    def test_no_completion_before_original_restore(self):
        self.mutate("agent",
            "R1105_ORIGINAL_CLICK_DIAGNOSTIC_SOURCE_NATIVE_RESTORED_PASS",
            "R1105_FAKE_EARLY_COMPLETE_PASS")
    def test_no_physical_input_claim(self):
        self.mutate("agent","originalPhysicalMouse=UNVERIFIED",
                    "originalPhysicalMouse=VERIFIED")

if __name__=="__main__":
    unittest.main()
