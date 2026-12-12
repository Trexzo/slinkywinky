package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import org.objectweb.asm.ClassReader;

/**
 * R503 explicit original JVM classloader definition (Java 8 only).
 * The caller MUST have completed R502 loaded-original-class admission.
 * This only links a fixed first-party GuiScreen; it never opens it.
 */
public final class OriginalVanillaGuiSubclassInstaller {
    static final String NAME="r503";
    private static boolean defined;
    private static Class<?> definedType;
    private static Class<?> definedOriginal;
    private OriginalVanillaGuiSubclassInstaller(){}
    private static void require(boolean good,String message) {
        if(!good)throw new IllegalStateException("R503 "+message);
    }

    /**
     * The same bridge class must resolve from Minecraft's actual owner
     * loader; defining an original GUI in another loader would give it a
     * foreign axu Class and break vanilla virtual dispatch.
     */
    static synchronized Class<?> defineAfterAdmission(Class<?> originalGui,
                                          Class<?> originalGame)
            throws Exception {
        require(originalGui!=null && originalGame!=null &&
                "axu".equals(originalGui.getName()) &&
                "ave".equals(originalGame.getName()) &&
                originalGui.getClassLoader()!=null &&
                originalGame.getClassLoader()==originalGui.getClassLoader(),
                "not the same original game and GuiScreen loader");
        final ClassLoader loader=originalGui.getClassLoader();
        if(defined) {
            // R504.1: same original JVM, same exact first-party r503 Class
            // previously defined by this agent — safe to reuse without a
            // second ClassLoader.defineClass or untrusted class discovery.
            require(definedType!=null && definedOriginal==originalGui &&
                definedType.getClassLoader()==loader &&
                definedType.getSuperclass()==originalGui &&
                definedType==Class.forName(NAME,false,loader),
                "existing first-party class belongs to a different source");
            return definedType;
        }
        require(Class.forName(
                 "dev.slinkywinky.instrument.OriginalVanillaGuiEventBridge",
                 false,loader)==OriginalVanillaGuiEventBridge.class,
            "first-party screen callback bridge unavailable from game loader");
        require(Modifier.isAbstract(originalGui.getModifiers()) &&
                Modifier.isPublic(originalGui.getModifiers()) &&
                !Modifier.isFinal(originalGui.getModifiers()),
                "original abstract GuiScreen changed");

        final byte[] raw=OriginalVanillaGui189SubclassFactory
            .emitPinnedOriginalOwnedSubclass();
        ClassReader generated=new ClassReader(raw);
        require(NAME.equals(generated.getClassName()) &&
                "axu".equals(generated.getSuperName()) &&
                generated.getAccess()==(0x0001|0x0020),
                "unexpected generated first-party class identity");

        // Java 8's protected defineClass is the only intentional
        // classloader mutation; no original class is transformed.
        // On inaccessible or unsupported JVMs fail closed, never use
        // Unsafe or an alternate loader as a fallback.
        final Method define=ClassLoader.class.getDeclaredMethod(
            "defineClass",String.class,byte[].class,int.class,int.class);
        define.setAccessible(true);
        final Class<?> opened;
        try {
            opened=(Class<?>)define.invoke(
                loader,NAME,raw,Integer.valueOf(0),Integer.valueOf(raw.length));
        } catch(java.lang.reflect.InvocationTargetException failure) {
            // Duplicate/stale class identities cannot be reused.
            defined=true;
            throw new IllegalStateException(
                "R503 game classloader refused first-party class definition",
                failure.getCause());
        }
        defined=true; // no second definition in this loader/process.
        require(opened!=null && opened.getClassLoader()==loader &&
                opened.getSuperclass()==originalGui &&
                opened==Class.forName(NAME,false,loader) &&
                !Modifier.isAbstract(opened.getModifiers()),
                "defined screen not owned by exact Minecraft classloader");
        final Method mouseDown=opened.getDeclaredMethod(
            "a",int.class,int.class,int.class);
        final Method mouseUp=opened.getDeclaredMethod(
            "b",int.class,int.class,int.class);
        final Method key=opened.getDeclaredMethod(
            "a",char.class,int.class);
        require(mouseDown.getDeclaringClass()==opened &&
                mouseUp.getDeclaringClass()==opened &&
                key.getDeclaringClass()==opened &&
                mouseDown.getReturnType()==Void.TYPE &&
                mouseUp.getReturnType()==Void.TYPE &&
                key.getReturnType()==Void.TYPE,
                "generated first-party input callbacks failed to link");
        definedOriginal=originalGui;
        definedType=opened;
        return opened;
    }

    public static void run(java.lang.instrument.Instrumentation inst)
            throws Exception {
        Class<?> originalGui=
            OriginalGuiLoadedClassPreflight.admitGui(inst,true);
        ClassLoader loader=originalGui.getClassLoader();
        Class<?> originalGame=Class.forName("ave",false,loader);
        Class<?> newScreen=defineAfterAdmission(originalGui,originalGame);
        System.out.println("R503_ORIGINAL_GUI_CLASSLOADER_DEFINE_PASS "+
            "ownedClass="+newScreen.getName()+" loader=exact "+
            "super=axu callbacks=4 originalClassesUnchanged=1 "+
            "screenOpened=0 inputInterception=0 nativeActions=0");
        System.out.flush();
    }
}
