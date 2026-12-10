package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.net.URL;
import java.security.CodeSource;

/**
 * R1250 same-original-tick companion to R1241 No Jump Delay.
 *
 * Pinned original 1.8.9 source shapes:
 * ave.A()Lave; ave.f:Lbdb; ave.h:Lbew; ave.m:Laxu;
 * bew.b:Lbeu; beu.b:F (forward);
 * EntityPlayer wn.bS()Z (item use);
 * base Entity pk.aw()Z (isSprinting) / pk.d(Z)V (setSprinting).
 * This source candidate never synthesizes movement/key/network packets
 * and never writes sprint=false. Not proof of original Slinky parity.
 */
final class OriginalVanillaSprint189Port {
    private final Thread owner=Thread.currentThread();
    private final Class<?> gameType,worldType,playerType,inputType;
    private final Method singleton,usingItem,isSprinting,setSprinting;
    private final Field worldField,playerField,screenField,inputField,forwardField;
    private final Object game,world,player;
    private boolean closed;
    private int ticks,writes,skipped;

    private OriginalVanillaSprint189Port(Class<?> gameType,Class<?> worldType,
            Class<?> playerType,Class<?> inputType,Method singleton,
            Method usingItem,Method isSprinting,Method setSprinting,
            Field worldField,Field playerField,Field screenField,
            Field inputField,Field forwardField,Object game,Object world,
            Object player){
        this.gameType=gameType;this.worldType=worldType;
        this.playerType=playerType;this.inputType=inputType;
        this.singleton=singleton;this.usingItem=usingItem;
        this.isSprinting=isSprinting;this.setSprinting=setSprinting;
        this.worldField=worldField;this.playerField=playerField;
        this.screenField=screenField;this.inputField=inputField;
        this.forwardField=forwardField;this.game=game;this.world=world;
        this.player=player;
    }
    private static void require(boolean valid,String why){
        if(!valid)throw new IllegalStateException("R1250 "+why);
    }
    private static URL origin(Class<?> type){
        CodeSource src=type.getProtectionDomain().getCodeSource();
        return src==null?null:src.getLocation();
    }
    private static boolean publicField(Field f){
        return Modifier.isPublic(f.getModifiers()) &&
               !Modifier.isStatic(f.getModifiers());
    }
    static OriginalVanillaSprint189Port bind(Class<?> gameType,
            ClassLoader loader)throws ReflectiveOperationException{
        require(gameType!=null && loader!=null &&
                "ave".equals(gameType.getName()) &&
                gameType.getClassLoader()==loader,
                "original game owner missing");
        final Class<?> worldType=Class.forName("bdb",false,loader);
        final Class<?> playerType=Class.forName("bew",false,loader);
        final Class<?> baseEntity=Class.forName("pk",false,loader);
        final Class<?> basePlayer=Class.forName("wn",false,loader);
        final Class<?> inputType=Class.forName("beu",false,loader);
        final Class<?> screenType=Class.forName("axu",false,loader);
        final URL gameOrigin=origin(gameType);
        require(gameOrigin!=null &&
                gameOrigin.equals(origin(worldType)) &&
                gameOrigin.equals(origin(playerType)) &&
                gameOrigin.equals(origin(baseEntity)) &&
                gameOrigin.equals(origin(basePlayer)) &&
                gameOrigin.equals(origin(inputType)) &&
                gameOrigin.equals(origin(screenType)) &&
                worldType.getClassLoader()==loader &&
                playerType.getClassLoader()==loader &&
                baseEntity.getClassLoader()==loader &&
                basePlayer.getClassLoader()==loader &&
                inputType.getClassLoader()==loader &&
                screenType.getClassLoader()==loader &&
                baseEntity.isAssignableFrom(basePlayer) &&
                basePlayer.isAssignableFrom(playerType),
                "original player or code source changed");
        final Method singleton=gameType.getMethod("A");
        final Field world=gameType.getField("f");
        final Field player=gameType.getField("h");
        final Field screen=gameType.getField("m");
        final Field movement=playerType.getDeclaredField("b");
        final Field forward=inputType.getDeclaredField("b");
        final Method use=basePlayer.getDeclaredMethod("bS");
        final Method sprint=baseEntity.getDeclaredMethod("aw");
        final Method set=baseEntity.getDeclaredMethod("d",Boolean.TYPE);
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
                publicField(world) && publicField(player) && publicField(screen) &&
                movement.getType()==inputType &&
                movement.getDeclaringClass()==playerType &&
                publicField(movement) &&
                forward.getDeclaringClass()==inputType &&
                forward.getType()==Float.TYPE && publicField(forward) &&
                use.getDeclaringClass()==basePlayer &&
                use.getReturnType()==Boolean.TYPE &&
                use.getParameterTypes().length==0 &&
                Modifier.isPublic(use.getModifiers()) &&
                !Modifier.isStatic(use.getModifiers()) &&
                sprint.getDeclaringClass()==baseEntity &&
                sprint.getReturnType()==Boolean.TYPE &&
                sprint.getParameterTypes().length==0 &&
                Modifier.isPublic(sprint.getModifiers()) &&
                !Modifier.isStatic(sprint.getModifiers()) &&
                set.getDeclaringClass()==baseEntity &&
                set.getReturnType()==Void.TYPE &&
                set.getParameterTypes().length==1 &&
                Modifier.isPublic(set.getModifiers()) &&
                !Modifier.isStatic(set.getModifiers()),
                "original sprint action ABI changed");
        final Object game=singleton.invoke(null);
        require(game!=null && game.getClass()==gameType &&
                screen.get(game)==null,
                "original game/screen unavailable");
        final Object w=world.get(game),p=player.get(game);
        require(w!=null && w.getClass()==worldType &&
                p!=null && p.getClass()==playerType,
                "original world/player missing");
        return new OriginalVanillaSprint189Port(
            gameType,worldType,playerType,inputType,singleton,use,sprint,set,
            world,player,screen,movement,forward,game,w,p);
    }

    /**
     * R1263: source-thread, read-only Sprint preflight. In a combined
     * session this MUST finish before the separate jump cooldown field
     * is touched, so a missing movement binding or invalid float cannot
     * cause a partial multi-module tick.
     *
     * This is not a reservation on mutable game fields; action calls
     * independently re-check their own source just before writing.
     */
    synchronized void verifyEpoch()throws ReflectiveOperationException{
        require(!closed && Thread.currentThread()==owner,
                "foreign or retired Sprint preflight");
        try{
            require(singleton.invoke(null)==game &&
                    game.getClass()==gameType &&
                    worldField.get(game)==world &&
                    playerField.get(game)==player &&
                    screenField.get(game)==null &&
                    world.getClass()==worldType &&
                    player.getClass()==playerType,
                    "Sprint preflight world/player/GUI changed");
            final Object input=inputField.get(player);
            require(input!=null && input.getClass()==inputType,
                    "Sprint preflight movement unavailable");
            final float forward=forwardField.getFloat(input);
            require(Float.isFinite(forward) && forward>=-1.0F &&
                    forward<=1.0F,
                    "Sprint preflight invalid movement");
            final Object itemUse=usingItem.invoke(player);
            final Object current=isSprinting.invoke(player);
            require(itemUse instanceof Boolean && current instanceof Boolean,
                    "Sprint preflight state readback invalid");
        }catch(ReflectiveOperationException error){
            closed=true;throw error;
        }catch(RuntimeException error){
            closed=true;throw error;
        }
    }

    /** R1271 source-only primitive observation for native owner. */
    synchronized float[] nativeSource() throws ReflectiveOperationException{
        verifyEpoch();
        final Object input=inputField.get(player);
        final Object using=usingItem.invoke(player);
        final Object current=isSprinting.invoke(player);
        if(!(using instanceof Boolean) || !(current instanceof Boolean))
            throw new IllegalStateException("R1271 invalid Sprint source");
        return new float[]{forwardField.getFloat(input),
            Boolean.TRUE.equals(using)?1.0F:0.0F,
            Boolean.TRUE.equals(current)?1.0F:0.0F};
    }
    /** Source-thread action only. Returns 1 on confirmed state transition. */
    synchronized int sprintIfForwardAndFree()throws ReflectiveOperationException{
        require(!closed && Thread.currentThread()==owner,
                "foreign source game tick");
        try{
            require(singleton.invoke(null)==game &&
                    game.getClass()==gameType &&
                    worldField.get(game)==world &&
                    playerField.get(game)==player &&
                    screenField.get(game)==null &&
                    world.getClass()==worldType &&
                    player.getClass()==playerType,
                    "original world/player/GUI epoch changed");
            final Object input=inputField.get(player);
            require(input!=null && input.getClass()==inputType,
                    "original movement input missing");
            final float forward=forwardField.getFloat(input);
            require(Float.isFinite(forward) && forward>=-1.0F &&
                    forward<=1.0F,
                    "original movement input invalid");
            final Object itemUse=usingItem.invoke(player);
            final Object current=isSprinting.invoke(player);
            require(itemUse instanceof Boolean && current instanceof Boolean,
                    "original item/sprint readback invalid");
            ++ticks;
            if(forward<0.8F ||
               ((Boolean)itemUse).booleanValue() ||
               ((Boolean)current).booleanValue()){
                ++skipped;return 0;
            }
            // Only a positive sprint edge is permitted. Vanilla still
            // owns subsequent movement, packet sync and sprint stopping.
            setSprinting.invoke(player,Boolean.TRUE);
            require(Boolean.TRUE.equals(isSprinting.invoke(player)),
                    "original sprint true readback missing");
            ++writes;
            return 1;
        }catch(ReflectiveOperationException error){
            closed=true;throw error;
        }catch(RuntimeException error){
            closed=true;throw error;
        }
    }
    synchronized int ticks(){return ticks;}
    synchronized int writes(){return writes;}
    synchronized int skipped(){return skipped;}
    synchronized boolean closed(){return closed;}
}
