import os
import faulthandler
import pathlib
import subprocess
import sys
import threading
import time
import zipfile

faulthandler.enable()
# Diagnostic only: if a subprocess or pipe deadlocks on Windows, emit the
# Python stack to CTest's retained log instead of silently timing out.
faulthandler.dump_traceback_later(25, repeat=True)
loader = pathlib.Path(sys.argv[1]).resolve()
home = pathlib.Path(sys.argv[2]).resolve()
java = home / "bin" / "java.exe"
classes = loader.parent / "attach-test-classes"
env = os.environ.copy()
env["SLINKYWINKY_ATTACH_TEST"] = "1"
target = subprocess.Popen([str(java), "-cp", str(classes),
                           "dev.slinkywinky.attach.AttachTarget"],
                          stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                          universal_newlines=True, env=env)
try:
    instrument_jar = loader.parent / "slinkywinky_instrument.jar"
    # R119: test-only ASM/input-audit and mock-LWJGL code must not be
    # bundled into the runtime Java 8 instrument jar.
    with zipfile.ZipFile(instrument_jar, "r") as agent:
        entries = set(agent.namelist())
        required = {
            "dev/slinkywinky/instrument/KeyboardQueueOwner.class",
            "dev/slinkywinky/instrument/KeyboardPageRelay.class",
            "dev/slinkywinky/instrument/MouseQueueOwner.class",
        }
        forbidden = {
            "org/lwjgl/input/Keyboard.class",
            "org/lwjgl/input/Mouse.class",
            "dev/slinkywinky/attach/MouseQueueOwnerSmoke.class",
            "dev/slinkywinky/attach/R161InputCoverageLedger.class",
            "dev/slinkywinky/attach/R161PairedInputRollbackSmoke.class",
            "dev/slinkywinky/attach/OriginalInputOwnershipAudit.class",
            "dev/slinkywinky/attach/OriginalInputOwnershipSmoke.class",
            "dev/slinkywinky/attach/R112KeyboardTarget.class",
        }
        if not required.issubset(entries) or entries.intersection(forbidden):
            raise AssertionError("R119 runtime JAR input-owner/fixture separation broken")
    print("PASS: R119 test-only keyboard fixtures absent from instrument JAR")
    render_audit_jar = loader.parent / "slinkywinky_render_audit.jar"
    with zipfile.ZipFile(render_audit_jar, "r") as source_audit:
        audit_entries = set(source_audit.namelist())
        if not {
            "dev/slinkywinky/attach/R162InputOrderLedger.class",
            "dev/slinkywinky/attach/R162InputOrderLedgerSmoke.class",
        }.issubset(audit_entries):
            raise AssertionError("R162 offline source audit missing from audit JAR")
    if ("dev/slinkywinky/attach/R162InputOrderLedger.class" in entries or
        "dev/slinkywinky/attach/R162InputOrderLedgerSmoke.class" in entries):
        raise AssertionError("R162 test-only source inspector leaked into agent")
    print("PASS: R162 source ledger belongs only to the read-only audit JAR")
    with zipfile.ZipFile(render_audit_jar, "r") as source_audit:
        contents = set(source_audit.namelist())
        required_r163 = {
            "dev/slinkywinky/attach/R163InputControlGraph.class",
            "dev/slinkywinky/attach/R163InputControlGraphSmoke.class",
        }
        if not required_r163.issubset(contents):
            raise AssertionError("R163 CFG analyzer missing from audit JAR")
        if entries.intersection(required_r163):
            raise AssertionError("R163 test-only control-flow code leaked into agent")
    print("PASS: R163 original-game input CFG tests excluded from runtime agent")
    r164_source_only = {
        "dev/slinkywinky/attach/R164OfflineModalGate.class",
        "dev/slinkywinky/attach/R164OfflineInputCut.class",
        "dev/slinkywinky/attach/R164OfflineInputCutSmoke.class",
    }
    with zipfile.ZipFile(render_audit_jar, "r") as read_only_audit:
        if not r164_source_only.issubset(set(read_only_audit.namelist())):
            raise AssertionError("R164 offline gate tests missing from audit JAR")
    if entries.intersection(r164_source_only):
        raise AssertionError("R164 offline input gate leaked into injected agent")
    # R240 verifier is source-audit ONLY. The production observer is
    # separately included in instrument.jar, but the Mojang JAR audit/test
    # class must never be injected.
    r240_audit="dev/slinkywinky/attach/R240OriginalInputEntryWeaveAudit.class"
    r240_prod="dev/slinkywinky/instrument/OriginalInputFrameDiagnostic.class"
    if (r240_audit not in audit_entries or r240_audit in entries or
            r240_prod not in entries):
        raise AssertionError("R240 original source verifier/agent separation failed")
    print("PASS: R240 source-only verifier separate from passive input observer")
    print("PASS: R164 method-isolation gate is confined to offline audit JAR")
    # R165's coordinator is intentionally built ONLY by CTest. It is not
    # even part of the read-only Mojang audit JAR, much less the agent.
    r165_fixture_classes = {
        "dev/slinkywinky/attach/R165ModalInputSession.class",
        "dev/slinkywinky/attach/R165ModalInputSessionSmoke.class",
    }
    if entries.intersection(r165_fixture_classes):
        raise AssertionError("R165 synthetic modal session leaked into agent")
    with zipfile.ZipFile(render_audit_jar, "r") as audit:
        if set(audit.namelist()).intersection(r165_fixture_classes):
            raise AssertionError("R165 coordinated input fixture leaked into audit package")
    print("PASS: R165 synthetic two-queue session excluded from both runtime JARs")
    r166_fixture = "dev/slinkywinky/attach/R166RetainedPointerJniSmoke.class"
    if r166_fixture in entries:
        raise AssertionError("R166 disposable JNI test Java class leaked into agent")
    with zipfile.ZipFile(render_audit_jar, "r") as audit:
        if r166_fixture in set(audit.namelist()):
            raise AssertionError("R166 disposable JNI class leaked into audit JAR")
    print("PASS: R166 JNI test class excluded from both runtime JARs")
    r167_fixture = "dev/slinkywinky/attach/R167RecoveredSliderJniSmoke.class"
    if r167_fixture in entries:
        raise AssertionError("R167 source-slider JNI smoke leaked into agent")
    with zipfile.ZipFile(render_audit_jar, "r") as audit:
        if r167_fixture in set(audit.namelist()):
            raise AssertionError("R167 source-slider JNI smoke leaked into audit JAR")
    print("PASS: R167 source-slider JNI smoke excluded from runtime JARs")
    r168_fixture = "dev/slinkywinky/attach/R168RecoveredBooleanJniSmoke.class"
    if r168_fixture in entries:
        raise AssertionError("R168 Boolean/paging JNI smoke leaked into agent")
    with zipfile.ZipFile(render_audit_jar, "r") as audit:
        if r168_fixture in set(audit.namelist()):
            raise AssertionError("R168 Boolean/paging JNI smoke leaked into audit JAR")
    print("PASS: R168 recovered Boolean paging excluded from runtime JARs")
    r169_fixture = "dev/slinkywinky/attach/R169DropdownJniSmoke.class"
    if r169_fixture in entries:
        raise AssertionError("R169 popup pointer smoke leaked into injected agent")
    with zipfile.ZipFile(render_audit_jar, "r") as audit:
        if r169_fixture in set(audit.namelist()):
            raise AssertionError("R169 popup pointer smoke leaked into audit JAR")
    print("PASS: R169 source popup JNI smoke excluded from runtime JARs")
    r175_fixture="dev/slinkywinky/attach/R175RetainedHoverJniSmoke.class"
    if r175_fixture in entries:
        raise AssertionError("R175 disposable Java8 hover smoke leaked into agent")
    with zipfile.ZipFile(render_audit_jar,"r") as audit:
        if r175_fixture in set(audit.namelist()):
            raise AssertionError("R175 disposable hover test leaked into source audit")
    print("PASS: R175 native-passive hover test excluded from runtime and audit JARs")
    r176_fixture="dev/slinkywinky/instrument/R176RetainedHoverReceiptSmoke.class"
    if r176_fixture in entries:
        raise AssertionError("R176 format-only Java8 fixture leaked to agent")
    with zipfile.ZipFile(render_audit_jar,"r") as audit:
        if r176_fixture in set(audit.namelist()):
            raise AssertionError("R176 format-only fixture leaked to original source audit")
    print("PASS: R176 hover receipt format fixture absent from distributable and audit")
    r177_fixture="dev/slinkywinky/attach/R177RetainedTooltipPixelsSmoke.class"
    if r177_fixture in entries:
        raise AssertionError("R177 disposable source tooltip pixel smoke leaked into agent")
    with zipfile.ZipFile(render_audit_jar,"r") as audit:
        if r177_fixture in set(audit.namelist()):
            raise AssertionError("R177 disposable source tooltip pixel smoke leaked to audit")
    print("PASS: R177 pixel fixture stays out of production and audit Java JARs")
    r178_fixture="dev/slinkywinky/instrument/R178RetainedHoverScheduleSmoke.class"
    if r178_fixture in entries:
        raise AssertionError("R178 source-hover fixture leaked into agent")
    with zipfile.ZipFile(render_audit_jar,"r") as audit:
        if r178_fixture in set(audit.namelist()):
            raise AssertionError("R178 source-hover fixture leaked into audit")
    print("PASS: R178 schedule fixture excluded from distribution")
    r179_test_classes={
        "dev/slinkywinky/attach/R179ExactSourceTargetJniSmoke.class",
        "dev/slinkywinky/instrument/R179OriginalSourceTargetReceiptSmoke.class",
    }
    if entries.intersection(r179_test_classes):
        raise AssertionError("R179 disposable source target test leaked into agent")
    with zipfile.ZipFile(render_audit_jar,"r") as audit:
        if set(audit.namelist()).intersection(r179_test_classes):
            raise AssertionError("R179 source target test leaked to audit JAR")
    print("PASS: R179 native slider geometry/test receipts excluded from JARs")
    r171_source_classes = {
        "dev/slinkywinky/attach/R171VanillaJarInputSurface.class",
        "dev/slinkywinky/attach/R171VanillaJarInputSurfaceSmoke.class",
    }
    with zipfile.ZipFile(render_audit_jar, "r") as inspected:
        if not r171_source_classes.issubset(set(inspected.namelist())):
            raise AssertionError("R171 read-only game-wide input audit absent")
    if entries.intersection(r171_source_classes):
        raise AssertionError("R171 test-only global input audit leaked into agent")
    print("PASS: R171 game-wide input source audit only in offline audit JAR")
    r194_graph_classes = {
        "dev/slinkywinky/attach/R194OriginalInputCallReachability.class",
        "dev/slinkywinky/attach/R194OriginalInputCallReachabilitySmoke.class",
    }
    with zipfile.ZipFile(render_audit_jar, "r") as inspected:
        if not r194_graph_classes.issubset(set(inspected.namelist())):
            raise AssertionError("R194 original-call-graph offline audit absent")
    if entries.intersection(r194_graph_classes):
        raise AssertionError("R194 static original input graph leaked into agent")
    print("PASS: R194 original input call graph only in offline audit JAR")
    r195_dispatch_classes = {
        "dev/slinkywinky/attach/R195PossibleInputDispatch.class",
        "dev/slinkywinky/attach/R195PossibleInputDispatchSmoke.class",
    }
    with zipfile.ZipFile(render_audit_jar, "r") as inspected:
        if not r195_dispatch_classes.issubset(set(inspected.namelist())):
            raise AssertionError("R195 offline-only polymorphic audit absent")
    if entries.intersection(r195_dispatch_classes):
        raise AssertionError("R195 polymorphic input audit leaked to game agent")
    print("PASS: R195 original polymorphic input audit only in offline audit JAR")
    r172_fixture="dev/slinkywinky/instrument/R172OriginalPointerReceiptSmoke.class"
    if r172_fixture in entries:
        raise AssertionError("R172 Java8 pointer receipt smoke leaked into agent")
    with zipfile.ZipFile(render_audit_jar, "r") as audit:
        if r172_fixture in set(audit.namelist()):
            raise AssertionError("R172 Java8 pointer receipt smoke leaked into audit JAR")
    print("PASS: R172 Java8 pointer fixture absent from runtime and audit JARs")
    r173_probe="dev/slinkywinky/instrument/OriginalGuiScreenProbe.class"
    r173_audit="dev/slinkywinky/attach/R173OriginalGuiFieldAudit.class"
    r173_test="dev/slinkywinky/instrument/R173OriginalGuiScreenProbeSmoke.class"
    if r173_probe not in entries or r173_test in entries or r173_audit in entries:
        raise AssertionError("R173 original GUI probe agent class isolation failed")
    with zipfile.ZipFile(render_audit_jar,"r") as audit:
        audited=set(audit.namelist())
        if r173_audit not in audited or r173_test in audited:
            raise AssertionError("R173 static Mojang GUI source audit JAR isolation failed")
    if "ave.class" in entries or "axu.class" in entries:
        raise AssertionError("R173 fake test-only original class names leaked")
    print("PASS: R173 runtime read-only game GUI probe isolated from audit/test fixtures")
    r174_audit="dev/slinkywinky/instrument/OriginalPointerArbitrationAudit.class"
    r174_fixture="dev/slinkywinky/instrument/R174OriginalInputOverlapSmoke.class"
    if r174_audit not in entries or r174_fixture in entries:
        raise AssertionError("R174 read-only input risk classifier package boundary failed")
    with zipfile.ZipFile(render_audit_jar,"r") as audit:
        if r174_fixture in set(audit.namelist()):
            raise AssertionError("R174 runtime-only audit smoke leaked to offline source")
    print("PASS: R174 risk classifier in agent; test-only fixture excluded")
    classpath = str(classes) + ";" + str(instrument_jar)
    delegated = subprocess.run(
        [str(java), "-cp", classpath, "dev.slinkywinky.attach.ClassLoaderSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if delegated.returncode != 0 or "CLASSLOADER_DELEGATION_PASS" not in delegated.stdout:
        raise AssertionError("Child-first loader admission regression: " +
                             delegated.stdout + delegated.stderr)
    print("PASS: child-first Minecraft-style loader delegates agent callback safely")
    observations = subprocess.run(
        [str(java), "-cp", classpath, "dev.slinkywinky.attach.ObservationSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if observations.returncode != 0 or "OBSERVATION_FIELDS_AND_TRANSITIONS_PASS" not in observations.stdout:
        raise AssertionError("Mapped observation regression failed: " +
                             observations.stdout + observations.stderr)
    print("PASS: populated player/target, eye-level, disconnect, reentry and invalid field rejection")
    vanilla = subprocess.run(
        [str(java), "-cp", classpath, "dev.slinkywinky.attach.Vanilla189MappingSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if vanilla.returncode != 0 or "VANILLA_189_OBFUSCATED_MAPPING_PASS" not in vanilla.stdout:
        raise AssertionError("Exact vanilla name profile regression: " +
                             vanilla.stdout + vanilla.stderr)
    print("PASS: vanilla 1.8.9 obfuscated tick, world, player and target fields")
    # R64: invoke ASM verifier on generated classfile fixtures only. No
    # Mojang binary, Minecraft launch, render injection or graphics context.
    render_audit = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.RenderCallsiteAuditSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (render_audit.returncode != 0 or
        "R64_RENDER_CALLSITE_NEGATIVE_CONTROLS_PASS" not in render_audit.stdout):
        raise AssertionError("Render mapping admission negative controls failed: " +
                             render_audit.stdout + render_audit.stderr)
    print("PASS: offline renderer callsite uniqueness and wrong-target rejection")
    # R107: inspect generated bytecode only. This does not read key events
    # or create any hook/consumer in a Minecraft process.
    keyboard_audit = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.KeyboardInputCallsiteAuditSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (keyboard_audit.returncode != 0 or
        "R107_KEYBOARD_EVENT_PATH_SYNTHETIC_NEGATIVE_CONTROLS_PASS"
        not in keyboard_audit.stdout):
        raise AssertionError("R107 keyboard path negative controls failed: " +
                             keyboard_audit.stdout + keyboard_audit.stderr)
    print("PASS: R107 original keyboard path source-shape negative controls")
    # R119: deeper, independent full input-method inventory. Reject
    # queue-only 'modal safety' when game keybindings are still reachable.
    # Synthetic bytecode only; full SHA-pinned vanilla jar tested separately.
    input_owner = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.OriginalInputOwnershipSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (input_owner.returncode != 0 or
        "R119_SYNTHETIC_PRE_AND_POST_KEYBINDING_MODAL_DENIAL_PASS"
        not in input_owner.stdout or
        "R119_UNVERIFIED_ORIGINAL_AND_MALFORMED_CLASS_DENIAL_PASS"
        not in input_owner.stdout):
        raise AssertionError("R119 full input ownership negative gate failed: " +
                             input_owner.stdout + input_owner.stderr)
    print("PASS: R119 residual game-keybinding modal guard, fixture only")
    # R109: a second offline ASM-only guard proves that a keyboard queue
    # callsite may be substituted in memory with NO other opcode changes.
    # Nothing here is installed in the actual game or instrumentation JAR.
    keyboard_weave = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.OriginalKeyboardLoopWeaveSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (keyboard_weave.returncode != 0 or
        "R109_SYNTHETIC_KEYBOARD_LOOP_WEAVE_ONE_CHANGE_AND_NEGATIVE_CONTROLS_PASS"
        not in keyboard_weave.stdout):
        raise AssertionError("R109 offline keyboard ASM negative controls failed: " +
                             keyboard_weave.stdout + keyboard_weave.stderr)
    print("PASS: R109 memory-only original input callsite rewrite controls")
    # R110: functional Java 8 LWJGL2 event-owner gate exercised against a
    # disposable mock keyboard, with no Minecraft or original-game input hook.
    queue_owner = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.KeyboardQueueOwnerSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (queue_owner.returncode != 0 or
        "R110_MOCK_LWJGL_VANILLA_PASSTHROUGH_AND_MODAL_QUEUE_QUARANTINE_PASS"
        not in queue_owner.stdout or
        "R110_KEY_DOWN_UP_REPEATS_CLOSE_DRAIN_AND_RESTORE_GUARDS_PASS"
        not in queue_owner.stdout):
        raise AssertionError("R110 Java 8 input-owner isolated regression failed: " +
                             queue_owner.stdout + queue_owner.stderr)
    print("PASS: R110 independent Java 8 modal queue owner, no live game hook")
    # R118: key codes are routed into a strict first-party preview-only
    # PageUp/PageDown sink using the SAME mock LWJGL2 owner. No original
    # Minecraft callsite, OS hook, JNI page dispatch or gameplay input.
    page_relay = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.KeyboardPageRelaySmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (page_relay.returncode != 0 or
        "R118_MOCK_JAVA8_PAGE_UP_DOWN_TO_FIRST_PARTY_PREVIEW_SINK_PASS"
        not in page_relay.stdout or
        "R118_EXCLUSIVE_EPOCH_REPEAT_OWNER_CLOSE_AND_VANILLA_RESTORE_PASS"
        not in page_relay.stdout):
        raise AssertionError("R118 Java 8 page-relay regression failed: " +
                             page_relay.stdout + page_relay.stderr)
    print("PASS: R118 Java 8 source-owned page relay, dormant, no live input")
    # R112 adds a real Java 8 classloader execution test for the same
    # single-call rewrite primitive used by the R111 SHA-pinned owner.
    # Only the first-party synthetic target and fake LWJGL2 are executable.
    executable_bridge = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.R112KeyboardBridgeSmoke"],
        capture_output=True, text=True, env=env, timeout=20)
    if (executable_bridge.returncode != 0 or
        "R112_SYNTHETIC_TRANSFORMED_CLASS_EXECUTION_AND_KEY_OWNER_PASS"
        not in executable_bridge.stdout or
        "R112_EXACT_ONE_CALLSITE_MODAL_NO_QUEUE_PASSTHROUGH_FIXTURE_PASS"
        not in executable_bridge.stdout or
        "R119_ONE_CALLSITE_MODAL_EXECUTES_PRE_AND_POST_LOGIC_FIXTURE_PASS"
        not in executable_bridge.stdout):
        raise AssertionError("R112 executable isolated keyboard bridge failed: " +
                             executable_bridge.stdout + executable_bridge.stderr)
    print("PASS: R112 executed bytecode bridge and original queue delivery guards")
    # R72: generated bfk class only; source and transformed bytes stay in
    # the disposable JVM heap. The real Mojang JAR is tested separately in CI.
    offline_weave = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.OriginalRendererWeaveSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (offline_weave.returncode != 0 or
        "R72_OFFLINE_WEAVE_SYNTHETIC_NEGATIVE_CONTROLS_PASS"
        not in offline_weave.stdout):
        raise AssertionError("Offline renderer ASM preflight controls failed: " +
                             offline_weave.stdout + offline_weave.stderr)
    print("PASS: R72 original-renderer dry-run weave safety on synthetic classes")
    # R73 passive live-loaded renderer fingerprint verifier; this isolated JVM
    # provides ONLY synthetic ASM fixtures and refuses unrelated game classes.
    render_preflight = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.RendererLivePreflightSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (render_preflight.returncode != 0 or
        "R73_RENDERER_PREFLIGHT_SYNTHETIC_GUARDS_PASS" not in render_preflight.stdout or
        "R73_UNRELATED_JVM_REJECTED_BEFORE_TRANSFORM_PASS" not in render_preflight.stdout):
        raise AssertionError("R73 passive renderer admission regression failed: " +
                             render_preflight.stdout + render_preflight.stderr)
    print("PASS: R73 exact loaded renderer fingerprint and shape denials")
    # R75: finite owner-callsite gate must reject invalid samples and unknown
    # renderer class bytes. No game or graphics process is involved.
    r75_gate = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.RenderFrameGateSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (r75_gate.returncode != 0 or
        "R75_RENDER_OWNER_STACK_AND_EIGHT_FRAME_LIMIT_PASS" not in r75_gate.stdout or
        "R75_CROSS_THREAD_INVALID_INPUT_AND_STOP_FAIL_CLOSED_PASS" not in r75_gate.stdout or
        "R75_ORIGINAL_RENDERER_HASH_NEGATIVE_CONTROL_PASS" not in r75_gate.stdout):
        raise AssertionError("R75 passive owner-callsite gate failed: " +
                             r75_gate.stdout + r75_gate.stderr)
    print("PASS: R75 original render-callsite owner, cap and rejection safeguards")
    # R65: bounded, read-only render callback test in generated classfiles.
    # The production JVM agent is intentionally not involved.
    render_callback = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.RenderCallbackSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (render_callback.returncode != 0 or
        "R65_READ_ONLY_RENDER_FIXTURE_PASS" not in render_callback.stdout or
        "R65_RENDER_THREAD_AND_BOUNDS_NEGATIVE_CONTROLS_PASS" not in render_callback.stdout):
        raise AssertionError("Read-only render fixture admission failed: " +
                             render_callback.stdout + render_callback.stderr)
    print("PASS: isolated bounded render callback and wrong-thread rejection")
    admission = subprocess.run(
        [str(java), "-cp", classpath, "dev.slinkywinky.attach.HookAdmissionSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (admission.returncode != 0 or "HOOK_ADMISSION_RACE_GUARD_PASS" not in admission.stdout or
        "HOOK_DURATION_POLICY_PASS" not in admission.stdout):
        raise AssertionError("Hook overlap admission regression: " +
                             admission.stdout + admission.stderr)
    print("PASS: duplicate hook rejected before shared state mutation; preflight rollback")
    jni_contract = subprocess.run(
        [str(java), "-cp", classpath, "dev.slinkywinky.attach.NativeObservationSmoke",
         str(loader.parent / "slinkywinky_jni.dll")],
        capture_output=True, text=True, env=env, timeout=15)
    if (jni_contract.returncode != 0 or
        "NATIVE_OBSERVATION_CONTRACT_PASS" not in jni_contract.stdout or
        "NATIVE_OBSERVATION_REGISTRY_STRESS_PASS" not in jni_contract.stdout):
        raise AssertionError("Strict native observation ABI regression: " +
                             jni_contract.stdout + jni_contract.stderr)
    print("PASS: native observation JNI contract, malformed frames and wrong-thread rejection")
    # Explicitly opt in ONLY the disposable Java 8 acceptance JVM.
    ipc_env = env.copy()
    ipc_env["SLINKYWINKY_HUD_IPC"] = "1"
    ipc_test = subprocess.run(
        [str(java), "-cp", classpath, "dev.slinkywinky.attach.NativeHudIpcSmoke",
         str(loader.parent / "slinkywinky_jni.dll"),
         str(loader.parent / "slinkywinky_hud_ipc_tests.exe")],
        capture_output=True, text=True, env=ipc_env, timeout=20)
    if (ipc_test.returncode != 0 or
        "JNI_CROSS_PROCESS_HUD_IPC_PASS" not in ipc_test.stdout):
        raise AssertionError("Native JNI -> Windows IPC acceptance failed: " +
                             ipc_test.stdout + ipc_test.stderr)
    print("PASS: opted-in JNI publisher -> separate Win32 reader process")
    # R359: the packaged agent must contain its read-only original source
    # bridge, but none of the disposable Java source-fidelity test classes.
    with zipfile.ZipFile(instrument_jar, "r") as source_agent:
        source_entries = set(source_agent.namelist())
        if not {
            "dev/slinkywinky/SourceRuntimePreview.class",
            "dev/slinkywinky/instrument/Vanilla189SourceEvidence.class",
            "dev/slinkywinky/instrument/Vanilla189SourceEvidence$Sample.class",
        }.issubset(source_entries):
            raise AssertionError("R359 original source JNI classes missing in agent")
        if "dev/slinkywinky/attach/SourcePreloadedNativeSmoke.class" in source_entries:
            raise AssertionError("R359 disposable source JNI smoke leaked into agent")
    source_preload = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.SourcePreloadedNativeSmoke",
         str(loader.parent / "slinkywinky_jni.dll")],
        capture_output=True, text=True, env=env, timeout=15)
    if (source_preload.returncode != 0 or
        "R359_JAVA8_ABSOLUTE_DLL_PRELOAD_NATIVE_SOURCE_PASS"
        not in source_preload.stdout):
        raise AssertionError("R359 original agent preloaded native source gate: " +
                             source_preload.stdout + source_preload.stderr)
    print("PASS: R359 Java8 absolute JNI preload + real native Lag Range e18")

    # R362 executes the exact production ASM exit-weaver on a generated
    # fixture. No original Mojang class bytes or live click are involved.
    click_woven = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.Vanilla189ClickExitWeaverSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (click_woven.returncode != 0 or
        "R362_EXACT_VANILLA189_CLICK_EXIT_ASM_CALLSITES_PASS"
        not in click_woven.stdout):
        raise AssertionError("R362 exact click-exit ASM rewrite failed: " +
                             click_woven.stdout + click_woven.stderr)
    print("PASS: R362 two normal click exits, zero unrelated source hooks")
    network_woven = subprocess.run(
        [str(java), "-cp", classpath,
         "dev.slinkywinky.attach.Vanilla189OutboundEntryWeaverSmoke"],
        capture_output=True, text=True, env=env, timeout=15)
    if (network_woven.returncode != 0 or
        "R365_EXACT_ORIGINAL_EK_PACKET_ENTRY_ONE_OBSERVER_PASS"
        not in network_woven.stdout):
        raise AssertionError("R365 exact outbound sender rewrite failed: " +
                             network_woven.stdout + network_woven.stderr)
    print("PASS: R365 one original ek send observer, no packet interception")

    line = target.stdout.readline().strip()
    assert line == "SLINKYWINKY_ATTACH_TARGET_READY", repr(line)
    # R468.2: stdout=PIPE is finite on Windows. The old harness read
    # only READY and then left all three attached sessions' Java logs
    # unread until target termination. Its pipe filled at the third
    # NATIVE_SESSION_OPEN_PASS, blocking the GAME THREAD inside println:
    # no next tick could poll the already-signaled stop event, and no
    # bytecode restoration could finish. Always drain independently of
    # subprocess.run() against the separate loader process.
    target_output = [line + "\n"]
    target_drain_error = []
    def drain_target_output():
        try:
            for log_line in target.stdout:
                target_output.append(log_line)
        except (OSError, UnicodeError) as failure:
            target_drain_error.append(str(failure))
    target_reader = threading.Thread(
        target=drain_target_output, name="r468-2-disposable-jvm-log-drain",
        daemon=True)
    target_reader.start()
    # R359: never attach a source-mode probe to a disposable fake JVM.
    # Negative controls may run only after test target reports ready.
    for source_flag in ("--source-tick-readonly",
                        "--source-tick-readonly=600",
                        "--source-tick-readonly=601",
                        "--source-click-readonly",
                        "--source-click-readonly=600",
                        "--source-click-readonly=601",
                        "--source-network-readonly",
                        "--source-network-readonly=600",
                        "--source-network-readonly=601"):
        denied = subprocess.run(
            [str(loader), "attach", str(target.pid), str(home), source_flag],
            capture_output=True, text=True, env=env, timeout=22)
        if denied.returncode == 0:
            raise AssertionError("R359 source mode admitted without consent: " + source_flag)
    source_env = env.copy()
    source_env["SLINKYWINKY_SOURCE_NATIVE_READONLY"] = "1"
    source_env["SLINKYWINKY_EXPERIMENTAL_HOOK"] = "1"
    source_env["SLINKYWINKY_EXTENDED_DIAGNOSTIC"] = "1"
    # Separate click consent is required even if all earlier source/tick
    # and extended diagnostic consent variables are already set.
    denied_click = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home),
         "--source-click-readonly=600"],
        capture_output=True, text=True, env=source_env, timeout=22)
    if (denied_click.returncode == 0 or
        "R363 exact source click diagnostic needs separate click consent"
        not in denied_click.stderr):
        raise AssertionError("R363 click-path accidentally inherited older tick consent: " +
                             denied_click.stdout + denied_click.stderr)
    source_env["SLINKYWINKY_SOURCE_CLICK_READONLY"] = "1"
    denied_network_consent = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home),
         "--source-network-readonly=600"],
        capture_output=True, text=True, env=source_env, timeout=22)
    if (denied_network_consent.returncode == 0 or
        "R366 network packet entry diagnostic requires separate packet consent"
        not in denied_network_consent.stderr):
        raise AssertionError("R366 packet entry accidentally inherited older click consent: " +
                             denied_network_consent.stdout + denied_network_consent.stderr)
    source_env["SLINKYWINKY_SOURCE_PACKET_READONLY"] = "1"
    denied_network_test = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home),
         "--source-network-readonly=600"],
        capture_output=True, text=True, env=source_env, timeout=22)
    if (denied_network_test.returncode == 0 or
        "R359 original source JNI cannot run in synthetic Attach test mode"
        not in denied_network_test.stderr):
        raise AssertionError("R366 original packet diagnostics admitted synthetic JVM: " +
                             denied_network_test.stdout + denied_network_test.stderr)
    denied_click_test = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home),
         "--source-click-readonly=600"],
        capture_output=True, text=True, env=source_env, timeout=22)
    if (denied_click_test.returncode == 0 or
        "R359 original source JNI cannot run in synthetic Attach test mode"
        not in denied_click_test.stderr):
        raise AssertionError("R363 click Attach synthetic-game bypass: " +
                             denied_click_test.stdout + denied_click_test.stderr)
    denied_test = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home),
         "--source-tick-readonly=600"],
        capture_output=True, text=True, env=source_env, timeout=22)
    if (denied_test.returncode == 0 or
        "R359 original source JNI cannot run in synthetic Attach test mode"
        not in denied_test.stderr):
        raise AssertionError("R359 fake JVM bypass accepted or incorrectly denied: " +
                             denied_test.stdout + denied_test.stderr)
    print("PASS: R359 source mode requires independent consent, exact spelling and original JVM")

    # R465: a legacy tick argument must never be converted into a regular
    # native probe success in the test-bypass mode or production mode.
    for synthetic_test in (True, False):
        gate_env = env.copy()
        if not synthetic_test:
            gate_env.pop("SLINKYWINKY_ATTACH_TEST", None)
        disabled_tick = subprocess.run(
            [str(loader), "attach", str(target.pid), str(home), "--tick-probe"],
            capture_output=True, text=True, env=gate_env, timeout=15)
        if (disabled_tick.returncode == 0 or
                "R465_UNSUPPORTED_LATE_JVMTI_TICK_PROBE" not in disabled_tick.stderr or
                "ATTACH_RESULT=SUCCESS" in disabled_tick.stdout):
            raise AssertionError("R465 unsupported JVMTI option bypassed loader denial: " +
                                 disabled_tick.stdout + disabled_tick.stderr)
    print("R465_STANDALONE_LATE_JVMTI_TICK_OPTION_REJECTED test_and_production=1")

    result = subprocess.run([str(loader), "attach", str(target.pid), str(home)],
                            capture_output=True, text=True, env=env, timeout=22)
    print(result.stdout, result.stderr)
    if result.returncode != 0 or "ATTACH_RESULT=SUCCESS" not in result.stdout:
        raise AssertionError("Native JVM attach failed")
    instrument = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--instrument-probe"],
        capture_output=True, text=True, env=env, timeout=22)
    if instrument.returncode != 0 or "mode=instrument-probe" not in instrument.stdout:
        raise AssertionError("Java 8 Instrumentation live attach probe failed: " +
                             instrument.stdout + instrument.stderr)
    print("PASS: Java 8 Instrumentation agent live read-only retransformation")
    # Production mode must refuse unrelated Java processes even when explicitly given a PID.
    production_env = env.copy()
    production_env.pop("SLINKYWINKY_ATTACH_TEST", None)
    denied = subprocess.run([str(loader), "attach", str(target.pid), str(home)],
                            capture_output=True, text=True, env=production_env, timeout=15)
    if denied.returncode == 0 or "Refusing non-Minecraft target" not in denied.stderr:
        raise AssertionError("Unrelated JVM target unexpectedly admitted")
    print("PASS: non-Minecraft target rejected in production mode")
    # R73 must not be accessible without a separate, explicit operator gate.
    no_render_gate = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--render-preflight"],
        capture_output=True, text=True, env=env, timeout=15)
    if (no_render_gate.returncode == 0 or
        "SLINKYWINKY_RENDER_PREFLIGHT" not in no_render_gate.stderr):
        raise AssertionError("Render preflight bypassed explicit opt-in")
    render_env=production_env.copy()
    render_env["SLINKYWINKY_RENDER_PREFLIGHT"]="1"
    render_wrong_target = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--render-preflight"],
        capture_output=True, text=True, env=render_env, timeout=15)
    if (render_wrong_target.returncode == 0 or
        "Refusing non-Minecraft target" not in render_wrong_target.stderr):
        raise AssertionError("Render preflight admitted a non-Minecraft process")
    print("PASS: R73 operator opt-in enforced and unrelated JVM refused")
    # R75 has an entirely separate exact-frame operator opt-in; neither a
    # test PID nor a production non-Minecraft PID can pass through the CLI.
    no_r75_gate = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--render-callback=8"],
        capture_output=True, text=True, env=env, timeout=15)
    if no_r75_gate.returncode == 0 or (
        "SLINKYWINKY_RENDER_CALLBACK" not in no_r75_gate.stderr):
        raise AssertionError("R75 live callback bypassed separate opt-in")
    r75_env = production_env.copy()
    r75_env["SLINKYWINKY_RENDER_CALLBACK"] = "1"
    wrong_target = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--render-callback=8"],
        capture_output=True, text=True, env=r75_env, timeout=15)
    if wrong_target.returncode == 0 or (
        "Refusing non-Minecraft target" not in wrong_target.stderr):
        raise AssertionError("R75 live callback admitted a non-Minecraft JVM")
    test_bypass_env = env.copy()
    test_bypass_env["SLINKYWINKY_RENDER_CALLBACK"] = "1"
    bypass = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--render-callback=8"],
        capture_output=True, text=True, env=test_bypass_env, timeout=15)
    if bypass.returncode == 0 or (
        "cannot run in Attach test mode" not in bypass.stderr):
        raise AssertionError("R75 original renderer allowed synthetic Attach bypass")
    print("PASS: R75 explicit gate, production PID refusal and test-bypass refusal")

    # R78 native WGL read-only inspection requires TWO independent explicit
    # gates and must never attach to a non-Minecraft or synthetic test target.
    r78_denied = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--render-context=8"],
        capture_output=True, text=True, env=env, timeout=15)
    if (r78_denied.returncode == 0 or
        "SLINKYWINKY_RENDER_CONTEXT" not in r78_denied.stderr):
        raise AssertionError("R78 bypassed dual explicit operator gate")
    r78_test = env.copy()
    r78_test["SLINKYWINKY_RENDER_CONTEXT"] = "1"
    r78_test["SLINKYWINKY_RENDER_CALLBACK"] = "1"
    r78_wrong = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--render-context=8"],
        capture_output=True, text=True, env=r78_test, timeout=15)
    if (r78_wrong.returncode == 0 or
        "cannot run in Attach test mode" not in r78_wrong.stderr):
        raise AssertionError("R78 admitted synthetic Attach target")
    r78_production = production_env.copy()
    r78_production["SLINKYWINKY_RENDER_CONTEXT"] = "1"
    r78_production["SLINKYWINKY_RENDER_CALLBACK"] = "1"
    r78_non_game = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--render-context=8"],
        capture_output=True, text=True, env=r78_production, timeout=15)
    if (r78_non_game.returncode == 0 or
        "Refusing non-Minecraft target" not in r78_non_game.stderr):
        raise AssertionError("R78 admitted a non-Minecraft process")
    print("PASS: R78 double operator gate, synthetic and non-Minecraft PID denial")


    # The unverified Minecraft tick hook must be explicitly developer-enabled.
    print("R61_TEST_PHASE=initial-hook-denial", flush=True)
    no_gate = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--hook-probe"],
        capture_output=True, text=True, env=env, timeout=15)
    if no_gate.returncode == 0 or "SLINKYWINKY_EXPERIMENTAL_HOOK" not in no_gate.stderr:
        raise AssertionError("Unverified tick hook must be disabled by default")
    hook_env = env.copy()
    hook_env["SLINKYWINKY_EXPERIMENTAL_HOOK"] = "1"
    print("R61_TEST_PHASE=initial-20-hook", flush=True)
    hook = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--hook-probe"],
        capture_output=True, text=True, env=hook_env, timeout=22)
    if hook.returncode != 0 or "mode=hook-probe" not in hook.stdout:
        raise AssertionError("Read-only tick hook installation failed: " +
                             hook.stdout + hook.stderr)
    # The original 20-tick default must finish before a second admission.
    time.sleep(1.8)
    print("R61_TEST_PHASE=bounded-120-denial", flush=True)
    extended_denied = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--hook-probe=120"],
        capture_output=True, text=True, env=hook_env, timeout=15)
    if extended_denied.returncode == 0 or "SLINKYWINKY_EXTENDED_DIAGNOSTIC" not in extended_denied.stderr:
        raise AssertionError("Long-running diagnostic bypassed explicit gate: " +
                             extended_denied.stdout + extended_denied.stderr)
    malformed = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--hook-probe=999"],
        capture_output=True, text=True, env=hook_env, timeout=15)
    if malformed.returncode == 0:
        raise AssertionError("Arbitrary hook lifespan was accepted")
    extended_env = hook_env.copy()
    extended_env["SLINKYWINKY_EXTENDED_DIAGNOSTIC"] = "1"
    print("R61_TEST_PHASE=bounded-120-start", flush=True)
    extended = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--hook-probe=120"],
        capture_output=True, text=True, env=extended_env, timeout=22)
    if extended.returncode != 0 or "mode=hook-probe" not in extended.stdout:
        raise AssertionError("Bounded extended native hook refused: " +
                             extended.stdout + extended.stderr)
    # AttachTarget advances one game tick per ~30 ms. Permit 120 observed ticks
    # plus asynchronous class fingerprint restoration before termination.
    time.sleep(5.0)
    print("R61_TEST_PHASE=no-active-stop", flush=True)
    # R61: a stop with no active continuous session must fail closed.
    no_session_stop = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--stop-observation"],
        capture_output=True, text=True, env=env, timeout=15)
    if no_session_stop.returncode == 0:
        raise AssertionError("Stop must not succeed without continuous ownership")
    print("R61_TEST_PHASE=continuous-gate", flush=True)
    no_continuous_gate = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--hook-probe=continuous"],
        capture_output=True, text=True, env=hook_env, timeout=15)
    if (no_continuous_gate.returncode == 0 or
        "SLINKYWINKY_CONTINUOUS_OBSERVATION" not in no_continuous_gate.stderr):
        raise AssertionError("Continuous session bypassed its separate opt-in")
    continuous_env = hook_env.copy()
    continuous_env["SLINKYWINKY_CONTINUOUS_OBSERVATION"] = "1"
    if target.poll() is not None:
        raise AssertionError("Disposable JVM died before continuous attach")
    print("R61_TEST_PHASE=continuous-start", flush=True)
    continuous = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--hook-probe=continuous"],
        capture_output=True, text=True, env=continuous_env, timeout=22)
    if continuous.returncode != 0 or "mode=hook-probe" not in continuous.stdout:
        raise AssertionError("Continuous read-only start refused: " +
                             continuous.stdout + continuous.stderr)
    # Let the disposable target advance well beyond the default 20 callbacks,
    # but do NOT wait for the 36,000-tick independent upper bound.
    time.sleep(1.3)
    print("R61_TEST_PHASE=explicit-stop", flush=True)
    stop = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--stop-observation"],
        capture_output=True, text=True, env=env, timeout=22)
    if stop.returncode != 0 or "mode=stop-observation" not in stop.stdout:
        raise AssertionError("Explicit continuous stop command failed: " +
                             stop.stdout + stop.stderr)
    # R468.1: the stop event is MANUAL RESET; another SetEvent would
    # incorrectly report success while the original client has yet to
    # poll and destroy its native observation context. Test the exact
    # dangerous interval, not just eventual cleanup.
    print("R468_1_TEST_PHASE=immediate-duplicate-stop-denial", flush=True)
    immediate_duplicate_stop = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--stop-observation"],
        capture_output=True, text=True, env=env, timeout=15)
    if immediate_duplicate_stop.returncode == 0:
        raise AssertionError(
            "One-shot stop must reject an immediately repeated request: " +
            immediate_duplicate_stop.stdout + immediate_duplicate_stop.stderr)
    # The original game thread must still acknowledge and restore after
    # the refused duplicate; rejection cannot reset the original event.
    time.sleep(1.8)
    print("R61_TEST_PHASE=post-cleanup-denial", flush=True)
    duplicate_stop = subprocess.run(
        [str(loader), "attach", str(target.pid), str(home), "--stop-observation"],
        capture_output=True, text=True, env=env, timeout=15)
    if duplicate_stop.returncode == 0:
        raise AssertionError("Duplicate stop must reject after native cleanup")
    print("R61_TEST_PHASE=target-termination", flush=True)
    target.terminate()
    target.wait(timeout=5)
    target_reader.join(timeout=5)
    if target_reader.is_alive() or target_drain_error:
        raise AssertionError(
            "R468.2 disposable JVM log drain did not reach EOF: " +
            repr(target_drain_error))
    tail = "".join(target_output)
    # R466: exact native source state, not the GUI's requested Sprint bit.
    # This disposable named-class fixture cannot authenticate a real
    # original 1.8.9 sprint method and must report known=0.
    if tail.count("R466_SPRINT_SOURCE_NATIVE_PASS tick=1")!=3 or (
        tail.count("world=1 known=0 sprinting=0 gameplayWrites=0 moduleEnabled=0")!=3):
        raise AssertionError("R466 read-only source receipts missing/forged: " + tail[-3200:])
    if tail.count("R467_SPRINT_NATIVE_DISABLED_OWNER_PASS tick=1")!=3 or (
        tail.count("selection=0 active=0 gameplayWrites=0")!=3):
        raise AssertionError("R467 actual native Sprint manager source path not verified: " +
                             tail[-3200:])
    if tail.count("R468_ORIGINAL_GUI_SOURCE_OWNER_PASS tick=1")!=3 or (
        tail.count("guiState=-1 verified=0 nativeClickDelivery=0 gameplayWrites=0")!=3):
        raise AssertionError("R468 fixture must remain UNKNOWN GUI, never claim original input: " +
                             tail[-3200:])
    for marker in ("OBSERVATION_RELEASE_PASS", "NATIVE_SESSION_OPEN_PASS", "NATIVE_SESSION_CLOSE_PASS", "OBSERVATION_MAPPING_ADMITTED", "NATIVE_OBSERVATION_PASS world=1 player=1 target=1", "NATIVE_CXX_PREFLIGHT_PASS", "NATIVE_GAME_THREAD_CXX_PASS", "GAME_THREAD_TICK_ENTRY_PASS", "GAME_THREAD_TICK_20_PASS ticks=20", "DIAGNOSTIC_TICK_LIMIT=120",
                   "GAME_THREAD_TICK_120_PASS ticks=120",
                   "CLASS_BYTECODE_RESTORE_PASS", "GAME_THREAD_HOOK_CLEANUP_PASS"):
        if marker not in tail:
            raise AssertionError("Missing tick hook or restoration marker " + marker +
                                 ": " + tail[-1600:])
    if tail.count("CLASS_BYTECODE_RESTORE_PASS") != 3 or tail.count("GAME_THREAD_HOOK_CLEANUP_PASS") != 3:
        raise AssertionError("Bounded and stop-driven sessions must restore exact class bytes three times")
    if tail.count("CONTINUOUS_STOP_ON_CLIENT_THREAD_PASS") != 1:
        raise AssertionError(
            "Native loader acknowledged Win32 event but the client-thread owner "
            "did not complete the stop: " + tail[-2800:])
    if "GAME_THREAD_TICK_36000_PASS" in tail or "GAME_THREAD_HOOK_ABORT" in tail:
        raise AssertionError("Stop-driven session reached cap or aborted unexpectedly")
    # R60: inspect only frame counts. Never trust a world/target marker from a
    # rejected native frame, or treat a mock ray hit as attack eligibility.
    import re
    summaries = re.findall(
        r"NATIVE_OBSERVATION_SUMMARY accepted=(\d+) worldPlayer=(\d+) "
        r"rayEntity=(\d+) generations=(\d+)", tail)
    if len(summaries) != 3 or summaries[:2] != [
        ("20", "20", "20", "0"), ("120", "120", "120", "0")
    ]:
        raise AssertionError("Expected two exact bounded plus one continuous summary: " +
                             repr(summaries))
    continuous_count = int(summaries[2][0])
    if (not 21 <= continuous_count < 36000 or
        summaries[2] != (str(continuous_count), str(continuous_count),
                         str(continuous_count), "0")):
        raise AssertionError("Continuous accepted-frame summary inconsistent: " +
                             repr(summaries[2]))
    if tail.count("NATIVE_WORLD_PLAYER_OBSERVED tick=1") != 3 or (
        tail.count("NATIVE_RAY_ENTITY_OBSERVED tick=1") != 3):
        raise AssertionError("Per-attachment world and ray markers were not reset")
    print("R468_2_DISPOSABLE_JVM_STDOUT_DRAIN_PASS bytes=" +
          str(len(tail.encode("utf-8"))))
    print("PASS: 20, 120, and stop-driven continuous native observation; restored bytecode x3")

    print("PASS: standalone Windows loader -> Java 8 Attach API -> native JVMTI agent")
finally:
    if target.poll() is None:
        target.terminate()
    try:
        target.wait(timeout=5)
    except subprocess.TimeoutExpired:
        target.kill()
        target.wait(timeout=3)
