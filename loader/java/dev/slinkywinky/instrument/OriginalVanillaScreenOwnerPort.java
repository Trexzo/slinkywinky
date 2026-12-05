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
    private final Field current,world,player;
    private final Object game;
    private Object openedScreen;
    // R488: strong references exist only while this finite cleanup lease
    // remains unresolved; input authority additionally requires the SAME
    // in-world player epoch as the original successful screen open.
    private Object openedWorld,openedPlayer;
    private boolean started,retired;

    private OriginalVanillaScreenOwnerPort(Class<?> g,Class<?> s,
            Class<?> ownedScreenType,Method getter,Method open,
            Field active,Field world,Field player,Object singletonGame) {
        gameType=g;screenType=s;admittedOwnedScreenType=ownedScreenType;
        singleton=getter;display=open;
        current=active;this.world=world;this.player=player;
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
           Modifier.isStatic(player.getModifiers()))
            throw new IllegalArgumentException("Vanilla GuiScreen shape mismatch");
        final Object singletonGame=getter.invoke(null);
        if(singletonGame==null || singletonGame.getClass()!=game)
            throw new IllegalStateException("Vanilla singleton changed");
        return new OriginalVanillaScreenOwnerPort(
            game,screen,ownedScreenType,getter,open,
            current,world,player,singletonGame);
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
        if(started || retired || !onOwner() || candidate==null ||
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
        if(retired || !started || !onOwner())return false;
        try {
            if(current.get(game)!=openedScreen) {
                retired=true;
                OriginalVanillaGuiEventBridge.retireIfOwner(this);
                openedScreen=openedWorld=openedPlayer=null;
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
            return true;
        }catch(Throwable failedClose){return false;}
    }

    boolean ownsScreen() {
        if(retired || !started || !onOwner())return false;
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
        return candidate!=null && candidate==openedScreen &&
               actionSourceValid();
    }

    boolean retired(){return retired;}
}
