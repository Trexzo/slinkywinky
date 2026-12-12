package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R512 source-shaped Java 8 original GuiScreen + native GL11 switch
 * provenance fixture. Fake native painting; no actual Minecraft/JNI.
 */
public final class R512OriginalGuiPreviewSwitchSmoke {
    private static void check(boolean yes,String name) {
        if(!yes)throw new AssertionError("R512 "+name);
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
    private static final class FakePainter
            implements OriginalVanillaGuiWglFrameEvidence.TogglePainter {
        int calls;
        boolean forged,missing;
        @Override public boolean paint(long gl,long dc,int w,int h) {
            throw new AssertionError("R512 scalar-paint bypass");
        }
        @Override public int[] paintRows(long gl,long dc,int w,int h) {
            throw new AssertionError("R512 v1 paint bypass");
        }
        @Override public int[] paintToggles(long gl,long dc,int w,int h) {
            check(gl==11L && dc==22L && w==1280 && h==720,
                  "non-owner WGL painting");
            ++calls;
            if(missing)return null;
            final int[] v=new int[85];
            v[0]=2;v[1]=2;v[2]=0;v[3]=1280;v[4]=720;
            v[5]=0;v[6]=200;v[7]=110;v[8]=400;v[9]=170;
            v[10]=1;v[11]=600;v[12]=110;v[13]=800;v[14]=170;
            // First source-model switch is a PREVIEW ONLY rectangle.
            v[45]=210;v[46]=115;v[47]=260;v[48]=150;
            v[49]=forged?2:1;
            return v;
        }
    }
    private static void draw(Method m,Object screen)throws Exception {
        m.invoke(screen,Integer.valueOf(50),Integer.valueOf(60),
                 Float.valueOf(.5f));
    }
    private static void press(Method m,Object screen,int x,int y)
            throws Exception {
        m.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),
                 Integer.valueOf(0));
    }
    private static void click(Method down,Method up,Object screen,
                              int x,int y)throws Exception {
        press(down,screen,x,y);
        press(up,screen,x+1,y+1);
    }
    public static void main(String[] args)throws Exception {
        final String mode=args.length==0?"ok":
            (args.length==1?args[0]:"unknown");
        check(mode.equals("ok") || mode.equals("forged") ||
              mode.equals("missing") || mode.equals("context"),
              "unknown fixture mode");
        check(!OriginalVanillaGuiWglFrameEvidence.validBoundedToggles(
                  new int[84],1280,720),"short v2 wire admitted");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,f.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,f.gameClass);
        final FakeReader nativeStub=new FakeReader();
        final FakePainter painter=new FakePainter();
        OriginalVanillaGuiMountedTrial.fixtureBegin(
            f.gameClass,gui,nativeStub,painter);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixtureOpened(),
              "original GuiScreen not opened");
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
        },"r512-foreign-gui");
        wrong.start();wrong.join(3000L);
        check(!wrong.isAlive() && foreign.get() &&
              nativeStub.reads==0 && painter.calls==0,
              "foreign renderer painted native toggle");

        draw(draw,screen);
        click(down,up,screen,150,80); // maps to first preview switch
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixturePreviewSwitchHits()==1 &&
              OriginalVanillaGuiMountedTrial.fixtureLastPreviewSwitch()==0 &&
              OriginalVanillaGuiMountedTrial.fixturePaintedRowHits()==1,
              "same-frame painted preview switch missed");

        draw(draw,screen);
        click(down,up,screen,180,80); // row 0 body, not switch
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixturePreviewSwitchHits()==1 &&
              OriginalVanillaGuiMountedTrial.fixturePreviewSwitchMisses()==1 &&
              OriginalVanillaGuiMountedTrial.fixturePaintedRowHits()==2,
              "row-body click was upgraded to preview switch");

        draw(draw,screen);
        click(down,up,screen,450,80); // row 1 no toggle rect
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixturePreviewSwitchMisses()==2,
              "unpainted preview switch hit accepted");

        if(mode.equals("forged"))painter.forged=true;
        if(mode.equals("missing"))painter.missing=true;
        if(mode.equals("context"))nativeStub.context=33L;
        draw(draw,screen);
        final boolean poisoned=!mode.equals("ok");
        check(OriginalVanillaGuiWglFrameEvidence.fixturePoisoned(owner)==
                  poisoned,"malformed origin or native paint not revoked");
        click(down,up,screen,150,80);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixturePreviewSwitchHits()==
                  (poisoned?1:2) &&
              OriginalVanillaGuiMountedTrial.fixturePreviewSwitchMisses()==
                  (poisoned?3:2) &&
              OriginalVanillaGuiMountedTrial.fixtureGl11RefusedClicks()==
                  (poisoned?1:0),
              "preview switch forbidden/stale classification failed");

        // Test an independent forged version-2 receipt directly.
        final int[] forged=new int[85];
        forged[0]=2;forged[1]=1;forged[2]=0;
        forged[3]=1280;forged[4]=720;
        forged[5]=0;forged[6]=200;forged[7]=110;
        forged[8]=400;forged[9]=170;
        forged[45]=210;forged[46]=115;
        forged[47]=260;forged[48]=150;forged[49]=2;
        check(!OriginalVanillaGuiWglFrameEvidence.validBoundedToggles(
                  forged,1280,720),
              "native owner forged through preview wire");

        final Object successor=gui.newInstance();
        f.gui.set(f.game,successor);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        check(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
              f.gui.get(f.game)==successor &&
              OriginalVanillaGuiEventBridge.snapshot()==null,
              "original successor overwritten");
        System.out.println("R512_ORIGINAL_GL11_PREVIEW_SWITCH_JAVA8_PASS "+
            "mode="+mode+" nativeOrigin=denied previewOnly=1 "+
            "matched=1 bodyDenied=1 missingDenied=1 foreignDenied=1 "+
            "gameActions=0 noRealMinecraft=1");
    }
}
