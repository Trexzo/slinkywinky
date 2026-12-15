package dev.slinkywinky.instrument;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.lang.instrument.UnmodifiableClassException;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.Arrays;

/**
 * R528: Java8-only fake Instrumentation tests the SAME passive observer
 * function called by the opt-in R527 live preflight.
 * No original Minecraft JVM, hardware events, JNI, or gameplay writes.
 */
public final class R528OriginalMousePassiveCaptureSmoke {
    static final class FakeGame {}
    static final class FakeGui {}
    static final class Alien {}
    private static void check(boolean ok,String message) {
        if(!ok)throw new AssertionError("R528 "+message);
    }
    private static byte[] bytes(int count,int salt) {
        byte[] raw=new byte[count];
        for(int i=0;i<raw.length;i++)raw[i]=(byte)(i+salt);
        return raw;
    }
    private static final class Fake implements InvocationHandler {
        final String mode;
        final byte[] game=bytes(256,11),gui=bytes(384,19);
        ClassFileTransformer observer;
        int registered,removed,retransforms,callbacks;
        boolean didChange;
        Fake(String mode){this.mode=mode;}
        Instrumentation instrumentation() {
            return (Instrumentation)Proxy.newProxyInstance(
                R528OriginalMousePassiveCaptureSmoke.class.getClassLoader(),
                new Class<?>[]{Instrumentation.class},this);
        }
        private void emit(Class<?> type,ClassLoader loader,String name,
                          byte[] raw)throws Exception {
            ++callbacks;
            check(observer!=null,"missing observer while fake fires");
            final byte[] changed=observer.transform(
                loader,name,type,type.getProtectionDomain(),raw);
            check(changed==null,"passive inspector modified original bytecode");
        }
        private void originalGame()throws Exception {
            emit(FakeGame.class,FakeGame.class.getClassLoader(),
                 FakeGame.class.getName().replace('.','/'),game);
        }
        private void originalGui()throws Exception {
            emit(FakeGui.class,FakeGui.class.getClassLoader(),
                 FakeGui.class.getName().replace('.','/'),gui);
        }
        @Override public Object invoke(Object proxy,Method called,
                                       Object[] args)throws Throwable {
            final String name=called.getName();
            if("isRetransformClassesSupported".equals(name))
                return !mode.equals("unsupported");
            if("isModifiableClass".equals(name))
                return !(mode.equals("unmodifiable") &&
                    args[0]==FakeGui.class);
            if("addTransformer".equals(name)) {
                if(mode.equals("registration"))
                    throw new IllegalStateException("unknown registration state");
                ++registered;
                observer=(ClassFileTransformer)args[0];
                return null;
            }
            if("retransformClasses".equals(name)) {
                ++retransforms;
                Class<?>[] targets=(Class<?>[])args[0];
                check(targets.length==2 && targets[0]==FakeGame.class &&
                      targets[1]==FakeGui.class,
                      "unexpected native retransform targets");
                originalGame();
                if(mode.equals("duplicate"))originalGame();
                if(mode.equals("missing"))return null;
                if(mode.equals("alien-only")) {
                    emit(Alien.class,Alien.class.getClassLoader(),
                         FakeGui.class.getName().replace('.','/'),gui);
                    return null;
                }
                if(mode.equals("bad-loader")) {
                    emit(FakeGui.class,null,
                         FakeGui.class.getName().replace('.','/'),gui);
                    return null;
                }
                if(mode.equals("bad-name")) {
                    emit(FakeGui.class,FakeGui.class.getClassLoader(),
                         "foreign/Gui",gui);
                    return null;
                }
                if(mode.equals("null-bytes")) {
                    emit(FakeGui.class,FakeGui.class.getClassLoader(),
                         FakeGui.class.getName().replace('.','/'),null);
                    return null;
                }
                if(mode.equals("tiny")) {
                    emit(FakeGui.class,FakeGui.class.getClassLoader(),
                         FakeGui.class.getName().replace('.','/'),new byte[31]);
                    return null;
                }
                if(mode.equals("oversize")) {
                    emit(FakeGui.class,FakeGui.class.getClassLoader(),
                         FakeGui.class.getName().replace('.','/'),
                         new byte[1000001]);
                    return null;
                }
                originalGui();
                if(mode.equals("duplicate-gui"))originalGui();
                if(mode.equals("retransform"))
                    throw new UnmodifiableClassException("fake VM failure");
                if(mode.equals("alien-plus-valid")) {
                    emit(Alien.class,Alien.class.getClassLoader(),
                         Alien.class.getName().replace('.','/'),bytes(64,7));
                }
                return null;
            }
            if("removeTransformer".equals(name)) {
                ++removed;
                if(mode.equals("remove-throw"))
                    throw new IllegalStateException("removal uncertain");
                if(mode.equals("remove-false"))return false;
                observer=null;
                return true;
            }
            if("toString".equals(name))return "R528FakeInstrumentation";
            throw new IllegalStateException("unexpected Instrumentation method "+name);
        }
    }

