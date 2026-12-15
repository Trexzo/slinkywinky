package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.security.CodeSource;

/**
 * Original vanilla Minecraft 1.8.9 client-side No Jump Delay action port.
 *
 * The source-admitted original ave class and same-loader bew -> pr
 * inheritance are required before access to the private pr.bn:I
 * (field_70773_bE, jumpTicks). The original player/world/GUI epoch
 * and game-thread owner are rechecked before EVERY write.
 *
 * This action never modifies a key, movement vector or network packet.
 * It has no Forge dependency. Original class SHA admission happens in
 * the caller, not by accepting just these obfuscated field names.
 */
final class OriginalVanillaJumpTicks189Port {
    private final Thread owner=Thread.currentThread();
    private final Class<?> gameType,worldType,playerType;
    private final Method singleton;
    private final Field worldField,playerField,screenField,jumpField;
    private final Object game,world,player;
    private boolean closed;
    private int writes,ticks;

    private OriginalVanillaJumpTicks189Port(Class<?> gameType,
            Class<?> worldType,Class<?> playerType,Method singleton,
            Field worldField,Field playerField,Field screenField,
            Field jumpField,Object game,Object world,Object player) {
        this.gameType=gameType;this.worldType=worldType;
        this.playerType=playerType;this.singleton=singleton;
        this.worldField=worldField;this.playerField=playerField;
        this.screenField=screenField;this.jumpField=jumpField;
        this.game=game;this.world=world;this.player=player;
    }

    private static void require(boolean good,String why) {
        if(!good)throw new IllegalStateException("R1241 "+why);
    }
    private static URL origin(Class<?> type) {
        final CodeSource cs=type.getProtectionDomain().getCodeSource();
        return cs==null?null:cs.getLocation();
    }
    static OriginalVanillaJumpTicks189Port bind(Class<?> gameType,
            ClassLoader originalLoader) throws ReflectiveOperationException {
        require(gameType!=null && originalLoader!=null &&
                "ave".equals(gameType.getName()) &&
                gameType.getClassLoader()==originalLoader,
                "original game owner missing");
        final Class<?> worldType=Class.forName("bdb",false,originalLoader);
        final Class<?> playerType=Class.forName("bew",false,originalLoader);
        final Class<?> livingType=Class.forName("pr",false,originalLoader);
        final Class<?> screenType=Class.forName("axu",false,originalLoader);
        require(worldType.getClassLoader()==originalLoader &&
                playerType.getClassLoader()==originalLoader &&
                livingType.getClassLoader()==originalLoader &&
                screenType.getClassLoader()==originalLoader &&
                livingType.isAssignableFrom(playerType) &&
                !livingType.isInterface() && !livingType.isEnum(),
                "original 1.8.9 type hierarchy changed");
        // Class source is already attested through ave; reject a mixed
        // source classloader or an independently supplied player class.
        final URL gameOrigin=origin(gameType);
        require(gameOrigin!=null &&
                gameOrigin.equals(origin(worldType)) &&
                gameOrigin.equals(origin(playerType)) &&
                gameOrigin.equals(origin(livingType)) &&
                gameOrigin.equals(origin(screenType)),
                "original 1.8.9 classes from different code sources");
        final Method singleton=gameType.getMethod("A");
        final Field world=gameType.getField("f");
        final Field player=gameType.getField("h");
        final Field screen=gameType.getField("m");
        final Field jump=livingType.getDeclaredField("bn");
        require(singleton.getDeclaringClass()==gameType &&
                singleton.getReturnType()==gameType &&
                Modifier.isPublic(singleton.getModifiers()) &&
                Modifier.isStatic(singleton.getModifiers()) &&
                singleton.getParameterTypes().length==0 &&
                world.getDeclaringClass()==gameType &&
                world.getType()==worldType &&
                player.getDeclaringClass()==gameType &&
                player.getType()==playerType &&
                screen.getDeclaringClass()==gameType &&
                screen.getType()==screenType &&
                publicInstance(world) && publicInstance(player) &&
                publicInstance(screen) &&
                jump.getDeclaringClass()==livingType &&
                jump.getType()==Integer.TYPE &&
                !Modifier.isStatic(jump.getModifiers()) &&
                !Modifier.isFinal(jump.getModifiers()),
                "original jumpTicks or game ABI changed");
        jump.setAccessible(true);
        final Object game=singleton.invoke(null);
        require(game!=null && game.getClass()==gameType &&
                screen.get(game)==null,
                "original game singleton/GUI not eligible");
        final Object w=world.get(game),p=player.get(game);
        require(w!=null && p!=null && w.getClass()==worldType &&
                p.getClass()==playerType,
                "original world/player not present");
        final int first=jump.getInt(p);
        require(first>=0 && first<=10,"original jumpTicks out of vanilla range");
        return new OriginalVanillaJumpTicks189Port(gameType,worldType,playerType,
            singleton,world,player,screen,jump,game,w,p);
    }
    private static boolean publicInstance(Field f) {
        return Modifier.isPublic(f.getModifiers()) &&
               !Modifier.isStatic(f.getModifiers());
    }
    /** Read-only validation of the SAME exact original world/player epoch
     * while both controller modules are OFF. A missing world or open
     * GUI retires the session before a subsequent enable can write.
     */
    synchronized void verifyEpoch() throws ReflectiveOperationException {
        require(!closed && Thread.currentThread()==owner,
                "foreign or retired source epoch");
        try {
            require(singleton.invoke(null)==game &&
                    game.getClass()==gameType &&
                    worldField.get(game)==world &&
                    playerField.get(game)==player &&
                    screenField.get(game)==null &&
                    world.getClass()==worldType &&
                    player.getClass()==playerType,
                    "original world/player/GUI changed while idle");
            final int value=jumpField.getInt(player);
            require(value>=0 && value<=10,
                    "original jumpTicks invalid while idle");
        }catch(ReflectiveOperationException error){
            closed=true;throw error;
        }catch(RuntimeException error){
            closed=true;throw error;
        }
    }

