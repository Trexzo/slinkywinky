package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * R1114: dormant ORIGINAL vanilla 1.8.9 No Hit Delay field-action port.
 *
 * Not a module or runtime hook. There is intentionally no call to this class
 * from InstrumentationProbe, AttachMain or the native owner. An independent
 * authenticated mouse press and native R536 event-14 decision are still
 * required before a future, explicitly consented original-runtime action.
 *
 * Executable source-shaped Java 8 fixtures can validate the exact ave.ag:I
 * transaction and lifecycle without executing or modifying Minecraft.
 */
final class OriginalVanillaNoHitDelay189FieldTrial {
    static final class NativeDecision {
        final long sourceGeneration,nativeGeneration,sourceSequence;
        final boolean isolated,primaryPress,localWorld,requested,active,
            admitted,clearCounter,swingArm;
        NativeDecision(long generation,long fromNative,long sequence,
                boolean explicitIsolatedTrial,boolean actualPrimaryPress,
                boolean singleplayer,boolean nativeRequested,
                boolean nativeActive,boolean nativeAdmitted,
                boolean nativeClear,boolean nativeSwing) {
            sourceGeneration=generation;
            nativeGeneration=fromNative;
            sourceSequence=sequence;
            isolated=explicitIsolatedTrial;
            primaryPress=actualPrimaryPress;
            localWorld=singleplayer;
            requested=nativeRequested;
            active=nativeActive;
            admitted=nativeAdmitted;
            clearCounter=nativeClear;
            swingArm=nativeSwing;
        }
    }

    static final class Receipt {
        final long generation,sequence;
        final int before,after;
        Receipt(long g,long s,int b,int a) {
            generation=g;sequence=s;before=b;after=a;
        }
    }

    private static final int MAX_WRITES=8,MAX_COOLDOWN=10000;
    private final Thread owner=Thread.currentThread();
    private final Class<?> gameType;
    private final Object game,world,player;
    private final Method singleton;
    private final Field worldField,playerField,screenField,counterField;
    private long admittedGeneration,lastSequence;
    private int writes;
    private boolean retired;

    private OriginalVanillaNoHitDelay189FieldTrial(
            Class<?> type,Object game,Object world,Object player,Method singleton,
            Field worldField,Field playerField,Field screenField,Field counterField) {
        this.gameType=type;
        this.game=game;this.world=world;this.player=player;
        this.singleton=singleton;
        this.worldField=worldField;this.playerField=playerField;
        this.screenField=screenField;this.counterField=counterField;
    }

    /** Source-shape admission only; never called from a production game mode. */
    static OriginalVanillaNoHitDelay189FieldTrial bindForIsolatedTrial(
            Class<?> type,ClassLoader loader,boolean explicitIsolatedTrial)
            throws ReflectiveOperationException {
        if(!explicitIsolatedTrial || type==null || loader==null ||
           !"ave".equals(type.getName()) || type.getClassLoader()!=loader)
            throw new IllegalArgumentException("R1114 no isolated original trial admission");
        final Class<?> worldType=Class.forName("bdb",false,loader);
        final Class<?> playerType=Class.forName("bew",false,loader);
        final Class<?> screenType=Class.forName("axu",false,loader);
        if(worldType.getClassLoader()!=loader ||
           playerType.getClassLoader()!=loader ||
           screenType.getClassLoader()!=loader)
            throw new IllegalArgumentException("R1114 foreign original classloader");
        final Method singleton=type.getMethod("A");
        final Field world=type.getField("f"),player=type.getField("h"),
            screen=type.getField("m"),counter=type.getDeclaredField("ag");
        if(singleton.getDeclaringClass()!=type ||
           singleton.getReturnType()!=type ||
           singleton.getParameterTypes().length!=0 ||
           !Modifier.isStatic(singleton.getModifiers()) ||
           !Modifier.isPublic(singleton.getModifiers()) ||
           world.getDeclaringClass()!=type || world.getType()!=worldType ||
           player.getDeclaringClass()!=type || player.getType()!=playerType ||
           screen.getDeclaringClass()!=type || screen.getType()!=screenType ||
           counter.getDeclaringClass()!=type ||
           counter.getType()!=Integer.TYPE ||
           Modifier.isStatic(world.getModifiers()) ||
           Modifier.isStatic(player.getModifiers()) ||
           Modifier.isStatic(screen.getModifiers()) ||
           Modifier.isStatic(counter.getModifiers()))
            throw new IllegalArgumentException("R1114 original client ABI mismatch");
        counter.setAccessible(true);
        final Object game=singleton.invoke(null);
        if(game==null || game.getClass()!=type || screen.get(game)!=null)
            throw new IllegalStateException("R1114 original game/GUI not eligible");
        final Object w=world.get(game),p=player.get(game);
        if(w==null || p==null || w.getClass()!=worldType || p.getClass()!=playerType)
            throw new IllegalStateException("R1114 world/player source absent");
        if(counter.getInt(game)<0 || counter.getInt(game)>MAX_COOLDOWN)
            throw new IllegalStateException("R1114 invalid source cooldown");
        return new OriginalVanillaNoHitDelay189FieldTrial(
            type,game,w,p,singleton,world,player,screen,counter);
    }

    /**
     * Isolated fixtures supply independently validated native/source facts.
     * This is intentionally NOT called from an original-client mouse callback:
     * normal ave.aw()V return alone is NOT an authenticated physical press.
     */
    Receipt clearExact(NativeDecision decision,int observedBefore)
            throws ReflectiveOperationException {
        if(retired || Thread.currentThread()!=owner)
            throw new IllegalStateException("R1114 closed or foreign source write");
        if(decision==null || !decision.isolated || !decision.primaryPress ||
           !decision.localWorld || !decision.requested || !decision.active ||
           !decision.admitted || !decision.clearCounter || decision.swingArm ||
           decision.sourceGeneration<=0 ||
           decision.nativeGeneration!=decision.sourceGeneration ||
           decision.sourceSequence<=0 ||
           decision.sourceGeneration<admittedGeneration ||
           (admittedGeneration>0 &&
            decision.sourceGeneration!=admittedGeneration) ||
           decision.sourceSequence<=lastSequence ||
           writes>=MAX_WRITES || observedBefore<=0 ||
           observedBefore>MAX_COOLDOWN) {
            retired=true; // Never reuse an ambiguous trial after an action denial.
            throw new IllegalStateException("R1114 original native/source action denied");
        }
        try {
            if(singleton.invoke(null)!=game || game.getClass()!=gameType ||
               worldField.get(game)!=world || playerField.get(game)!=player ||
               screenField.get(game)!=null) {
                retired=true;
                throw new IllegalStateException("R1114 original owner epoch changed");
            }
            final int sourceValue=counterField.getInt(game);
            if(sourceValue!=observedBefore) {
                retired=true;
                throw new IllegalStateException("R1114 original cooldown changed before native write");
            }
            // Only isolated-trial positive transaction, with source/native
            // identity, exact value and owner thread established above.
            counterField.setInt(game,0);
            final int after=counterField.getInt(game);
            if(after!=0) {
                retired=true;
                throw new IllegalStateException("R1114 original field readback refused");
            }
            admittedGeneration=decision.sourceGeneration;
            lastSequence=decision.sourceSequence;
            ++writes;
            return new Receipt(admittedGeneration,lastSequence,sourceValue,after);
        }catch(ReflectiveOperationException failure) {
            retired=true;
            throw failure;
        }
    }

    void retire() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R1114 foreign source retirement");
        retired=true;
    }
    int writes() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R1114 foreign readback");
        return writes;
    }
}
