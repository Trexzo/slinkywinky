package dev.slinkywinky.instrument;

import java.lang.instrument.Instrumentation;
import java.net.URL;
import java.security.CodeSource;
import java.security.ProtectionDomain;

/**
 * R529: read-only, one-shot admission session around the R527/R528
 * original Minecraft mouse-polling capture.
 *
 * The previously R502-admitted owner classes must remain the unique
 * already-loaded identities, same loader and same source location
 * BEFORE capture, AFTER removal, and AFTER bytecode validation.
 *
 * This does NOT establish real hardware input or module permission.
 */
final class OriginalMouseAdmissionSessionFence {
    static final class Session {
        final Class<?> game,screen;
        final ClassLoader loader;
        final String sourceLocation;
        final Thread admittingThread;
        int phase;
        Session(Class<?> game,Class<?> screen,ClassLoader loader,
                String sourceLocation) {
            this.game=game;this.screen=screen;this.loader=loader;
            this.sourceLocation=sourceLocation;
            this.admittingThread=Thread.currentThread();
        }

        private void verify(Instrumentation inst) {
            require(Thread.currentThread()==admittingThread,
                    "admission moved to foreign JVM thread");
            require(inst!=null && inst.isRetransformClassesSupported() &&
                    inst.isModifiableClass(game) &&
                    inst.isModifiableClass(screen),
                    "retransformation or original class lost modifiability");
            require(game.getClassLoader()==loader &&
                    screen.getClassLoader()==loader &&
                    loader!=null,
                    "loaded original input owner classloader changed");
            require(sourceLocation.equals(sourceUrl(game)) &&
                    sourceLocation.equals(sourceUrl(screen)),
                    "loaded game and GUI classes no longer share source");
            final Class<?>[] classes=inst.getAllLoadedClasses();
            require(classes!=null && classes.length>0,
                    "empty loaded JVM class inventory");
            int gameMatches=0,screenMatches=0;
            for(Class<?> type:classes) {
                if(type==null)continue;
                if(game.getName().equals(type.getName())) {
                    require(type==game,
                        "foreign duplicate original game class loaded");
                    ++gameMatches;
                }
                if(screen.getName().equals(type.getName())) {
                    require(type==screen,
                        "foreign duplicate original GUI class loaded");
                    ++screenMatches;
                }
            }
            require(gameMatches==1 && screenMatches==1,
                    "original loaded class identity missing or repeated");
        }

        void afterCapture(Instrumentation inst) {
            require(phase==0,"capture phase replay or out-of-order");
            verify(inst);
            phase=1;
        }
        void afterValidation(Instrumentation inst) {
            require(phase==1,"validation phase replay or out-of-order");
            verify(inst);
            phase=2; // Fully read-only, never an action authorization.
        }
        boolean verifiedReadOnly() {
            return phase==2 && Thread.currentThread()==admittingThread;
        }
    }

    private static String sourceUrl(Class<?> type) {
        try {
            final ProtectionDomain domain=type.getProtectionDomain();
            final CodeSource source=domain==null?null:domain.getCodeSource();
            final URL url=source==null?null:source.getLocation();
            return url==null?null:url.toExternalForm();
        }catch(SecurityException unavailable){return null;}
    }
    private static void require(boolean good,String reason) {
        if(!good)throw new IllegalStateException("R529 "+reason);
    }
    static Session begin(Instrumentation inst,Class<?> game,
                         Class<?> screen) {
        require(game!=null && screen!=null && game!=screen,
                "same or missing original class owners");
        final ClassLoader loader=game.getClassLoader();
        require(loader!=null && loader==screen.getClassLoader(),
                "original game and GUI classloader mismatch");
        final String source=sourceUrl(game);
        require(source!=null && source.equals(sourceUrl(screen)),
                "original game and GUI code sources differ");
        final Session session=new Session(game,screen,loader,source);
        session.verify(inst);
        return session;
    }
    private OriginalMouseAdmissionSessionFence(){}
}
