package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

/**
 * R486: dormant original-vanilla GuiScreen owner transaction.
 *
 * The caller must independently verify original source SHA and enter on
 * the real client thread. Reflection alone never authenticates a game.
 * No production hook invokes bind(), open(), or closeOwned().
 */
public final class OriginalVanillaScreenOwnerPort {
    private final Thread owner=Thread.currentThread();
    private final Class<?> gameType,screenType,admittedOwnedScreenType;
    private final Method singleton,display;
    private final Field current,world,player,guiWidth,guiHeight;
    private final Object game;
    private Object openedScreen;
    // R488: strong references exist only while this finite cleanup lease
    // remains unresolved; input authority additionally requires the SAME
    // in-world player epoch as the original successful screen open.
    private Object openedWorld,openedPlayer;
    private boolean started,retired;
    // R518: exact original class-field ABI, read only on the owner tick.
    private OriginalVanillaSprintMovementReader movementReader;
    // R519: original key binding observes only in-game memory state.
    private OriginalVanillaSprintKeyReader sprintKeyReader;
    // R520 authentic original EntityPlayer wn.bS()Z item-use source.
    private OriginalVanillaItemUseReader itemUseReader;

    private OriginalVanillaScreenOwnerPort(Class<?> g,Class<?> s,
            Class<?> ownedScreenType,Method getter,Method open,
            Field active,Field world,Field player,
            Field guiWidth,Field guiHeight,Object singletonGame) {
        gameType=g;screenType=s;admittedOwnedScreenType=ownedScreenType;
        singleton=getter;display=open;
        current=active;this.world=world;this.player=player;
        this.guiWidth=guiWidth;this.guiHeight=guiHeight;
        game=singletonGame;
    }

    /**
     * R491: the original-client admission must supply the EXACT trusted
     * first-party screen class identity. Classloader membership alone
     * cannot distinguish our UI from arbitrary third-party GuiScreens.
     * Bytecode/source SHA and client-thread admission remain external.
     */
    static OriginalVanillaScreenOwnerPort bind(
            Class<?> game,ClassLoader loader,Class<?> ownedScreenType)
            throws ReflectiveOperationException {
        if(game==null || loader==null || !"ave".equals(game.getName()) ||
           game.getClassLoader()!=loader)
            throw new IllegalArgumentException("Unadmitted vanilla loader");
        final Class<?> screen=Class.forName("axu",false,loader);
        if(screen.getClassLoader()!=loader)throw new IllegalArgumentException("Wrong screen loader");
        if(ownedScreenType==null || ownedScreenType==screen ||
           ownedScreenType.getSuperclass()!=screen ||
           ownedScreenType.getClassLoader()!=loader ||
           Modifier.isAbstract(ownedScreenType.getModifiers()) ||
           Class.forName(ownedScreenType.getName(),false,loader)!=ownedScreenType)
            throw new IllegalArgumentException("Unadmitted first-party screen identity");
        final Method getter=game.getMethod("A");
        final Method open=game.getMethod("a",screen);
        final Field current=game.getField("m");
        final Field world=game.getField("f");
        final Field player=game.getField("h");
        // R508: obfuscated original GuiScreen's scaled width/height.
        // Reflection is still gated by the already-pinned loaded class.
        final Field guiWidth=screen.getField("l");
        final Field guiHeight=screen.getField("m");
        if(!Modifier.isPublic(getter.getModifiers()) ||
           !Modifier.isStatic(getter.getModifiers()) ||
           getter.getReturnType()!=game || getter.getParameterTypes().length!=0 ||
           !Modifier.isPublic(open.getModifiers()) ||
           Modifier.isStatic(open.getModifiers()) ||
           open.getReturnType()!=Void.TYPE ||
           current.getDeclaringClass()!=game || current.getType()!=screen ||
           !Modifier.isPublic(current.getModifiers()) ||
           Modifier.isStatic(current.getModifiers()) ||
           world.getDeclaringClass()!=game || player.getDeclaringClass()!=game ||
           !Modifier.isPublic(world.getModifiers()) ||
           !Modifier.isPublic(player.getModifiers()) ||
           Modifier.isStatic(world.getModifiers()) ||
           Modifier.isStatic(player.getModifiers()) ||
           guiWidth.getDeclaringClass()!=screen ||
           guiHeight.getDeclaringClass()!=screen ||
           guiWidth.getType()!=Integer.TYPE ||
           guiHeight.getType()!=Integer.TYPE ||
           !Modifier.isPublic(guiWidth.getModifiers()) ||
           !Modifier.isPublic(guiHeight.getModifiers()) ||
           Modifier.isStatic(guiWidth.getModifiers()) ||
           Modifier.isStatic(guiHeight.getModifiers()))
            throw new IllegalArgumentException("Vanilla GuiScreen shape mismatch");
        final Object singletonGame=getter.invoke(null);
        if(singletonGame==null || singletonGame.getClass()!=game)
            throw new IllegalStateException("Vanilla singleton changed");
        return new OriginalVanillaScreenOwnerPort(
            game,screen,ownedScreenType,getter,open,
            current,world,player,guiWidth,guiHeight,singletonGame);
    }

