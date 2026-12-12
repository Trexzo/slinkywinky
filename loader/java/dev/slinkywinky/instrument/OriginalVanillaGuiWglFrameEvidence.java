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
    /** R511: one native GL11 paint returns immutable read-only rows. */
    interface RowPainter extends Painter {
        int[] paintRows(long context,long dc,int fbWidth,int fbHeight);
    }
    /** R512: the same GL11 frame with preview-only switch geometry. */
    interface TogglePainter extends RowPainter {
        int[] paintToggles(long context,long dc,int fbWidth,int fbHeight);
    }
    /** R514 independent JNI native-disabled Sprint owner read-only join.
     * The embedded toggle boxes remain R512 previews, not native input. */
    interface NativeOwnerPainter extends TogglePainter {
        long[] paintNativeOwner(long context,long dc,int fbWidth,int fbHeight);
        long[] currentNativeOwner();
    }
    /** R515: the actual R467 disabled source Sprint state is painted
     * only on catalog 25, and never grants native GUI input authority. */
    interface SprintSourcePainter extends NativeOwnerPainter {
        long[] paintSprintSource(long context,long dc,
                                 int fbWidth,int fbHeight);
    }
    // R516: both original UI mouse edges are verified by a second,
    // one-shot native receipt. This is NOT a module action or ACK.
    interface InputLeasePainter extends SprintSourcePainter {
        long[] paintInputLease(long sourceFrameSequence,
                               long gl,long dc,int fbWidth,int fbHeight);
        long[] consumeIntent(long currentTick,long generation,
                             long candidateId,long paintSequence,int button,
                             int downX,int downY,int upX,int upY);
    }
    // R517: a verified original native input is reviewed by the REAL
    // disabled owner. No fake activated-state ACK can pass this lease.
    interface OwnerRequestReviewPainter extends InputLeasePainter {
        long[] reviewOriginalRequest(
            long candidateId,long currentTick,long generation);
    }
    // R523 is a distinct 18-long native denial protocol. R517's
    // existing 11-long read-only denial MUST NOT satisfy this schema.
    interface SourceMatchedRequestReviewPainter
            extends OwnerRequestReviewPainter {
        // Original owner-only R521 source receipt. Fixture implementers
        // supply synthetic values explicitly; they cannot claim gameplay.
        long[] currentSourceTriple();
    }

    static boolean r524SourceSnapshotValid(
            long[] sample,long tick,long generation) {
        if(sample==null || sample.length!=6 ||
           tick<=0 || generation<=0 ||
           sample[0]!=tick || sample[1]!=generation ||
           sample[2]<0 || sample[2]>0xffffffffL ||
           sample[3]<0 || sample[3]>0xffffffffL ||
           (sample[4]!=0 && sample[4]!=1) ||
           (sample[5]!=0 && sample[5]!=1))
            return false;
        final float forward=Float.intBitsToFloat((int)sample[2]);
        final float strafe=Float.intBitsToFloat((int)sample[3]);
        return !Float.isNaN(forward) && !Float.isInfinite(forward) &&
               !Float.isNaN(strafe) && !Float.isInfinite(strafe) &&
               forward>=-1.0f && forward<=1.0f &&
               strafe>=-1.0f && strafe<=1.0f;
    }

    static boolean r523SourceDenialValid(
            long[] expected,long[] denied,
            long candidateId,long tick,long generation) {
        return candidateId>0 &&
            r524SourceSnapshotValid(expected,tick,generation) &&
            denied!=null && denied.length==18 &&
            denied[0]==1 && denied[1]>0 &&
            denied[2]==candidateId && denied[3]==tick &&
            denied[4]==generation && denied[5]==25 && denied[6]==1 &&
            denied[7]==expected[2] && denied[8]==expected[3] &&
            denied[9]==expected[4] && denied[10]==expected[5] &&
            denied[11]==1 && denied[12]==0 && denied[13]==0 &&
            denied[14]==0 && denied[15]==0 && denied[16]==0 &&
            denied[17]==1;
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
        int[] boundedRows; // version-1 read-only row geometry.
        int[] boundedToggles; // version-2 preview-only switch geometry.
        long[] nativeOwnerPaint; // R514 exact v3 C++ owner frame tail.
        long[] nativeSprintSourcePaint; // R515 read-only source row.
        long consumedToggleCandidateId;
        long consumedNativeIntentCandidateId; // R516 irreversible one-shot.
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

    static RowPainter nativeRowPainter() {
        return new RowPainter() {
            @Override public boolean paint(long context,long dc,
                                           int fbWidth,int fbHeight) {
                // Refuse accidental R510 scalar paint path.
                return false;
            }
            @Override public int[] paintRows(long context,long dc,
                                            int fbWidth,int fbHeight) {
                return RendererWglEvidence.paintOriginalGuiBoundedRows(
                    context,dc,fbWidth,fbHeight);
            }
        };
    }

    static TogglePainter nativeTogglePainter() {
        return new TogglePainter() {
            @Override public boolean paint(long context,long dc,
                                           int fbWidth,int fbHeight) {
                return false;
            }
            @Override public int[] paintRows(long context,long dc,
                                            int fbWidth,int fbHeight) {
                return null; // Only the v2 single native paint is valid.
            }
            @Override public int[] paintToggles(long context,long dc,
                                               int fbWidth,int fbHeight) {
                return RendererWglEvidence.paintOriginalGuiBoundedToggles(
                    context,dc,fbWidth,fbHeight);
            }
        };
    }

    static NativeOwnerPainter nativeOwnerPainter() {
        return new NativeOwnerPainter() {
            @Override public boolean paint(long gl,long dc,int w,int h) {
                return false;
            }
            @Override public int[] paintRows(long gl,long dc,int w,int h) {
                return null;
            }
            @Override public int[] paintToggles(long gl,long dc,int w,int h) {
                return null;
            }
            @Override public long[] currentNativeOwner() {
                return OriginalVanillaGuiMountedTrial.r514NativeOwnerSnapshot();
            }
            @Override public long[] paintNativeOwner(
                    long gl,long dc,int w,int h) {
                final long[] source=currentNativeOwner();
                final long handle=OriginalVanillaGuiMountedTrial
                    .r514NativeOwnerHandle();
                if(handle==0 || source==null || source.length!=8)
                    return null;
                return RendererWglEvidence.paintOriginalGuiWithNativeOwner(
                    handle,source[0],source[1],gl,dc,w,h);
            }
        };
    }

    static SprintSourcePainter nativeSprintSourcePainter() {
        return new SprintSourcePainter() {
            @Override public boolean paint(long gl,long dc,int w,int h) {
                return false;
            }
            @Override public int[] paintRows(long gl,long dc,int w,int h) {
                return null;
            }
            @Override public int[] paintToggles(long gl,long dc,int w,int h) {
                return null;
            }
            @Override public long[] paintNativeOwner(
                    long gl,long dc,int w,int h) {
                return null; // No R514 fallback for R515 source painting.
            }
            @Override public long[] currentNativeOwner() {
                return OriginalVanillaGuiMountedTrial.r514NativeOwnerSnapshot();
            }
            @Override public long[] paintSprintSource(
                    long gl,long dc,int w,int h) {
                final long[] source=currentNativeOwner();
                final long handle=OriginalVanillaGuiMountedTrial
                    .r514NativeOwnerHandle();
                if(handle==0 || source==null || source.length!=8)
                    return null;
                return RendererWglEvidence.paintOriginalSprintOwnerRow(
                    handle,source[0],source[1],gl,dc,w,h);
            }
        };
    }

    static InputLeasePainter nativeInputLeasePainter() {
        return new InputLeasePainter() {
            @Override public boolean paint(long gl,long dc,int w,int h) {
                return false;
            }
            @Override public int[] paintRows(long gl,long dc,int w,int h) {
                return null;
            }
            @Override public int[] paintToggles(long gl,long dc,int w,int h) {
                return null;
            }
            @Override public long[] paintNativeOwner(
                    long gl,long dc,int w,int h) {
                return null;
            }
            @Override public long[] paintSprintSource(
                    long gl,long dc,int w,int h) {
                return null; // No R515 untracked-paint fallback.
            }
            @Override public long[] currentNativeOwner() {
                return OriginalVanillaGuiMountedTrial.r514NativeOwnerSnapshot();
            }
            @Override public long[] paintInputLease(
                    long sequence,long gl,long dc,int w,int h) {
                final long[] source=currentNativeOwner();
                final long handle=OriginalVanillaGuiMountedTrial
                    .r514NativeOwnerHandle();
                if(handle==0 || sequence<=0 ||
                   source==null || source.length!=8)return null;
                return RendererWglEvidence.paintOriginalSprintInputLease(
                    handle,source[0],source[1],sequence,gl,dc,w,h);
            }
            @Override public long[] consumeIntent(
                    long tick,long gen,long id,long sequence,int button,
                    int downX,int downY,int upX,int upY) {
                final long handle=OriginalVanillaGuiMountedTrial
                    .r514NativeOwnerHandle();
                if(handle==0)return null;
                return RendererWglEvidence.consumeOriginalSprintIntent(
                    handle,tick,gen,id,sequence,button,
                    downX,downY,upX,upY);
            }
        };
    }

    static OwnerRequestReviewPainter nativeOwnerRequestReviewPainter() {
        return new OwnerRequestReviewPainter() {
            @Override public boolean paint(long gl,long dc,int w,int h) {
                return false;
            }
            @Override public int[] paintRows(long gl,long dc,int w,int h) {
                return null;
            }
            @Override public int[] paintToggles(long gl,long dc,int w,int h) {
                return null;
            }
            @Override public long[] paintNativeOwner(
                    long gl,long dc,int w,int h) {
                return null;
            }
            @Override public long[] paintSprintSource(
                    long gl,long dc,int w,int h) {
                return null;
            }
            @Override public long[] currentNativeOwner() {
                return OriginalVanillaGuiMountedTrial.r514NativeOwnerSnapshot();
            }
            @Override public long[] paintInputLease(
                    long sequence,long gl,long dc,int w,int h) {
                final long[] source=currentNativeOwner();
                final long handle=OriginalVanillaGuiMountedTrial
                    .r514NativeOwnerHandle();
                if(handle==0 || sequence<=0 ||
                   source==null || source.length!=8)return null;
                return RendererWglEvidence.paintOriginalSprintInputLease(
                    handle,source[0],source[1],sequence,gl,dc,w,h);
            }
            @Override public long[] consumeIntent(
                    long tick,long gen,long id,long sequence,int button,
                    int downX,int downY,int upX,int upY) {
                final long handle=OriginalVanillaGuiMountedTrial
                    .r514NativeOwnerHandle();
                if(handle==0)return null;
                return RendererWglEvidence.stageOriginalSprintOwnerRequest(
                    handle,tick,gen,id,sequence,button,
                    downX,downY,upX,upY);
            }
            @Override public long[] reviewOriginalRequest(
                    long candidateId,long tick,long generation) {
                final long handle=OriginalVanillaGuiMountedTrial
                    .r514NativeOwnerHandle();
                if(handle==0)return null;
                return RendererWglEvidence.reviewOriginalSprintOwnerRequest(
                    handle,candidateId,tick,generation);
            }
        };
    }

    static SourceMatchedRequestReviewPainter
            nativeSourceMatchedRequestReviewPainter() {
        // Reuse R517's original GL11 painted geometry and one-shot
        // native request staging; only the final owner review differs.
        final OwnerRequestReviewPainter original=nativeOwnerRequestReviewPainter();
        return new SourceMatchedRequestReviewPainter() {
            @Override public boolean paint(long gl,long dc,int w,int h) {
                return original.paint(gl,dc,w,h);
            }
            @Override public int[] paintRows(long gl,long dc,int w,int h) {
                return original.paintRows(gl,dc,w,h);
            }
            @Override public int[] paintToggles(long gl,long dc,int w,int h) {
                return original.paintToggles(gl,dc,w,h);
            }
            @Override public long[] paintNativeOwner(
                    long gl,long dc,int w,int h) {
                return original.paintNativeOwner(gl,dc,w,h);
            }
            @Override public long[] paintSprintSource(
                    long gl,long dc,int w,int h) {
                return original.paintSprintSource(gl,dc,w,h);
            }
            @Override public long[] currentNativeOwner() {
                return original.currentNativeOwner();
            }
            @Override public long[] currentSourceTriple() {
                return OriginalVanillaGuiMountedTrial
                    .r523NativeSourceTripleReceipt();
            }
            @Override public long[] paintInputLease(
                    long seq,long gl,long dc,int w,int h) {
                return original.paintInputLease(seq,gl,dc,w,h);
            }
            @Override public long[] consumeIntent(
                    long tick,long gen,long id,long sequence,int button,
                    int downX,int downY,int upX,int upY) {
                return original.consumeIntent(tick,gen,id,sequence,button,
                    downX,downY,upX,upY);
            }
            @Override public long[] reviewOriginalRequest(
                    long candidateId,long tick,long generation) {
                final long handle=OriginalVanillaGuiMountedTrial
                    .r514NativeOwnerHandle();
                if(handle==0)return null;
                return RendererWglEvidence.reviewOriginalSprintSourceMatchedDenial(
                    handle,candidateId,tick,generation);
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
        s.boundedRows=null;
        s.boundedToggles=null;
        s.nativeOwnerPaint=null;
        s.nativeSprintSourcePaint=null;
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
        // A new draw never inherits a prior native row/paint receipt.
        s.boundedRows=null;
        s.boundedToggles=null;
        s.nativeOwnerPaint=null;
        s.nativeSprintSourcePaint=null;
        s.paintedFrameSequence=0;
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
                if(s.painter instanceof SprintSourcePainter) {
                    final SprintSourcePainter painted=
                        (SprintSourcePainter)s.painter;
                    final long[] before=painted.currentNativeOwner();
                    final long[] v4=s.painter instanceof InputLeasePainter?
                        ((InputLeasePainter)s.painter).paintInputLease(
                            s.frameSequence,s.context,s.dc,
                            s.fbWidth,s.fbHeight):
                        painted.paintSprintSource(
                            s.context,s.dc,s.fbWidth,s.fbHeight);
                    final long[] after=painted.currentNativeOwner();
                    if(!validNativeSprintSourcePaint(
                            v4,s.fbWidth,s.fbHeight,before,after)) {
                        ++s.refusedPaints;
                        poison(s);
                        return;
                    }
                    final int[] v2=new int[85];
                    for(int i=0;i<85;i++)v2[i]=(int)v4[i];
                    v2[0]=2; // The mouse switches are still previews.
                    s.boundedToggles=v2;
                    s.boundedRows=new int[45];
                    System.arraycopy(v2,0,s.boundedRows,0,45);
                    s.boundedRows[0]=1;
                    s.nativeOwnerPaint=after.clone();
                    s.nativeSprintSourcePaint=v4.clone();
                } else if(s.painter instanceof NativeOwnerPainter) {
                    final NativeOwnerPainter joined=
                        (NativeOwnerPainter)s.painter;
                    final long[] before=joined.currentNativeOwner();
                    final long[] v3=joined.paintNativeOwner(
                        s.context,s.dc,s.fbWidth,s.fbHeight);
                    final long[] after=joined.currentNativeOwner();
                    if(!validNativeOwnerPaint(
                            v3,s.fbWidth,s.fbHeight,before,after)) {
                        ++s.refusedPaints;
                        poison(s);
                        return;
                    }
                    final int[] v2=new int[85];
                    for(int i=0;i<85;i++)v2[i]=(int)v3[i];
                    v2[0]=2; // The geometry is still preview-only.
                    s.boundedToggles=v2;
                    s.boundedRows=new int[45];
                    System.arraycopy(v2,0,s.boundedRows,0,45);
                    s.boundedRows[0]=1;
                    s.nativeOwnerPaint=after.clone();
                } else if(s.painter instanceof TogglePainter) {
                    final int[] v2=((TogglePainter)s.painter).paintToggles(
                        s.context,s.dc,s.fbWidth,s.fbHeight);
                    if(!validBoundedToggles(v2,s.fbWidth,s.fbHeight)) {
                        ++s.refusedPaints;
                        poison(s);
                        return;
                    }
                    s.boundedToggles=v2.clone();
                    // Compatible with the already verified R511 row
                    // classifier, but NEVER grants native owner state.
                    s.boundedRows=new int[45];
                    System.arraycopy(v2,0,s.boundedRows,0,45);
                    s.boundedRows[0]=1;
                } else if(s.painter instanceof RowPainter) {
                    final int[] rows=((RowPainter)s.painter).paintRows(
                        s.context,s.dc,s.fbWidth,s.fbHeight);
                    if(!validBoundedRows(rows,s.fbWidth,s.fbHeight)) {
                        ++s.refusedPaints;
                        poison(s);
                        return;
                    }
                    s.boundedRows=rows.clone();
                } else if(!s.painter.paint(s.context,s.dc,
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

    /** R511 exact JNI wire; every row is only display metadata. */
    static boolean validBoundedRows(int[] rows,int fbW,int fbH) {
        if(rows==null || rows.length!=45 || rows[0]!=1 ||
           rows[1]<1 || rows[1]>8 ||
           rows[2]<0 || rows[2]>4 ||
           rows[3]!=fbW || rows[4]!=fbH ||
           fbW<320 || fbW>8192 || fbH<240 || fbH>8192)
            return false;
        int previous=-1;
        for(int i=0;i<8;i++) {
            final int p=5+5*i;
            if(i>=rows[1]) {
                // No hidden/unpainted rows behind the declared count.
                for(int j=p;j<p+5;j++)if(rows[j]!=0)return false;
                continue;
            }
            final int catalog=rows[p];
            final int left=rows[p+1],top=rows[p+2];
            final int right=rows[p+3],bottom=rows[p+4];
            if(catalog<=previous || catalog>=67 ||
               left<0 || top<0 || right>fbW || bottom>fbH ||
               right-left<4 || bottom-top<4)return false;
            for(int j=0;j<i;j++) {
                final int old=5+5*j;
                if(left<rows[old+3] && right>rows[old+1] &&
                   top<rows[old+4] && bottom>rows[old+2])
                    return false;
            }
            previous=catalog;
        }
        return true;
    }

    /** R512 strict read-only version-2 preview switch wire. */
    static boolean validBoundedToggles(int[] v,int fbW,int fbH) {
        if(v==null || v.length!=85 || v[0]!=2)return false;
        final int[] v1=new int[45];
        System.arraycopy(v,0,v1,0,45);
        v1[0]=1;
        if(!validBoundedRows(v1,fbW,fbH))return false;
        for(int i=0;i<8;i++) {
            final int k=45+5*i;
            final int left=v[k],top=v[k+1];
            final int right=v[k+2],bottom=v[k+3],origin=v[k+4];
            // R512 cannot report a genuine native owner (origin 2).
            if(origin==0) {
                if(left!=0 || top!=0 || right!=0 || bottom!=0)
                    return false;
                continue;
            }
            if(origin!=1 || i>=v[1])return false;
            final int row=5+5*i;
            if(left<v[row+1] || top<v[row+2] ||
               right>v[row+3] || bottom>v[row+4] ||
               right-left<4 || bottom-top<4)return false;
        }
        return true;
    }

    /**
     * R514 wire v3: immutable source-backed native owner state
     * AND preview-only GL11 menu geometry in one render receipt.
     * This MUST NOT grant NativeOwnerProbe switch authorization.
     */
    static boolean validNativeOwnerPaint(long[] v,int fbW,int fbH,
                                         long[] before,long[] after) {
        if(v==null || v.length!=93 || v[0]!=3 ||
           before==null || before.length!=8 ||
           after==null || after.length!=8 ||
           before[0]<=0 || before[1]<=0 || before[2]!=1 ||
           before[3]<0 || before[3]>1 ||
           before[4]<0 || before[4]>before[3] ||
           before[5]!=0 || before[6]!=0 || before[7]!=1)
            return false;
        for(int i=0;i<8;i++)
            if(v[85+i]!=before[i] || after[i]!=before[i])
                return false;
        final int[] preview=new int[85];
        for(int i=0;i<85;i++) {
            if(v[i]<Integer.MIN_VALUE || v[i]>Integer.MAX_VALUE)
                return false;
            preview[i]=(int)v[i];
        }
        preview[0]=2;
        return validBoundedToggles(preview,fbW,fbH);
    }

    /** Read-only same-frame native state; no request IDs or JNI pointers. */
    static long[] paintedNativeOwnerSnapshot(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen) {
        final Lease s=LEASE.get();
        if(s==null || s.poisoned || s.nativeOwnerPaint==null ||
           owner!=s.owner || exactScreen!=s.screen ||
           Thread.currentThread()!=s.thread ||
           !owner.actionSourceFor(exactScreen) ||
           s.paintedFrameSequence==0 ||
           s.paintedFrameSequence!=s.frameSequence)
            return null;
        return s.nativeOwnerPaint.clone();
    }

    /** R515 v4: exactly one source-painted disabled Sprint switch,
     * but NO native MenuNativeOwnerPaint / GUI request authority. */
    static boolean validNativeSprintSourcePaint(
            long[] v,int fbW,int fbH,long[] before,long[] after) {
        if(v==null || v.length!=96 || v[0]!=4 || v[2]!=1 ||
           v[93]!=25 || before==null || before.length!=8 ||
           v[94]!=before[0] || v[95]!=before[1])
            return false;
        final long[] old=new long[93];
        System.arraycopy(v,0,old,0,93);
        old[0]=3;
        if(!validNativeOwnerPaint(old,fbW,fbH,before,after))
            return false;
        int matches=0;
        for(int i=0;i<v[1];i++) {
            if(v[5+5*i]!=25)continue;
            if(v[45+5*i+4]!=1)return false;
            ++matches;
        }
        return matches==1;
    }

    /**
     * R515 read-only proof that the EXACT rendered Sprint catalog row
     * used genuine source state. The returned state is an immutable
     * diagnostic COPY and never an input or activation token.
     */
    static long[] paintedSprintSourceSnapshot(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen) {
        final Lease s=LEASE.get();
        if(s==null || s.poisoned || s.nativeSprintSourcePaint==null ||
           owner!=s.owner || exactScreen!=s.screen ||
           Thread.currentThread()!=s.thread ||
           !owner.actionSourceFor(exactScreen) ||
           s.paintedFrameSequence==0 ||
           s.paintedFrameSequence!=s.frameSequence)
            return null;
        final long[] v=s.nativeSprintSourcePaint;
        return new long[]{v[93],v[94],v[95],v[90],v[91]};
    }

    /**
     * R516: same-owner original Minecraft mouse press + release within
     * the ONE GL11-painted Sprint switch, now consumed against the C++
     * native observation's exact previously painted rectangle.
     * A native receipt is intent ONLY; module request and ACK remain 0.
     * Call AFTER R512 one-shot preview-toggle classification succeeded.
     */
    static long[] consumeNativeSprintIntent(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen,
            OriginalVanillaGuiEventBridge.Candidate candidate) {
        final Lease s=LEASE.get();
        if(s==null || s.poisoned || !(s.painter instanceof InputLeasePainter) ||
           s.nativeSprintSourcePaint==null || s.boundedToggles==null ||
           owner!=s.owner || exactScreen!=s.screen ||
           Thread.currentThread()!=s.thread ||
           !owner.actionSourceFor(exactScreen) || candidate==null ||
           candidate.button!=0 ||
           !OriginalVanillaGuiEventBridge.sourceCallbackCandidateOwned(
               owner,exactScreen,candidate) ||
           candidate.id<=s.consumedNativeIntentCandidateId ||
           candidate.id!=s.consumedToggleCandidateId ||
           candidate.id!=s.consumedCandidateId ||
           s.paintedFrameSequence==0 ||
           s.paintedFrameSequence!=s.frameSequence ||
           candidate.pressFrameSequence!=s.paintedFrameSequence ||
           candidate.releaseFrameSequence!=s.paintedFrameSequence ||
           candidate.guiWidth!=s.guiWidth ||
           candidate.guiHeight!=s.guiHeight)
            return null;
        final long[] painted=s.nativeSprintSourcePaint;
        final long[] current=((InputLeasePainter)s.painter).currentNativeOwner();
        if(current==null || current.length!=8 ||
           painted.length!=96 || painted[93]!=25 ||
           painted[85]<=0 || painted[86]<=0 ||
           painted[85]==Long.MAX_VALUE ||
           current[0]!=painted[85]+1 ||
           current[1]!=painted[86] ||
           current[2]!=1 || current[5]!=0 || current[6]!=0 ||
           current[7]!=1)return null;
        final int[] down=OriginalVanillaGuiFramebufferMapper.toFramebuffer(
            candidate.startX,candidate.startY,s.guiWidth,s.guiHeight,
            s.fbWidth,s.fbHeight);
        final int[] up=OriginalVanillaGuiFramebufferMapper.toFramebuffer(
            candidate.endX,candidate.endY,s.guiWidth,s.guiHeight,
            s.fbWidth,s.fbHeight);
        if(down==null || up==null)return null;
        int sprintRows=0;
        for(int i=0;i<s.boundedToggles[1];i++) {
            if(s.boundedToggles[5+i*5]!=25)continue;
            ++sprintRows;
            final int base=45+i*5;
            if(s.boundedToggles[base+4]!=1 ||
               down[0]<s.boundedToggles[base] ||
               down[0]>=s.boundedToggles[base+2] ||
               down[1]<s.boundedToggles[base+1] ||
               down[1]>=s.boundedToggles[base+3] ||
               up[0]<s.boundedToggles[base] ||
               up[0]>=s.boundedToggles[base+2] ||
               up[1]<s.boundedToggles[base+1] ||
               up[1]>=s.boundedToggles[base+3])return null;
        }
        if(sprintRows!=1)return null;
        // Irreversible before JNI: failure may not be retried.
        s.consumedNativeIntentCandidateId=candidate.id;
        try {
            final long[] acknowledged=((InputLeasePainter)s.painter)
                .consumeIntent(current[0],current[1],candidate.id,
                    s.paintedFrameSequence,candidate.button,
                    down[0],down[1],up[0],up[1]);
            if(acknowledged==null || acknowledged.length!=9 ||
               acknowledged[0]!=1 ||
               acknowledged[1]!=candidate.id ||
               acknowledged[2]!=painted[85] ||
               acknowledged[3]!=current[0] ||
               acknowledged[4]!=current[1] ||
               acknowledged[5]!=s.paintedFrameSequence ||
               acknowledged[6]!=25 ||
               acknowledged[7]!=0 || acknowledged[8]!=0)
                return null;
            if(s.painter instanceof OwnerRequestReviewPainter) {
                // Only the independently published native owner can
                // deny the proposed enable request. A Java preview
                // cannot forge a module ACK or call the controller.
                final SourceMatchedRequestReviewPainter matched=
                    s.painter instanceof SourceMatchedRequestReviewPainter?
                    (SourceMatchedRequestReviewPainter)s.painter:null;
                // R524: refuse missing/stale/invalid original source
                // BEFORE invoking the native denial reviewer.
                final long[] currentSource=matched==null?null:
                    matched.currentSourceTriple();
                final long[] before=currentSource==null?null:
                    currentSource.clone();
                if(matched!=null &&
                   !r524SourceSnapshotValid(
                       before,current[0],current[1]))
                    return null;
                final long[] denied=((OwnerRequestReviewPainter)s.painter)
                    .reviewOriginalRequest(
                        candidate.id,current[0],current[1]);
                if(matched!=null) {
                    // A concurrent/source-world change cannot be used to
                    // validate a denial for the earlier painted GUI frame.
                    final long[] after=matched.currentSourceTriple();
                    if(!java.util.Arrays.equals(before,after) ||
                       !r523SourceDenialValid(before,denied,
                            candidate.id,current[0],current[1]))
                        return null;
                    return denied.clone();
                }
                if(denied==null || denied.length!=11 ||
                   denied[0]!=1 || denied[1]<=0 ||
                   denied[2]!=candidate.id ||
                   denied[3]!=current[0] ||
                   denied[4]!=current[1] ||
                   denied[5]!=25 || denied[6]!=1 ||
                   denied[7]!=0 || denied[8]!=0 ||
                   denied[9]!=0 || denied[10]!=1)
                    return null;
                return denied.clone();
            }
            return acknowledged.clone();
        }catch(Throwable ignored) {
            return null; // Do not change original Minecraft input dispatch.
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

    /**
     * R511: classify the same one-shot source click in the read-only
     * GL11-painted rows. Must follow a successful painted-frame match
     * on this exact owner tick. No hit kind can activate a module.
     */
    static int paintedRowForConsumedCandidate(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen,
            OriginalVanillaGuiEventBridge.Candidate candidate) {
        final Lease s=LEASE.get();
        if(s==null || s.poisoned || s.boundedRows==null ||
           owner!=s.owner || exactScreen!=s.screen ||
           Thread.currentThread()!=s.thread ||
           !owner.actionSourceFor(exactScreen) || candidate==null ||
           candidate.button!=0 ||
           candidate.id!=s.consumedCandidateId ||
           candidate.pressFrameSequence!=s.paintedFrameSequence ||
           candidate.releaseFrameSequence!=s.paintedFrameSequence ||
           candidate.guiWidth!=s.guiWidth ||
           candidate.guiHeight!=s.guiHeight)
            return -1;
        final int[] start=
            OriginalVanillaGuiFramebufferMapper.toFramebuffer(
                candidate.startX,candidate.startY,
                s.guiWidth,s.guiHeight,s.fbWidth,s.fbHeight);
        final int[] end=
            OriginalVanillaGuiFramebufferMapper.toFramebuffer(
                candidate.endX,candidate.endY,
                s.guiWidth,s.guiHeight,s.fbWidth,s.fbHeight);
        if(start==null || end==null)return -1;
        for(int i=0;i<s.boundedRows[1];i++) {
            final int k=5+i*5;
            if(start[0]>=s.boundedRows[k+1] &&
               start[0]<s.boundedRows[k+3] &&
               end[0]>=s.boundedRows[k+1] &&
               end[0]<s.boundedRows[k+3] &&
               start[1]>=s.boundedRows[k+2] &&
               start[1]<s.boundedRows[k+4] &&
               end[1]>=s.boundedRows[k+2] &&
               end[1]<s.boundedRows[k+4])
                return s.boundedRows[k];
        }
        return -1;
    }

    /**
     * R512: original mouse edges targeted this PREVIEW-ONLY native
     * GL11 switch. Returns a catalog index for diagnostics, NEVER a
     * module request or gameplay activation. Rejects any v2 "owner"
     * provenance, repeated query or changed source frame.
     */
    static int paintedPreviewToggleForConsumedCandidate(
            OriginalVanillaScreenOwnerPort owner,Object exactScreen,
            OriginalVanillaGuiEventBridge.Candidate candidate) {
        final Lease s=LEASE.get();
        if(s==null || s.poisoned || s.boundedToggles==null ||
           owner!=s.owner || exactScreen!=s.screen ||
           Thread.currentThread()!=s.thread ||
           !owner.actionSourceFor(exactScreen) || candidate==null ||
           candidate.button!=0 ||
           candidate.id!=s.consumedCandidateId ||
           candidate.id<=s.consumedToggleCandidateId ||
           candidate.pressFrameSequence!=s.paintedFrameSequence ||
           candidate.releaseFrameSequence!=s.paintedFrameSequence ||
           candidate.guiWidth!=s.guiWidth ||
           candidate.guiHeight!=s.guiHeight)
            return -1;
        final int[] down=OriginalVanillaGuiFramebufferMapper.toFramebuffer(
            candidate.startX,candidate.startY,
            s.guiWidth,s.guiHeight,s.fbWidth,s.fbHeight);
        final int[] up=OriginalVanillaGuiFramebufferMapper.toFramebuffer(
            candidate.endX,candidate.endY,
            s.guiWidth,s.guiHeight,s.fbWidth,s.fbHeight);
        if(down==null || up==null)return -1;
        final int[] v=s.boundedToggles;
        for(int i=0;i<v[1];i++) {
            final int sw=45+5*i;
            if(v[sw+4]!=1)continue; // No module owner is authorized.
            if(down[0]>=v[sw] && down[0]<v[sw+2] &&
               up[0]>=v[sw] && up[0]<v[sw+2] &&
               down[1]>=v[sw+1] && down[1]<v[sw+3] &&
               up[1]>=v[sw+1] && up[1]<v[sw+3]) {
                s.consumedToggleCandidateId=candidate.id;
                return v[5+5*i];
            }
        }
        return -1;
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
