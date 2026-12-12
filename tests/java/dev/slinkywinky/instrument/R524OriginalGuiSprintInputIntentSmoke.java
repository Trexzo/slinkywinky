package dev.slinkywinky.instrument;

import java.lang.reflect.Method;

/**
 * R524 source-shaped Java 8 test. Fake GL11 and native owner only:
 * verifies that the genuine original GuiScreen candidate needs the
 * previous source-painted native Sprint switch AND next original tick.
 * No game input interception, module action or owner acknowledgement.
 */
public final class R524OriginalGuiSprintInputIntentSmoke {
    private static void check(boolean yes,String why) {
        if(!yes)throw new AssertionError("R524 "+why);
    }
    private static final class Reader
            implements OriginalVanillaGuiWglFrameEvidence.SnapshotReader {
        long context=11L;
        @Override public long[] read() {
            return new long[]{context,22L,0L,0L,1280L,720L};
        }
    }
    private static final class Source
            implements OriginalVanillaGuiNativeOwnerProbe.Source {
        int calls;
        @Override public ObservedState.Frame sample() {
            return new ObservedState.Frame(1000L+50L*(++calls),2L,3,
                new double[6],new float[2],true,false,false,0);
        }
    }
    private static final class Backend
            implements OriginalVanillaGuiNativeOwnerProbe.NativeBackend {
        int observed,opened,closed;
        boolean selected;
        @Override public long open() {++opened;return 517;}
        @Override public int observe(long h,ObservedState.Frame f) {
            check(h==517 && f.generation==2,"wrong source JNI handle");
            ++observed;return 1;
        }
        @Override public long[] read(long h) {
            check(h==517,"foreign JNI owner handle");
            return new long[]{observed,2,1,1,0,selected?1:0,0,1};
        }
        @Override public boolean close(long h) {
            check(h==517,"wrong native owner close");
            ++closed;return true;
        }
    }
    private static final class Painter
            implements OriginalVanillaGuiWglFrameEvidence.SourceMatchedRequestReviewPainter {
        final OriginalVanillaGuiNativeOwnerProbe owner;
        final String mode;
        int drawn,consumed,reviews,sourceReads;
        long paintedTick,paintSequence;
        boolean used;
        Painter(OriginalVanillaGuiNativeOwnerProbe owner,String mode) {
            this.owner=owner;this.mode=mode;
        }
        @Override public boolean paint(long gl,long dc,int w,int h) {
            throw new AssertionError("scalar GL11 fallback");
        }
        @Override public int[] paintRows(long gl,long dc,int w,int h) {
            throw new AssertionError("v1 row fallback");
        }
        @Override public int[] paintToggles(long gl,long dc,int w,int h) {
            throw new AssertionError("v2 switch fallback");
        }
        @Override public long[] paintNativeOwner(long gl,long dc,int w,int h) {
            throw new AssertionError("v3 native fallback");
        }
        @Override public long[] paintSprintSource(long gl,long dc,int w,int h) {
            throw new AssertionError("R515 untracked paint fallback");
        }
        @Override public long[] currentNativeOwner() {
            return owner.ownerSnapshot();
        }
        @Override public long[] paintInputLease(
                long sequence,long gl,long dc,int w,int h) {
            check(sequence>0 && gl==11 && dc==22 &&
                  w==1280 && h==720 &&
                  owner.nativeHandleForReadOnlyPaint()==517,
                  "native painted lease source mismatch");
            final long[] source=owner.ownerSnapshot();
            check(source!=null && source.length==8,
                  "native owner source missing");
            paintedTick=source[0];
            paintSequence=sequence;
            ++drawn;
            final long[] v=new long[96];
            v[0]=4;v[1]=1;v[2]=1;v[3]=1280;v[4]=720;
            v[5]=25;v[6]=200;v[7]=110;v[8]=400;v[9]=170;
            v[45]=210;v[46]=115;v[47]=260;v[48]=150;
            v[49]=1;
            System.arraycopy(source,0,v,85,8);
            v[93]=25;v[94]=source[0];v[95]=source[1];
            return v;
        }
        @Override public long[] consumeIntent(
                long tick,long gen,long id,long sequence,int button,
                int downX,int downY,int upX,int upY) {
            ++consumed;
            check(!used,"same native owner lease reused");
            used=true;
            check(tick==paintedTick+1 && gen==2 &&
                  id==1 && sequence==paintSequence && button==0 &&
                  downX>=210 && downX<260 && upX>=210 && upX<260 &&
                  downY>=115 && downY<150 && upY>=115 && upY<150,
                  "JNI received a non-original or non-painted switch");
            final long[] proof=new long[]{
                1,id,paintedTick,tick,gen,sequence,25,0,0};
            if(mode.equals("forged"))proof[7]=1;
            if(mode.equals("replay"))proof[2]=tick;
            if(mode.equals("generation"))proof[4]=3;
            return proof;
        }
        @Override public long[] currentSourceTriple() {
            ++sourceReads;
            final long[] ownerState=owner.ownerSnapshot();
            if("missing".equals(mode) || ownerState==null)return null;
            final long[] triple={
                ownerState[0],ownerState[1],
                Float.floatToRawIntBits(0.25f)&0xffffffffL,
                Float.floatToRawIntBits(-1.0f)&0xffffffffL,
                1,0
            };
            if("stale".equals(mode))triple[0]--;
            if("sourceworld".equals(mode))triple[1]++;
            if("nan".equals(mode))triple[2]=0x7fc00000L;
            if("range".equals(mode))triple[2]=
                Float.floatToRawIntBits(2.0f)&0xffffffffL;
            if("sourceboolean".equals(mode))triple[4]=2L;
            if("flip".equals(mode) && sourceReads>1)triple[2]^=1L;
            return triple;
        }
        @Override public long[] reviewOriginalRequest(
                long candidateId,long tick,long generation) {
            ++reviews;
            check(used && candidateId==1 &&
                  tick==paintedTick+1 &&
                  generation==2,
                  "native owner did not review the real source request");
            // Exact R523 schema: original-source matched DENIAL only.
            // These are TEST-ONLY values, never original-game JNI.
            if("legacy".equals(mode))
                return new long[]{1,1,candidateId,tick,generation,
                    25,1,0,0,0,1};
            final long[] result={
                1,1,candidateId,tick,generation,25,1,
                Float.floatToRawIntBits(0.25f)&0xffffffffL,
                Float.floatToRawIntBits(-1.0f)&0xffffffffL,
                1,0,1,0,0,0,0,0,1
            };
            if(mode.equals("ownerack"))result[15]=1;
            if(mode.equals("ownerdispatch"))result[14]=1;
            if(mode.equals("owneractive"))result[16]=1;
            if(mode.equals("ownerworld"))result[4]=3;
            if(mode.equals("wrongid"))result[2]=candidateId+1;
            if(mode.equals("badbits"))result[7]^=1L;
            if(mode.equals("badkey"))result[9]^=1L;
            if(mode.equals("baditem"))result[10]^=1L;
            if(mode.equals("physical"))result[12]=1L;
            if(mode.equals("permission"))result[13]=1L;
            if(mode.equals("nosource"))result[11]=0L;
            if(mode.equals("nodenial"))result[17]=0L;
            return result;
        }
    }

