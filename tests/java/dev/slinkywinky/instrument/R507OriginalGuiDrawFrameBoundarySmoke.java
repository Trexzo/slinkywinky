package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R507: generated original-name GuiScreen super-first draw callback
 * binds primitive draw-frame evidence to a later original tick.
 * No GL context/native painting, actual Minecraft or hardware input.
 */
public final class R507OriginalGuiDrawFrameBoundarySmoke {
    private static void require(boolean valid,String message){
        if(!valid)throw new AssertionError("R507 "+message);
    }

    private static void mouse(Method callback,Object screen,
                              int x,int y,int button)throws Exception {
        callback.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),
                        Integer.valueOf(button));
    }
    private static void draw(Method callback,Object screen,
                             int x,int y,float partial)throws Exception {
        callback.invoke(screen,Integer.valueOf(x),Integer.valueOf(y),
                        Float.valueOf(partial));
    }
    public static void main(String[] args)throws Exception {
        require(args.length==0,"live original client not admitted");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        Class<?> original=Class.forName("axu",true,f.loader);
        Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(original,f.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(f.gameClass,gui);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureOpened(),
                "owner first-party screen did not open");
        final Object screen=f.gui.get(f.game);
        final Method draw=gui.getMethod("a",int.class,int.class,float.class);
        final Method press=gui.getMethod("a",int.class,int.class,int.class);
        final Method release=gui.getMethod("b",int.class,int.class,int.class);
        require(screen!=null && screen.getClass()==gui,
                "original screen changed during fixture mount");

        // A gesture before any authenticated draw must be consumed
        // irreversibly as a denied candidate, not saved for later.
        mouse(press,screen,5,6,0);
        mouse(release,screen,7,8,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==0,
                "click without first-party source draw was admitted");
        draw(draw,screen,50,60,.25f);
        OriginalVanillaGuiEventBridge.Receipt receipt=
            OriginalVanillaGuiEventBridge.snapshot();
        require(receipt!=null && receipt.frameSequence==1 &&
                receipt.lastDrawX==50 && receipt.lastDrawY==60 &&
                receipt.lastDrawPartial==.25f,
                "first-party draw did not capture exact primitive receipt");

        // Allow a new draw between mouse down and up, preserving a
        // monotonic, same-screen draw sequence for the candidate.
        mouse(press,screen,10,20,0);
        draw(draw,screen,51,61,.75f);
        mouse(release,screen,11,21,0);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickCandidateId()==2 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickFrame()==2,
                "frame-bound candidate not consumed exactly on owner tick");

        // The foreign thread still calls vanilla super, but cannot create
        // or modify an authenticated owner-thread draw receipt.
        final AtomicBoolean foreignExecuted=new AtomicBoolean();
        Thread foreign=new Thread(new Runnable() {
            @Override public void run(){
                try {
                    draw(draw,screen,777,888,1f);
                    foreignExecuted.set(true);
                }catch(Exception ignored){foreignExecuted.set(false);}
            }
        },"r507-foreign-original-draw");
        foreign.start();
        foreign.join(3000L);
        receipt=OriginalVanillaGuiEventBridge.snapshot();
        require(!foreign.isAlive() && foreignExecuted.get() &&
                receipt!=null && receipt.frameSequence==2 &&
                receipt.lastDrawX==51 && receipt.lastDrawY==61,
                "foreign draw modified owner-frame receipt");

        // A malformed draw cancels an already released candidate
        // rather than promoting stale frame data to later authority.
        mouse(press,screen,22,23,0);
        mouse(release,screen,24,25,0);
        draw(draw,screen,-1,50,Float.NaN);
        receipt=OriginalVanillaGuiEventBridge.snapshot();
        require(receipt!=null && receipt.frameSequence==0,
                "invalid frame did not retire previous frame authority");
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==1,
                "invalid draw let a prior candidate enter owner tick");

        // Fresh draw/source pair restores read-only admission but not
        // any native paint/menu/module activation privileges.
        draw(draw,screen,70,80,.5f);
        mouse(press,screen,30,31,1);
        mouse(release,screen,32,33,1);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureTickCandidates()==2 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickCandidateId()==4 &&
                OriginalVanillaGuiMountedTrial.fixtureLastTickFrame()==1,
                "fresh frame did not establish new one-shot source receipt");

        // Later vanilla GUI wins; neither observer nor client tick may
        // overwrite that successor or keep the old frame lease alive.
        // Mojang axu is abstract; use a different concrete screen object.
        final Object newer=gui.newInstance();
        f.gui.set(f.game,newer);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                f.gui.get(f.game)==newer &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "successor vanilla GUI was overwritten or old lease leaked");
        System.out.println("R507_ORIGINAL_GUI_DRAW_FRAME_JAVA8_PASS "+
            "superFirst=1 originalDraw=2 foreign=denied noDraw=denied "+
            "malformedFrame=revoked oneShot=1 successor=preserved "+
            "nativePaint=unverified JNI=off hardwareInput=unverified");
    }
}
