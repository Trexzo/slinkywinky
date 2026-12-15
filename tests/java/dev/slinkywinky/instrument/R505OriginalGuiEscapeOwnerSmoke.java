package dev.slinkywinky.instrument;

import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * R505 executable original-name Java 8 test: key events traverse the
 * generated first-party subclass, not a fabricated supervisor event.
 * No real Minecraft JVM, hardware keyboard, JNI, renderer or gameplay.
 */
public final class R505OriginalGuiEscapeOwnerSmoke {
    private static void require(boolean good,String message){
        if(!good)throw new AssertionError("R505 "+message);
    }

    public static void main(String[] args)throws Exception {
        require(args.length==0,"live original client not admitted");
        R469OriginalNoHurtCamPortSmoke.Fixture f=
            new R469OriginalNoHurtCamPortSmoke.Fixture(false,false,true,true);
        Class<?> axu=Class.forName("axu",true,f.loader);
        Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,f.gameClass);
        OriginalVanillaGuiMountedTrial.fixtureBegin(f.gameClass,gui);
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureOpened(),
            "client owner did not open generated first-party GuiScreen");
        final Object screen=f.gui.get(f.game);
        require(screen!=null && screen.getClass()==gui,
            "original Minecraft did not own the exact GUI");

        final Method keyboard=gui.getMethod("a",char.class,int.class);
        // A callback invoked by a non-owner thread can run vanilla super,
        // but cannot post to the owner's source-bound ThreadLocal.
        AtomicBoolean foreignReturned=new AtomicBoolean();
        Thread foreign=new Thread(new Runnable() {
            @Override public void run(){
                try {
                    keyboard.invoke(screen,Character.valueOf((char)27),
                        Integer.valueOf(1));
                    foreignReturned.set(true);
                }catch(Exception failure){foreignReturned.set(false);}
            }
        },"r505-foreign-original-key");
        foreign.start();
        foreign.join(3000L);
        require(!foreign.isAlive() && foreignReturned.get(),
            "foreign-key test thread did not execute");
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(f.gui.get(f.game)==screen &&
                OriginalVanillaGuiMountedTrial.fixtureEscapeClosures()==0,
                "foreign ESC closed original GUI");

        keyboard.invoke(screen,Character.valueOf('k'),Integer.valueOf(37));
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(f.gui.get(f.game)==screen &&
                OriginalVanillaGuiMountedTrial.fixtureEscapeClosures()==0,
                "normal keyboard character unexpectedly closed the GUI");

        final Method press=gui.getMethod(
            "a",int.class,int.class,int.class);
        final Method release=gui.getMethod(
            "b",int.class,int.class,int.class);
        press.invoke(screen,20,25,0);
        release.invoke(screen,20,25,0);
        require(OriginalVanillaGuiEventBridge.snapshot()!=null &&
                OriginalVanillaGuiEventBridge.snapshot().candidateCycles==1,
                "first-party original virtual mouse pair not observed");

        keyboard.invoke(screen,Character.valueOf((char)27),Integer.valueOf(1));
        require(OriginalVanillaGuiEventBridge.takeCandidate(
            OriginalVanillaGuiMountedTrial.fixtureOwner(),screen)==null,
            "ESC allowed a pending stale mouse candidate to leave the GUI");
        // Close only on authenticated game tick, never inside foreign input.
        require(f.gui.get(f.game)==screen,
            "observer closed game screen outside original owner tick");
        OriginalVanillaGuiMountedTrial.onOriginalTick();
        require(OriginalVanillaGuiMountedTrial.fixtureClosed() &&
                OriginalVanillaGuiMountedTrial.fixtureEscapeClosures()==1 &&
                f.gui.get(f.game)!=screen &&
                OriginalVanillaGuiEventBridge.snapshot()==null &&
                OriginalVanillaGuiMountedTrial.fixtureInputEvents()==4,
            "source-authorized ESC did not close/retire exact GUI");
        System.out.println("R505_ORIGINAL_GUI_ESCAPE_OWNER_JAVA8_PASS "+
            "ownerEscape=oneShot foreignEscape=denied unrelatedKey=ignored "+
            "pendingMouse=revoked sourceGUI=closed noJNI=1 noHardwareClaim=1");
    }
}
