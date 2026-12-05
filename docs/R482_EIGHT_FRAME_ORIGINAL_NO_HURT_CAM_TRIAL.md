# R482 — bounded eight-frame original-client No Hurt Cam action trial

The previously verified R478 original Minecraft 1.8.9 No Hurt Cam
runtime path now offers a **separate, operator-only, eight-frame**
action trial. This is a material extension from a single transient
render frame, not a persistent module or a ClickGUI toggle.

## Exact source and permissions

Only a source-pinned original `ave.av→bfk.a(FJ)V` runtime callback
can hold the field. The independent R73 Mojang original class/JAR
preflight, R75 original render callbacks and R476/R477 eight-pair
read-only source/field canary remain required.

The executable option `--no-hurt-cam-render-action=8` additionally
requires **five opt-in environment flags**:

- `SLINKYWINKY_NO_HURT_CAM_EIGHT_FRAME=1`
- `SLINKYWINKY_NO_HURT_CAM_ACTION_TRIAL=1`
- `SLINKYWINKY_NO_HURT_CAM_CANARY=1`
- `SLINKYWINKY_RENDER_PREFLIGHT=1`
- `SLINKYWINKY_RENDER_CALLBACK=1`

The supervised Windows acceptance runner exposes `--mode eight-frame`.
It defaults to PLAN ONLY; `--execute` remains an explicit operator
decision. The four flags for R478's existing 1-frame mode and its
receipt remain untouched.

Only the first authentic renderer entry binds `OriginalNoHurtCam189Port`
and `OriginalGuiScreenProbe` and creates a single
`OriginalNoHurtCam189RenderTransaction(...,8)`.
Every subsequent frame must use the SAME render thread, classloader,
world/player source and GUI-closed state, with a matching paired
MAX-sentinel observation and no frame gaps or repeats.
The original render-body call executes with the sentinel on each
of the eight frames. At the end of frame eight the renderer owner
restores the saved original field, retires the action lease, checks
the exact eight entry/exit counts and confirms the old player's
baseline before any source-bytecode restoration is accepted.

An explicit owner STOP, world transition, GuiScreen opening,
foreign field mutation or renderer exception permanently denies
success. When the old field is still held, the owner STOP is
requested BEFORE any further pre-render writes. R480's
event-driven old-player restoration acknowledgment remains
mandatory; a cleanup timeout must keep the original hook admission
locked rather than invent a successful detach.

## Executable evidence

The new Java 8 CTest
`r482_java8_original_eight_frame_field_action` executes the same
source-weaved `bfk.a(FJ)V` bytecode on generated original-name
classes, testing actual MAX value in each of eight original bodies,
exact restoration after the final frame, a ninth frame without
actions, off-thread STOP after three frames, a real GUI opening
mid-callback, and world replacement while a lease is held.

The original-game acceptance checker requires these fresh,
strictly ordered target-JVM lines, and the original source restoration
and gate release must be proven independently:

```
R478_ORIGINAL_RENDERER_RESTORE_PASS
R482_ORIGINAL_NO_HURT_CAM_EIGHT_FRAME_ACTION_PASS entered=8 paired=8 restored=exact source=ave.h:bew.pr.av
R81_ORIGINAL_RENDER_ADMISSION_RELEASED_PASS
```

The acceptance test refuses fake, duplicated, reordered, wrong
field-source, partial seven-frame, wrong mode/PID, and negative
restore receipts. Synthetic Java 8 tests remain strictly distinct
from actual original-game evidence.

## What this does NOT establish

No original Minecraft GUI click or keyboard input has been granted
ownership; no native SlinkyWinky module-selection receipt is
connected to the original gameplay adapter. This is a finite
operator-controlled action trial only. It does NOT reconstruct a
persistent No Hurt Cam module, the full standalone injector, or
the other preview-only original Slinky modules. An exact-head
Windows CI PASS and separately supervised live-original-game
acceptance are required before claiming R482 functions in the
original commercial client.
