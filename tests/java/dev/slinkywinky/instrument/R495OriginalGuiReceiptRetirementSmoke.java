package dev.slinkywinky.instrument;

import java.lang.reflect.Method;

/**
 * R495 — test-only original-source-shaped GUI callback lease retirement.
 * No game instance, physical input or native gameplay action.
 */
public final class R495OriginalGuiReceiptRetirementSmoke {
    private static void require(boolean value,String what) {
        if(!value)throw new AssertionError("R495 " + what);
    }

    private static final class Owner {
        final R469OriginalNoHurtCamPortSmoke.Fixture f;
        final OriginalVanillaScreenOwnerPort port;
        final Object screen;
        final Method mouse;
        Owner()throws Exception {
            f=new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
            Class<?> type=f.loader.loadClass("r493");
            screen=type.newInstance();
            mouse=type.getMethod("a",int.class,int.class,int.class);
            port=OriginalVanillaScreenOwnerPort.bind(f.gameClass,f.loader,type);
            require(port.open(screen) &&
                OriginalVanillaGuiEventBridge.begin(port),
                "first-party screen admission");
        }
        void click()throws Exception{mouse.invoke(screen,1,2,0);}
    }

    public static void main(String[] args)throws Exception {
        require(args.length==0,"no external Minecraft input");
        Owner first=new Owner();
        first.click();
        require(OriginalVanillaGuiEventBridge.snapshot()!=null &&
                OriginalVanillaGuiEventBridge.snapshot().accepted==1,
                "original screen call not observed");
        // Close before another callback: closeOwned itself must revoke
        // the thread-local session, without relying on next-frame polling.
        require(first.port.closeOwned() &&
                OriginalVanillaGuiEventBridge.snapshot()==null &&
                OriginalVanillaGuiEventBridge.end()==null,
                "close failed to revoke an unconsumed receipt lease");
        first.click();
        require(OriginalVanillaGuiEventBridge.snapshot()==null &&
                !OriginalVanillaGuiEventBridge.begin(first.port),
                "closed screen resurrected a receipt");

        // A subsequent real owner can acquire the SAME Java client thread
        // after successful cleanup of the prior screen.
        Owner second=new Owner();
        second.click();
        require(OriginalVanillaGuiEventBridge.snapshot()!=null &&
                OriginalVanillaGuiEventBridge.snapshot().accepted==1,
                "new owner could not acquire released thread-local session");
        second.f.world.set(second.f.game,new Object());
        second.click();
        require(OriginalVanillaGuiEventBridge.snapshot()==null &&
                second.port.closeOwned() &&
                OriginalVanillaGuiEventBridge.end()==null,
                "world replacement retained stale GUI callback session");

        Owner third=new Owner();
        third.click();
        Object newer=third.f.loader.loadClass("axu").newInstance();
        third.f.gui.set(third.f.game,newer);
        require(!third.port.closeOwned() && third.port.retired() &&
                third.f.gui.get(third.f.game)==newer &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "successor vanilla screen was clobbered or kept source lease");

        Owner fourth=new Owner();
        // Missing/unsupported event type must not falsely revoke an otherwise
        // valid source, and may not increase its bounded receipt counter.
        OriginalVanillaGuiEventBridge.observed(fourth.screen,91);
        require(OriginalVanillaGuiEventBridge.snapshot()!=null &&
                OriginalVanillaGuiEventBridge.snapshot().accepted==0,
                "invalid event code mutated or revoked a valid owner session");
        require(fourth.port.closeOwned() &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "final GUI receipt not retired");
        System.out.println("R495_ORIGINAL_GUI_EVENT_LEASE_RETIREMENT_PASS "+
            "close=revoked worldChange=revoked successor=preserved "+
            "nextOwner=rearmed staleCallback=notObserved noInputHook=1");
    }
}
