package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

/**
 * R508 Java 8 original-name disposable JVM fixture: source-scaled
 * dimensions are authenticated on the actual owner before accepting
 * one-shot input; no real client / framebuffer / JNI.
 */
public final class R508OriginalGuiDimensionsOwnerSmoke {
    private static void require(boolean good,String msg) {
        if(!good)throw new AssertionError("R508 "+msg);
    }
    private static void mouse(Method m,Object screen,int x,int y,int b)
        throws Exception {
        m.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),
                 Integer.valueOf(b));
    }
    private static void draw(Method m,Object screen,int x,int y)
        throws Exception {
        m.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),
                 Float.valueOf(.5f));
    }

    public static void main(String[] args)throws Exception {
        require(args.length==0,"live original client not admitted");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,f.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,f.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(f.gameClass,gui);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureOpened(),
                "owner did not open exact original screen");
        final Object screen=f.gui.get(f.game);
        final Field width=axu.getField("l");
        final Field height=axu.getField("m");
        final Method draw=gui.getMethod("a",int.class,int.class,float.class);
        final Method down=gui.getMethod("a",int.class,int.class,int.class);
        final Method up=gui.getMethod("b",int.class,int.class,int.class);
        final OriginalVanillaScreenOwnerPort port=
            OriginalVanillaGuiMountedTrial.fixtureOwner();
        require(width.getInt(screen)==854 && height.getInt(screen)==480 &&
                port.sourceGuiBounds(screen)[0]==854,
                "original-name scaled dimensions not source-owned");
        require(OriginalVanillaGuiFramebufferMapper.toFramebuffer(
                20,30,640,360,1280,720)[0]==41 &&
                OriginalVanillaGuiFramebufferMapper.toFramebuffer(
                20,30,640,360,1280,720)[1]==61,
                "scaled screen center did not match R454 mapping");

        // A valid source-drawn press/release is admitted on the same tick.
        draw(draw,screen,30,40);
        mouse(down,screen,10,20,0);
        mouse(up,screen,11,21,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickGuiWidth()==854 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickGuiHeight()==480,
                "source-sized first candidate denied on tick");

        // An in-flight GUI scale change cancels mouse-up even if current
        // screen, world and player have not changed.
        mouse(down,screen,10,20,0);
        width.setInt(screen,640);
        height.setInt(screen,360);
        mouse(up,screen,11,21,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1,
                "resize between edges accepted as same source geometry");

        // A fresh draw with the new GUI dimensions establishes a new
        // source frame, but an out-of-range click stays invalid.
        draw(draw,screen,30,40);
        mouse(down,screen,640,20,0);
        mouse(up,screen,640,20,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1,
                "out-of-bounds GUI pixel entered owner tick");

        // Correctly sized coordinates must round-trip to the physical
        // center of a GUI pixel with separately supplied framebuffer dims.
        final int[] physical=OriginalVanillaGuiFramebufferMapper.toFramebuffer(
            20,30,640,360,1280,720);
        final int[] guiCell=OriginalVanillaGuiFramebufferMapper.toGui(
            physical[0],physical[1],640,360,1280,720);
        require(guiCell!=null && guiCell[0]==20 && guiCell[1]==30 &&
                OriginalVanillaGuiFramebufferMapper.toFramebuffer(
                    640,30,640,360,1280,720)==null &&
                OriginalVanillaGuiFramebufferMapper.toFramebuffer(
                    0,0,640,360,9000,720)==null,
                "coordinate contract admitted wrong geometry");

        mouse(down,screen,20,30,1);
        mouse(up,screen,21,31,1);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==2 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickGuiWidth()==640 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickGuiHeight()==360,
                "resized source frame did not admit fresh one-shot click");

        // A resize AFTER mouse-up but BEFORE owner tick also denies.
        mouse(down,screen,20,30,0);
        mouse(up,screen,21,31,0);
        width.setInt(screen,854);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==2,
                "post-release resize re-used stale source geometry");

        // Closing the old first-party screen must retire all receipt state.
        final Object successor=gui.newInstance();
        f.gui.set(f.game,successor);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                OriginalVanillaGuiEventBridge.snapshot()==null &&
                f.gui.get(f.game)==successor,
                "successor GUI was overwritten or bounds leaked");
        System.out.println("R508_ORIGINAL_GUI_SCALED_OWNER_JAVA8_PASS "+
            "dimensions=axu.l/m edgeResize=denied tickResize=denied "+
            "outOfBounds=denied mapping=R454-compatible successor=preserved "+
            "nativePaint=unverified JNI=off hardwareInput=unverified");
    }
}
