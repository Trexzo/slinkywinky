package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * R1083: original obfuscated vanilla 1.8.9 left-click counter sampler.
 *
 * The calling original-client agent MUST first attest the exact Mojang JAR,
 * loaded class identity and actual original client-thread callsite. This
 * reflective shape check by itself is not a trusted source admission.
 *
 * No writer or native-control entry point exists here. Forge MCP/SRG field
 * aliases are intentionally NOT used: the original name is ave.ag:I.
 */
final class OriginalVanillaClickCounter189Port {
    static final class Sample {
        final long sequence;
        final int leftClickCounter;
        private Sample(long sequence,int counter) {
            this.sequence=sequence;
            this.leftClickCounter=counter;
        }
    }

    private static final int MAX_SAMPLES=128;
    private static final int MAX_COOLDOWN=10000;
    private final Thread owner=Thread.currentThread();
    private final Class<?> gameType;
    private final Method singleton;
    private final Field worldField,playerField,screenField,counterField;
    private final Object game,world,player;
    private long sequence;
    private boolean retired;

    private OriginalVanillaClickCounter189Port(Class<?> gameType,Method singleton,
            Field worldField,Field playerField,Field screenField,
            Field counterField,Object game,Object world,Object player) {
        this.gameType=gameType;
        this.singleton=singleton;
        this.worldField=worldField;
        this.playerField=playerField;
        this.screenField=screenField;
        this.counterField=counterField;
        this.game=game;
        this.world=world;
        this.player=player;
    }

    /**
     * Bind only after independent SHA-pinned original ave and game-thread
     * preflight. This method never opens a screen or changes a game field.
     */
    static OriginalVanillaClickCounter189Port bind(
            Class<?> gameType,ClassLoader loader)
            throws ReflectiveOperationException {
        if(gameType==null || loader==null ||
           !"ave".equals(gameType.getName()) ||
           gameType.getClassLoader()!=loader)
            throw new IllegalArgumentException("R1083 untrusted original owner");
        final Class<?> worldType=Class.forName("bdb",false,loader);
        final Class<?> playerType=Class.forName("bew",false,loader);
        final Class<?> screenType=Class.forName("axu",false,loader);
        if(worldType.getClassLoader()!=loader ||
           playerType.getClassLoader()!=loader ||
           screenType.getClassLoader()!=loader)
            throw new IllegalArgumentException("R1083 classloader mismatch");
        final Method singleton=gameType.getMethod("A");
        final Field worldField=gameType.getField("f");
        final Field playerField=gameType.getField("h");
        final Field screenField=gameType.getField("m");
        final Field counterField=gameType.getDeclaredField("ag");
        if(singleton.getDeclaringClass()!=gameType ||
           singleton.getReturnType()!=gameType ||
           singleton.getParameterTypes().length!=0 ||
           !Modifier.isStatic(singleton.getModifiers()) ||
           !Modifier.isPublic(singleton.getModifiers()) ||
           worldField.getDeclaringClass()!=gameType ||
           worldField.getType()!=worldType ||
           playerField.getDeclaringClass()!=gameType ||
           playerField.getType()!=playerType ||
           screenField.getDeclaringClass()!=gameType ||
           screenField.getType()!=screenType ||
           counterField.getDeclaringClass()!=gameType ||
           counterField.getType()!=Integer.TYPE ||
           Modifier.isStatic(worldField.getModifiers()) ||
           Modifier.isStatic(playerField.getModifiers()) ||
           Modifier.isStatic(screenField.getModifiers()) ||
           Modifier.isStatic(counterField.getModifiers()))
            throw new IllegalArgumentException("R1083 vanilla field ABI drift");
        counterField.setAccessible(true);
        final Object game=singleton.invoke(null);
        if(game==null || game.getClass()!=gameType ||
           screenField.get(game)!=null)
            throw new IllegalStateException("R1083 GUI or singleton unavailable");
        final Object world=worldField.get(game),player=playerField.get(game);
        if(world==null || player==null ||
           world.getClass()!=worldType || player.getClass()!=playerType)
            throw new IllegalStateException("R1083 original world/player absent");
        final int cooldown=counterField.getInt(game);
        if(cooldown<0 || cooldown>MAX_COOLDOWN)
            throw new IllegalStateException("R1083 invalid source counter");
        return new OriginalVanillaClickCounter189Port(gameType,singleton,
                worldField,playerField,screenField,counterField,
                game,world,player);
    }

    /** Source ownership is single-thread, single-world and single-GUI epoch. */
    Sample read() {
        if(retired || Thread.currentThread()!=owner ||
           sequence>=MAX_SAMPLES)
            throw new IllegalStateException("R1083 closed/foreign source sampler");
        try {
            if(singleton.invoke(null)!=game ||
               game.getClass()!=gameType ||
               worldField.get(game)!=world ||
               playerField.get(game)!=player ||
               screenField.get(game)!=null) {
                retired=true;
                throw new IllegalStateException("R1083 stale original owner");
            }
            final int observed=counterField.getInt(game);
            if(observed<0 || observed>MAX_COOLDOWN) {
                retired=true;
                throw new IllegalStateException("R1083 invalid original counter");
            }
            return new Sample(++sequence,observed);
        }catch(ReflectiveOperationException failure) {
            retired=true;
            throw new IllegalStateException(
                "R1083 original counter reflection failed",failure);
        }
    }

    void retire() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R1083 foreign retirement");
        retired=true;
    }
}
