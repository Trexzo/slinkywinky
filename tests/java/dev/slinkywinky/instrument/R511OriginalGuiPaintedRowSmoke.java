package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R511 Java 8 source-authenticated GUI draw -> painted-native-row
 * fixture. The row painter is injected: no actual WGL/JNI/GL/game.
 */
public final class R511OriginalGuiPaintedRowSmoke {
    private static void require(boolean good,String message) {
        if(!good)throw new AssertionError("R511 "+message);
    }

    private static final class FakeReader
            implements OriginalVanillaGuiWglFrameEvidence.SnapshotReader {
        long context=11L;
        int reads;
        @Override public long[] read() {
            ++reads;
            return new long[]{context,22L,0L,0L,1280L,720L};
        }
    }

    private static final class FakeRowPainter
            implements OriginalVanillaGuiWglFrameEvidence.RowPainter {
        int calls;
        boolean malformed,missing;
        @Override public boolean paint(long context,long dc,int w,int h) {
            throw new AssertionError("R511 used R510 scalar paint path");
        }
        @Override public int[] paintRows(long context,long dc,int w,int h) {
            require(context==11L && dc==22L && w==1280 && h==720,
                    "painted rows received wrong native WGL identity");
            ++calls;
            if(missing)return null;
            final int[] rows=new int[45];
            rows[0]=1;rows[1]=2;rows[2]=0;
            rows[3]=1280;rows[4]=720;
            // Two independent, non-overlapping physical-pixel rows.
            rows[5]=0;rows[6]=200;rows[7]=110;
            rows[8]=400;rows[9]=170;
            rows[10]=1;rows[11]=600;rows[12]=110;
            rows[13]=800;rows[14]=170;
            if(malformed)rows[10]=0; // Duplicate painted catalog.
            return rows;
        }
    }

    private static void draw(Method m,Object screen)throws Exception {
        m.invoke(screen,Integer.valueOf(50),Integer.valueOf(60),
                 Float.valueOf(.5f));
    }

    private static void edge(Method m,Object screen,int x,int y,int button)
            throws Exception {
        m.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),
                 Integer.valueOf(button));
    }

    private static void click(Method down,Method up,Object screen,
                              int x0,int y0,int x1,int y1)
            throws Exception {
        edge(down,screen,x0,y0,0);
        edge(up,screen,x1,y1,0);
    }

    public static void main(String[] args)throws Exception {
        final String mode=args.length==0?"ok":
            (args.length==1?args[0]:"unknown");
        require(mode.equals("ok") || mode.equals("forged") ||
                mode.equals("missing") || mode.equals("context"),
                "unexpected original game argument");
        require(!OriginalVanillaGuiWglFrameEvidence.validBoundedRows(
                new int[44],1280,720),"short native wire admitted");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,f.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,f.gameClass);
        final FakeReader nativeStub=new FakeReader();
        final FakeRowPainter painter=new FakeRowPainter();
        OriginalVanillaGuiMountedTrial.fixtureBegin(
            f.gameClass,gui,nativeStub,painter);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureOpened(),
                "owner first-party screen failed to open");
        final Object screen=f.gui.get(f.game);
        final Method draw=gui.getMethod("a",int.class,int.class,float.class);
        final Method down=gui.getMethod("a",int.class,int.class,int.class);
        final Method up=gui.getMethod("b",int.class,int.class,int.class);
        final OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaGuiMountedTrial.fixtureOwner();
        final AtomicBoolean foreign=new AtomicBoolean();
        Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                try {draw(draw,screen);foreign.set(true);}
                catch(Exception ignored){foreign.set(false);}
            }
        },"r511-foreign-original-gui");
        wrong.start();wrong.join(3000L);
        require(!wrong.isAlive() && foreign.get() &&
                nativeStub.reads==0 && painter.calls==0,
                "foreign callback reached painted-row JNI path");

        draw(draw,screen);
        click(down,up,screen,150,80,151,81);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixturePaintedRowHits()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureLastPaintedRow()==0 &&
                OriginalVanillaGuiMountedTrial.fixtureGl11MatchedClicks()==1,
                "source candidate did not match exact painted row 0");

        draw(draw,screen);
        click(down,up,screen,10,20,11,21);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixturePaintedRowMisses()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureGl11MatchedClicks()==2,
                "out-of-row source click incorrectly matched painted row");

        draw(draw,screen);
        // Release ends inside a DIFFERENT painted source row: no click.
        click(down,up,screen,150,80,450,80);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixturePaintedRowHits()==1 &&
                OriginalVanillaGuiMountedTrial.fixturePaintedRowMisses()==2,
                "cross-row release accepted as the original painted row");

        if(mode.equals("forged"))painter.malformed=true;
        if(mode.equals("missing"))painter.missing=true;
        if(mode.equals("context"))nativeStub.context=33L;
        draw(draw,screen);
        final boolean poisoned=!mode.equals("ok");
        require(OriginalVanillaGuiWglFrameEvidence.fixturePoisoned(owner)==
                    poisoned,"invalid native paint did not revoke row lease");
        if(poisoned)require(
            OriginalVanillaGuiWglFrameEvidence.fixturePaintedDraws(owner)==3,
            "refused row draw counted as valid GL11 frame");
        click(down,up,screen,150,80,151,81);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixturePaintedRowHits()==
                    (poisoned?1:2) &&
                OriginalVanillaGuiMountedTrial.fixturePaintedRowMisses()==
                    (poisoned?3:2) &&
                OriginalVanillaGuiMountedTrial.fixtureGl11RefusedClicks()==
                    (poisoned?1:0),
                "refused or valid same-frame row click misclassified");

        final Object successor=gui.newInstance();
        f.gui.set(f.game,successor);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                f.gui.get(f.game)==successor &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "source screen successor was overwritten during cleanup");
        System.out.println("R511_ORIGINAL_GUI_NATIVE_PAINTED_ROWS_JAVA8_PASS "+
            "mode="+mode+" owner=1 foreignDenied=1 paintedRow=matched "+
            "outside=denied crossRow=denied rejectedPaint=failClosed "+
            "ownerRequests=0 sourceOnly=fixture");
    }
}
