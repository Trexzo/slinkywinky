package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;

/** Source-shaped original Minecraft 1.8.9 sprint binding memory audit.
 * Synthetic Java8 classes, NO real Minecraft/JNI/physical key input. */
public final class R519OriginalSprintKeySourceSmoke {
    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R519 "+message);
    }
    public static void main(String[] args)throws Exception {
        check(args.length<=1,"unexpected args");
        final String mode=args.length==0?"ok":args[0];
        check(mode.equals("ok") || mode.equals("released") ||
              mode.equals("wronglabel") || mode.equals("missing") ||
              mode.equals("rebind") || mode.equals("world") ||
              mode.equals("player") || mode.equals("thread") ||
              mode.equals("replay"),"unknown mode");
        final R469OriginalNoHurtCamPortSmoke.Fixture fixture=
            new R469OriginalNoHurtCamPortSmoke.Fixture(
                false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,fixture.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,fixture.gameClass);
        final Class<?> settingsClass=Class.forName(
            "avh",true,fixture.loader);
        final Class<?> bindingClass=Class.forName(
            "avb",true,fixture.loader);
        final Field options=fixture.gameClass.getField("t");
        final Field sprint=settingsClass.getField("ae");
        final Field pressed=bindingClass.getDeclaredField("h");
        final Field translation=bindingClass.getDeclaredField("d");
        pressed.setAccessible(true);
        translation.setAccessible(true);
        final Object actualSettings=settingsClass.newInstance();
        final Object actualBinding=bindingClass.newInstance();
        options.set(fixture.game,actualSettings);
        sprint.set(actualSettings,actualBinding);
        translation.set(actualBinding,"key.sprint");
        pressed.setBoolean(actualBinding,true);
        final Object screen=gui.newInstance();
        final OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaScreenOwnerPort.bind(
                fixture.gameClass,fixture.loader,gui);
        check(owner.open(screen) && owner.actionSourceFor(screen),
              "original GuiScreen ownership refused");
        final OriginalVanillaSprintKeyReader.Snapshot first=
            owner.readSprintKeyBinding(screen,1,2);
        check(first!=null && first.sourceTick==1 &&
              first.worldGeneration==2 && first.pressed &&
              first.sprintBindingKnown && !first.itemUseKnown,
              "original sprint key source was not read exactly");
        check(owner.readSprintKeyBinding(screen,1,2)==null,
              "duplicate original source tick replayed");
        check(owner.readSprintKeyBinding(screen,2,1)==null,
              "older world generation accepted");
        final AtomicBoolean foreignRejected=new AtomicBoolean(false);
        Thread wrong=new Thread(new Runnable() {
            @Override public void run() {
                foreignRejected.set(
                    owner.readSprintKeyBinding(screen,2,2)==null);
            }
        });
        wrong.start();wrong.join();
        check(foreignRejected.get(),"foreign thread obtained key source");

        final boolean shouldPass=mode.equals("ok") ||
            mode.equals("released") ||
            mode.equals("thread") ||
            mode.equals("replay");
        if(mode.equals("released")) {
            pressed.setBoolean(actualBinding,false);
        } else if(mode.equals("wronglabel")) {
            translation.set(actualBinding,"key.use");
        } else if(mode.equals("missing")) {
            sprint.set(actualSettings,null);
        } else if(mode.equals("rebind")) {
            final Object replacement=bindingClass.newInstance();
            translation.set(replacement,"key.sprint");
            sprint.set(actualSettings,replacement);
        } else if(mode.equals("world")) {
            fixture.world.set(fixture.game,new Object());
        } else if(mode.equals("player")) {
            fixture.player.set(fixture.game,
                fixture.originalPlayer.getClass().newInstance());
        }
        final OriginalVanillaSprintKeyReader.Snapshot second=
            owner.readSprintKeyBinding(screen,2,2);
        check((second!=null)==shouldPass,
              "wrong source accepted or real key source denied");
        if(shouldPass) {
            check(second.sourceTick==2 &&
                  second.worldGeneration==2 &&
                  second.pressed!=mode.equals("released") &&
                  !second.itemUseKnown,
                  "read-only key pressed/released snapshot mismatch");
        }
        check(owner.closeOwned() && owner.retired(),
              "original GUI close/cleanup failed");
        check(owner.readSprintKeyBinding(screen,3,2)==null,
              "retired key memory source still enabled");
        boolean foreignRejectedAdmit=false;
        try {
            OriginalVanillaSprintKeyReader.admit(Object.class);
        }catch(IllegalArgumentException expected) {
            foreignRejectedAdmit=true;
        }
        check(foreignRejectedAdmit,"non-vanilla key class admitted");
        System.out.println("R519_ORIGINAL_189_SPRINT_BINDING_PASS "+
            "mode="+mode+" owner=ave settings=avh key=avb "+
            "bindingName=key.sprint physicalKeyProof=0 "+
            "itemUseKnown=0 gameWrites=0 noRealMinecraft=1");
    }
}
