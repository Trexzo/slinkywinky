# R1241-R1242 original Minecraft 1.8.9 No Jump Delay action

The existing first-party Minecraft Java8 Attach chain can now start a
genuine original-client *candidate* action at original `ave.s()V` ticks.
It clears the inherited `pr.bn:I` (EntityLivingBase.jumpTicks) only
when the original value is in the vanilla range 1–10. All positive
writes receive zero readback. The original ave/game/GUI classloader,
JAR code source, world/player singleton, owner game thread, and
source bytes are independently checked. A changed world/player, open
GUI or wrong field type terminates the trial before another write.

The opt-in Windows option is `--original-no-jump-delay=36000`,
requiring `SLINKYWINKY_ORIGINAL_NO_JUMP_SOURCE=1` and
`SLINKYWINKY_ORIGINAL_NO_JUMP_ACTION=1`. A fresh F8 press after
release stops; there is no key synthesis, packet change or foreground
process selection. On termination, the original ave class must pass
the independent runtime source restoration check before the global
agent admission gate can release.

The isolated Java8 R1241 test invokes the **production ASM game tick
callback and production inherited field writer** on synthetic obfuscated
classes, including valid writes, GUI/world changes, hotkey STOP and
wrong-inherited-field type. These are executable smoke tests, NOT
proof that a real original game process was used.

R1242 also repairs a corrupted preview ZIP script. A single
`slinkywinky-injectable-x64-preview.zip` will include two opt-in
operator control scripts, verified native binaries, Java Attach
classes, and an embedded SHA256 manifest. The ZIP is independently
expanded and checked before artifact upload.

**Still missing:** genuine original Minecraft runtime acceptance,
native No Jump Delay event-17 owner integration, GUI toggle/ACK,
reconstruction parity for the other modules, and a release-quality
66-module injectable. Neither a Java8 fixture nor a successful build
establishes historical Slinky client parity.
