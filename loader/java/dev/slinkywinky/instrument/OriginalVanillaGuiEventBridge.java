package dev.slinkywinky.instrument;

/**
 * R492-R505: bounded, copy-only owner-thread callback receipt.
 * R498 adds primitive mouse-coordinate candidate records. R505 observes
 * only the ESCAPE (LWJGL keyCode=1) close intent; no characters, key
 * codes, game objects or JNI calls leave the callback.
 * ThreadLocal means a foreign thread cannot submit to the owner's session.
 * The generated subclass calls vanilla super first; never suppresses input.
 *
 * Completely dormant unless the separate fixture explicitly starts it.
 */
public final class OriginalVanillaGuiEventBridge {
    private static final int CAP=32;
    private static final ThreadLocal<Session> SESSIONS=new ThreadLocal<Session>();
    private static final class Session {
        final OriginalVanillaScreenOwnerPort source;
        int draw,mouse,mouseCandidateB,keyboard,accepted;
        // R498/R500: source-audited press A -> release B candidate cycles.
        // This is NOT a native click authorization or physical input proof.
        int heldButton=-1,heldX,heldY,cycles,cancels,lastButton=-1;
        int lastStartX,lastStartY,lastEndX,lastEndY;
        long nextCandidateId=1;
        Candidate pending;
        boolean escapePending;
        Session(OriginalVanillaScreenOwnerPort source){this.source=source;}
    }
    /**
     * R499: one-shot, copy-only primitive value. It is not a painted
     * UI hit, native module request or gameplay activation receipt.
     */
    static final class Candidate {
        final long id;
        final int startX,startY,endX,endY,button;
        Candidate(long id,int x,int y,int rx,int ry,int button){
            this.id=id;startX=x;startY=y;
            endX=rx;endY=ry;this.button=button;
        }
    }

    static final class Receipt {
        final int draw,mouse,mouseCandidateB,keyboard,accepted;
        final int candidateCycles,canceledCycles,lastButton;
        final int lastStartX,lastStartY,lastEndX,lastEndY;
        Receipt(Session s) {
            draw=s.draw;mouse=s.mouse;mouseCandidateB=s.mouseCandidateB;
            keyboard=s.keyboard;accepted=s.accepted;
            candidateCycles=s.cycles;canceledCycles=s.cancels;
            lastButton=s.lastButton;
            lastStartX=s.lastStartX;lastStartY=s.lastStartY;
            lastEndX=s.lastEndX;lastEndY=s.lastEndY;
        }
    }

    static boolean begin(OriginalVanillaScreenOwnerPort owner) {
        if(owner==null || SESSIONS.get()!=null ||
           !owner.actionSourceValid())return false;
        SESSIONS.set(new Session(owner));
        return true;
    }

    /** No hook, no interception, never throw into vanilla dispatch. */
    public static void observed(Object exactScreen,int kind) {
        try {
            final Session session=SESSIONS.get();
            if(session==null || session.accepted>=CAP ||
               kind<0 || kind>3)return;
            // R495: a later vanilla screen, changed world/player, or
            // closed owner must revoke the on-thread receipt lease. A
            // stale callback is still passed to vanilla super first,
            // but can never prolong our reference to the old owner.
            if(!session.source.actionSourceFor(exactScreen)) {
                SESSIONS.remove();
                return;
            }
            ++session.accepted;
            if(kind==0)++session.draw;
            else if(kind==1)++session.mouse;
            else if(kind==3)++session.mouseCandidateB;
            else ++session.keyboard;
        }catch(Throwable ignored) {
            // Diagnostics may never interrupt or suppress original input.
        }
    }

