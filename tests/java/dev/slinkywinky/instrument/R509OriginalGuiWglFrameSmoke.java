package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R509 Java 8 original-name callback + injectable passive WGL sampler.
 * Never calls native JNI and never paints a native menu.
 */
public final class R509OriginalGuiWglFrameSmoke {
    private static void require(boolean good,String message) {
        if(!good)throw new AssertionError("R509 "+message);
    }

    private static final class FakeReader
            implements OriginalVanillaGuiWglFrameEvidence.SnapshotReader {
        private long context=11L,dc=22L;
        private int calls;
        private boolean absent;
        @Override public long[] read() {
            ++calls;
            if(absent)return new long[6];
            return new long[]{context,dc,0,0,1280,720};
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
        final boolean change=args.length==1 && "change".equals(args[0]);
        require(args.length==0 || change,
                "live original game not admitted");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        Class<?> axu=Class.forName("axu",true,f.loader);
        Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,f.gameClass);
        final FakeReader nativeStub=new FakeReader();
        OriginalVanillaGuiMountedTrial.fixtureBegin(
            f.gameClass,gui,nativeStub);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureOpened(),
                "GUI owner did not open source-authenticated screen");
        final Object screen=f.gui.get(f.game);
        final Method draw=gui.getMethod("a",int.class,int.class,float.class);
        final Method down=gui.getMethod("a",int.class,int.class,int.class);
        final Method up=gui.getMethod("b",int.class,int.class,int.class);
        final OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaGuiMountedTrial.fixtureOwner();

        draw(draw,screen,10,20);
        require(nativeStub.calls==1 &&
                OriginalVanillaGuiWglFrameEvidence.fixtureDraws(owner)==1,
                "original draw did not sample WGL on exact owner");

        final AtomicBoolean foreign=new AtomicBoolean();
        Thread wrong=new Thread(new Runnable() {
            @Override public void run(){
                try {
                    draw(draw,screen,30,40);
                    foreign.set(true);
                }catch(Exception ignored){foreign.set(false);}
            }
        },"r509-foreign-original-render");
        wrong.start();wrong.join(3000L);
        require(!wrong.isAlive() && foreign.get() &&
                nativeStub.calls==1,
                "foreign original draw improperly sampled native WGL");

        mouse(down,screen,10,20,0);
        mouse(up,screen,11,21,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureWglMatchedClicks()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureWglRefusedClicks()==0,
                "same-frame same-owner WGL and source mouse did not correlate");

        // One drawn WGL snapshot cannot authorize a press from another
        // draw frame: the old screen and source bytes still stay intact.
        draw(draw,screen,15,20);
        mouse(down,screen,10,20,1);
        draw(draw,screen,16,20);
        mouse(up,screen,11,21,1);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==2 &&
                OriginalVanillaGuiMountedTrial.fixtureWglMatchedClicks()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureWglRefusedClicks()==1,
                "mouse spanning two WGL samples was granted correlation");

        if(change)nativeStub.context=33L;
        else nativeStub.absent=true;
        draw(draw,screen,17,20);
        require(OriginalVanillaGuiWglFrameEvidence.fixturePoisoned(owner),
                "lost or changed WGL owner was not revoked");
        mouse(down,screen,10,20,0);
        mouse(up,screen,11,21,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureWglMatchedClicks()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureWglRefusedClicks()==2,
                "WGL retirement did not deny later native correlation");

        // Changed GUI source owner must never overwrite the successor.
        final Object successor=gui.newInstance();
        f.gui.set(f.game,successor);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                f.gui.get(f.game)==successor &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "source close improperly retained or replaced successor");
        System.out.println("R509_ORIGINAL_GUI_WGL_READONLY_JAVA8_PASS "+
            "nativeStub=1 ownerContext=1 foreignDenied=1 "+
            "sameDrawMatched=1 spanningDrawDenied=1 "+
            (change?"contextChangeDenied=1 ":"missingContextDenied=1 ")+
            "successorPreserved=1 nativeActions=0 noRealMinecraft=1");
    }
}
