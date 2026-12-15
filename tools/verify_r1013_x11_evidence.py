#!/usr/bin/env python3
"""R1013: verify real Forge 1.8.9 F6/X11/renderer evidence as one transaction.

This is strict log validation, *not* a substitute for running Minecraft,
not human-keyboard attestation, and not original SlinkyWinky renderer parity.
"""
import argparse
import re
from pathlib import Path

SENTINEL = 2147483647
REQUIRED = (
    "R990_REAL_FORGE_VANILLA_STREAM_F6_RELEASED",
    "R717_NO_HURT_CAM_REAL_FORGE_GUI_TEMP_GATE_PASS",
    "R738_REAL_FORGE_GUI_CI_LOCAL_WORLD_REQUESTED",
    "R738_REAL_FORGE_OS_INPUT_READY",
    "R738_REAL_FORGE_X11_F6_HOTKEY_OBSERVED",
    "R718_REAL_FORGE_GUI_OPENED noFieldWrites=1",
    "R718_REAL_FORGE_NO_HURT_CAM_GUI_CLICK_ACK",
    "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK",
    "R990_REAL_FORGE_VANILLA_STREAM_F6_RESTORED",
    "R724_REAL_FORGE_GUI_NO_HURT_CAM_EIGHT_FRAME_PASS",
    "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS",
)
FORBIDDEN = (
    "R723_REAL_FORGE_GUI_NO_HURT_CAM_FAIL",
    "R738_REAL_FORGE_X11_GUI_CI_ABORT",
    "R799_REAL_FORGE_RENDER_FAILURE_DETAIL",
    "R733_REAL_FORGE_GUI_CI_SIMULATED_CLICK_SUBMITTED",
    "GuiStreamUnavailable",
    "originalRenderer=VERIFIED",
    "physicalClickVerified=1",
)
START = re.compile(r"^R799_REAL_FORGE_RENDER_START_SENTINEL frame=(\d+) observedBefore=(\d+) after=(\d+) originalRenderer=UNVERIFIED$")
END = re.compile(r"^R799_REAL_FORGE_RENDER_END_CONFIRMED frame=(\d+) originalRenderer=UNVERIFIED$")


# R1015: Minecraft 1.8.9 logs System.out under a strict client-thread
# class/method prefix. Bare markers are not trusted game evidence.
FORGE_SOURCE = re.compile(
    r"^\[\d{2}:\d{2}:\d{2}\] \[Client thread/INFO\]: "
    r"\[dev\.slinkywinky\.forge\."
    r"(ForgeR717NoHurtCamGuiTrial|ForgeR717NoHurtCamGuiScreen)"
    r":([A-Za-z0-9<>]+):([1-9]\d*)\]: "
    r"(R\d{3}_[A-Z0-9_]+(?: .*)?)$"
)
SOURCE_METHODS = {
    REQUIRED[0]: ("ForgeR717NoHurtCamGuiTrial", "<init>"),
    REQUIRED[1]: ("ForgeR717NoHurtCamGuiTrial", "<init>"),
    REQUIRED[2]: ("ForgeR717NoHurtCamGuiTrial", "onClientTick"),
    REQUIRED[3]: ("ForgeR717NoHurtCamGuiTrial", "onClientTick"),
    REQUIRED[4]: ("ForgeR717NoHurtCamGuiTrial", "onClientTick"),
    REQUIRED[5]: ("ForgeR717NoHurtCamGuiTrial", "onClientTick"),
    REQUIRED[6]: ("ForgeR717NoHurtCamGuiTrial", "armFromRealGui"),
    REQUIRED[7]: ("ForgeR717NoHurtCamGuiScreen", "actionPerformed"),
    REQUIRED[8]: ("ForgeR717NoHurtCamGuiTrial", "restoreR990VanillaStreamF6"),
    REQUIRED[9]: ("ForgeR717NoHurtCamGuiTrial", "onRenderTick"),
    REQUIRED[10]: ("ForgeR717NoHurtCamGuiTrial", "onRenderTick"),
    "R799_REAL_FORGE_RENDER_START_SENTINEL": ("ForgeR717NoHurtCamGuiTrial", "onRenderTick"),
    "R799_REAL_FORGE_RENDER_END_CONFIRMED": ("ForgeR717NoHurtCamGuiTrial", "onRenderTick"),
}
MONITORED = tuple(SOURCE_METHODS)


def _parse_game_lines(log):
    """Extract only trusted Forge client-thread receipts; preserve source order."""
    rows = []
    for line in log.splitlines():
        # Gradle diagnostics and ordinary game logs are not proof.
        relevant = next((token for token in MONITORED if token in line), None)
        if relevant is None:
            rows.append("")
            continue
        match = FORGE_SOURCE.fullmatch(line)
        if match is None:
            raise ValueError("untrusted or malformed Minecraft receipt prefix: " + relevant)
        clazz, method, _, receipt = match.groups()
        if not receipt.startswith(relevant):
            raise ValueError("receipt source token disagrees with game output: " + relevant)
        if (clazz, method) != SOURCE_METHODS[relevant]:
            raise ValueError("receipt emitted by wrong Minecraft source callback: " + relevant)
        rows.append(receipt)
    return rows


