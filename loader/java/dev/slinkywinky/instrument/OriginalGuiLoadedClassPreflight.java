package dev.slinkywinky.instrument;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.security.CodeSource;
import java.security.MessageDigest;
import java.security.ProtectionDomain;
import java.util.concurrent.atomic.AtomicInteger;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * R502: opt-in, read-only, SHA-pinned LIVE ORIGINAL axu class preflight.
 *
 * Uses a temporary passive ClassFileTransformer and always confirms its
 * removal. Does not define classes, call displayGuiScreen, hook LWJGL,
 * draw any pixels or send JNI/gameplay actions.
 */
public final class OriginalGuiLoadedClassPreflight implements Opcodes {
    private static final int CAP=1000000;
    private static final String BRIDGE=
        "dev.slinkywinky.instrument.OriginalVanillaGuiEventBridge";
    private static void require(boolean valid,String message){
        if(!valid)throw new IllegalStateException("R502 "+message);
    }
    private static String sha256(byte[] input)throws Exception{
        byte[] raw=MessageDigest.getInstance("SHA-256").digest(input);
        StringBuilder text=new StringBuilder(64);
        for(byte b:raw){
            text.append(Character.forDigit((b>>>4)&15,16));
            text.append(Character.forDigit(b&15,16));
        }
        return text.toString();
    }

    /** Pure source-shaped ABI verifier; exercised with synthetic bytecode. */
    static void validateSourceClass(byte[] raw,String expectedSha)throws Exception {
        require(raw!=null && raw.length>=32 && raw.length<=CAP &&
                expectedSha!=null && expectedSha.length()==64 &&
                expectedSha.equals(sha256(raw)),
                "original GUI class source fingerprint changed");
        ClassReader original=new ClassReader(raw);
        require("axu".equals(original.getClassName()),
                "incorrect GuiScreen class name");
        final int[] classes={0},constructor={0};
        final int[] callbacks=new int[4];
        final int[] abstractMethods={0};
        original.accept(new ClassVisitor(ASM5) {
            @Override public void visit(int version,int access,String name,
                    String signature,String superName,String[] interfaces) {
                ++classes[0];
                // Original Minecraft 1.8.9: public, ACC_SUPER, abstract.
                // A concrete subclass remains possible: there are NO
                // abstract methods left to implement in this base class.
                require(access==0x0421 && "axu".equals(name),
                    "original GuiScreen base class modifiers changed");
            }
            @Override public MethodVisitor visitMethod(int flags,String name,
                    String desc,String signature,String[] exceptions) {
                if((flags&ACC_ABSTRACT)!=0)++abstractMethods[0];
                if("<init>".equals(name) && "()V".equals(desc) &&
                    (flags&ACC_PUBLIC)!=0 &&
                    (flags&(ACC_STATIC|ACC_ABSTRACT|ACC_NATIVE))==0)
                    ++constructor[0];
                int found=-1;
                if("a".equals(name) && "(IIF)V".equals(desc))found=0;
                else if("a".equals(name) && "(III)V".equals(desc))found=1;
                else if("b".equals(name) && "(III)V".equals(desc))found=2;
                else if("a".equals(name) && "(CI)V".equals(desc))found=3;
                if(found>=0 && (flags&(ACC_PUBLIC|ACC_PROTECTED))!=0 &&
                   (flags&(ACC_STATIC|ACC_FINAL|ACC_PRIVATE|ACC_ABSTRACT|
                           ACC_NATIVE))==0)
                    ++callbacks[found];
                return null;
            }
        },ClassReader.SKIP_CODE|ClassReader.SKIP_DEBUG|ClassReader.SKIP_FRAMES);
        require(classes[0]==1 && constructor[0]==1 &&
                abstractMethods[0]==0,
                "original abstract GuiScreen cannot support concrete subclass");
        for(int i=0;i<callbacks.length;i++)
            require(callbacks[i]==1,"source callback definition missing");
    }

    private static byte[] readSource(Class<?> type)throws Exception {
        try(InputStream input=type.getResourceAsStream("/axu.class")){
            require(input!=null,"GuiScreen source resource unavailable");
            ByteArrayOutputStream out=new ByteArrayOutputStream();
            byte[] buffer=new byte[8192];
            int len;
            while((len=input.read(buffer))!=-1) {
                require(out.size()+len<=CAP,"Oversized GuiScreen resource");
                out.write(buffer,0,len);
            }
            return out.toByteArray();
        }
    }

    private static void validateLiveReflection(Class<?> gui)throws Exception {
        require(Modifier.isAbstract(gui.getModifiers()) &&
                Modifier.isPublic(gui.getModifiers()) &&
                !Modifier.isFinal(gui.getModifiers()),
                "unexpected loaded GuiScreen modifiers");
        Constructor<?> ctor=gui.getDeclaredConstructor();
        require(Modifier.isPublic(ctor.getModifiers()),
                "loaded original GuiScreen no-arg constructor hidden");
        final Class<?>[][] params={
            {int.class,int.class,float.class},
            {int.class,int.class,int.class},
            {int.class,int.class,int.class},
            {char.class,int.class}
        };
        final String[] methods={"a","a","b","a"};
        for(int i=0;i<methods.length;i++){
            Method method=gui.getDeclaredMethod(methods[i],params[i]);
            int flags=method.getModifiers();
            require((Modifier.isPublic(flags)||Modifier.isProtected(flags)) &&
                    !Modifier.isPrivate(flags) && !Modifier.isStatic(flags) &&
                    !Modifier.isFinal(flags) && !Modifier.isAbstract(flags) &&
                    !Modifier.isNative(flags) &&
                    method.getReturnType()==Void.TYPE,
                "loaded original GuiScreen input method inaccessible");
        }
    }

