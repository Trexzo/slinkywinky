package dev.slinkywinky.instrument;

/**
 * R509: opt-in, read-only original GuiScreen draw -> current WGL surface
 * correlation. Uses R78's existing native snapshot, but NEVER performs
 * GL drawing, hit-testing, module requests or gameplay actions.
 *
 * The active source owner and first-party screen identity must already
 * have passed the original Minecraft loaded-class SHA/ABI gate.
 */
final class OriginalVanillaGuiWglFrameEvidence {
    interface SnapshotReader {
        long[] read();
    }
    /** R510: existing bounded GL11 menu draw receipt, never gameplay. */
    interface Painter {
        boolean paint(long context,long dc,int fbWidth,int fbHeight);
    }

    private static final class Lease {
        final OriginalVanillaScreenOwnerPort owner;
        final Object screen;
        final Thread thread=Thread.currentThread();
        final SnapshotReader reader;
        final Painter painter; // Null in every passive R509 session.
        long context,dc;
        int fbWidth,fbHeight;
        long frameSequence,consumedCandidateId,paintedFrameSequence;
        int guiWidth,guiHeight;
        int acceptedDraws,acceptedClicks,rejectedClicks;
        int paintedDraws,refusedPaints;
        boolean poisoned;
        Lease(OriginalVanillaScreenOwnerPort owner,Object screen,
              SnapshotReader reader,Painter painter) {
            this.owner=owner;this.screen=screen;
            this.reader=reader;this.painter=painter;
        }
    }

    private static final ThreadLocal<Lease> LEASE=new ThreadLocal<Lease>();
    private OriginalVanillaGuiWglFrameEvidence(){}

    static SnapshotReader nativeReader(String dllPath)throws Exception {
        // RendererWglEvidence's existing exact-name canonical-file and
        // System.load gate is called ONLY after live original admission.
        RendererWglEvidence.open(dllPath);
        return new SnapshotReader() {
            @Override public long[] read() {
                return RendererWglEvidence.currentOriginalGuiWglSnapshot();
            }
        };
    }

    static Painter nativePainter() {
        // Reuse R91's context-pinned, GL-state restoring native draw.
        return new Painter() {
            @Override public boolean paint(long context,long dc,
                                           int fbWidth,int fbHeight) {
                return RendererWglEvidence.paintOriginalGuiBoundedOverlay(
                    context,dc,fbWidth,fbHeight);
            }
        };
    }

    static boolean begin(OriginalVanillaScreenOwnerPort owner,
                         Object exactScreen,SnapshotReader reader) {
        return begin(owner,exactScreen,reader,null);
    }

    static boolean begin(OriginalVanillaScreenOwnerPort owner,
                         Object exactScreen,SnapshotReader reader,
                         Painter painter) {
        if(reader==null || owner==null || exactScreen==null ||
           LEASE.get()!=null || !owner.actionSourceFor(exactScreen))
            return false;
        LEASE.set(new Lease(owner,exactScreen,reader,painter));
        return true;
    }

    private static void poison(Lease s) {
        s.poisoned=true;
        s.frameSequence=0;
        s.paintedFrameSequence=0;
        s.guiWidth=s.guiHeight=0;
    }

    static void observed(OriginalVanillaScreenOwnerPort owner,
                         Object exactScreen,long frameSequence,
                         int guiWidth,int guiHeight,int mouseX,int mouseY) {
        final Lease s=LEASE.get();
        if(s==null)return; // R504/R506-R508: no JNI, even when drawn.
        if(Thread.currentThread()!=s.thread || owner!=s.owner ||
           exactScreen!=s.screen || !owner.actionSourceFor(exactScreen)){
            poison(s);
            return;
        }
        if(s.poisoned)return;
        try {
            if(frameSequence<=0 ||
               (s.frameSequence>0 && frameSequence<=s.frameSequence))
                {poison(s);return;}
            final long[] v=s.reader.read();
            if(v==null || v.length!=6 || v[0]==0 || v[1]==0 ||
               v[2]!=0 || v[3]!=0 || v[4]<320 || v[4]>8192 ||
               v[5]<240 || v[5]>8192) {
                poison(s);
                return;
            }
            final int width=(int)v[4],height=(int)v[5];
            final int[] pixel=
                OriginalVanillaGuiFramebufferMapper.toFramebuffer(
                    mouseX,mouseY,guiWidth,guiHeight,width,height);
            if(pixel==null) {poison(s);return;}
            if(s.context!=0 && (s.context!=v[0] || s.dc!=v[1] ||
                                s.fbWidth!=width || s.fbHeight!=height)) {
                // A context/DC or framebuffer identity change requires
                // a new authorized session; never reuse an old paint.
                poison(s);
                return;
            }
            if(s.context==0) {
                s.context=v[0];s.dc=v[1];
                s.fbWidth=width;s.fbHeight=height;
            }
            s.frameSequence=frameSequence;
            s.guiWidth=guiWidth;s.guiHeight=guiHeight;
            ++s.acceptedDraws;
            if(s.painter!=null) {
                // Source-owned draw, valid WGL/viewport; native renderer
                // verifies its own state restoration before acknowledging.
                if(!s.painter.paint(s.context,s.dc,
                                    s.fbWidth,s.fbHeight)) {
                    ++s.refusedPaints;
                    poison(s);
                    return;
                }
                s.paintedFrameSequence=frameSequence;
                ++s.paintedDraws;
            }
        }catch(Throwable ignored) {
            // JNI or GL failures must never disrupt vanilla render.
            poison(s);
        }
    }

