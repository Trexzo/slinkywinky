package dev.slinkywinky.instrument;

import dev.slinkywinky.NoHurtCamFieldActions;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * R469: narrow native-vanilla 1.8.9 maxHurtTime field port.
 *
 * The original Mojang `ave` class and its loader MUST have been admitted by
 * the existing SHA-pinned instrumentation preflight before bind() is called.
 * This class does not install a hook, select a module, or decide when it may
 * write; NoHurtCamFieldActions must independently own an authorized pre-
 * renderer callback, and must restore its lease before world replacement.
 * No object is sent to JNI, WGL or an external renderer.
 */
public final class OriginalNoHurtCam189Port implements NoHurtCamFieldActions.Port {
    private final Thread owner=Thread.currentThread();
    private final Class<?> gameClass;
    private final Method singleton;
    private final Field worldField,playerField,maxHurtTime;
    private final Object game,world,player;

    private OriginalNoHurtCam189Port(Class<?> gameClass,Method singleton,
            Field worldField,Field playerField,Field maxHurtTime,
            Object game,Object world,Object player) {
        this.gameClass=gameClass;
        this.singleton=singleton;
        this.worldField=worldField;
        this.playerField=playerField;
        this.maxHurtTime=maxHurtTime;
        this.game=game;this.world=world;this.player=player;
    }

    /**
     * Only the caller with independently PINNED ORIGINAL ave bytes may invoke
     * this. Shape admission alone is not class-provenance authentication.
     */
    public static OriginalNoHurtCam189Port bind(
            Class<?> admittedGame,ClassLoader admittedLoader)
            throws ReflectiveOperationException {
        if(admittedGame==null || admittedLoader==null ||
           !"ave".equals(admittedGame.getName()) ||
           admittedGame.getClassLoader()!=admittedLoader)
            throw new IllegalArgumentException("Unadmitted vanilla owner/loader");
        final Class<?> playerType=Class.forName("bew",false,admittedLoader);
        final Class<?> livingType=Class.forName("pr",false,admittedLoader);
        if(playerType.getClassLoader()!=admittedLoader ||
           livingType.getClassLoader()!=admittedLoader ||
           !livingType.isAssignableFrom(playerType))
            throw new IllegalArgumentException("Invalid vanilla 1.8.9 player inheritance");
        final Method singleton=admittedGame.getMethod("A");
        final Field worldField=admittedGame.getField("f");
        final Field playerField=admittedGame.getField("h");
        final Field maxHurtTime=livingType.getDeclaredField("av");
        if(!Modifier.isPublic(singleton.getModifiers()) ||
           !Modifier.isStatic(singleton.getModifiers()) ||
           singleton.getReturnType()!=admittedGame ||
           singleton.getParameterTypes().length!=0 ||
           worldField.getDeclaringClass()!=admittedGame ||
           playerField.getDeclaringClass()!=admittedGame ||
           Modifier.isStatic(worldField.getModifiers()) ||
           Modifier.isStatic(playerField.getModifiers()) ||
           !Modifier.isPublic(worldField.getModifiers()) ||
           !Modifier.isPublic(playerField.getModifiers()) ||
           playerField.getType()!=playerType ||
           maxHurtTime.getType()!=Integer.TYPE ||
           !Modifier.isPublic(maxHurtTime.getModifiers()) ||
           Modifier.isStatic(maxHurtTime.getModifiers()))
            throw new IllegalArgumentException("Original No Hurt Cam field shape mismatch");
        final Object game=singleton.invoke(null);
        if(game==null || game.getClass()!=admittedGame)
            throw new IllegalStateException("Original Minecraft singleton identity changed");
        final Object world=worldField.get(game);
        final Object player=playerField.get(game);
        if(world==null || player==null || player.getClass()!=playerType)
            throw new IllegalStateException("Original live world/player not admitted");
        final int value=maxHurtTime.getInt(player);
        if(value<0)throw new IllegalStateException("Negative original maxHurtTime");
        return new OriginalNoHurtCam189Port(admittedGame,singleton,
            worldField,playerField,maxHurtTime,game,world,player);
    }

    /**
     * R470: RESTORATION-ONLY capability pinned to the original old player.
     * Live reads/writes still reject a swapped world, but our previously
     * written MAX sentinel must be restored on that old player.
     * Only a previously admitted owner may pass this to actions.close().
     */
    public NoHurtCamFieldActions.Port restorationPort() {
        checkOwner();
        return new NoHurtCamFieldActions.Port() {
            @Override public Object worldIdentity(){checkOwner();return world;}
            @Override public Object playerIdentity(){checkOwner();return player;}
            @Override public int readMaxHurtTime() {
                checkOwner();
                try {
                    int value=maxHurtTime.getInt(player);
                    if(value<0)throw new IllegalStateException("Negative old maxHurtTime");
                    return value;
                }catch(IllegalAccessException error){
                    throw new IllegalStateException("Old No Hurt Cam read refused",error);
                }
            }
            @Override public void writeMaxHurtTime(int value) {
                checkOwner();
                // This lease cannot write another sentinel or target the
                // newly installed game player.
                if(value<0 || value==Integer.MAX_VALUE)
                    throw new IllegalArgumentException("Invalid restoration-only value");
                try {maxHurtTime.setInt(player,value);}
                catch(IllegalAccessException error){
                    throw new IllegalStateException("Old No Hurt Cam restore refused",error);
                }
            }
        };
    }

    private void checkOwner(){
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("Foreign original No Hurt Cam callback");
    }

    /** The identity is deliberately strong only for a bounded render lease;
     * callers must release NoHurtCamFieldActions before dropping this Port.
     */
    private void checkOwnerAndEpoch() {
        checkOwner();
        try {
            final Object current=singleton.invoke(null);
            if(current!=game || current==null ||
               current.getClass()!=gameClass ||
               worldField.get(current)!=world ||
               playerField.get(current)!=player)
                throw new IllegalStateException(
                    "Stale original world/player; old restoration required");
        } catch(ReflectiveOperationException reflectionFailure) {
            throw new IllegalStateException(
                "Original No Hurt Cam source binding unavailable",reflectionFailure);
        }
    }

    @Override public Object worldIdentity() {
        checkOwnerAndEpoch();
        return world;
    }
    @Override public Object playerIdentity() {
        checkOwnerAndEpoch();
        return player;
    }
    @Override public int readMaxHurtTime() {
        checkOwnerAndEpoch();
        try {
            final int value=maxHurtTime.getInt(player);
            if(value<0)throw new IllegalStateException("Negative maxHurtTime");
            return value;
        }catch(IllegalAccessException error){
            throw new IllegalStateException("No Hurt Cam source read refused",error);
        }
    }
    @Override public void writeMaxHurtTime(int value) {
        checkOwnerAndEpoch();
        if(value<0)throw new IllegalArgumentException("Negative maxHurtTime write");
        try { maxHurtTime.setInt(player,value); }
        catch(IllegalAccessException error){
            throw new IllegalStateException("No Hurt Cam source write refused",error);
        }
    }
}