    private static void accepted(String mode)throws Exception {
        Fake fake=new Fake(mode);
        byte[][] captured=OriginalMousePassiveCapture.capture(
            fake.instrumentation(),FakeGame.class,FakeGui.class);
        check(captured.length==2 &&
              captured[0]!=fake.game && captured[1]!=fake.gui &&
              Arrays.equals(captured[0],fake.game) &&
              Arrays.equals(captured[1],fake.gui) &&
              fake.registered==1 && fake.retransforms==1 &&
              fake.removed==1 && fake.observer==null,
              "successful original owner capture did not clean up");
        byte value=captured[0][0];
        fake.game[0]^=1;
        check(captured[0][0]==value,
              "captured bytecode was not an immutable copy");
    }

    private static void refused(String mode,boolean uncertain,
                                boolean mustRemove)throws Exception {
        Fake fake=new Fake(mode);
        Throwable thrown=null;
        try {
            OriginalMousePassiveCapture.capture(
                fake.instrumentation(),FakeGame.class,FakeGui.class);
        }catch(Throwable failed){thrown=failed;}
        check(thrown!=null,
              "unsafe passive source observer admitted mode="+mode);
        check((thrown instanceof
            RendererLivePreflight.InspectorRemovalUncertain)==uncertain,
              "unsafe observer uncertainty not reported mode="+mode);
        check(fake.removed==(mustRemove?1:0),
              "observer cleanup was omitted mode="+mode);
        if(mustRemove && !uncertain)
            check(fake.observer==null,
                  "read-only observer leaked on refused receipt "+mode);
    }

    public static void main(String[] args)throws Exception {
        check(args.length==0,"live Minecraft input not permitted");
        accepted("ok");
        accepted("alien-plus-valid");
        String[] invalidSource={
            "missing","duplicate","duplicate-gui","alien-only",
            "bad-loader","bad-name","null-bytes","tiny","oversize"
        };
        for(String mode:invalidSource)refused(mode,false,true);
        refused("retransform",false,true);
        refused("registration",true,false);
        refused("remove-false",true,true);
        refused("remove-throw",true,true);
        refused("unsupported",false,false);
        refused("unmodifiable",false,false);
        boolean denied=false;
        try{OriginalMousePassiveCapture.capture(
            new Fake("ok").instrumentation(),FakeGame.class,FakeGame.class);}
        catch(Exception expected){denied=true;}
        check(denied,"same original game and GUI class admitted");
        denied=false;
        try{OriginalMousePassiveCapture.capture(
            new Fake("ok").instrumentation(),Object.class,FakeGui.class);}
        catch(Exception expected){denied=true;}
        check(denied,"bootstrap/foreign classloader admitted");
        System.out.println("R528_PASSIVE_ORIGINAL_MOUSE_CAPTURE_JAVA8_PASS "+
            "positiveCases=2 negativeCases=17 "+
            "foreign=ignored duplicate=refused removal=verified "+
            "registrationUncertain=locked unchangedGameBytes=1 "+
            "hardwareInput=unverified nativeActions=0 noRealMinecraft=1");
    }
}
