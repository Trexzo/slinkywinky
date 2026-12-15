package dev.slinkywinky.instrument;

import java.lang.reflect.Method;

/** R515 genuine native Sprint row source-shaped Java 8 fixture.
 * Injected JNI/GL11 stubs, NOT a live original Minecraft acceptance. */
public final class R515OriginalGuiNativeSprintRowSmoke {
    private static void check(boolean yes,String why) {
        if(!yes)throw new AssertionError("R515 "+why);
    }
    private static final class Reader
            implements OriginalVanillaGuiWglFrameEvidence.SnapshotReader {
        long context=11L;
        @Override public long[] read() {
            return new long[]{context,22L,0L,0L,1280L,720L};
        }
    }
    private static final class GameSource
            implements OriginalVanillaGuiNativeOwnerProbe.Source {
        int calls;
        @Override public ObservedState.Frame sample() {
            return new ObservedState.Frame(
                1000L+50L*(++calls),2L,3,new double[6],new float[2],
                true,false,false,0);
        }
    }
    private static final class Backend
            implements OriginalVanillaGuiNativeOwnerProbe.NativeBackend {
        int open,observed,closed;
        boolean selected;
        @Override public long open() {++open;return 515L;}
        @Override public int observe(long h,ObservedState.Frame f) {
            check(h==515L && f.generation==2L,
                  "non-source frame reached native owner");
            ++observed;return 1;
        }
        @Override public long[] read(long h) {
            check(h==515L,"unknown native handle");
            return new long[]{observed,2,1,1,0,
                selected?1:0,0,1};
        }
        @Override public boolean close(long h) {
            check(h==515L,"wrong native handle cleanup");
            ++closed;return true;
        }
    }
    private static final class Painter
            implements OriginalVanillaGuiWglFrameEvidence.SprintSourcePainter {
        final OriginalVanillaGuiNativeOwnerProbe owner;
        boolean spoof,replay,wrongRow;
        int painted;
        Painter(OriginalVanillaGuiNativeOwnerProbe o){owner=o;}
        @Override public boolean paint(long gl,long dc,int w,int h) {
            throw new AssertionError("scalar paint bypass");
        }
        @Override public int[] paintRows(long gl,long dc,int w,int h) {
            throw new AssertionError("v1 row bypass");
        }
        @Override public int[] paintToggles(long gl,long dc,int w,int h) {
            throw new AssertionError("v2 switch bypass");
        }
        @Override public long[] paintNativeOwner(long gl,long dc,int w,int h) {
            throw new AssertionError("v3 native owner bypass");
        }
        @Override public long[] currentNativeOwner() {
            return owner.ownerSnapshot();
        }
        @Override public long[] paintSprintSource(long gl,long dc,int w,int h) {
            check(gl==11 && dc==22 && w==1280 && h==720 &&
                  owner.nativeHandleForReadOnlyPaint()==515L,
                  "source-bound GL11 paint not on actual owner");
            final long[] nativeOwner=owner.ownerSnapshot();
            check(nativeOwner!=null,"native owner missing from source paint");
            ++painted;
            final long[] v=new long[96];
            v[0]=4;v[1]=1;v[2]=1;v[3]=1280;v[4]=720;
            v[5]=25;v[6]=200;v[7]=110;v[8]=400;v[9]=170;
            v[45]=210;v[46]=115;v[47]=260;v[48]=150;
            v[49]=1; // LOCAL PREVIEW, not native input authority.
            System.arraycopy(nativeOwner,0,v,85,8);
            v[93]=wrongRow?24:25;
            v[94]=replay?nativeOwner[0]-1:nativeOwner[0];
            v[95]=nativeOwner[1];
            if(spoof)v[90]=1; // forbidden enabled selection
            return v;
        }
    }
    private static void draw(Method m,Object screen)throws Exception {
        m.invoke(screen,Integer.valueOf(50),Integer.valueOf(60),
                 Float.valueOf(.5f));
    }
    private static void click(Method down,Method up,Object screen)
            throws Exception {
        down.invoke(screen,150,80,0);
        up.invoke(screen,151,81,0);
    }
    public static void main(String[] args)throws Exception {
        final String mode=args.length==0?"ok":
            (args.length==1?args[0]:"unknown");
        check(mode.equals("ok") || mode.equals("spoof") ||
              mode.equals("replay") || mode.equals("row") ||
              mode.equals("context") || mode.equals("selected"),
              "unknown fixture case");
        final Backend nativeBackend=new Backend();
        final OriginalVanillaGuiNativeOwnerProbe owner=
            OriginalVanillaGuiNativeOwnerProbe.fixture(
                new GameSource(),nativeBackend);
        final Reader reader=new Reader();
        final Painter painter=new Painter(owner);
        final R469OriginalNoHurtCamPortSmoke.Fixture game=
            new R469OriginalNoHurtCamPortSmoke.Fixture(
                false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,game.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,game.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(
            game.gameClass,gui,reader,painter,owner);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixtureOpened() &&
              owner.acceptedTicks()==1,
              "native owner did not open on original game tick");
        final Object screen=game.gui.get(game.game);
        final Method draw=gui.getMethod(
            "a",int.class,int.class,float.class);
        final Method down=gui.getMethod(
            "a",int.class,int.class,int.class);
        final Method up=gui.getMethod(
            "b",int.class,int.class,int.class);
        final OriginalVanillaScreenOwnerPort port=
            OriginalVanillaGuiMountedTrial.fixtureOwner();
        draw(draw,screen);
        final long[] row=OriginalVanillaGuiWglFrameEvidence
            .paintedSprintSourceSnapshot(port,screen);
        check(row!=null && row.length==5 &&
              row[0]==25 && row[1]==1 && row[2]==2 &&
              row[3]==0 && row[4]==0 && painter.painted==1,
              "actual disabled native Sprint row not read-only painted");
        row[3]=1;
        check(OriginalVanillaGuiWglFrameEvidence
              .paintedSprintSourceSnapshot(port,screen)[3]==0,
              "caller modified native state copy");
        click(down,up,screen);
        if(mode.equals("selected"))nativeBackend.selected=true;
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        if(mode.equals("selected")) {
            check(owner.refused() && nativeBackend.closed==1 &&
                  OriginalVanillaGuiMountedTrial.fixtureClosed(),
                  "forged source selection was accepted");
        } else {
            check(owner.acceptedTicks()==2 &&
                  OriginalVanillaGuiMountedTrial.fixturePreviewSwitchHits()==1 &&
                  OriginalVanillaGuiMountedTrial.fixtureLastPreviewSwitch()==25,
                  "original GUI input was not classified as preview-only");
            painter.spoof=mode.equals("spoof");
            painter.replay=mode.equals("replay");
            painter.wrongRow=mode.equals("row");
            if(mode.equals("context"))reader.context=33L;
            draw(draw,screen);
            final boolean bad=!mode.equals("ok");
            check(OriginalVanillaGuiWglFrameEvidence.fixturePoisoned(port)==bad,
                  "invalid owner/state/row mismatch not revoked");
            final long[] fresh=OriginalVanillaGuiWglFrameEvidence
                .paintedSprintSourceSnapshot(port,screen);
            check(bad?fresh==null:
                  fresh!=null && fresh[0]==25 && fresh[1]==2,
                  "bad source frame reused an earlier native Sprint state");
            final Object successor=gui.newInstance();
            game.gui.set(game.game,successor);
            OriginalVanillaGuiMountedTrial.onOriginalTick();
            check(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                  game.gui.get(game.game)==successor &&
                  nativeBackend.closed==1,
                  "source screen successor was overwritten or JNI leaked");
        }
        final long[] forged=new long[96];
        forged[0]=4;forged[1]=1;forged[2]=1;
        forged[3]=1280;forged[4]=720;
        forged[5]=25;forged[6]=200;forged[7]=110;
        forged[8]=400;forged[9]=170;
        forged[45]=210;forged[46]=115;forged[47]=260;
        forged[48]=150;forged[49]=2; // must NEVER grant native origin.
        final long[] genuine={1,2,1,1,0,0,0,1};
        System.arraycopy(genuine,0,forged,85,8);
        forged[93]=25;forged[94]=1;forged[95]=2;
        check(!OriginalVanillaGuiWglFrameEvidence
              .validNativeSprintSourcePaint(
                  forged,1280,720,genuine,genuine),
              "preview switch origin forged as native input owner");
        System.out.println("R515_ORIGINAL_189_NATIVE_SPRINT_ROW_PASS "+
            "mode="+mode+" catalog=25 owner=actual disabled=1 "+
            "sourceEpoch=matched previewOnly=1 gameActions=0 noRealMinecraft=1");
    }
}
