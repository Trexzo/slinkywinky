# R489 — original-owned GUI close semantics and retry

R486/R488 originally considered an owned-screen close successful only
if the current vanilla Minecraft `GuiScreen` field became null.
That conflates *release of the first-party screen* with *absence of
every original vanilla screen*. On `displayGuiScreen(null)`, Minecraft
may legitimately show another built-in screen (notably the main menu
after disconnect). The old check could return false and retain strong
references to an already released screen.

R489 changes the success condition in the dormant source-bound
`OriginalVanillaScreenOwnerPort.closeOwned()`: after an original
`ave.a(null)` method return, the first-party screen is released
when `ave.m` is no longer that same owned object, whether the
replacement is null or a built-in vanilla screen. The method still
never invokes `a(null)` if an unrelated screen already replaced
ours. A no-op close which leaves our exact screen current does **not**
claim success, retire the lease or lose the original owner-thread
ability to retry.

A generated-bytecode Java 8 `ave.a(Laxu;)V` fixture now models
a main-menu `axu` fallback when the world field is null and supports
a **test-only** no-op close switch. The expanded
`r486_java8_original_vanilla_screen_owner` regression requires
the disconnect fallback screen to remain intact and checks failed
close followed by a clean same-thread retry. The fixture change
does not alter the original client JAR or a production code path.

This milestone remains **dormant**. It does not create, display, or
accept a physical-input-backed screen in the original game; only
disposable JVM and source-mapping CI are available. An actual original
Minecraft runtime must separately verify its GUI close behavior
and classloader/lifecycle ownership before production admission.