    private boolean onOwner() {
        if(Thread.currentThread()!=owner)return false;
        try {return singleton.invoke(null)==game && game.getClass()==gameType;}
        catch(Throwable failure){return false;}
    }

    /**
     * Exactly one custom subclass in the admitted loader, and only from a
     * verified in-world, screen-free state. No native input events are used.
     */
    boolean open(Object candidate) {
        if(!onOwner() || started || retired || candidate==null ||
           candidate.getClass()!=admittedOwnedScreenType ||
           !screenType.isInstance(candidate))
            return false;
        try {
            if(current.get(game)!=null)return false;
            final Object sourceWorld=world.get(game);
            final Object sourcePlayer=player.get(game);
            if(sourceWorld==null || sourcePlayer==null)return false;
            // Keep cleanup identity BEFORE original code can mutate m.
            started=true;
            openedScreen=candidate;
            openedWorld=sourceWorld;
            openedPlayer=sourcePlayer;
            display.invoke(game,candidate);
            // Display code is allowed to change world/GUI context. A
            // successful method return alone grants NO action authority.
            return current.get(game)==candidate &&
                   world.get(game)==openedWorld &&
                   player.get(game)==openedPlayer;
        }catch(Throwable failedOpen){return false;}
    }

    /** Release only our own screen. Never clobber a later vanilla screen. */
    boolean closeOwned() {
        if(!onOwner() || retired || !started)return false;
        try {
            if(current.get(game)!=openedScreen) {
                retired=true;
                OriginalVanillaGuiEventBridge.retireIfOwner(this);
                openedScreen=openedWorld=openedPlayer=null;
                if(movementReader!=null)movementReader.retire();
                movementReader=null;
                if(sprintKeyReader!=null)sprintKeyReader.retire();
                sprintKeyReader=null;
                if(itemUseReader!=null)itemUseReader.retire();
                itemUseReader=null;
                return false;
            }
            display.invoke(game,new Object[]{null});
            // R489: a(null) may legitimately open a different original
            // vanilla screen (e.g. main menu after a disconnect). The
            // completion condition is that OUR exact screen is no longer
            // current, not that vanilla returned a null GUI field.
            // If vanilla kept our screen current, retain the cleanup lease
            // and allow the same owner thread to retry.
            if(current.get(game)==openedScreen)return false;
            retired=true;
            OriginalVanillaGuiEventBridge.retireIfOwner(this);
            openedScreen=openedWorld=openedPlayer=null;
            if(movementReader!=null)movementReader.retire();
            movementReader=null;
            if(sprintKeyReader!=null)sprintKeyReader.retire();
            sprintKeyReader=null;
            if(itemUseReader!=null)itemUseReader.retire();
            itemUseReader=null;
            return true;
        }catch(Throwable failedClose){return false;}
    }

    /**
     * R1299: capture same-callback identities for post-close zero-mask
     * source review. No JNI transfer, static retention or future-tick
     * replay. Caller holds the identities only on the current owner stack.
     */
    Object[] sourceEpochForNativeReview(Object exactScreen) {
        if(!actionSourceFor(exactScreen))return null;
        try {
            final Object currentGame=singleton.invoke(null);
            final Object currentWorld=world.get(game);
            final Object currentPlayer=player.get(game);
            if(currentGame!=game || currentWorld==null ||
               currentPlayer==null || currentWorld!=openedWorld ||
               currentPlayer!=openedPlayer)return null;
            return new Object[]{game,currentWorld,currentPlayer};
        }catch(Throwable failure){return null;}
    }

    /**
     * R1293: bounded same-callback original-GUI -> GUI-free source check.
     *
     * A normal closeOwned() only proves OUR screen is no longer current;
     * vanilla may legitimately open a different screen or replace its
     * world/player in displayGuiScreen(null). Those outcomes are safe for
     * cleanup but must NOT be promoted to an in-world source handoff.
     *
     * This method always attempts the existing owner-thread cleanup.
     * Returning true additionally proves that immediately AFTER that
     * cleanup, the original screen slot is null and the game singleton,
     * world and player are identical to the ones owned before closing.
     * No game action, native request, physical click or permission is
     * issued. There is deliberately no transferable/replayable lease.
     */
    boolean closeWithSameEpochReview() {
        // Check the thread before reading any mutable source lease.
        if(!onOwner())return false;
        final boolean sourceBefore=actionSourceValid();
        final Object originalWorld=sourceBefore?openedWorld:null;
        final Object originalPlayer=sourceBefore?openedPlayer:null;
        // Even a stale source is responsible for closing its own GUI.
        final boolean released=closeOwned();
        if(!sourceBefore || !released || !retired ||
           originalWorld==null || originalPlayer==null || !onOwner())
            return false;
        try {
            return current.get(game)==null &&
                   world.get(game)==originalWorld &&
                   player.get(game)==originalPlayer;
        }catch(Throwable failedReadback){return false;}
    }

