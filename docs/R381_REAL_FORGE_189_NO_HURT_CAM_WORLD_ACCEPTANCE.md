# R381 — real Minecraft 1.8.9 No Hurt Cam field acceptance

**Verified:** R381.1 at GitHub Actions commit
`4e3f827c2d36685fb7c8cfca5162a7a57d391f44`.

**Actual successful run:**
https://github.com/Trexzo/slinkywinky/actions/runs/46335106829

This is **actual client-world execution** in ForgeGradle 2.1 / Minecraft
1.8.9 on a software-rendered Linux Xvfb display, not a synthetic
mock, source-only compilation or forged acceptance receipt.

## Reproduced actual-game receipts

The GitHub job ran the first-party `experimental/forge189` Java 8
mod in an isolated temporary game directory. The source-enforced
trial used dummy offline user `R379Offline`, a local integrated
singleplayer flat creative world, and exactly six admitted
render START / END phase pairs.

Relevant actual runtime log lines:

```text
[01:31:40] R379_NO_HURT_CAM_TEMP_GATE_PASS
[01:31:44] R379_LOCAL_WORLD_REQUESTED
[01:31:47] R380_REAL_FORGE_RENDER_START_FIELD_APPLIED
[01:31:48] R380_REAL_FORGE_RENDER_FIELD_RESTORE_PASS starts=6 verifiedEnds=6 restoredValue=0 modulePacketWrites=0
[01:31:48] R381_DEV_CLIENT_CLEAN_EXIT_AFTER_FIELD_RESTORE_PASS
BUILD SUCCESSFUL
R381_REAL_FORGE_189_RENDER_FIELD_ACCEPTANCE_PASS
R381_RENDER_FRAMES=6
R381_SCOPE=FORGEGRADLE_DEV_GAME_NOT_STANDALONE_INJECTOR
```

All six END callbacks read back the actual `EntityPlayerSP.maxHurtTime`
after vanilla `EntityRenderer.updateCameraAndRender`, confirming
the sentinel `Integer.MAX_VALUE` remained on the player through
the render phase. After final END the actual player field was
restored to its original **0**, and the local client exited cleanly.

The job requires unique source-attributed receipts, in correct order,
and treats a partial frame count or game crash as failure.

## Engineering blockers found and fixed

The **first** R381 actual-game attempt
https://github.com/Trexzo/slinkywinky/actions/runs/46334872007
failed at LWJGL 2.9.4 `LinuxDisplay.getAvailableDisplayModes`,
`ArrayIndexOutOfBoundsException: 0`, before a render context existed.
The runner had installed `libxrandr2` but omitted the legacy
`xrandr` executable, used to enumerate display modes.

R381.1 installed `x11-xserver-utils` (which provides `xrandr`)
and verified an attached virtual screen before starting Forge.
The second CI run passed the exact game/field lifecycle gates.

ForgeGradle 2.1 also requested legacy resources over an old
`http://resources.download.minecraft.net` endpoint that returned
HTTP 400 for some optional asset downloads. This did not prevent
the verified successful real-world client run. It remains a
toolchain maintenance issue and is not mistaken for original game
code behavior.

## Strict conclusions

**Verified:**
- A real Minecraft 1.8.9 ForgeGradle client rendered six
  successive frames with the source-shaped No Hurt Cam sentinel.
- The sentinel survived each real vanilla render callback.
- The actual old player field was restored after the bounded trial.
- Singleplayer dummy-client isolation and controlled shutdown worked.

**Not verified:**
- Original commercial/native Slinky pre-render hook identity/ordering.
- Standalone injected native/JNI module lifecycle and PR #1 ClickGUI.
- Side-by-side visible hurt-camera animation comparison under
  actual damage (this test verified field state, not screenshots).
- Multiplayer behavior or compatibility.
- Original settings and all other registered modules' completion.

This is strong **actual-game field lifecycle evidence** for
No Hurt Cam, not a claim that the full Slinky ghost client
or even its production No Hurt Cam module is 1:1 complete.
