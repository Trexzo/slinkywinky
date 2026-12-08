#!/usr/bin/env python3
"""R626: real Forge-to-native Sprint proposal shape, never gameplay parity."""
import json
from pathlib import Path

FILES={
    "forge":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
    "source":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR623RealSprintNativeReadOnlyTrial.java",
    "lease":"java/dev/slinkywinky/R620NativeSprintSourceLease.java",
    "cmake":"CMakeLists.txt",
}
REQUIRED={
    "forge":("new ForgeR623RealSprintNativeReadOnlyTrial(Minecraft.getMinecraft())",),
    "source":(
        "R546ThreeNativeProfile.current(",
        "new SprintObservationProbe()",
        "nativeProbe.setModuleEnabled(name,false)",
        "nativeProbe.setModuleEnabled(",
        "SprintObservationProbe.MODULE_NAME,true",
        "TickEvent.PlayerTickEvent",
        "event.player!=mc.thePlayer",
        "mc.isCallingFromMinecraftThread()",
        "mc.theWorld.isRemote",
        "mc.isSingleplayer()",
        "current.movementInput.moveForward",
        "current.movementInput.moveStrafe",
        "current.getPositionEyes(1.0F)",
        "current.isUsingItem()",
        "mc.gameSettings.keyBindSprint.isKeyDown()",
        "nativeProbe.observeModules(",
        "nativeProbe.moduleState(SprintObservationProbe.MODULE_NAME)",
        "state.requestedEnabled,state.activeInWorld",
        "d.sprint.proposedKeyPressed",
        "d.hasJumpTicks || d.noSlowEvaluated",
        "lease.closed()",
        "nativeProbe.close()",
        "originalSprintParity=UNVERIFIED",
        "gameAction=0",
    ),
    "lease":(
        "Thread owner=Thread.currentThread()",
        "nativeGeneration!=generation",
        "actualWorld!=world",
        "actualPlayer!=player",
        "actualInput!=input",
        "!nativeRequested || !nativeActive",
        "!sourceAdmitted || !nativeWorldReady",
        "accepted==CAPACITY",
        "proposalsDiffer=",
    ),
    "cmake":(
        "add_test(NAME r620_java8_native_sprint_source_identity_lease",
        "add_test(NAME r622_java8_real_cpp_sprint_readonly_jni_policy",
    ),
}
BAD=(
    ".setSprinting(", "KeyBinding.setKeyBindState(",
    ".setKeyBindState(", ".writeForward(", ".writeStrafe(",
    ".writeJumpTicks(", ".writeMaxHurtTime(",
    ".setMotion(", ".sendPacket(", "Minecraft.clickMouse(",
    "originalSprintParity=VERIFIED",
)
def load(root):
    root=Path(root)
    return {key:(root/name).read_text(encoding="utf-8")
            for key,name in FILES.items()}

def audit(contents):
    errors=[]
    for name,pieces in REQUIRED.items():
        value=contents.get(name,"")
        for piece in pieces:
            if piece not in value:
                errors.append(name+" missing original source boundary "+piece)
    source=contents.get("source","")
    for bad in BAD:
        if bad in source:
            errors.append("read-only native source gained game action: "+bad)
    if source.count("nativeProbe.observeModules(")!=1:
        errors.append("JNI Sprint source must have one original-game owner")
    if source.count("FMLCommonHandler.instance().bus().unregister(this)")!=1:
        errors.append("bounded JNI source lacks retirement")
    for item in REQUIRED["cmake"]:
        if contents.get("cmake","").count(item)!=1:
            errors.append("missing/duplicated source JNI executable test "+item)
    return {
        "schema":1,"status":"PASS" if not errors else "FAIL",
        "checks":"R626_REAL_CPP_SPRINT_POLICY_ON_AUTHENTIC_FORGE_READ_ONLY_SOURCE",
        "errors":errors,
        "original_game_client_attested":False,
        "physical_key_attested":False,
        "sprint_gameplay_enabled":False,
        "all_66_modules_reconstructed":False,
    }

if __name__=="__main__":
    result=audit(load(Path(__file__).resolve().parents[1]))
    print(json.dumps(result,sort_keys=True,indent=2))
    raise SystemExit(0 if result["status"]=="PASS" else 2)
