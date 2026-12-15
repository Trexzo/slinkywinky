#!/usr/bin/env python3
"""R596: source-to-Forge sampler contract, not original native parity.

This checks that local-world observations come from the genuine Forge
source, bounded Java8 lifetime and zero gameplay writes. No game launch.
"""
import json
from pathlib import Path

FILES={
    "forge":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
    "observer":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR586WorldSourceObserver.java",
    "lease":"java/dev/slinkywinky/R586WorldSourceTimeline.java",
    "tests":"tests/java/dev/slinkywinky/R586WorldSourceTimelineSmoke.java",
    "cmake":"CMakeLists.txt",
}
REQUIRED={
    "forge":(
        "Boolean.getBoolean(\"slinkywinky.r546ThreeNativeModuleTrial\")",
        "new ForgeR586WorldSourceObserver(Minecraft.getMinecraft())",
    ),
    "observer":(
        "R546ThreeNativeProfile.current(",
        "FMLCommonHandler.instance().bus().register(this)",
        "TickEvent.PlayerTickEvent",
        "event.phase!=TickEvent.Phase.END",
        "event.player!=mc.thePlayer",
        "mc.isCallingFromMinecraftThread()",
        "mc.theWorld.isRemote",
        "mc.isSingleplayer()",
        "current.movementInput.moveForward",
        "current.movementInput.moveStrafe",
        "current.onGround",
        "current.isUsingItem()",
        "current.getHeldItem()",
        "current.getHealth()",
        "mc.objectMouseOver",
        "current.getPositionEyes(1.0F)",
        "new ForgeModuleActionPort(mc)",
        ".readJumpTicks()",
        "getActivePotionEffect(",
        "Potion.blindness",
        "current.timeInPortal",
        "current.prevTimeInPortal",
        "new R586WorldSourceTimeline.Frame(",
        "timeline.accept(frame)",
        "timeline.closed()",
        "FMLCommonHandler.instance().bus().unregister(this)",
        "gameplayWrites=0",
        "originalNativeModuleParity=UNVERIFIED",
    ),
    "lease":(
        "public static final int CAPACITY=128;",
        "private final Thread owner=Thread.currentThread()",
        "frame.tick<=lastTick",
        "frame.generation!=epoch",
        "frame.world!=world",
        "frame.player!=player",
        "frame.input!=input",
        "frame.clientThread",
        "frame.singleplayer",
        "frame.gameScreenClosed",
        "range(frame.forward,-1f,1f)",
        "range(frame.strafe,-1f,1f)",
        "!finite(frame.targetDistance)",
        "frame.targetKind<NO_TARGET",
        "frame.targetKind>ENTITY_TARGET",
        "if(frames==CAPACITY)close()",
    ),
    "cmake":(
        "add_test(NAME r586_java8_bounded_world_module_source_timeline",
        "R586WorldSourceTimelineSmoke.java",
    ),
}
BAD=(
    ".writeJumpTicks(", ".writeForward(", ".writeStrafe(",
    ".writeMaxHurtTime(", ".setSprinting(", ".setVelocity(",
    ".setHealth(", ".setItemInUse(", ".sendPacket(",
    "KeyBinding.setKeyBindState(", "Mouse.next(", "Minecraft.clickMouse(",
    "NetworkManager.sendPacket(", "runCommand(",
    "originalNativeModuleParity=VERIFIED",
)
def load(root):
    root=Path(root)
    return {key:(root/name).read_text(encoding="utf-8")
            for key,name in FILES.items()}

def audit(contents):
    errors=[]
    for name,pieces in REQUIRED.items():
        source=contents.get(name,"")
        for piece in pieces:
            if piece not in source:
                errors.append(name+" missing source contract "+piece)
    obs=contents.get("observer","")
    for value in BAD:
        if value in obs:
            errors.append("read-only observer contains prohibited action: "+value)
    for symbol in (
        "new ForgeR586WorldSourceObserver(Minecraft.getMinecraft())",
        "new R586WorldSourceTimeline.Frame(",
        "timeline.accept(frame)",
        "FMLCommonHandler.instance().bus().unregister(this)",
    ):
        source=contents.get("forge","") if symbol.startswith("new ForgeR586World") else obs
        if source.count(symbol)!=1:
            errors.append("missing or duplicate source entry: "+symbol)
    cmake=contents.get("cmake","")
    if cmake.count("add_test(NAME r586_java8_bounded_world_module_source_timeline")!=1:
        errors.append("missing or duplicated source CTest registration")
    return {
        "schema":1,"status":"PASS" if not errors else "FAIL",
        "checks":"R596_READ_ONLY_FORGE_WORLD_INPUT_SOURCE_CONTRACT",
        "errors":errors,
        "gameplay_module_actions_added":False,
        "original_game_client_attested":False,
        "physical_input_proven":False,
        "all_66_modules_reconstructed":False,
    }

if __name__=="__main__":
    result=audit(load(Path(__file__).resolve().parents[1]))
    print(json.dumps(result,sort_keys=True,indent=2))
    raise SystemExit(0 if result["status"]=="PASS" else 2)