    private static void draw(Method m,Object screen)throws Exception {
        m.invoke(screen,Integer.valueOf(50),Integer.valueOf(60),
                 Float.valueOf(.5f));
    }
    private static void click(Method down,Method up,Object screen,
                              int x,int y)throws Exception {
        down.invoke(screen,x,y,0);
        up.invoke(screen,x+1,y+1,0);
    }
    public static void main(String[] args)throws Exception {
        final String mode=args.length==0?"ok":
            (args.length==1?args[0]:"unknown");
        check(mode.equals("ok") || mode.equals("forged") ||
              mode.equals("replay") || mode.equals("generation") ||
              mode.equals("outside") || mode.equals("selected") ||
              mode.equals("context") || mode.equals("legacy") ||
              mode.equals("ownerack") || mode.equals("ownerdispatch") ||
              mode.equals("owneractive") || mode.equals("ownerworld") ||
              mode.equals("wrongid") || mode.equals("badbits") ||
              mode.equals("badkey") || mode.equals("baditem") ||
              mode.equals("physical") || mode.equals("permission") ||
              mode.equals("nosource") || mode.equals("nodenial") ||
              mode.equals("missing") || mode.equals("stale") ||
              mode.equals("sourceworld") || mode.equals("nan") ||
              mode.equals("range") || mode.equals("sourceboolean") ||
              mode.equals("flip"),"unknown mode");
        final Backend nativeOwner=new Backend();
        final OriginalVanillaGuiNativeOwnerProbe source=
            OriginalVanillaGuiNativeOwnerProbe.fixture(
                new Source(),nativeOwner);
        final Reader reader=new Reader();
        final Painter painter=new Painter(source,mode);
        final R469OriginalNoHurtCamPortSmoke.Fixture game=
            new R469OriginalNoHurtCamPortSmoke.Fixture(
                false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,game.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,game.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(
            game.gameClass,gui,reader,painter,source);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixtureOpened() &&
              source.acceptedTicks()==1,
              "native owner not accepted on original game tick");
        final Object screen=game.gui.get(game.game);
        final OriginalVanillaScreenOwnerPort port=
            OriginalVanillaGuiMountedTrial.fixtureOwner();
        final Method draw=gui.getMethod(
            "a",int.class,int.class,float.class);
        final Method down=gui.getMethod(
            "a",int.class,int.class,int.class);
        final Method up=gui.getMethod(
            "b",int.class,int.class,int.class);
        draw(draw,screen);
        check(painter.drawn==1 &&
              OriginalVanillaGuiWglFrameEvidence
                .paintedSprintSourceSnapshot(port,screen)!=null,
              "source native GL11 intent frame absent");
        click(down,up,screen,
              mode.equals("outside")?25:150,80);
        if(mode.equals("selected"))nativeOwner.selected=true;
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        final boolean valid=mode.equals("ok") ||
                            mode.equals("context");
        if(mode.equals("selected")) {
            check(source.refused() && nativeOwner.closed==1 &&
                  OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                  painter.consumed==0,
                  "forged native-owner selection accepted");
        } else {
            check(source.acceptedTicks()==2,
                  "second game-owner source tick not accepted");
            final boolean beforeReview=mode.equals("missing") ||
                 mode.equals("stale") || mode.equals("sourceworld") ||
                 mode.equals("nan") || mode.equals("range") ||
                 mode.equals("sourceboolean");
            final boolean noReview=mode.equals("outside") ||
                 mode.equals("forged") || mode.equals("replay") ||
                 mode.equals("generation") || beforeReview;
            check(OriginalVanillaGuiMountedTrial.fixtureNativeIntentAccepted()
                      ==(valid?1:0) &&
                  OriginalVanillaGuiMountedTrial.fixtureNativeIntentRejected()
                      ==(!valid && !mode.equals("outside")?1:0) &&
                  painter.consumed==(mode.equals("outside")?0:1) &&
                  painter.reviews==(noReview?0:1) &&
                  OriginalVanillaGuiMountedTrial.fixtureOwnerRequestDenials()
                      ==(valid?1:0) &&
                  OriginalVanillaGuiMountedTrial.fixtureLastOwnerRequestId()
                      ==(valid?1:0),
                  "R524 source-matched owner denial was not independently checked");
            if(beforeReview)
                check(painter.reviews==0 && painter.sourceReads==1,
                    "invalid original input should never reach JNI review");
            if(mode.equals("flip"))
                check(painter.reviews==1 && painter.sourceReads==2,
                    "in-flight original source change escaped");
            if(valid) {
                check(OriginalVanillaGuiMountedTrial
                       .fixtureNativeIntentCandidate()==1,
                      "source candidate not one-shot acknowledged as intent");
                // Direct replay bypasses neither the Java one-shot ID
                // nor its original source-owned painted frame lease.
                final long seq=OriginalVanillaGuiMountedTrial
                    .fixtureLastTickFrame();
                final int w=OriginalVanillaGuiMountedTrial
                    .fixtureLastTickGuiWidth();
                final int h=OriginalVanillaGuiMountedTrial
                    .fixtureLastTickGuiHeight();
                final OriginalVanillaGuiEventBridge.Candidate duplicate=
                    new OriginalVanillaGuiEventBridge.Candidate(
                        1,150,80,151,81,0,seq,seq,w,h);
                check(OriginalVanillaGuiWglFrameEvidence
                      .consumeNativeSprintIntent(
                          port,screen,duplicate)==null &&
                      painter.consumed==1,
                      "accepted original input candidate replayed twice");
            }
            if(mode.equals("context")) {
                reader.context=33L;
                draw(draw,screen);
                check(OriginalVanillaGuiWglFrameEvidence.fixturePoisoned(port),
                      "changed original WGL context kept native intent");
            }
            final Object successor=gui.newInstance();
            game.gui.set(game.game,successor);
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            check(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                  game.gui.get(game.game)==successor &&
                  nativeOwner.closed==1,
                  "source successor/cleanup failure");
        }
        check(nativeOwner.opened==1 && nativeOwner.closed==1,
              "native observation leaked");
        System.out.println("R524_ORIGINAL_GUI_SOURCE_DENIAL_PASS "+
            "mode="+mode+" originalGL11Fixture=1 oneShot=1 "+
            "sourceMatched=1 nativeActions=0 acknowledgements=0 "+
            "gameActions=0 noRealMinecraft=1");
    }
}
