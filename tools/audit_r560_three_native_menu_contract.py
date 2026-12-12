#!/usr/bin/env python3
"""R560: conservative source contract for the genuine Forge GuiScreen.

This is a static consistency check only. No Minecraft launch, native
library load, account, packet or JNI action is performed.
"""
from pathlib import Path
import json

FILES={
    "gui":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR556CombinedNativeMenu.java",
    "jump":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR533NaturalJumpTrial.java",
    "hit":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR537NoHitDelayTrial.java",
    "lease":"java/dev/slinkywinky/R556ThreeNativeMenuLease.java",
    "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
    "launcher":"tools/run_r207_independent_forge_loader.ps1",
    "cmake":"CMakeLists.txt",
}
REQUIRE={
    "gui":(
        "extends GuiScreen","void actionPerformed(GuiButton clicked)",
        "void drawScreen(int mouseX,int mouseY,float partialTicks)",
        "R556ThreeNativeMenuLease","R534JumpGuiRequestGate",
        "R538NoHitGuiRequestGate","lease.admit(",
        "lease.admitDormantRows(", "r569DormantNativeMenuState(",
        "native OFF (not wired)", "event18 unverified",
        "movementOwner.r556NativeMenuState(",
        "hitOwner.r556NativeMenuState(",
        "hitOwner.r556RequestFromMenu(",
        "movementOwner.r556RequestFromMenu(",
        "if(!jumpGate.isClosed())jumpGate.close();",
        "if(!slowGate.isClosed())slowGate.close();",
        "if(!hitGate.closed())hitGate.close();",
    ),
    "jump":(
        "Keyboard.KEY_F7","ForgeR556CombinedNativeMenu(",
        "ForgeR537NoHitDelayTrial.r556SharedOwner(",
        "nativeOwner.moduleState(module)","nativeOwner.setModuleEnabled(module",
        "r569DormantNativeMenuState(", "state.requestedEnabled || state.activeInWorld",
        "if(!gate.begin(", "if(!gate.acknowledge(",
        "R557_THREE_NATIVE_ROW_ACK", 
        "R549_REAL_MINECRAFT_GUISCREEN_NO_SLOW_NATIVE_ACK",
        "R534_REAL_MINECRAFT_GUISCREEN_JUMP_NATIVE_ACK",
    ),
    "hit":(
        "private static volatile ForgeR537NoHitDelayTrial r556Shared;",
        "R546ThreeNativeProfile.current(username,home)",
        "r556SharedOwner(","r556NativeMenuState(",
        "r556RequestFromMenu(", "nativeOwner.request(!before.requested)",
        "if(!gate.begin(", "if(!gate.acknowledge(",
        "R538_REAL_MINECRAFT_GUISCREEN_NO_HIT_NATIVE_ACK",
    ),
    "lease":(
        "Thread owner=Thread.currentThread()",
        "actualWorld!=world","actualPlayer!=player",
        "actualMovement!=movement","worldGeneration!=generation",
        "jumpNativeGeneration!=generation",
        "slowNativeGeneration!=generation",
        "(hitNativeGeneration!=0 && hitNativeGeneration!=generation)",
        "(slowActive && !slowRequested)","closed=true",
        "admitDormantRows(", "sprintRequested || sprintActive",
        "antiRequested || antiActive",
    ),
    "preview":(
        "Boolean.getBoolean(\"slinkywinky.r539UnifiedNativeProfile\")",
        "Keyboard.KEY_F12 : Keyboard.KEY_F9",
    ),
    "launcher":(
        "[switch]$R546TripleNativeModuleTrial",
        "SLINKYWINKY_R546_THREE_NATIVE_ACTIONS",
        "SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS",
        "R550 three native module trial must be the ONLY acceptance mode",
        "if(-not $Launch){exit 0}",
    ),
    "cmake":(
        # Require the actual test registration, not a second occurrence
        # of its name inside set_tests_properties.
        "add_test(NAME r556_java8_three_module_combined_gui_lease",
        "set_tests_properties(r556_java8_three_module_combined_gui_lease",
        "R556ThreeNativeMenuLeaseSmoke.java",
        "R569DormantNativeRowsSmoke.java",
        "add_test(NAME r569_java8_dormant_native_rows_refuse_activation",
    ),
}

def load(root):
    root=Path(root)
    return {key:(root/name).read_text(encoding="utf-8")
            for key,name in FILES.items()}

def audit(contents):
    problems=[]
    for name,expected in REQUIRE.items():
        data=contents.get(name,"")
        for piece in expected:
            if piece not in data:
                problems.append(name+" missing "+piece[:96])
    gui=contents.get("gui","")
    for number in (556,557,558):
        if gui.count("new GuiButton("+str(number)+",")!=1:
            problems.append("GUI button identity "+str(number)+" not unique")
    if gui.count("r556RequestFromMenu(this,")!=3:
        problems.append("exactly three separate native click callbacks required")
    # Read-only native policy rows cannot be silently removed or painted
    # without reading both independent OFF snapshots on each frame.
    if gui.count("r569DormantNativeMenuState(")!=2:
        problems.append("exactly two native OFF-only policy reads required")
    if gui.count("lease.admitDormantRows(")!=1:
        problems.append("one source-coherent dormant JNI fence required")
    if gui.count("void onGuiClosed()")!=1:
        problems.append("GUI retirement callback missing")
    # CMake must register one executable test, not just mention its name.
    cmake=contents.get("cmake","")
    for marker in (
        "add_test(NAME r556_java8_three_module_combined_gui_lease",
        "set_tests_properties(r556_java8_three_module_combined_gui_lease",
    ):
        if cmake.count(marker)!=1:
            problems.append("missing or duplicate CMake test declaration: "+marker)
    for forbidden in (
        "Mouse.next(", "KeyBinding.setKeyBindState(",
        "leftClickCounter=", "jumpTicks=",
        "setSprinting(", "NetworkManager.sendPacket("
    ):
        if forbidden in gui:
            problems.append("GUI must not perform gameplay writes: "+forbidden)
    for name in ("jump","hit"):
        text=contents.get(name,"")
        start=text.find("void r556RequestFromMenu(")
        if start<0:
            problems.append("missing "+name+" combined GUI request handler")
            continue
        stop=text.find("\n    }",start)
        body=text[start:stop] if stop>=start else ""
        sequence=["gate.begin(","nativeOwner.setModuleEnabled(",
                  "gate.acknowledge("] if name=="jump" else [
                  "gate.begin(","nativeOwner.request(","gate.acknowledge("]
        last=-1
        for part in sequence:
            position=body.find(part,last+1)
            if position<0:
                problems.append(name+" JNI action ordering not proved: "+part)
                break
            last=position
    return {
        "schema":1,
        "status":"PASS" if not problems else "FAIL",
        "checks":"R560_THREE_NATIVE_MINECRAFT_GUI_STATIC_CONTRACT",
        "errors":problems,
        "original_runtime_parity_verified":False,
        "physical_input_proven":False,
        "all_66_modules_reconstructed":False,
    }

if __name__=="__main__":
    result=audit(load(Path(__file__).resolve().parents[1]))
    print(json.dumps(result,indent=2,sort_keys=True))
    raise SystemExit(0 if result["status"]=="PASS" else 2)