    boolean ownsScreen() {
        if(!onOwner() || retired || !started)return false;
        try {return current.get(game)==openedScreen;}
        catch(Throwable failure){return false;}
    }

    /**
     * R488: read-only action source admission, not an actual action or
     * mouse/keyboard ownership. A GUI may still need CLOSE after a world
     * transition even when it must never accept another module request.
     */
    boolean actionSourceValid() {
        if(!ownsScreen())return false;
        try {
            return openedWorld!=null && openedPlayer!=null &&
                   world.get(game)==openedWorld &&
                   player.get(game)==openedPlayer;
        }catch(Throwable failure){return false;}
    }

    // R492: permit diagnostic receipt only from the same exact screen
    // and the unmodified world/player identity. No input interception.
    boolean actionSourceFor(Object candidate) {
        // Never read a live GUI lease from a foreign source/paint thread.
        return onOwner() && candidate!=null &&
               candidate==openedScreen && actionSourceValid();
    }

    /**
     * R508: actual source-scaled GUI dimensions, read only from the
     * exact admitted GuiScreen on the original owning game thread.
     * No framebuffer or GL context is inferred from this data.
     */
    int[] sourceGuiBounds(Object exactScreen) {
        if(!actionSourceFor(exactScreen))return null;
        try {
            final int width=guiWidth.getInt(exactScreen);
            final int height=guiHeight.getInt(exactScreen);
            if(width<=0 || width>8192 || height<=0 || height>8192)
                return null;
            return new int[]{width,height};
        }catch(Throwable failure){return null;}
    }

    /**
     * R518: source-owned world/player are already checked by
     * actionSourceFor(). Return ONLY genuine vanilla MovementInput
     * forward/strafe values, with key/item-use availability UNKNOWN.
     */
    OriginalVanillaSprintMovementReader.Snapshot readSprintMovement(
            Object exactScreen,long nativeTick,long nativeGeneration) {
        if(!actionSourceFor(exactScreen) ||
           nativeTick<=0 || nativeGeneration<=0)return null;
        try {
            if(movementReader==null)
                movementReader=OriginalVanillaSprintMovementReader.admit(
                    gameType);
            return movementReader.read(
                openedPlayer,nativeTick,nativeGeneration);
        }catch(ReflectiveOperationException |
               IllegalArgumentException | IllegalStateException failure) {
            return null;
        }
    }

    /**
     * R519: the game singleton is guaranteed by the exact screen owner
     * session, the current world/player object identity and thread.
     * This observes the original pressed memory bit, not hardware input.
     */
    OriginalVanillaSprintKeyReader.Snapshot readSprintKeyBinding(
            Object exactScreen,long nativeTick,long nativeGeneration) {
        if(!actionSourceFor(exactScreen) || nativeTick<=0 ||
           nativeGeneration<=0)return null;
        try {
            if(sprintKeyReader==null)
                sprintKeyReader=OriginalVanillaSprintKeyReader.admit(gameType);
            return sprintKeyReader.read(
                game,nativeTick,nativeGeneration);
        }catch(ReflectiveOperationException |
               IllegalArgumentException | IllegalStateException failure) {
            return null;
        }
    }

    /**
     * R520: source-owned original world, exact player and GUI identity
     * must still match. Only a read-only vanilla isUsingItem result
     * crosses this boundary, never player action, key or module state.
     */
    OriginalVanillaItemUseReader.Snapshot readOriginalItemUse(
            Object exactScreen,long nativeTick,long nativeGeneration) {
        if(!actionSourceFor(exactScreen) || nativeTick<=0 ||
           nativeGeneration<=0)return null;
        try {
            if(itemUseReader==null)
                itemUseReader=OriginalVanillaItemUseReader.admit(gameType);
            return itemUseReader.read(
                openedPlayer,nativeTick,nativeGeneration);
        }catch(ReflectiveOperationException |
               IllegalArgumentException | IllegalStateException failure) {
            return null;
        }
    }

    boolean retired(){
        return Thread.currentThread()==owner && retired;
    }
}