    /**
     * R1299: forbid a newly bound GUI-free native reader from inheriting
     * a different game/world/player epoch after an earlier GUI close.
     * Check the exact object identities on the original owning thread.
     */
    synchronized boolean matchesPreCloseEpoch(Object[] sourceEpoch) {
        if(sourceEpoch==null || sourceEpoch.length!=3 ||
           sourceEpoch[0]==null || sourceEpoch[1]==null ||
           sourceEpoch[2]==null)return false;
        try {
            verifyEpoch();
            return sourceEpoch[0]==game && sourceEpoch[1]==world &&
                   sourceEpoch[2]==player;
        }catch(ReflectiveOperationException | RuntimeException failure){
            return false;
        }
    }

    /** R1271: original-source primitive snapshot, never a game write. */
    synchronized int nativeCooldown() throws ReflectiveOperationException{
        verifyEpoch();
        return jumpField.getInt(player);
    }
    /** Returns 1 only when original cooldown was actually cleared. */
    synchronized int clearIfPositive() throws ReflectiveOperationException {
        require(!closed && Thread.currentThread()==owner,
                "foreign or retired jump writer");
        try {
            require(singleton.invoke(null)==game &&
                    game.getClass()==gameType &&
                    worldField.get(game)==world &&
                    playerField.get(game)==player &&
                    screenField.get(game)==null &&
                    world.getClass()==worldType &&
                    player.getClass()==playerType,
                    "original world/player/GUI changed");
            final int previous=jumpField.getInt(player);
            require(previous>=0 && previous<=10,
                    "original jumpTicks out of vanilla range");
            ++ticks;
            if(previous==0)return 0;
            // Precisely the original No Jump Delay cooldown action.
            jumpField.setInt(player,0);
            require(jumpField.getInt(player)==0,
                    "original jumpTicks zero readback missing");
            ++writes;
            return 1;
        }catch(ReflectiveOperationException error){
            closed=true;throw error;
        }catch(RuntimeException error){
            closed=true;throw error;
        }
    }
    synchronized void close() {
        require(Thread.currentThread()==owner,"foreign close");
        closed=true;
    }
    synchronized int writes(){return writes;}
    synchronized int ticks(){return ticks;}
    synchronized boolean closed(){return closed;}
}
