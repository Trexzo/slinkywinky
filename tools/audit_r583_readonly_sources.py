#!/usr/bin/env python3
"""R583: exact opt-in source observation contract, no gameplay write proof."""
from pathlib import Path
import json

FILES={
    "forge":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
    "shadow":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR581TwoSourceReadOnlyTrial.java",
    "lease":"java/dev/slinkywinky/R581TwoSourceReadOnlyLease.java",
    "cmake":"CMakeLists.txt",
}
REQUIRED={
    "forge":(
        "Boolean.getBoolean(\"slinkywinky.r546ThreeNativeModuleTrial\")",
        "new ForgeR581TwoSourceReadOnlyTrial(Minecraft.getMinecraft())",
    ),
    "shadow":(
        "R546ThreeNativeProfile.current(",
        "FMLCommonHandler.instance().bus().register(this)",
        "void onRenderTick(", "TickEvent.Phase.START",
        "TickEvent.Phase.END", "ForgeNoHurtCamFieldPort.currentOrNull",
        "port.readMaxHurtTime()", "lease.renderStart(", "lease.renderEnd(",
        "void onPlayerTick(", "getActivePotionEffect(Potion.blindness)",
        "blind.getDuration()", "current.timeInPortal",
        "current.prevTimeInPortal", "lease.observedPlayer(",
        "source=FML_PlayerTick_END originalEvent18=UNVERIFIED",
        "lease.renderPairs()==0",
        "source=FML_RenderTick_START_END originalHook=UNVERIFIED",
        "R581_TWO_SOURCE_OBSERVATION_ABORT", "lease.retire()",
    ),
    "lease":(
        "private final Thread owner=Thread.currentThread()",
        "worldGeneration", # optional below: do not require this identifier
    ),
    "cmake":(
        "add_test(NAME r581_java8_renderer_player_source_fence_readonly",
        "R581TwoSourceReadOnlyLeaseSmoke.java",
    ),
}
def load(root):
    root=Path(root)
    return {key:(root/path).read_text(encoding="utf-8")
            for key,path in FILES.items()}

def audit(files):
    problems=[]
    for name,pieces in REQUIRED.items():
        data=files.get(name,"")
        for piece in pieces:
            if piece=="worldGeneration":continue
            if piece not in data:
                problems.append(name+" missing source contract "+piece)
    gui=files.get("shadow","")
    for forbidden in (
        "writeMaxHurtTime(", "setBlindnessDuration(",
        "setTimeInPortal(", "setPrevTimeInPortal(",
        "nativeOwner.setModuleEnabled(",
        "originalEvent18=VERIFIED", "originalHook=VERIFIED",
        "sendPacket(", "Mouse.next(", "KeyBinding.setKeyBindState("
    ):
        if forbidden in gui:
            problems.append("read-only trial attempted write or false attestation: "+forbidden)
    # The two original player damage timer reads must remain distinct:
    # RenderTick.START and RenderTick.END each capture one live value.
    # A missing read must not be hidden by the other identical call.
    if gui.count("port.readMaxHurtTime()")!=2:
        problems.append("exact original damage timer reads on both render phases required")
    for marker in (
        "lease.renderStart(", "lease.renderEnd(",
        "lease.observedPlayer(",
        "new ForgeR581TwoSourceReadOnlyTrial(Minecraft.getMinecraft())",
    ):
        source=files.get("forge","") if marker.startswith("new ") else gui
        if source.count(marker)!=1:
            problems.append("duplicated or missing source transition: "+marker)
    lease=files.get("lease","")
    for marker in (
        "frame<=lastRender", "tick<=lastPlayerTick",
        "betweenPhases", "generation==epoch",
        "Float.isNaN(portalTime)", "Float.isNaN(prevPortalTime)"
    ):
        if marker not in lease:
            problems.append("missing Java8 source lifecycle guard: "+marker)
    return {
        "schema":1,"status":"PASS" if not problems else "FAIL",
        "checks":"R583_FORGE_RENDER_AND_PLAYER_EFFECT_READ_ONLY_SOURCE_CONTRACT",
        "errors":problems,
        "original_hurt_cam_hook_attested":False,
        "original_event18_attested":False,
        "in_game_field_actions_added":False,
        "all_66_modules_reconstructed":False,
    }

if __name__=="__main__":
    result=audit(load(Path(__file__).resolve().parents[1]))
    print(json.dumps(result,sort_keys=True,indent=2))
    raise SystemExit(0 if result["status"]=="PASS" else 2)
