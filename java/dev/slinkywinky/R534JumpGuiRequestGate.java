package dev.slinkywinky;

/**
 * R534: one real Minecraft GuiScreen button gesture -> one native JNI
 * No Jump Delay request -> independently read-back owner acknowledgement.
 * This holds only identities and immutable state; no game/JNI references.
 */
public final class R534JumpGuiRequestGate {
    private final Thread owner=Thread.currentThread();
    private final Object screen,world,player,movement;
    private final long worldGeneration;
    private boolean closed,pending,priorRequested;
    private int acknowledgedClicks,refusals;

    public R534JumpGuiRequestGate(Object screen,Object world,
            Object player,Object movement,long generation) {
        if(screen==null || world==null || player==null ||
           movement==null || generation<=0)
            throw new IllegalArgumentException("R534 missing GUI owner context");
        this.screen=screen;this.world=world;this.player=player;
        this.movement=movement;this.worldGeneration=generation;
    }
    private void assertOwner() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R534 foreign mouse callback thread");
    }

    /** Must be called from Minecraft's actual GuiScreen.actionPerformed. */
    public boolean begin(Object actualScreen,Object activeScreen,
            Object currentWorld,Object currentPlayer,Object currentMovement,
            long generation,boolean sourceReady,boolean priorRequested,
            boolean priorActive,long nativeGeneration) {
        assertOwner();
        if(closed || pending || actualScreen!=screen ||
           activeScreen!=screen || currentWorld!=world ||
           currentPlayer!=player || currentMovement!=movement ||
           generation!=worldGeneration || !sourceReady ||
           nativeGeneration!=worldGeneration ||
           (priorActive && !priorRequested)) {
            ++refusals;return false;
        }
        pending=true;
        this.priorRequested=priorRequested;
        return true;
    }

    /** Native module state must actually change; preview is not authority. */
    public boolean acknowledge(boolean requested,boolean active,
                               long nativeGeneration) {
        assertOwner();
        if(closed || !pending || nativeGeneration!=worldGeneration ||
           requested==priorRequested || (active && !requested)) {
            ++refusals;
            close();
            return false;
        }
        pending=false;
        ++acknowledgedClicks;
        return true;
    }

    public void close() {
        assertOwner();pending=false;closed=true;
    }
    public boolean isClosed(){return closed;}
    public int acknowledgedClicks(){return acknowledgedClicks;}
    public int refusals(){return refusals;}
    public long worldGeneration(){return worldGeneration;}
}
