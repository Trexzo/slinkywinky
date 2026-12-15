package dev.slinkywinky.instrument;

/**
 * R492-R509: bounded, copy-only owner-thread callback receipt.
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
    private static final int MAX_GUI_COORD=32768;
    private static final ThreadLocal<Session> SESSIONS=new ThreadLocal<Session>();
    private static final class Session {
        final OriginalVanillaScreenOwnerPort source;
        int draw,mouse,mouseCandidateB,keyboard,accepted;
        // R498/R500: source-audited press A -> release B candidate cycles.
        // This is NOT a native click authorization or physical input proof.
        int heldButton=-1,heldX,heldY,cycles,cancels,lastButton=-1;
        int lastStartX,lastStartY,lastEndX,lastEndY;
        // R507: last source-verified first-party draw callback only.
        // This is NOT a native painted GL11 frame or framebuffer proof.
        long frameSequence,heldFrameSequence;
        int lastDrawX=-1,lastDrawY=-1;
        int drawWidth,drawHeight,heldGuiWidth,heldGuiHeight;
        float lastDrawPartial=-1f;
        long nextCandidateId=1;
        // R525: original mouse-callback sequencing, not hardware input.
        long mouseCallbackSequence,lastAdmittedMouseCallbackSequence;
        Candidate frameBoundCandidate;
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
        final long pressFrameSequence,releaseFrameSequence;
        final int guiWidth,guiHeight;
        Candidate(long id,int x,int y,int rx,int ry,int button,
                  long pressedFrame,long releasedFrame,int width,int height){
            this.id=id;startX=x;startY=y;
            endX=rx;endY=ry;this.button=button;
            pressFrameSequence=pressedFrame;
            releaseFrameSequence=releasedFrame;
            guiWidth=width;guiHeight=height;
        }
    }

    static final class Receipt {
        final int draw,mouse,mouseCandidateB,keyboard,accepted;
        final int candidateCycles,canceledCycles,lastButton;
        final int lastStartX,lastStartY,lastEndX,lastEndY;
        final long frameSequence;
        final int lastDrawX,lastDrawY,drawWidth,drawHeight;
        final float lastDrawPartial;
        Receipt(Session s) {
            draw=s.draw;mouse=s.mouse;mouseCandidateB=s.mouseCandidateB;
            keyboard=s.keyboard;accepted=s.accepted;
            candidateCycles=s.cycles;canceledCycles=s.cancels;
            lastButton=s.lastButton;
            lastStartX=s.lastStartX;lastStartY=s.lastStartY;
            lastEndX=s.lastEndX;lastEndY=s.lastEndY;
            frameSequence=s.frameSequence;
            lastDrawX=s.lastDrawX;lastDrawY=s.lastDrawY;
            drawWidth=s.drawWidth;drawHeight=s.drawHeight;
            lastDrawPartial=s.lastDrawPartial;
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
            if(session==null || kind<0 || kind>3)return;
            // R1298: exceeding the bounded callback budget is an
            // invalidation event, not an invisible no-op. Otherwise a
            // previously drained source candidate could survive a later
            // unrecorded real callback and reach the post-close JNI gate.
            if(session.accepted>=CAP) {
                // Invalidate the Java owner even if the ancillary WGL
                // read-only lease cannot be revoked cleanly.
                try {
                    OriginalVanillaGuiWglFrameEvidence.revokeIfOwner(
                        session.source);
                } finally {
                    SESSIONS.remove();
                }
                return;
            }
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
     * R507: an ORIGINAL first-party a(IIF)V callback has completed its
     * vanilla super call on the same thread/world/player/screen. Capture
     * only its primitive callback coordinates and finite partial tick.
     * This does not prove a native GL11 menu was painted or visible.
     */
    public static void observedDraw(Object exactScreen,int kind,
                                    int mouseX,int mouseY,float partial) {
        try {
            if(kind!=0)return;
            final Session before=SESSIONS.get();
            if(before==null)return;
            final int count=before.accepted;
            observed(exactScreen,0);
            final Session session=SESSIONS.get();
            if(session==null || session!=before ||
               session.accepted!=count+1)return;
            // The drained mouse candidate was witnessed by a specific
            // source frame. A later draw, even with invalid geometry,
            // must revoke that witness before another native handoff.
            // New unconsumed mouse releases keep their separate one-shot
            // pending state until the next original owner tick.
            session.frameBoundCandidate=null;
            session.lastAdmittedMouseCallbackSequence=0;
            final int[] dimensions=
                session.source.sourceGuiBounds(exactScreen);
            if(dimensions==null || mouseX<0 || mouseX>MAX_GUI_COORD ||
               mouseY<0 || mouseY>MAX_GUI_COORD ||
               mouseX>=dimensions[0] || mouseY>=dimensions[1] ||
               Float.isNaN(partial) || Float.isInfinite(partial) ||
               partial<0f || partial>1f) {
                // Invalid input geometry cannot reuse an old frame and
                // cannot complete any preexisting held gesture.
                session.frameSequence=0;
                session.lastDrawX=session.lastDrawY=-1;
                session.lastDrawPartial=-1f;
                session.drawWidth=session.drawHeight=0;
                session.pending=null;
                session.heldButton=-1;
                session.heldFrameSequence=0;
                session.heldGuiWidth=session.heldGuiHeight=0;
                OriginalVanillaGuiWglFrameEvidence.revokeIfOwner(
                    session.source);
                return;
            }
            if(session.frameSequence==Long.MAX_VALUE) {
                SESSIONS.remove();
                return;
            }
            if(session.drawWidth!=0 &&
               (session.drawWidth!=dimensions[0] ||
                session.drawHeight!=dimensions[1])) {
                // Screen resize invalidates pending/held gestures even
                // if the world, player and screen object stay identical.
                session.pending=null;
                session.heldButton=-1;
                session.heldFrameSequence=0;
                session.heldGuiWidth=session.heldGuiHeight=0;
            }
            ++session.frameSequence;
            session.drawWidth=dimensions[0];
            session.drawHeight=dimensions[1];
            session.lastDrawX=mouseX;
            session.lastDrawY=mouseY;
            session.lastDrawPartial=partial;
            // R509 is inert unless a separate, explicitly opted-in
            // original-client WGL reader has been installed.
            OriginalVanillaGuiWglFrameEvidence.observed(
                session.source,exactScreen,session.frameSequence,
                session.drawWidth,session.drawHeight,mouseX,mouseY);
        }catch(Throwable ignored) {
            // Preserve the original game's rendering path on any fault.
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
            final int[] dimensions=
                session.source.sourceGuiBounds(exactScreen);
            if(session.mouseCallbackSequence==Long.MAX_VALUE) {
                SESSIONS.remove();
                return;
            }
            ++session.mouseCallbackSequence;
            // Another admitted source callback invalidates any
            // previously drained frame-bound candidate.
            session.frameBoundCandidate=null;
            if(kind==1) {
                // A new physical/candidate interaction supersedes any
                // unconsumed prior release before a native handoff.
                session.pending=null;
                if(session.heldButton>=0)++session.cancels;
                session.heldButton=-1;
                session.heldFrameSequence=0;
                session.heldGuiWidth=session.heldGuiHeight=0;
                if(button>=0 && button<=7 &&
                   dimensions!=null && x>=0 && y>=0 &&
                   x<dimensions[0] && y<dimensions[1]) {
                    session.heldButton=button;
                    session.heldX=x;
                    session.heldY=y;
                    session.heldFrameSequence=session.frameSequence;
                    session.heldGuiWidth=dimensions[0];
                    session.heldGuiHeight=dimensions[1];
                }
            } else if(kind==3) {
                if(session.heldButton>=0) {
                    if(session.heldButton==button &&
                       dimensions!=null &&
                       dimensions[0]==session.heldGuiWidth &&
                       dimensions[1]==session.heldGuiHeight &&
                       x>=0 && y>=0 && x<dimensions[0] &&
                       y<dimensions[1]) {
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
                            session.heldX,session.heldY,x,y,button,
                            session.heldFrameSequence,session.frameSequence,
                            session.heldGuiWidth,session.heldGuiHeight);
                    } else {
                        ++session.cancels;
                        session.pending=null;
                    }
                } else session.pending=null;
                session.heldButton=-1;
                session.heldFrameSequence=0;
                session.heldGuiWidth=session.heldGuiHeight=0;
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
            session.frameBoundCandidate=null;
            if(session.heldButton>=0) {
                session.heldButton=-1;
                session.heldFrameSequence=0;
                session.heldGuiWidth=session.heldGuiHeight=0;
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

    /**
     * R507: the R506 mounted trial may consume a click candidate only
     * after a source-owned draw callback preceded BOTH pointer edges.
     * Consumption is irreversible even when frame admission fails.
     * A source GUI draw is NOT a native menu-paint receipt/ACK.
     */
    static Candidate takeFrameBoundCandidate(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen) {
        final Session session=SESSIONS.get();
        final Candidate candidate=takeCandidate(owner,exactScreen);
        // An empty owner-tick drain is not a new callback and must not
        // revoke the last still-current source candidate. A later draw,
        // mouse callback, Escape or epoch replacement revokes it separately.
        if(session!=null && candidate!=null)
            session.frameBoundCandidate=null;
        if(session==null || SESSIONS.get()!=session ||
           candidate==null || session.frameSequence==0 ||
           candidate.pressFrameSequence==0 ||
           candidate.releaseFrameSequence==0 ||
           candidate.releaseFrameSequence<candidate.pressFrameSequence ||
           candidate.releaseFrameSequence>session.frameSequence ||
           candidate.guiWidth!=session.drawWidth ||
           candidate.guiHeight!=session.drawHeight)
            return null;
        final int[] dimensions=owner.sourceGuiBounds(exactScreen);
        // Re-read the original fields on the owner tick. If a resize
        // happened after mouse-up but before tick, deny the old click.
        if(dimensions==null ||
           dimensions[0]!=candidate.guiWidth ||
           dimensions[1]!=candidate.guiHeight ||
           candidate.startX<0 || candidate.startY<0 ||
           candidate.endX<0 || candidate.endY<0 ||
           candidate.startX>=dimensions[0] ||
           candidate.endX>=dimensions[0] ||
           candidate.startY>=dimensions[1] ||
           candidate.endY>=dimensions[1])
            return null;
        if(session.mouseCallbackSequence<2)return null;
        session.frameBoundCandidate=candidate;
        session.lastAdmittedMouseCallbackSequence=
            session.mouseCallbackSequence;
        return candidate;
    }

    /**
     * R525: JNI-eligible request must refer to the SAME object minted
     * by the original first-party GUI callback session, not a copied
     * Candidate with identical values. Same owner thread, source
     * screen, immutable source candidate and mouse sequence required.
     * This is NOT physical device input authentication.
     */
    static boolean sourceCallbackCandidateOwned(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen,
            Candidate candidate) {
        final Session session=SESSIONS.get();
        return session!=null && owner!=null && candidate!=null &&
            session.source==owner &&
            session.frameBoundCandidate==candidate &&
            owner.actionSourceFor(exactScreen) &&
            session.mouseCallbackSequence>=2 &&
            session.mouseCallbackSequence==
                session.lastAdmittedMouseCallbackSequence &&
            candidate.id>0 && candidate.id==session.nextCandidateId-1 &&
            candidate.guiWidth==session.drawWidth &&
            candidate.guiHeight==session.drawHeight;
    }

    /**
     * R1296: copy ONLY the primitive id of a STILL-CURRENT original
     * first-party callback-minted candidate, on the same game owner.
     * A later draw, new mouse callback, Escape or source replacement
     * revokes the underlying identity. No physical input, native menu
     * hit or gameplay module permission is inferred from this id.
     */
    static long currentFrameBoundCallbackCandidateId(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen) {
        final Session session=SESSIONS.get();
        if(session==null || session.source!=owner)return 0L;
        final Candidate candidate=session.frameBoundCandidate;
        return sourceCallbackCandidateOwned(owner,exactScreen,candidate)?
            candidate.id:0L;
    }

    // Package-private fixture query ONLY; same-thread, same-owner.
    static Candidate fixtureLastSourceCallbackCandidate(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen) {
        final Session session=SESSIONS.get();
        return session!=null && session.source==owner &&
            owner.actionSourceFor(exactScreen)?
            session.frameBoundCandidate:null;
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
        OriginalVanillaGuiWglFrameEvidence.retireIfOwner(owner);
    }
    private OriginalVanillaGuiEventBridge(){}
}
