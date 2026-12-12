package dev.slinkywinky.instrument;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.lang.instrument.Instrumentation;
import java.security.MessageDigest;
import java.util.Arrays;

/**
 * R530 executable real Java8 Instrumentation fixture.
 *
 * Tests the production R528 passive capture + R529 three-phase
 * session against the ACTUAL JVM, rather than a proxy Instrumentation.
 * No Minecraft classes, hardware events or gameplay mutations.
 */
public final class R530ActualJvmPassiveTrial {
    public static final class Game {
        public int tick(int x){return x+17;}
    }
    public static final class Gui {
        public int paint(int x){return x*3;}
    }

    private static void require(boolean good,String message) {
        if(!good)throw new AssertionError("R530 "+message);
    }
    private static byte[] source(Class<?> type)throws Exception {
        String path="/"+type.getName().replace('.','/')+".class";
        try(InputStream input=type.getResourceAsStream(path)) {
            require(input!=null,"missing fixture source "+type.getName());
            ByteArrayOutputStream copy=new ByteArrayOutputStream();
            byte[] data=new byte[2048];
            int len;
            while((len=input.read(data))!=-1)copy.write(data,0,len);
            return copy.toByteArray();
        }
    }
    private static String sha256(byte[] input)throws Exception {
        byte[] raw=MessageDigest.getInstance("SHA-256").digest(input);
        StringBuilder text=new StringBuilder(64);
        for(byte b:raw) {
            text.append(Character.forDigit((b>>>4)&15,16));
            text.append(Character.forDigit(b&15,16));
        }
        return text.toString();
    }

    private static final class ShadowLoader extends ClassLoader {
        final String shadow;
        ShadowLoader(ClassLoader parent,String shadow) {
            super(parent);this.shadow=shadow;
        }
        @Override protected Class<?> loadClass(String name,boolean resolve)
                throws ClassNotFoundException {
            if(!shadow.equals(name))return super.loadClass(name,resolve);
            synchronized(getClassLoadingLock(name)) {
                Class<?> known=findLoadedClass(name);
                if(known!=null)return known;
                try {
                    byte[] original=source(Game.class);
                    Class<?> duplicated=defineClass(name,original,0,
                        original.length);
                    if(resolve)resolveClass(duplicated);
                    return duplicated;
                }catch(Exception failure) {
                    throw new ClassNotFoundException(name,failure);
                }
            }
        }
    }

    private static void verifyUnchanged(Class<?> type,byte[] baseline,
                                        byte[] observed)throws Exception {
        RendererLivePreflight.checkEquivalentClassBytes(
            baseline,observed,sha256(baseline));
    }

    public static void main(String[] args)throws Exception {
        require(args.length==0 &&
                "1".equals(System.getenv("SLINKYWINKY_R530_DISPOSABLE_FIXTURE")) &&
                R530ActualJvmPassiveTrial.class.getName().equals(
                    System.getProperty("sun.java.command")),
                "R530 disposable standalone process opt-in missing");
        final Instrumentation instrumentation=
            R530ActualJvmPremainAgent.instrumentation();
        require(instrumentation.isRetransformClassesSupported() &&
                instrumentation.isModifiableClass(Game.class) &&
                instrumentation.isModifiableClass(Gui.class),
                "real Java8 VM class retransformation unavailable");
        final byte[] sourceGame=source(Game.class);
        final byte[] sourceGui=source(Gui.class);
        require(new Game().tick(5)==22 && new Gui().paint(7)==21,
                "disposable fixture baseline failed");

        // A genuine Java8 VM performs this retransformation.
        final OriginalMouseAdmissionSessionFence.Session first=
            OriginalMouseAdmissionSessionFence.begin(
                instrumentation,Game.class,Gui.class);
        final byte[][] captured=OriginalMousePassiveCapture.capture(
            instrumentation,Game.class,Gui.class);
        first.afterCapture(instrumentation);
        verifyUnchanged(Game.class,sourceGame,captured[0]);
        verifyUnchanged(Gui.class,sourceGui,captured[1]);
        first.afterValidation(instrumentation);
        require(first.verifiedReadOnly(),"first real JVM session denied");
        System.out.println(
            "R530_REAL_JAVA8_VM_PASSIVE_SESSION_CAPTURE_PASS "+
            "classes=2 capture=once observerRemoved=1");
        System.out.flush();

        // A second independent capture on the SAME JVM must succeed:
        // the first observer cannot have remained installed.
        final OriginalMouseAdmissionSessionFence.Session repeat=
            OriginalMouseAdmissionSessionFence.begin(
                instrumentation,Game.class,Gui.class);
        final byte[][] again=OriginalMousePassiveCapture.capture(
            instrumentation,Game.class,Gui.class);
        repeat.afterCapture(instrumentation);
        verifyUnchanged(Game.class,sourceGame,again[0]);
        verifyUnchanged(Gui.class,sourceGui,again[1]);
        repeat.afterValidation(instrumentation);
        require(repeat.verifiedReadOnly() &&
                new Game().tick(5)==22 && new Gui().paint(7)==21,
                "second real JVM passive session changed fixture behavior");
        System.out.println(
            "R530_REAL_JAVA8_VM_REPEAT_CAPTURE_CLEANUP_PASS "+
            "rounds=2 originalBytecodeShape=unchanged");
        System.out.flush();

        // A child loader can load another Class object of the SAME name.
        // Its appearance in real Instrumentation inventory must revoke
        // new source admission rather than silently accepting it.
        final Class<?> foreign=new ShadowLoader(
            Game.class.getClassLoader(),Game.class.getName())
                .loadClass(Game.class.getName());
        require(foreign!=Game.class &&
                foreign.getName().equals(Game.class.getName()),
                "duplicate JVM fixture did not load");
        boolean rejected=false;
        try {
            OriginalMouseAdmissionSessionFence.begin(
                instrumentation,Game.class,Gui.class);
        }catch(IllegalStateException right){rejected=true;}
        require(rejected,"real JVM duplicate loaded owner admitted");
        require(new Game().tick(1)==18 && new Gui().paint(2)==6,
                "real JVM original fixture mutated after refusal");
        System.out.println(
            "R530_REAL_JAVA8_VM_DUPLICATE_OWNER_DENIED_PASS "+
            "loader=foreign originalInputUnchanged=1");
        System.out.println(
            "R530_DISPOSABLE_JVM_NO_MINECRAFT_NO_INPUT_NO_NATIVE_ACTIONS_PASS");
        System.out.flush();
    }
    private R530ActualJvmPassiveTrial(){}
}
