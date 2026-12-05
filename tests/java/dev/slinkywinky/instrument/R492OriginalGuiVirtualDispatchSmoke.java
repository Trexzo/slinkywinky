package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R492: Java 8 actual virtual callback dispatch with an ASM-emitted
 * first-party axu subclass. Synthetic original-name classes ONLY.
 */
public final class R492OriginalGuiVirtualDispatchSmoke {
    private static void check(boolean yes,String description){
        if(!yes)throw new AssertionError(description);
    }
    private static void events(Method draw,Method mouse,Method key,
            Object screen)throws Exception {
        draw.invoke(screen,10,20,0.5f);
        mouse.invoke(screen,10,20,0);
        key.invoke(screen,'a',30);
    }
    public static void main(String[] args)throws Exception {
        check(args.length==0,"No external source or Minecraft JAR allowed");
        boolean refused=false;
        try {
            OriginalVanillaGui189SubclassFactory.emit(
                "custom/Unexpected","a","b","c");
        }catch(IllegalArgumentException right){refused=true;}
        check(refused,"Factory accepted arbitrary class injection name");
        refused=false;
        try {
            OriginalVanillaGui189SubclassFactory.emit("r492","a","<init>","c");
        }catch(IllegalArgumentException right){refused=true;}
        check(refused,"Factory accepted invalid original handler name");

        R469OriginalNoHurtCamPortSmoke.Fixture fixture=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
        final Class<?> custom=fixture.loader.loadClass("r492");
        final Object screen=custom.newInstance();
        final Method draw=custom.getMethod("a",int.class,int.class,float.class);
        final Method mouse=custom.getMethod("b",int.class,int.class,int.class);
        final Method key=custom.getMethod("c",char.class,int.class);
        final java.lang.reflect.Field vanillaCalls=
            fixture.loader.loadClass("axu").getField("r492OriginalCalls");
        OriginalVanillaScreenOwnerPort port=OriginalVanillaScreenOwnerPort.bind(
            fixture.gameClass,fixture.loader,custom);
        events(draw,mouse,key,screen);
        check(vanillaCalls.getInt(screen)==3 &&
              OriginalVanillaGuiEventBridge.snapshot()==null,
              "Vanilla original callbacks did not execute without a bridge");
        check(port.open(screen) && port.ownsScreen() &&
              port.actionSourceValid() &&
              OriginalVanillaGuiEventBridge.begin(port),
              "First-party screen/receipt owner was not admitted");
        check(!OriginalVanillaGuiEventBridge.begin(port),
              "Second receipt session displaced the first");
        events(draw,mouse,key,screen);
        OriginalVanillaGuiEventBridge.Receipt receipt=
            OriginalVanillaGuiEventBridge.snapshot();
        check(receipt!=null && receipt.accepted==3 &&
              receipt.draw==1 && receipt.mouse==1 && receipt.keyboard==1 &&
              vanillaCalls.getInt(screen)==6,
              "Callback did not execute original super and bounded receipt");

        AtomicBoolean foreignDone=new AtomicBoolean();
        Thread foreign=new Thread(new Runnable() {
            @Override public void run(){
                try {
                    draw.invoke(screen,99,99,1f);
                    foreignDone.set(true);
                }catch(Throwable failed){foreignDone.set(false);}
            }
        },"r492-foreign-callback");
        foreign.start();
        foreign.join(3000L);
        receipt=OriginalVanillaGuiEventBridge.snapshot();
        check(!foreign.isAlive() && foreignDone.get() &&
              receipt!=null && receipt.accepted==3 &&
              vanillaCalls.getInt(screen)==7,
              "Foreign callback entered owner-bound event receipts");

        // A world transition invalidates callback origin but must not
        // suppress Minecraft's original super method or screen cleanup.
        fixture.world.set(fixture.game,new Object());
        events(draw,mouse,key,screen);
        receipt=OriginalVanillaGuiEventBridge.snapshot();
        check(receipt!=null && receipt.accepted==3 &&
              vanillaCalls.getInt(screen)==10 &&
              !port.actionSourceValid(),
              "Stale-world input was incorrectly accepted as authenticated");
        check(port.closeOwned() && port.retired(),
              "Owner-thread GUI release failed after world transition");
        final OriginalVanillaGuiEventBridge.Receipt finished=
            OriginalVanillaGuiEventBridge.end();
        check(finished!=null && finished.accepted==3 &&
              OriginalVanillaGuiEventBridge.snapshot()==null,
              "Released GUI left an active callback session");
        events(draw,mouse,key,screen);
        check(vanillaCalls.getInt(screen)==13 &&
              OriginalVanillaGuiEventBridge.snapshot()==null,
              "Vanilla callback pass-through was lost after observer release");
        System.out.println("R492_ORIGINAL_VANILLA_GUISCREEN_JAVA8_DISPATCH_PASS "+
            "draw=1 mouse=1 keyboard=1 foreign=refused "+
            "staleWorld=refused originalSuper=13 noInputHook=1 fixtureOnly=1");
    }
}