    /** Shares R502's full loaded-source admission with an opt-in R503 caller. */
    static Class<?> admitGui(Instrumentation instrumentation)throws Exception {
        return admitGui(instrumentation,false);
    }

    /**
     * R504.2: explicit DEFINITION/MOUNT modes may register the existing
     * known first-party package delegation on LaunchClassLoader. The
     * R502 passive-only mode MUST NEVER do this.
     */
    static Class<?> admitGui(Instrumentation instrumentation,
                             boolean permitExplicitLoaderExclusion)
            throws Exception {
        // This performs the same exact ave/bfk source/loaded-byte gates as
        // the pre-existing R73 standalone preflight, without installing hooks.
        final Class<?> renderer=RendererLivePreflight.admit(instrumentation);
        if(permitExplicitLoaderExclusion) {
            // The preexisting R75/R358 callback bridge uses this exact
            // allowlisted LaunchWrapper package delegation. It changes
            // loader policy, not game state, and is forbidden in R502.
            InstrumentationProbe.verifyCallbackVisibility(renderer);
        }
        Class<?> game=null,gui=null;
        for(Class<?> type:instrumentation.getAllLoadedClasses()){
            if("ave".equals(type.getName())){
                require(game==null,"multiple original Minecraft game classes");
                game=type;
            }else if("axu".equals(type.getName())){
                require(gui==null,"multiple loaded vanilla GuiScreen classes");
                gui=type;
            }
        }
        require(game!=null && gui!=null &&
                game.getClassLoader()==renderer.getClassLoader() &&
                gui.getClassLoader()==renderer.getClassLoader() &&
                instrumentation.isModifiableClass(gui),
                "loaded Minecraft/GuiScreen/renderer loader mismatch");
        final ClassLoader loader=gui.getClassLoader();
        // Confirm that the ORIGINAL game loader resolves the SAME
        // system-agent receipt bridge type needed by an admitted subclass.
        // Class.forName(..., false) does not initialize or execute it.
        require(Class.forName(BRIDGE,false,loader)==
                OriginalVanillaGuiEventBridge.class,
                "first-party callback bridge invisible from game classloader");
        final CodeSource guiSource=gui.getProtectionDomain().getCodeSource();
        final CodeSource rendererSource=
            renderer.getProtectionDomain().getCodeSource();
        final URL screenUrl=guiSource==null?null:guiSource.getLocation();
        final URL renderUrl=rendererSource==null?null:
            rendererSource.getLocation();
        require(screenUrl!=null && renderUrl!=null &&
                screenUrl.toExternalForm().equals(renderUrl.toExternalForm()),
                "original screen and renderer came from different source JARs");
        validateSourceClass(readSource(gui),RendererLivePreflight.AXU_SHA);
        validateLiveReflection(gui);

        final Class<?> admittedGui=gui;
        final AtomicInteger seen=new AtomicInteger();
        final byte[][] loadedBytes=new byte[1][];
        ClassFileTransformer observer=new ClassFileTransformer(){
            @Override public byte[] transform(ClassLoader owner,String name,
                    Class<?> type,ProtectionDomain domain,byte[] raw) {
                if(type==admittedGui) {
                    seen.incrementAndGet();
                    loadedBytes[0]=raw==null?null:raw.clone();
                }
                return null; // No modifications to the original game.
            }
        };
        // A failed registration can leave an observer behind; forbid any
        // other Attach until the operator restarts the target JVM.
        try {instrumentation.addTransformer(observer,true);}
        catch(Throwable failure){
            throw new RendererLivePreflight.InspectorRemovalUncertain(
                "R502 GuiScreen observer registration uncertain",failure);
        }
        try {
            instrumentation.retransformClasses(admittedGui);
        } finally {
            final boolean removed;
            try {removed=instrumentation.removeTransformer(observer);}
            catch(Throwable failure) {
                throw new RendererLivePreflight.InspectorRemovalUncertain(
                    "R502 GuiScreen observer removal failed",failure);
            }
            if(!removed)
                throw new RendererLivePreflight.InspectorRemovalUncertain(
                    "R502 GuiScreen observer removal unconfirmed");
        }
        require(seen.get()==1 && loadedBytes[0]!=null,
                "loaded GuiScreen execution bytes not observed exactly once");
        RendererLivePreflight.checkPinnedRuntimeGuiScreen(
            admittedGui,loadedBytes[0]);
        System.out.println("R502_LOADED_ORIGINAL_VANILLA_GUISCREEN_PREFLIGHT_PASS "+
            "owner=ave,bfk,axu sourceSHA256="+RendererLivePreflight.AXU_SHA+
            " loader=verified callbacks=4 originalClassUnmodified=1 "+
            "GUIopened=0 inputHook=0 gameplayActions=0");
        System.out.flush();
        return admittedGui;
    }

    public static void run(Instrumentation instrumentation)throws Exception {
        admitGui(instrumentation);
    }
    private OriginalGuiLoadedClassPreflight(){}
}
