"""R1271 explicit native owner: cross-language source-contract guards.

No PID lookup, JVM attach, original game action or private binary.
The separate Java8 fixture executes the actual production AttachMain.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
P={
    "loader":"src/windows_loader.cpp",
    "attach":"loader/java/dev/slinkywinky/attach/AttachMain.java",
    "agent":"loader/java/dev/slinkywinky/instrument/InstrumentationProbe.java",
    "trial":"loader/java/dev/slinkywinky/instrument/OriginalVanillaNoJumpDelay189Trial.java",
    "script":"tools/control_original_no_jump_delay.ps1",
    "smoke":"tests/java/dev/slinkywinky/attach/R1271NativeControllerAttachPolicySmoke.java",
    "cmake":"CMakeLists.txt",
}
REQUIRED={
    "loader":("--original-module-hotkeys-native=36000",
              "original_hotkey_controller || original_native_controller",
              "(original_native_controller || hook_option"),
    "attach":("ORIGINAL_NATIVE_OPTION", "originalNativeR1271",
              "requireOriginalNativeControllerConsent(",
              "originalNativeControllerAgentOption(dll)",
              "options=nativeAgentOptions;",
              "targetJvmNativeConsent=REQUIRED_BEFORE_GAME_LAUNCH",
              "requireOriginalMouseTarget(target.displayName()"),
    "agent":("minecraft-original-module-hotkeys-native-r1271|",
             "SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE",
             "OriginalVanillaNoJumpDelay189Trial.start("),
    "trial":("if(nativeOwnerMode)", "r1270OriginalOwnerOpen()",
             "r1270OriginalOwnerTick(", "r1270OriginalOwnerClose(",
             "ack[0]!=(long)ticks+1L"),
    "script":("-NativeOwner requires -HotkeyController.",
               "--original-module-hotkeys-native=36000",
               "BEFORE Minecraft starts."),
    "smoke":("R1271_NATIVE_ORIGINAL_ATTACH_POLICY_JAVA8_PASS",
              "attachCalls=0 sourceActions=0",
              "originalNativeControllerAgentOption(agent)"),
    "cmake":("r1271_java8_native_controller_attach_policy",
              "R1271NativeControllerAttachPolicySmoke.java"),
}
def audit(source):
    errors=[key+" missing "+part
            for key,terms in REQUIRED.items()
            for part in terms if part not in source[key]]
    a=source["attach"]
    # A deliberately removed invariant MUST be reported as a failure,
    # never as a ValueError that interrupts the negative test itself.
    # Inspect the actual call (not the earlier method declaration).
    attach_at=a.find("VirtualMachine.attach(target)")
    gates={
        "native consent must precede JVM attach":
            a.find("requireOriginalNativeControllerConsent(\n"
                   "                    requestedOption"),
        "native DLL must be checked before attach":
            a.find("originalNativeControllerAgentOption(dll)"),
        "source-owned agent mode must reach loadAgent":
            a.find("options=nativeAgentOptions;"),
    }
    for error,position in gates.items():
        if position<0 or attach_at<0 or (
                error!="source-owned agent mode must reach loadAgent" and
                position>=attach_at):
            errors.append(error)
    if 'System.getenv("SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE")' not in a:
        errors.append("launcher native approval lost")
    if ('SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE' not in source["agent"] or
            'System.getenv(' not in source["agent"]):
        errors.append("target JVM native approval lost")
    return errors

class R1271NativeRoute(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.src={k:(ROOT/path).read_text(encoding="utf-8")
                 for k,path in P.items()}
    def test_exact_route_and_all_authority_boundaries(self):
        self.assertEqual(audit(self.src),[])
    def test_required_native_agent_gate_cannot_disappear(self):
        for key,needle in (
            ("attach","originalNativeControllerAgentOption(dll)"),
            ("attach","requireOriginalNativeControllerConsent("),
            ("agent","SLINKYWINKY_ORIGINAL_CONTROLLER_NATIVE"),
            ("script","BEFORE Minecraft starts."),
            ("smoke","R1271_NATIVE_ORIGINAL_ATTACH_POLICY_JAVA8_PASS"),
        ):
            changed=dict(self.src)
            changed[key]=changed[key].replace(needle,"R1271_DELETED")
            self.assertNotEqual(audit(changed),[],(key,needle))

if __name__=="__main__":
    unittest.main()
