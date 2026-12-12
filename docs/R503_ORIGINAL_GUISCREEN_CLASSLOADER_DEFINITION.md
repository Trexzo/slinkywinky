# R503 — explicit first-party original 1.8.9 GuiScreen class definition

R500 source-verified original axu mouse dispatch, R501 verified the
actual 1.8.9 public abstract base and zero-argument constructor,
and R502 introduced exact *loaded original class* SHA, same-JAR
source and original game-loader + bridge-identity admission.

R503 adds a dedicated, opt-in **Java 8 original-game class definition**
mode, not a GUI installation or module activation mode:

`minecraft-original-guiscreen-define-r503`

After completing the entire R502 live admission (read-only original
ave/bfk/axu inspection), the agent emits a fixed concrete
`r503 extends axu` ClassFile with the four source-verified
virtual callbacks. It uses only Java 8's protected
`ClassLoader.defineClass` on the **exact admitted game loader**.
It explicitly refuses duplicate definitions, wrong loaders,
foreign or unresolvable bridges, missing virtual callbacks,
unexpected class/superclass bytecode identity and JDKs whose
reflection cannot access Java 8's original definition API.

No original class bytecode is changed, no game screen is opened,
no standalone mouse/keyboard input is intercepted, and no
gameplay state or native module is modified. An admitted class
definition cannot be undone without unloading the game
ClassLoader, so this mode must be explicitly opted in by the
operator and never run automatically.

The Java 8 test `r503_java8_original_gui_loader_definition`
uses a distinct source-shaped disposable game ClassLoader and
verifies the actual defined subclass, original owner GUI
open/close, direct virtual mouse/keyboard callbacks and
wrong-thread cleanup denial. The fixtures do not load a
commercial Minecraft client or prove physical input events.

**Next acceptance:** run R502 on an already loaded real original
client first. If that is green, R503's one-time class-definition
mode can be tested independently. The next subsequent step is
explicit bounded game-owner-thread GUI lifecycle + native
painted-row request/ACK, not inferred from these offline checks.

## R504.2 original LaunchClassLoader delegation

R503/R504 now request the established first-party agent package
classloader exclusion **explicitly** before checking that the
game loader resolves the *identical* system-loaded callback bridge.
The independent R502 passive-only mode remains unchanged and
does not mutate loader configuration. No alternate loader,
`Unsafe`, bypass fallback, or hidden auto-enable path is used.
