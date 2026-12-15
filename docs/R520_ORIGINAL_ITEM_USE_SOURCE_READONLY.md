# R520 — actual original vanilla 1.8.9 item-use state on the same game tick

R520 adds the third authenticated, read-only Sprint input source to the finite original Minecraft 1.8.9 GUI/native owner diagnostic.

## Official 1.8.9 source provenance

The official Mojang 1.8.9 joined.srg source mappings identify:
- `wn` = original EntityPlayer
- `wn.bS()Z` = func_71039_bw / isUsingItem()
- `wn.g:Lzx;` = field_71074_e / itemInUse
- `zx` = original ItemStack
- Client player `bew` inherits original `wn` through `bet`

`OriginalVanillaItemUseReader` binds exactly `wn.bS()Z` from the admitted original player loader.
It requires the original method owner, inherited player instance, public nonstatic, nonnative, nonabstract zero-argument boolean signature and the mapped item-use field type.
Reflection bindings are created only inside the verified finite GUI lease, and are retired when that exact owned screen closes.

The method is the original game's item-use-phase computation. It is not a guessed physical right-mouse state, a fake field default, a KeyBinding mutation, an attempt to use an item, or an authoritative gameplay action receipt.
A genuine false return means the original player is not using an item. A missing method, changed original player, stale source tick, foreign owner thread or thrown original method is rejected, not coerced to false.

## Exact input-source triple

Only under the additional R520 opt-in, the existing onOriginalTick() reads on the SAME original client owner tick:
1. R513 native game observation gives the live source tick, generation, world and player.
2. R518 reads original `bew.b -> beu.a/b` movement forward/strafe.
3. R519 reads original `ave.t -> avh.ae -> avb.h` Sprint keybinding memory with canonical `key.sprint` label.
4. R520 calls genuine `wn.bS()Z` on that same player and checks exact tick/generation parity with the prior source reads.

Every missing or ambiguous observation fails closed and retires the bounded GUI lease.
No original game action, key injection, gameplay field write, JNI Sprint enable, synthetic ACK, item invocation or movement setter is introduced.
R517's C++ native owner still DENIES Sprint activation; these Java observations are not yet a source-to-C++ activation transport or proof of exclusive keyboard/mouse ownership.

## Production opt-in

- Attach: `--original-gui-item-use-source=6`
- Agent: `minecraft-original-guiscreen-item-use-source-r520|ABSOLUTE_DLL`
- Separate consent: `SLINKYWINKY_ORIGINAL_GUI_ITEM_USE_SOURCE_READONLY=1`
- All R510–R519 original source, native owner and input consents remain independently required.

## Verification scope

- SHA-1 verified Mojang original ClassFile audit checks `wn.g:Lzx;`, executable instance method `wn.bS()Z` and class `zx` without exporting game bytes.
- Six Python synthetic field/method controls cover forged owner, wrong field, wrong return descriptor, static method and foreign item class.
- Ten Java 8 source-shaped tests check true/false use, tick replay, world/player replacement, foreign thread, item swap, and owner cleanup.

These fixtures are not a successful live Minecraft in-world acceptance.
Remaining Sprint blockers: certified input exclusivity/restoration, source-to-native game module control permission, genuine owner application/ACK, and original gameplay effect verification.
PR #5 remains draft. SlinkyWinky is not fully reconstructed.
