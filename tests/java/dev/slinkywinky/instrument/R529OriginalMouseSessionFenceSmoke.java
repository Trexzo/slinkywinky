package dev.slinkywinky.instrument;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.instrument.Instrumentation;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R529: complete passive original-JVM ownership phase test.
 * Uses isolated Java8 classes and a fake Instrumentation view ONLY.
 * No game process, hardware capture, native JNI or gameplay action.
 */
public final class R529OriginalMouseSessionFenceSmoke {
    static final class Game {}
    static final class Gui {}
    static final class Other {}
    static final class DuplicateLoader extends ClassLoader {
        final String exact;
        DuplicateLoader(String exact) {
            super(Game.class.getClassLoader());
            this.exact=exact;
        }
        @Override public Class<?> loadClass(String name,boolean resolve)
                throws ClassNotFoundException {
            if(!exact.equals(name))return super.loadClass(name,resolve);
            synchronized(getClassLoadingLock(name)) {
                Class<?> existing=findLoadedClass(name);
                if(existing!=null)return existing;
                final String path="/"+name.replace('.','/')+".class";
                try(InputStream stream=Game.class.getResourceAsStream(path)) {
                    if(stream==null)
                        throw new ClassNotFoundException("missing fixture "+name);
                    ByteArrayOutputStream copy=new ByteArrayOutputStream();
                    byte[] buf=new byte[512];int length;
                    while((length=stream.read(buf))!=-1)
                        copy.write(buf,0,length);
                    final byte[] raw=copy.toByteArray();
                    Class<?> type=defineClass(name,raw,0,raw.length);
                    if(resolve)resolveClass(type);
                    return type;
                }catch(java.io.IOException failure) {
                    throw new ClassNotFoundException(name,failure);
                }
            }
        }
    }

    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R529 "+message);
    }

    static final class Fake implements InvocationHandler {
        Class<?>[] classes={Game.class,Gui.class,Other.class};
        boolean retransform=true,modifiable=true;
        int reads;
        Instrumentation inst() {
            return (Instrumentation)Proxy.newProxyInstance(
                Game.class.getClassLoader(),
                new Class<?>[]{Instrumentation.class},this);
        }
        @Override public Object invoke(Object proxy,Method called,
                                       Object[] args) {
            final String name=called.getName();
            if("getAllLoadedClasses".equals(name)) {
                ++reads;return classes.clone();
            }
            if("isRetransformClassesSupported".equals(name))
                return retransform;
            if("isModifiableClass".equals(name))
                return modifiable;
            if("toString".equals(name))return "R529MockJVM";
            throw new IllegalStateException("R529 unexpected mock "+name);
        }
    }

    private static void failBegin(Fake f,String why)throws Exception {
        boolean denied=false;
        try {
            OriginalMouseAdmissionSessionFence.begin(
                f.inst(),Game.class,Gui.class);
        }catch(IllegalStateException expected){denied=true;}
        check(denied,why);
    }
    private static void failCaptured(
            OriginalMouseAdmissionSessionFence.Session session,
            Fake f,String why)throws Exception {
        boolean denied=false;
        try {session.afterCapture(f.inst());}
        catch(IllegalStateException expected){denied=true;}
        check(denied && !session.verifiedReadOnly(),why);
    }

    public static void main(String[] args)throws Exception {
        check(args.length==0,"live client input forbidden");
        Fake normal=new Fake();
        OriginalMouseAdmissionSessionFence.Session complete=
            OriginalMouseAdmissionSessionFence.begin(
                normal.inst(),Game.class,Gui.class);
        check(!complete.verifiedReadOnly(),
              "session claimed verified before passive capture");
        complete.afterCapture(normal.inst());
        check(!complete.verifiedReadOnly(),
              "capture phase claimed completed without source checks");
        complete.afterValidation(normal.inst());
        check(complete.verifiedReadOnly() && normal.reads==3,
              "complete original class identity did not persist");

        // All three ordered snapshots may include unrelated classes.
        Fake reordered=new Fake();
        OriginalMouseAdmissionSessionFence.Session surviving=
            OriginalMouseAdmissionSessionFence.begin(
                reordered.inst(),Game.class,Gui.class);
        reordered.classes=new Class<?>[]{Other.class,Gui.class,Game.class};
        surviving.afterCapture(reordered.inst());
        surviving.afterValidation(reordered.inst());
        check(surviving.verifiedReadOnly(),
              "harmless foreign loaded JVM class invalidated owner");

        final Class<?> duplicate=
            new DuplicateLoader(Game.class.getName())
                .loadClass(Game.class.getName());
        check(duplicate!=Game.class &&
              duplicate.getName().equals(Game.class.getName()),
              "fixture failed to create duplicate-name foreign JVM class");
        Fake bad=new Fake();
        bad.classes=new Class<?>[]{Game.class,Gui.class,duplicate};
        failBegin(bad,"foreign duplicate original game type accepted");
        bad=new Fake();
        bad.classes=new Class<?>[]{Game.class,Gui.class,Game.class};
        failBegin(bad,"repeated same Class object accepted");
        bad=new Fake();
        bad.classes=new Class<?>[]{Game.class,Other.class};
        failBegin(bad,"absent original GuiScreen accepted");
        bad=new Fake();
        bad.classes=new Class<?>[0];
        failBegin(bad,"empty JVM class inventory accepted");
        bad=new Fake();
        bad.retransform=false;
        failBegin(bad,"unsupported retransformation accepted");
        bad=new Fake();
        bad.modifiable=false;
        failBegin(bad,"unmodifiable original loaded class accepted");

        bad=new Fake();
        final OriginalMouseAdmissionSessionFence.Session changed=
            OriginalMouseAdmissionSessionFence.begin(
                bad.inst(),Game.class,Gui.class);
        bad.classes=new Class<?>[]{Game.class,Gui.class,duplicate};
        failCaptured(changed,bad,
            "new duplicate original JVM input owner after capture admitted");

        bad=new Fake();
        final OriginalMouseAdmissionSessionFence.Session missing=
            OriginalMouseAdmissionSessionFence.begin(
                bad.inst(),Game.class,Gui.class);
        bad.classes=new Class<?>[]{Game.class,Other.class};
        failCaptured(missing,bad,
            "original GuiScreen disappeared after capture");

        bad=new Fake();
        final OriginalMouseAdmissionSessionFence.Session disabled=
            OriginalMouseAdmissionSessionFence.begin(
                bad.inst(),Game.class,Gui.class);
        bad.modifiable=false;
        failCaptured(disabled,bad,
            "original owner became unmodifiable after capture");

        bad=new Fake();
        final OriginalMouseAdmissionSessionFence.Session late=
            OriginalMouseAdmissionSessionFence.begin(
                bad.inst(),Game.class,Gui.class);
        late.afterCapture(bad.inst());
        bad.classes=new Class<?>[]{Game.class,Gui.class,duplicate};
        boolean denied=false;
        try {late.afterValidation(bad.inst());}
        catch(IllegalStateException expected){denied=true;}
        check(denied && !late.verifiedReadOnly(),
              "world-class replacement before final verification admitted");

        bad=new Fake();
        final OriginalMouseAdmissionSessionFence.Session order=
            OriginalMouseAdmissionSessionFence.begin(
                bad.inst(),Game.class,Gui.class);
        denied=false;
        try{order.afterValidation(bad.inst());}
        catch(IllegalStateException expected){denied=true;}
        check(denied,"validation preceding capture was accepted");
        order.afterCapture(bad.inst());
        denied=false;
        try{order.afterCapture(bad.inst());}
        catch(IllegalStateException expected){denied=true;}
        check(denied,"duplicate capture phase replay accepted");
        order.afterValidation(bad.inst());
        denied=false;
        try{order.afterValidation(bad.inst());}
        catch(IllegalStateException expected){denied=true;}
        check(denied,"completed source validation replay accepted");

        final Fake other=new Fake();
        final OriginalMouseAdmissionSessionFence.Session threaded=
            OriginalMouseAdmissionSessionFence.begin(
                other.inst(),Game.class,Gui.class);
        final AtomicBoolean foreignAdmitted=new AtomicBoolean(true);
        final Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                try{threaded.afterCapture(other.inst());}
                catch(IllegalStateException expected) {
                    foreignAdmitted.set(false);
                }
            }
        },"r529-non-owner-thread");
        wrong.start();wrong.join(3000L);
        check(!wrong.isAlive() && !foreignAdmitted.get() &&
              !threaded.verifiedReadOnly(),
              "non-owner thread advanced original JVM admission");
        threaded.afterCapture(other.inst());
        threaded.afterValidation(other.inst());

        denied=false;
        try{OriginalMouseAdmissionSessionFence.begin(
            normal.inst(),Game.class,Game.class);}
        catch(IllegalStateException expected){denied=true;}
        check(denied,"same game/GuiScreen type accepted");
        denied=false;
        try{OriginalMouseAdmissionSessionFence.begin(
            normal.inst(),Object.class,Gui.class);}
        catch(IllegalStateException expected){denied=true;}
        check(denied,"bootstrap/foreign loader accepted");

        System.out.println("R529_ORIGINAL_MOUSE_SESSION_FENCE_JAVA8_PASS "+
            "sameOwner=3phases sameLoader=1 duplicateDenied=1 "+
            "missingDenied=1 postCaptureDenied=1 postValidationDenied=1 "+
            "foreignThreadDenied=1 replayDenied=1 "+
            "physicalInput=unverified nativeActions=0 noRealMinecraft=1");
    }
}
