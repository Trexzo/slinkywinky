package dev.slinkywinky.instrument;

/**
 * R492: bounded, copy-only owner-thread callback receipt. No coordinates,
 * characters, key codes, game objects or JNI calls leave the callback.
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
        Session(OriginalVanillaScreenOwnerPort source){this.source=source;}
    }
    static final class Receipt {
        final int draw,mouse,mouseCandidateB,keyboard,accepted;
        Receipt(Session s) {
            draw=s.draw;mouse=s.mouse;mouseCandidateB=s.mouseCandidateB;
            keyboard=s.keyboard;accepted=s.accepted;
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
