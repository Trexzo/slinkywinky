# R546–R553: one three-native-module integration batch

This is **one optional GitHub batch**, not individual updates for a user to
install one by one. It extends an existing, source-matched runtime path.

- **R546**: second consent, Javaagent flag, exact R539 TEMP-only profile.
- **R547**: Java 8 source-session fence with replay, epoch, world/player,
  native decision and pre-consumption phase checks.
- **R548**: reuse existing R214 original `EntityPlayerSP.onLivingUpdate`
  ASM slowdown callback. No new input synthesis; native No Slow policy
  shares the real C++ Sprint/No Jump Delay owner.
- **R549**: actual vanilla GuiScreen No Slow ON/OFF callback and JNI ACK,
  separate from preview-only switches.
- **R550**: extend existing SHA-checked, isolated Forge launcher to select
  the new three-module profile while retaining its R539 two-module mode.
- **R551**: run profile/lease negative controls in Windows CTest.
- **R552**: document original-source and world-lifecycle limitations.
- **R553**: do not infer original 66-module parity from JNI/synthetic tests.

All three modules begin disabled in the triple mode. F8 opens the No Slow
GUI, F9 No Hit Delay, F10 No Jump Delay. The user must separately switch
each ON through the original screen and verify eventual OFF/retirement.

A user-controlled local launch requires **both**
`SLINKYWINKY_R539_UNIFIED_NATIVE_ACTIONS=1` and
`SLINKYWINKY_R546_THREE_NATIVE_ACTIONS=1`, plus
`-R546TripleNativeModuleTrial` and
`-R546ExpectedJarSha256`. Launcher preflight remains disabled by default.
The reobfuscated JAR must be a reviewed build with a matching digest.
A new TEMP child named `slinkywinky-r539-independent-forge-<unique>`
is required, never a user's normal Minecraft profile.

**CI alone cannot prove** original physical input, correct in-game movement,
world transitions, live mouse actions, original injection or 66-module parity.
No game launch is performed on behalf of the user. PR #5 stays draft.

## R553.1 native control-key ownership

R539 originally registered F9 for both the read-only ForgePreview and
No Hit Delay. In the two- and three-module isolated native profiles,
the optional preview key moves to F12. The real native GUI controls
remain F8 (No Slow, three-module only), F9 (No Hit Delay) and
F10 (No Jump Delay). Normal read-only preview retains F9.
