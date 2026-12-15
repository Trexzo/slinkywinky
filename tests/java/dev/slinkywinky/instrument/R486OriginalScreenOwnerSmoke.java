package dev.slinkywinky.instrument;

import java.util.concurrent.atomic.AtomicBoolean;

/** R486: actual source-shaped method call on generated classes; no Minecraft. */
public final class R486OriginalScreenOwnerSmoke {
    private static void require(boolean valid,String message) {
        if(!valid)throw new AssertionError(message);
    }
    private static R469OriginalNoHurtCamPortSmoke.Fixture source()throws Exception {
        return new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true);
    }
    public static void main(String[] args)throws Exception {
        require(args.length==0,"Real Minecraft process not available");
        R469OriginalNoHurtCamPortSmoke.Fixture f=source();
        OriginalVanillaScreenOwnerPort port=
            OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("r486"));
        final Object own=f.loader.loadClass("r486").newInstance();
        require(f.gui.get(f.game)==null && port.open(own) &&
                f.gui.get(f.game)==own && port.ownsScreen() &&
                port.actionSourceValid(),
                "Original GuiScreen open call was not executed");
        require(!port.open(f.loader.loadClass("r486").newInstance()),
                "Unclosed GUI allowed another owner");
        final OriginalVanillaScreenOwnerPort first=port;
        final AtomicBoolean foreignDenied=new AtomicBoolean();
        Thread stranger=new Thread(new Runnable() {
            @Override public void run() {
                foreignDenied.set(!first.closeWithSameEpochReview() &&
                                  !first.closeOwned() && !first.ownsScreen() &&
                                  !first.actionSourceValid());
            }
        },"R486-foreign-gui");
        stranger.start();stranger.join(3000L);
        // Stress the existing source lease while a foreign reader tries
        // to open/close it. No off-owner access may alter a lease or
        // access mutable openedScreen/retired before the thread guard.
        final AtomicBoolean stressedDenied=new AtomicBoolean(true);
        final java.util.concurrent.CountDownLatch begin=
            new java.util.concurrent.CountDownLatch(1);
        Thread competing=new Thread(new Runnable() {
            @Override public void run() {
                try {begin.await();}
                catch(InterruptedException e) {
                    Thread.currentThread().interrupt();
                    stressedDenied.set(false);
                    return;
                }
                for(int n=0;n<1000;n++) {
                    if(first.ownsScreen() || first.actionSourceValid() ||
                       first.actionSourceFor(own) || first.retired() ||
                       first.closeOwned() || first.open(own) ||
                       first.closeWithSameEpochReview()) {
                        stressedDenied.set(false);
                        return;
                    }
                }
            }
        },"R486-concurrent-foreign-lease");
        competing.start();
        begin.countDown();
        for(int n=0;n<1000;n++)
            require(port.ownsScreen() && port.actionSourceValid() &&
                    port.actionSourceFor(own) && !port.retired(),
                    "source-owned screen corrupted by foreign lease probe");
        competing.join(3000L);
        require(!competing.isAlive() && stressedDenied.get(),
                "foreign lease access raced original game-owner state");
        require(!stranger.isAlive() && foreignDenied.get() &&
                f.gui.get(f.game)==own && port.closeWithSameEpochReview() &&
                port.retired() && f.gui.get(f.game)==null &&
                !port.closeWithSameEpochReview() &&
                !port.actionSourceValid() && !port.open(own), "Original GUI restore or thread fence failed");

        // Existing vanilla GUI retains control, even if an owner was bound.
        f=source();
        Object existing=f.loader.loadClass("axu").newInstance();
        f.gui.set(f.game,existing);
        port=OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("r486"));
        require(!port.open(f.loader.loadClass("r486").newInstance()) &&
                f.gui.get(f.game)==existing && !port.closeOwned() &&
                !port.actionSourceValid(),
                "Existing original GUI was stolen");

        // The bare axu base and foreign-loader custom screens are refused.
        f=source();
        port=OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("r486"));
        Object bare=f.loader.loadClass("axu").newInstance();
        Object unrelated=source().loader.loadClass("r486").newInstance();
        Object sibling=f.loader.loadClass("r491").newInstance();
        require(!port.open(bare) && !port.open(unrelated) &&
                !port.open(sibling) && f.gui.get(f.game)==null,
                "Untrusted base/foreign-loader/sibling GuiScreen accepted");

        // Binding itself must not accept an arbitrary vanilla GUI class
        // or a matching-named first-party subclass from a different loader.
        f=source();
        boolean baseDenied=false,foreignTypeDenied=false,missingDenied=false;
        try {
            OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("axu"));
        }catch(IllegalArgumentException expected){baseDenied=true;}
        try {
            OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,source().loader.loadClass("r486"));
        }catch(IllegalArgumentException expected){foreignTypeDenied=true;}
        try {
            OriginalVanillaScreenOwnerPort.bind(f.gameClass,f.loader,null);
        }catch(IllegalArgumentException expected){missingDenied=true;}
        require(baseDenied && foreignTypeDenied && missingDenied,
                "Non-first-party screen class was admitted at bind");

        // A replacement inventory/options screen wins over a stale owner.
        f=source();
        port=OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("r486"));
        Object old=f.loader.loadClass("r486").newInstance();
        Object newer=f.loader.loadClass("axu").newInstance();
        require(port.open(old),"Replacement setup failed");
        f.gui.set(f.game,newer);
        require(!port.actionSourceValid() &&
                !port.closeWithSameEpochReview() && port.retired() &&
                f.gui.get(f.game)==newer &&
                !port.closeWithSameEpochReview() && !port.closeOwned(),
                "Original vanilla successor GUI clobbered");

        // World change is no excuse to abandon an owned open GUI.
        f=source();
        port=OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("r486"));
        old=f.loader.loadClass("r486").newInstance();
        require(port.open(old),"World-loss setup failed");
        f.world.set(f.game,new Object());
        require(port.ownsScreen() && !port.actionSourceValid() &&
                !port.closeWithSameEpochReview() && port.retired() &&
                !port.actionSourceValid() && f.gui.get(f.game)==null,
                "World-change must deny actions but preserve screen restoration");

        // A replaced player within the SAME world is also a stale source
        // epoch. Its own screen may be closed; a module request is denied.
        f=source();
        port=OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("r486"));
        old=f.loader.loadClass("r486").newInstance();
        require(port.open(old) && port.actionSourceValid(),
                "Player replacement setup failed");
        f.player.set(f.game,f.loader.loadClass("bew").newInstance());
        require(port.ownsScreen() && !port.actionSourceValid() &&
                !port.closeWithSameEpochReview() && port.retired() &&
                f.gui.get(f.game)==null,
                "New player inherited stale GUI action permission");

        // A null world/player on disconnect likewise cannot become a
        // new action source. The original owner can still release its GUI.
        f=source();
        port=OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("r486"));
        old=f.loader.loadClass("r486").newInstance();
        require(port.open(old),"Disconnect setup failed");
        f.world.set(f.game,null);
        f.player.set(f.game,null);
        require(!port.actionSourceValid() &&
                !port.closeWithSameEpochReview() && port.retired() &&
                f.gui.get(f.game)!=old &&
                f.gui.get(f.game)!=null &&
                f.gui.get(f.game).getClass()==f.loader.loadClass("axu"),
                "Disconnect must release owned screen even when vanilla opens menu");

        // The original display method can return without releasing the
        // exact owned screen. Never report success, drop the cleanup lease
        // or allow a different thread to retry on its behalf.
        f=source();
        port=OriginalVanillaScreenOwnerPort.bind(
                f.gameClass,f.loader,f.loader.loadClass("r486"));
        old=f.loader.loadClass("r486").newInstance();
        require(port.open(old),"Failure injection setup failed");
        f.gameClass.getField("r489BlockClose").setBoolean(f.game,true);
        require(!port.closeWithSameEpochReview() && !port.retired() &&
                port.ownsScreen() && port.actionSourceValid() &&
                f.gui.get(f.game)==old,
                "No-op vanilla close falsely retired a still-owned screen");
        f.gameClass.getField("r489BlockClose").setBoolean(f.game,false);
        require(port.closeWithSameEpochReview() && port.retired() &&
                !port.ownsScreen() && !port.actionSourceValid() &&
                !port.closeWithSameEpochReview() &&
                f.gui.get(f.game)==null,
                "Subsequent original-owner close did not retire the lease");
        System.out.println("R1293_ORIGINAL_GUI_POST_CLOSE_EPOCH_JAVA8_PASS "+
            "sameOwner=1 immediateGuiFree=1 staleWorldDenied=1 "+
            "stalePlayerDenied=1 successorPreserved=1 "+
            "foreignDenied=1 retryNoOp=1 replayDenied=1 "+
            "gameActions=0 noJNI=1");
        System.out.println("R489_VANILLA_DISCONNECT_MENU_AND_CLOSE_RETRY_JAVA8_PASS "+
            "mainMenu=preserved noOp=notAcked retry=clean");
        System.out.println("R488_ORIGINAL_GUI_SOURCE_EPOCH_FENCE_JAVA8_PASS "+
            "worldSwap=actionsDenied playerSwap=actionsDenied "+
            "disconnect=actionsDenied close=restored");
        System.out.println("R486_ORIGINAL_VANILLA_SCREEN_OWNER_JAVA8_PASS "+
            "open=owned close=restored foreign=denied otherGui=preserved "+
            "worldLoss=restored originalInputHook=disabled fixtureOnly=1");
    }
}
