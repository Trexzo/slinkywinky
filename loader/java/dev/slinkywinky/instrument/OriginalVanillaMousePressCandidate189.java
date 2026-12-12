package dev.slinkywinky.instrument;

/**
 * R1151: bounded read-only correlation of Mojang original ave.s()V
 * LWJGL2 Mouse.next/getEventButton/getEventButtonState values.
 *
 * R1178: an original queued primary release cancels an unconsumed
 * same-tick primary-down candidate; no fake mouse authority is claimed.
 * R1170: repeated same-value getters are accepted; conflicting values
 * within one original queued event permanently retire this observer.
 * Pure source observations. Neither an LWJGL queued event nor a same-tick
 * click-return proves a physical mouse press, input exclusivity, or native
 * gameplay action. Does not touch LWJGL, Minecraft fields or packets.
 */
final class OriginalVanillaMousePressCandidate189 {
    private static final int MAX_TICKS=20,MAX_EVENTS=256;
    private final Thread owner=Thread.currentThread();
    private long tick,lastTick,sequence,pressSequence,usedSequence;
    private int polls,candidates,correlations,releasedPendingPresses;
    private boolean eventActive,buttonKnown,stateKnown,down,retired;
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
        eventActive=false;buttonKnown=false;stateKnown=false;down=false;button=-2;
        // Never allow last-tick mouse candidates to authorize this tick.
        pressSequence=usedSequence;
    }
    void next(boolean eventAvailable) {
        ownerTick();
        eventActive=eventAvailable;
        buttonKnown=false;stateKnown=false;down=false;button=-2;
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
        // A repeated read of the same original queued event is harmless.
        // Conflicting getters cannot re-authorize an earlier press.
        if(buttonKnown && button!=observedButton) {
            retired=true;
            throw new IllegalStateException("R1170 contradictory queued mouse button");
        }
        buttonKnown=true;button=observedButton;
        candidate();
    }
    void state(boolean observedDown) {
        ownerTick();
        if(!eventActive)return;
        if(stateKnown && down!=observedDown) {
            retired=true;
            throw new IllegalStateException("R1170 contradictory queued mouse press state");
        }
        stateKnown=true;down=observedDown;
        candidate();
    }
    private void candidate() {
        cancelPendingOnRelease();
        if(eventActive && stateKnown && down && button==0 &&
           pressSequence<sequence) {
            pressSequence=sequence;
            ++candidates;
        }
    }
    /**
     * A later primary release in this same original queued game tick
     * invalidates an earlier unconsumed primary-down candidate.
     * Right-button and wheel events never cancel a distinct left press;
     * a subsequent new primary-down event may create a fresh candidate.
     */
    private void cancelPendingOnRelease() {
        if(eventActive && stateKnown && !down && button==0 &&
           pressSequence>usedSequence) {
            usedSequence=pressSequence;
            ++releasedPendingPresses;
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
    int releasedPendingPresses(){owner();return releasedPendingPresses;}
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
