package dev.slinkywinky.instrument;

import java.lang.instrument.ClassFileTransformer;
import java.lang.instrument.Instrumentation;
import java.security.ProtectionDomain;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * R528: finite, passive, two-class JVM retransformation transaction.
 *
 * Only an already-authenticated caller may use the returned copies.
 * This helper never defines a class, changes class bytes, intercepts
 * an input event, or publishes any gameplay permission.
 */
final class OriginalMousePassiveCapture {
    private static final int CAP=1000000;

    static byte[][] capture(Instrumentation inst,
            final Class<?> game,final Class<?> screen)throws Exception {
        if(inst==null || game==null || screen==null ||
           game==screen || game.getClassLoader()==null ||
           game.getClassLoader()!=screen.getClassLoader() ||
           !inst.isRetransformClassesSupported() ||
           !inst.isModifiableClass(game) ||
           !inst.isModifiableClass(screen))
            throw new IllegalStateException(
                "R528 invalid or unmodifiable original-class owners");

        final ClassLoader loader=game.getClassLoader();
        final String gameName=game.getName().replace('.','/');
        final String screenName=screen.getName().replace('.','/');
        final AtomicInteger gameSeen=new AtomicInteger();
        final AtomicInteger screenSeen=new AtomicInteger();
        final AtomicInteger invalidTarget=new AtomicInteger();
        final byte[][] captured=new byte[2][];
        final ClassFileTransformer observer=new ClassFileTransformer() {
            @Override public byte[] transform(ClassLoader owner,String name,
                    Class<?> type,ProtectionDomain domain,byte[] raw) {
                if(type!=game && type!=screen)return null;
                if(owner!=loader || name==null || raw==null ||
                   raw.length<32 || raw.length>CAP ||
                   (type==game && !gameName.equals(name)) ||
                   (type==screen && !screenName.equals(name))) {
                    invalidTarget.incrementAndGet();
                    return null;
                }
                if(type==game) {
                    if(gameSeen.incrementAndGet()==1)
                        captured[0]=raw.clone();
                } else {
                    if(screenSeen.incrementAndGet()==1)
                        captured[1]=raw.clone();
                }
                return null; // Strictly passive: NEVER mutate game bytecode.
            }
        };
        try {
            inst.addTransformer(observer,true);
        } catch(Throwable failure) {
            // Registration may have succeeded before throwing. The
            // instrumentation gate must remain locked in this case.
            throw new RendererLivePreflight.InspectorRemovalUncertain(
                "R528 passive observer registration uncertain",failure);
        }
        try {
            inst.retransformClasses(game,screen);
        } finally {
            // Even exceptions during retransformation must attempt
            // observer removal. An uncertain result is fail-closed.
            final boolean removed;
            try {removed=inst.removeTransformer(observer);}
            catch(Throwable failure) {
                throw new RendererLivePreflight.InspectorRemovalUncertain(
                    "R528 passive observer removal threw",failure);
            }
            if(!removed)
                throw new RendererLivePreflight.InspectorRemovalUncertain(
                    "R528 passive observer removal not confirmed");
        }
        if(invalidTarget.get()!=0 || gameSeen.get()!=1 ||
           screenSeen.get()!=1 || captured[0]==null ||
           captured[1]==null)
            throw new IllegalStateException(
                "R528 original loaded-class capture incomplete or ambiguous");
        return captured;
    }
    private OriginalMousePassiveCapture(){}
}
