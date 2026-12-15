package dev.slinkywinky;

/**
 * R538: first-party Minecraft GuiScreen No Hit Delay button ->
 * same R536 native owner request and independent ACK.
 *
 * The native world generation is 0 before its first mouse
 * observation, then exactly the current world source generation.
 * This gate never grants a Minecraft field action itself.
 */
public final class R538NoHitGuiRequestGate {
    private final Thread owner=Thread.currentThread();
    private final Object screen,world,player,game;
    private final long worldGeneration;
    private boolean closed,pending,prior;
    private long priorNativeGeneration;
    private int acknowledgements,denials;

    public R538NoHitGuiRequestGate(Object screen,Object world,
            Object player,Object game,long generation) {
        if(screen==null || world==null || player==null ||
           game==null || generation<=0)
            throw new IllegalArgumentException(
                "R538 missing original GUI ownership");
        this.screen=screen;this.world=world;this.player=player;
        this.game=game;this.worldGeneration=generation;
    }
    private void checkOwner() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R538 foreign original GUI thread");
    }

    public boolean begin(Object sourceScreen,Object activeScreen,
            Object currentWorld,Object currentPlayer,Object currentGame,
            long generation,boolean clientThread,boolean local,
            boolean priorRequested,boolean priorActive,
            long nativeGeneration) {
        checkOwner();
        if(closed || pending || sourceScreen!=screen ||
           activeScreen!=screen || currentWorld!=world ||
           currentPlayer!=player || currentGame!=game ||
           generation!=worldGeneration || !clientThread || !local ||
           (priorActive && !priorRequested) ||
           (nativeGeneration!=0 && nativeGeneration!=worldGeneration)) {
            ++denials;return false;
        }
        pending=true;
        prior=priorRequested;
        priorNativeGeneration=nativeGeneration;
        return true;
    }

    public boolean acknowledge(boolean requested,boolean active,
                               long nativeGeneration) {
        checkOwner();
        if(closed || !pending || requested==prior ||
           nativeGeneration!=priorNativeGeneration ||
           (active && !requested)) {
            ++denials;
            close();return false;
        }
        pending=false;
        ++acknowledgements;
        return true;
    }
    public void close() {
        checkOwner();pending=false;closed=true;
    }
    public boolean closed(){return closed;}
    public int acknowledgedClicks(){return acknowledgements;}
    public int denied(){return denials;}
}