    /**
     * R498: pair original A(III)V -> B(III)V candidate callbacks only
     * on one admitted source owner. Do NOT equate this with a physical
     * click or forward it to a native gameplay action.
     *
     * The common observed() gate executes FIRST, consuming one of the
     * finite 32 accepted source callbacks. A capped/retired session
     * cannot continue producing new candidate cycles.
     */
    public static void observedMouse(Object exactScreen,int kind,
                                     int x,int y,int button) {
        try {
            final Session before=SESSIONS.get();
            if(before==null)return;
            final int count=before.accepted;
            observed(exactScreen,kind);
            final Session session=SESSIONS.get();
            if(session==null || session!=before ||
               session.accepted!=count+1)return;
            if(kind==1) {
                // A new physical/candidate interaction supersedes any
                // unconsumed prior release before a native handoff.
                session.pending=null;
                if(session.heldButton>=0)++session.cancels;
                session.heldButton=-1;
                if(button>=0 && button<=7 && x>=0 && y>=0) {
                    session.heldButton=button;
                    session.heldX=x;
                    session.heldY=y;
                }
            } else if(kind==3) {
                if(session.heldButton>=0) {
                    if(session.heldButton==button && x>=0 && y>=0) {
                        ++session.cycles;
                        session.lastButton=button;
                        session.lastStartX=session.heldX;
                        session.lastStartY=session.heldY;
                        session.lastEndX=x;
                        session.lastEndY=y;
                        if(session.nextCandidateId<=0 ||
                           session.nextCandidateId==Long.MAX_VALUE) {
                            // Fail closed on sequence exhaustion.
                            SESSIONS.remove();
                            return;
                        }
                        session.pending=new Candidate(
                            session.nextCandidateId++,
                            session.heldX,session.heldY,x,y,button);
                    } else {
                        ++session.cancels;
                        session.pending=null;
                    }
                } else session.pending=null;
                session.heldButton=-1;
            }
        }catch(Throwable ignored) {
            // Callback observer failures never suppress vanilla execution.
        }
    }

    /**
     * R505: the original a(CI)V virtual callback runs vanilla super FIRST.
     * Only LWJGL KEY_ESCAPE=1 can create a one-shot CLOSE intent on the
     * SAME source-authenticated Java client thread. This is not a key
     * interception, a native module action, or a request to change focus.
     */
    public static void observedKey(Object exactScreen,int kind,
                                   char typed,int keyCode) {
        try {
            if(kind!=2)return;
            final Session before=SESSIONS.get();
            if(before==null)return;
            final int count=before.accepted;
            observed(exactScreen,2);
            final Session session=SESSIONS.get();
            if(session==null || session!=before ||
               session.accepted!=count+1)return;
            if(keyCode==1) {
                cancelHeld(session.source);
                session.escapePending=true;
            }
        } catch(Throwable ignored) {
            // The input owner must always preserve original vanilla dispatch.
        }
    }

    /**
     * Only the admitted tick thread may consume the GUI's one-shot Escape.
     * A stale world, new player, or successor vanilla screen revokes the
     * entire lease rather than authorizing a GUI close.
     */
    static boolean consumeEscape(OriginalVanillaScreenOwnerPort owner,
                                 Object exactScreen) {
        final Session session=SESSIONS.get();
        if(session==null || session.source!=owner)return false;
        if(!owner.actionSourceFor(exactScreen)){
            SESSIONS.remove();
            return false;
        }
        final boolean close=session.escapePending;
        session.escapePending=false;
        return close;
    }

    /**
     * Future Minecraft focus-loss/ESC callback may cancel any currently
     * held candidate on the owner thread; it never creates a click.
     */
    static void cancelHeld(OriginalVanillaScreenOwnerPort owner) {
        final Session session=SESSIONS.get();
        if(session!=null && session.source==owner) {
            session.pending=null;
            if(session.heldButton>=0) {
                session.heldButton=-1;
                ++session.cancels;
            }
        }
    }

    /**
     * R499: consume exactly one unacknowledged original-screen mouse
     * candidate. Source owner, source screen, owner thread and the
     * original world/player epoch must all be unchanged.
     *
     * This is ONLY a prospective input candidate. A native painted menu
     * source-row hit and JNI module-owner ACK are still required.
     */
    static Candidate takeCandidate(OriginalVanillaScreenOwnerPort owner,
                                   Object exactScreen) {
        final Session session=SESSIONS.get();
        if(session==null || owner==null ||
           session.source!=owner)return null;
        if(!owner.actionSourceFor(exactScreen)){
            SESSIONS.remove();
            return null;
        }
        final Candidate candidate=session.pending;
        session.pending=null;
        return candidate;
    }

    static Receipt snapshot() {
        final Session session=SESSIONS.get();
        return session==null?null:new Receipt(session);
    }

    static Receipt end() {
        final Session session=SESSIONS.get();
        SESSIONS.remove();
        return session==null?null:new Receipt(session);
    }

    /**
     * R495: close/supersession retirement is owner-thread and identity
     * scoped: it must never revoke another live screen's session.
     * The owner does not receive a result that could imply an input ACK.
     */
    static void retireIfOwner(OriginalVanillaScreenOwnerPort owner) {
        final Session session=SESSIONS.get();
        if(session!=null && session.source==owner)SESSIONS.remove();
    }
    private OriginalVanillaGuiEventBridge(){}
}
