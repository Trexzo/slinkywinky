package dev.slinkywinky.instrument;

/**
 * R1151: bounded read-only correlation of Mojang original ave.s()V
 * LWJGL2 Mouse.next/getEventButton/getEventButtonState values.
 *
 * Pure source observations. Neither an LWJGL queued event nor a same-tick
 * click-return proves a physical mouse press, input exclusivity, or native
 * gameplay action. Does not touch LWJGL, Minecraft fields or packets.
 */
final class OriginalVanillaMousePressCandidate189 {
    private static final int MAX_TICKS=20,MAX_EVENTS=256;
    private final Thread owner=Thread.currentThread();
    private long tick,lastTick,sequence,pressSequence,usedSequence;
    private int polls,candidates,correlations;
    private boolean eventActive,stateKnown,down,retired;
    private int button=-2;

    void beginTick(long nextTick,boolean worldAndPlayer,boolean noGui) {
        owner();
        if(nextTick<=0 || nextTick>MAX_TICKS ||
           (lastTick!=0 && nextTick!=lastTick+1) ||
           !worldAndPlayer || !noGui) {
            retired=true;
            throw new IllegalStateException("R1151 original mouse owner or tick invalid");
        }
        lastTick=nextTick;tick=nextTick;
        eventActive=false;stateKnown=false;down=false;button=-2;
        // Never allow last-tick mouse candidates to authorize this tick.
        pressSequence=usedSequence;
    }
    void next(boolean eventAvailable) {
        ownerTick();
        eventActive=eventAvailable;
        stateKnown=false;down=false;button=-2;
        if(!eventAvailable)return;
        if(++polls>MAX_EVENTS) {
            retired=true;
            throw new IllegalStateException("R1151 unbounded original mouse queue");
        }
        ++sequence;
    }
    void button(int observedButton) {
        ownerTick();
        if(!eventActive)return;
        if(observedButton< -1 || observedButton>16) {
            retired=true;
            throw new IllegalStateException("R1151 invalid original mouse button");
        }
        button=observedButton;
        candidate();
    }
    void state(boolean observedDown) {
        ownerTick();
        if(!eventActive)return;
        stateKnown=true;down=observedDown;
        candidate();
    }
    private void candidate() {
        if(eventActive && stateKnown && down && button==0 &&
           pressSequence<sequence) {
            pressSequence=sequence;
            ++candidates;
        }
    }
    /**
     * Only a same-game-tick, unused primary press from a prior Mouse.next
     * is correlated; this method NEVER approves a field write or attack.
     */
    boolean correlateClick(long currentTick) {
        ownerTick();
        if(currentTick!=tick || pressSequence<=usedSequence)return false;
        usedSequence=pressSequence;
        ++correlations;
        return true;
    }
    int polls(){owner();return polls;}
    int candidates(){owner();return candidates;}
    int correlations(){owner();return correlations;}
    void retire(){owner();retired=true;eventActive=false;}
    private void owner() {
        if(retired || Thread.currentThread()!=owner)
            throw new IllegalStateException("R1151 retired/foreign mouse observation");
    }
    private void ownerTick() {
        owner();
        if(tick<=0)throw new IllegalStateException("R1151 mouse poll before game tick");
    }
}
