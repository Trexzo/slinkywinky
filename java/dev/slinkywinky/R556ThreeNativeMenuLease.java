package dev.slinkywinky;

/**
 * R556 unified source-screen session for three independently controlled
 * native module states. This is identity/provenance validation only.
 * JNI owners must still acknowledge each GUI action separately.
 */
public final class R556ThreeNativeMenuLease {
    private final Thread owner=Thread.currentThread();
    private final Object screen,game,world,player,movement;
    private final long generation;
    private boolean closed;
    private int validated,refused;

    public R556ThreeNativeMenuLease(Object screen,Object game,
            Object world,Object player,Object movement,long generation) {
        if(screen==null || game==null || world==null ||
           player==null || movement==null || generation<=0)
            throw new IllegalArgumentException("R556 missing three-module source owner");
        this.screen=screen;this.game=game;this.world=world;
        this.player=player;this.movement=movement;
        this.generation=generation;
    }
    private void ownerOnly() {
        if(Thread.currentThread()!=owner)
            throw new IllegalStateException("R556 foreign GUI source thread");
    }
    /**
     * The Hit native JNI owner may have no source event yet (generation=0);
     * both movement module owners share one native generation strictly.
     */
    public boolean admit(Object actualScreen,Object activeScreen,
            Object actualGame,Object actualWorld,Object actualPlayer,
            Object actualMovement,long worldGeneration,
            boolean clientThread,boolean local,
            long jumpNativeGeneration,long slowNativeGeneration,
            long hitNativeGeneration,
            boolean jumpRequested,boolean jumpActive,
            boolean slowRequested,boolean slowActive,
            boolean hitRequested,boolean hitActive) {
        ownerOnly();
        if(closed || actualScreen!=screen || activeScreen!=screen ||
           actualGame!=game || actualWorld!=world ||
           actualPlayer!=player || actualMovement!=movement ||
           worldGeneration!=generation || !clientThread || !local ||
           jumpNativeGeneration!=generation ||
           slowNativeGeneration!=generation ||
           (hitNativeGeneration!=0 && hitNativeGeneration!=generation) ||
           (jumpActive && !jumpRequested) ||
           (slowActive && !slowRequested) ||
           (hitActive && !hitRequested)) {
            ++refused;
            return false;
        }
        ++validated;
        return true;
    }
    /**
     * R569: two other first-party modules are observable but intentionally
     * NOT actionable in this isolated source profile. A read-only native
     * row must never silently become selected or active.
     */
    public boolean admitDormantRows(
            long sprintNativeGeneration,long antiNativeGeneration,
            boolean sprintRequested,boolean sprintActive,
            boolean antiRequested,boolean antiActive) {
        ownerOnly();
        if(closed || sprintNativeGeneration!=generation ||
           antiNativeGeneration!=generation ||
           sprintRequested || sprintActive ||
           antiRequested || antiActive) {
            ++refused;return false;
        }
        ++validated;return true;
    }
    /**
     * R646: only the separate fourth-module TEMP consent permits a
     * source-ACKed Sprint JNI state; Anti Debuff remains hard OFF.
     * The ordinary three-module admission path remains unchanged.
     */
    public boolean admitOptionalSprintRow(
            long sprintNativeGeneration,long antiNativeGeneration,
            boolean separatelyConsented,
            boolean sprintRequested,boolean sprintActive,
            boolean antiRequested,boolean antiActive) {
        ownerOnly();
        if(closed || !separatelyConsented ||
           sprintNativeGeneration!=generation ||
           antiNativeGeneration!=generation ||
           (sprintActive && !sprintRequested) ||
           antiRequested || antiActive) {
            ++refused;return false;
        }
        ++validated;return true;
    }
    /** R672: optional fifth effects source, with or without fourth Sprint.
     * Both optional modules require separate user and native ACK, and
     * an active state never exists without an actual requested state. */
    public boolean admitOptionalFifthRows(
            long sprintNativeGeneration,long antiNativeGeneration,
            boolean sprintSeparatelyConsented,
            boolean effectsSeparatelyConsented,
            boolean sprintRequested,boolean sprintActive,
            boolean antiRequested,boolean antiActive) {
        ownerOnly();
        if(closed || !effectsSeparatelyConsented ||
           sprintNativeGeneration!=generation ||
           antiNativeGeneration!=generation ||
           (!sprintSeparatelyConsented &&
               (sprintRequested || sprintActive)) ||
           (sprintActive && !sprintRequested) ||
           (antiActive && !antiRequested)) {
            ++refused;return false;
        }
        ++validated;return true;
    }
    public void close() {
        ownerOnly();closed=true;
    }
    public boolean closed(){return closed;}
    public int validated(){return validated;}
    public int refused(){return refused;}
    public long generation(){return generation;}
}