    static void revokeIfOwner(OriginalVanillaScreenOwnerPort owner) {
        final Lease s=LEASE.get();
        if(s!=null && s.owner==owner)poison(s);
    }

    /**
     * R509: source callbacks and the native surface are read-only.
     * Return a diagnostic correlation, NOT a painted menu hit or toggle.
     * A separate native GL11 paint receipt would still be required.
     */
    static boolean matchesCandidate(OriginalVanillaScreenOwnerPort owner,
                                    Object exactScreen,
                                    OriginalVanillaGuiEventBridge.Candidate c) {
        final Lease s=LEASE.get();
        if(s==null || s.poisoned || c==null || owner!=s.owner ||
           exactScreen!=s.screen || Thread.currentThread()!=s.thread ||
           !owner.actionSourceFor(exactScreen)){
            if(s!=null)++s.rejectedClicks;
            return false;
        }
        // The current WGL surface only certifies its most recent draw.
        // No historical WGL identity is invented for earlier frames.
        if(c.id<=s.consumedCandidateId || c.button<0 || c.button>7 ||
           c.pressFrameSequence!=s.frameSequence ||
           c.releaseFrameSequence!=s.frameSequence ||
           c.guiWidth!=s.guiWidth || c.guiHeight!=s.guiHeight ||
           OriginalVanillaGuiFramebufferMapper.toFramebuffer(
               c.startX,c.startY,c.guiWidth,c.guiHeight,
               s.fbWidth,s.fbHeight)==null ||
           OriginalVanillaGuiFramebufferMapper.toFramebuffer(
               c.endX,c.endY,c.guiWidth,c.guiHeight,
               s.fbWidth,s.fbHeight)==null){
            ++s.rejectedClicks;
            return false;
        }
        s.consumedCandidateId=c.id;
        ++s.acceptedClicks;
        return true;
    }

    /** A painted-frame match is observation only, NEVER a native ACK. */
    static boolean matchesPaintedCandidate(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen,
            OriginalVanillaGuiEventBridge.Candidate candidate) {
        final Lease s=LEASE.get();
        if(s==null || s.painter==null || s.poisoned ||
           s.paintedFrameSequence==0 ||
           s.paintedFrameSequence!=s.frameSequence) {
            if(s!=null)++s.rejectedClicks;
            return false;
        }
        return matchesCandidate(owner,exactScreen,candidate);
    }

    static int fixturePaintedDraws(OriginalVanillaScreenOwnerPort owner) {
        final Lease s=LEASE.get();
        return s!=null && s.owner==owner?s.paintedDraws:0;
    }
    static int fixturePaintFailures(OriginalVanillaScreenOwnerPort owner) {
        final Lease s=LEASE.get();
        return s!=null && s.owner==owner?s.refusedPaints:0;
    }
    static int fixtureDraws(OriginalVanillaScreenOwnerPort owner) {
        final Lease s=LEASE.get();
        return s!=null && s.owner==owner?s.acceptedDraws:0;
    }

    static boolean fixturePoisoned(OriginalVanillaScreenOwnerPort owner) {
        final Lease s=LEASE.get();
        return s!=null && s.owner==owner && s.poisoned;
    }

    static void retireIfOwner(OriginalVanillaScreenOwnerPort owner) {
        final Lease s=LEASE.get();
        if(s!=null && s.owner==owner && Thread.currentThread()==s.thread)
            LEASE.remove();
    }
}
