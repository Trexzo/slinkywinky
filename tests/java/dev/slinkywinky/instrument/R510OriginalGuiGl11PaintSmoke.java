package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R510 Java8 source-shaped first-party GuiScreen draw -> painter
 * dispatch; uses FAKE paint receipt, no real GL/JNI/Minecraft.
 */
public final class R510OriginalGuiGl11PaintSmoke {
    private static void require(boolean good,String message) {
        if(!good)throw new AssertionError("R510 "+message);
    }

    private static final class FakeReader
            implements OriginalVanillaGuiWglFrameEvidence.SnapshotReader {
        long context=11L,dc=22L;
        int calls;
        @Override public long[] read(){
            ++calls;
            return new long[]{context,dc,0,0,1280,720};
        }
    }

    private static final class FakePainter
            implements OriginalVanillaGuiWglFrameEvidence.Painter {
        int calls;
        boolean fail;
        @Override public boolean paint(long context,long dc,int w,int h){
            ++calls;
            require(context==11L && dc==22L && w==1280 && h==720,
                    "painter received non-source WGL identity");
            return !fail;
        }
    }

    private static void draw(Method m,Object screen,int x,int y)
            throws Exception {
        m.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),
                 Float.valueOf(.5f));
    }

    private static void mouse(Method m,Object screen,int x,int y,int button)
            throws Exception {
        m.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),
                 Integer.valueOf(button));
    }

    public static void main(String[] args)throws Exception {
        final boolean failure=args.length==1 && "failure".equals(args[0]);
        final boolean context=args.length==1 && "context".equals(args[0]);
        require(args.length==0 || failure || context,
                "live original game not admitted");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        Class<?> axu=Class.forName("axu",true,f.loader);
        Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,f.gameClass);
        final FakeReader nativeStub=new FakeReader();
        final FakePainter painter=new FakePainter();
        OriginalVanillaGuiMountedTrial.fixtureBegin(
            f.gameClass,gui,nativeStub,painter);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureOpened(),
                "GUI owner did not open exact first-party source screen");
        final Object screen=f.gui.get(f.game);
        final Method draw=gui.getMethod("a",int.class,int.class,float.class);
        final Method down=gui.getMethod("a",int.class,int.class,int.class);
        final Method up=gui.getMethod("b",int.class,int.class,int.class);
        final OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaGuiMountedTrial.fixtureOwner();

        final AtomicBoolean foreign=new AtomicBoolean();
        Thread wrong=new Thread(new Runnable() {
            @Override public void run(){
                try {
                    draw(draw,screen,60,70);
                    foreign.set(true);
                }catch(Exception ignored){foreign.set(false);}
            }
        },"r510-foreign-owner");
        wrong.start();wrong.join(3000L);
        require(!wrong.isAlive() && foreign.get() &&
                nativeStub.calls==0 && painter.calls==0,
                "foreign callback painted native first-party menu");

        draw(draw,screen,10,20);
        require(painter.calls==1 && nativeStub.calls==1 &&
                OriginalVanillaGuiWglFrameEvidence.fixturePaintedDraws(owner)==1 &&
                !OriginalVanillaGuiWglFrameEvidence.fixturePoisoned(owner),
                "source/WGL admitted draw did not invoke painter exactly once");
        mouse(down,screen,10,20,0);
        mouse(up,screen,11,21,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureGl11MatchedClicks()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureGl11RefusedClicks()==0,
                "painted source frame and mouse candidate failed to match");

        // Two successful paint receipts, but no click spanning frames
        // can claim the new painted source row or request a toggle.
        mouse(down,screen,10,20,1);
        draw(draw,screen,11,21);
        mouse(up,screen,11,21,1);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(painter.calls==2 &&
                OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==2 &&
                OriginalVanillaGuiMountedTrial.fixtureGl11MatchedClicks()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureGl11RefusedClicks()==1,
                "draw-frame mismatch admitted a stale native paint click");

        if(failure)painter.fail=true;
        if(context)nativeStub.context=33L;
        draw(draw,screen,11,22);
        require(OriginalVanillaGuiWglFrameEvidence.fixturePoisoned(owner) ==
                    (failure||context),
                "unexpected GL11 paint/context retirement status");
        require(painter.calls==(context?2:3),
                "context change executed painter or expected frame missing");
        if(failure)require(
            OriginalVanillaGuiWglFrameEvidence.fixturePaintFailures(owner)==1,
            "native GL11 false receipt was not counted as refusal");
        if(!failure && !context)require(
            OriginalVanillaGuiWglFrameEvidence.fixturePaintedDraws(owner)==3,
            "third successful native draw was not admitted");

        mouse(down,screen,10,20,0);
        mouse(up,screen,11,21,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==3 &&
                OriginalVanillaGuiMountedTrial.fixtureGl11MatchedClicks()==
                    (failure||context?1:2) &&
                OriginalVanillaGuiMountedTrial.fixtureGl11RefusedClicks()==
                    (failure||context?2:1),
                "failed or fresh painted frame candidate classified incorrectly");

        final Object successor=gui.newInstance();
        f.gui.set(f.game,successor);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                f.gui.get(f.game)==successor &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "later original screen not preserved on GL11 trial cleanup");
        System.out.println("R510_ORIGINAL_GUI_GL11_PAINT_JAVA8_PASS "+
            "sourceOwner=1 nativePainterStub=1 paintedFrames="+
            (context?2:(failure?2:3))+" foreignDenied=1 "+
            (failure?"failedPaintDenied=1 ":
             (context?"contextChangeDenied=1 ":"freshPaintMatched=1 "))+
            "sourceClicksOnly=1 gameModuleRequests=0 noRealMinecraft=1");
    }
}