def verify(log):
    """Return verified source receipt summary or raise ValueError on ANY drift."""
    for forbidden in FORBIDDEN:
        if forbidden in log:
            raise ValueError("forbidden game evidence: " + forbidden)
    lines = _parse_game_lines(log)
    locations = {}
    for marker in REQUIRED:
        found = [(i, s) for i, s in enumerate(lines) if s.startswith(marker)]
        if len(found) != 1:
            raise ValueError("expected exactly one receipt: " + marker)
        locations[marker] = found[0]
    position = [locations[marker][0] for marker in REQUIRED]
    if position != sorted(position) or len(set(position)) != len(position):
        raise ValueError("F6 release, OS input, GUI, restoration and completion out of order")
    release = locations[REQUIRED[0]][1]
    restored = locations[REQUIRED[8]][1]
    hotkey = locations[REQUIRED[4]][1]
    callback = locations[REQUIRED[7]][1]
    done = locations[REQUIRED[9]][1]
    accepted = locations[REQUIRED[10]][1]
    if "originalF6=64 temporarilyDisabled=1" not in release or "settingsSaved=0" not in release:
        raise ValueError("stock F6 was not temporarily released without persistence")
    if "restoredF6=64 nativeModuleKeyUnchanged=1 settingsSaved=0" not in restored:
        raise ValueError("stock F6 was not restored with original key")
    if "source=LWJGL_Keyboard physicalKeyVerified=0" not in hotkey:
        raise ValueError("genuine OS/LWJGL F6 receipt absent")
    if "source=GuiScreen_actionPerformed physicalClickVerified=0" not in callback:
        raise ValueError("real Forge GUI button callback absent")
    if "frames=8 nativeRegistered=0" not in done or "originalRenderer=UNVERIFIED" not in done:
        raise ValueError("finite Forge field action or renderer provenance invalid")
    if not all(token in accepted for token in (
        "frames=8", "x11Keyboard=1", "x11Mouse=1", "physicalClickVerified=0", "originalRenderer=UNVERIFIED"
    )):
        raise ValueError("final receipt claims an unsupported input or renderer")
    starts = [(i, START.fullmatch(s)) for i, s in enumerate(lines) if s.startswith("R799_REAL_FORGE_RENDER_START_SENTINEL")]
    ends = [(i, END.fullmatch(s)) for i, s in enumerate(lines) if s.startswith("R799_REAL_FORGE_RENDER_END_CONFIRMED")]
    if len(starts) != 8 or len(ends) != 8 or any(m is None for _, m in starts + ends):
        raise ValueError("require exactly eight complete original Forge render phase receipts")
    original = None
    low = locations[REQUIRED[7]][0]
    high = locations[REQUIRED[8]][0]
    for frame, ((si, sm), (ei, em)) in enumerate(zip(starts, ends), start=1):
        if not (low < si < ei < high):
            raise ValueError("render frame outside genuine GUI and stream restoration")
        if int(sm.group(1)) != frame or int(em.group(1)) != frame:
            raise ValueError("missing, replayed or reordered render frame")
        before, after = int(sm.group(2)), int(sm.group(3))
        if after != SENTINEL:
            raise ValueError("MAX sentinel was never observed in actual game")
        if frame == 1:
            original = before
            if original >= SENTINEL:
                raise ValueError("initial game maxHurtTime already owned by another writer")
        elif before != SENTINEL:
            raise ValueError("sentinel ownership lost before later frame")
        low = ei
    end_value = re.search(r"\brestoredValue=(\d+)\b", done)
    original_value = re.search(r"\boriginalMax=(\d+)\b", accepted)
    restored_value = re.search(r"\brestoredMax=(\d+)\b", accepted)
    if not end_value or not original_value or not restored_value or not (
        int(end_value.group(1)) == original == int(original_value.group(1)) == int(restored_value.group(1))
    ):
        raise ValueError("restoration does not match the pre-render original game value")
    if original is None:
        raise ValueError("no original game field witness")
    return {"status": "PASS", "frames": 8, "original_max_hurt_time": original,
            "stream_f6_restored": True, "automated_os_input": True,
            "physical_human_input_verified": False,
            "original_commercial_renderer_verified": False,
            "all_66_reconstructed": False}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("game_log", type=Path)
    args = parser.parse_args()
    try:
        result = verify(args.game_log.read_text(encoding="utf-8", errors="replace"))
    except (ValueError, OSError) as exc:
        parser.exit(2, "R1013_REAL_CLIENT_EVIDENCE_FAIL " + str(exc) + "\n")
    print("R1013_REAL_CLIENT_EVIDENCE_CHECK_PASS frames=8 originalMax=" +
          str(result["original_max_hurt_time"]) +
          " stockF6Restored=1 automatedOsInput=1 physicalClickVerified=0 " +
          "originalRenderer=UNVERIFIED")


if __name__ == "__main__":
    main()
