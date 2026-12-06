package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/** Java 8 disposable r503 defined in a second game-shaped ClassLoader. */
public final class R503OriginalGuiDefinitionSmoke {
    private static void require(boolean yes,String message) {
        if(!yes)throw new AssertionError("R503 "+message);
    }
    public static void main(String[] args)throws Exception {
        require(args.length==0,"No live Minecraft process or game JAR");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,f.loader);
        final Class<?> created=
            OriginalVanillaGuiSubclassInstaller.defineAfterAdmission(
                axu,f.gameClass);
        require(created.getName().equals("r503") &&
                created.getClassLoader()==f.loader &&
                created.getSuperclass()==axu &&
                f.gui.get(f.game)==null,
                "Original owner-loader definition modified vanilla GUI");
        require(OriginalVanillaGuiSubclassInstaller
                    .defineAfterAdmission(axu,f.gameClass)==created,
                "Second opt-in stage did not reuse exact r503 class");
        R469OriginalNoHurtCamPortSmoke.Fixture otherGame=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        boolean denied=false;
        try {
            OriginalVanillaGuiSubclassInstaller.defineAfterAdmission(
                Class.forName("axu",true,otherGame.loader),otherGame.gameClass);
        } catch(IllegalStateException expected){denied=true;}
        require(denied,"Different game loader reused another JVM's GUI");

        Object opened=created.newInstance();
        OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaScreenOwnerPort.bind(f.gameClass,f.loader,created);
        require(owner.open(opened) && OriginalVanillaGuiEventBridge.begin(owner),
                "First-party screen could not bind original owner");
        Method down=created.getMethod(
            "a",int.class,int.class,int.class);
        Method up=created.getMethod(
            "b",int.class,int.class,int.class);
        Method key=created.getMethod("a",char.class,int.class);
        down.invoke(opened,1,2,0);
        up.invoke(opened,3,4,0);
        key.invoke(opened,'k',37);
        OriginalVanillaGuiEventBridge.Candidate receipt=
            OriginalVanillaGuiEventBridge.takeCandidate(owner,opened);
        require(receipt!=null && receipt.id==1 && receipt.button==0 &&
                receipt.startX==1 && receipt.endY==4,
                "Original virtual callbacks not delivered from new class");

        AtomicBoolean foreign=new AtomicBoolean();
        Thread stranger=new Thread(new Runnable() {
            @Override public void run() {
                foreign.set(!owner.closeOwned());
            }
        },"r503-wrong-owner-thread");
        stranger.start();stranger.join(3000L);
        require(!stranger.isAlive() && foreign.get() &&
                f.gui.get(f.game)==opened &&
                owner.closeOwned() && owner.retired() &&
                f.gui.get(f.game)!=opened &&
                OriginalVanillaGuiEventBridge.snapshot()==null,
                "Exact owner cleanup failed or foreign thread closed GUI");
        System.out.println("R503_DISPOSABLE_GAME_LOADER_GUI_LINK_JAVA8_PASS "+
            "ownLoader=1 super=axu realVirtualCallbacks=4 "+
            "foreignClose=denied close=restored noNative=1");
    }
}
