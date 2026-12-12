package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;

/** Source-shaped original Minecraft 1.8.9 item-use read-only test.
 * Only generated test classes; NO Mojang class bytes or live JNI. */
public final class R520OriginalItemUseSourceSmoke {
    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R520 "+message);
    }
    public static void main(String[] args)throws Exception {
        check(args.length<=1,"unexpected args");
        final String mode=args.length==0?"ok":args[0];
        check(mode.equals("ok") || mode.equals("released") ||
              mode.equals("holding") || mode.equals("world") ||
              mode.equals("player") || mode.equals("thread") ||
              mode.equals("replay") || mode.equals("epoch") ||
              mode.equals("replacement") || mode.equals("retire"),
              "unknown mode");
        final R469OriginalNoHurtCamPortSmoke.Fixture fixture=
            new R469OriginalNoHurtCamPortSmoke.Fixture(
                false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,fixture.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,fixture.gameClass);
        final OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaScreenOwnerPort.bind(
                fixture.gameClass,fixture.loader,gui);
        final Class<?> settingsClass=Class.forName(
            "avh",true,fixture.loader);
        final Class<?> keyClass=Class.forName(
            "avb",true,fixture.loader);
        final Object settings=settingsClass.newInstance();
        final Object key=keyClass.newInstance();
        final Field keyName=keyClass.getDeclaredField("d");
        final Field pressed=keyClass.getDeclaredField("h");
        keyName.setAccessible(true);
        pressed.setAccessible(true);
        keyName.set(key,"key.sprint");
        pressed.setBoolean(key,true);
        settingsClass.getField("ae").set(settings,key);
        fixture.gameClass.getField("t").set(fixture.game,settings);
        final Object input=fixture.originalPlayer.getClass()
            .getField("b").get(fixture.originalPlayer);
        input.getClass().getField("a").setFloat(input,0.25f);
        input.getClass().getField("b").setFloat(input,1.0f);
        final Object screen=gui.newInstance();
        check(owner.open(screen) && owner.actionSourceFor(screen),
              "exact game screen and source world/player not admitted");

        final Class<?> entity=Class.forName("wn",true,fixture.loader);
        final Class<?> stack=Class.forName("zx",true,fixture.loader);
        final Field inUse=entity.getDeclaredField("g");
        inUse.setAccessible(true);
        final Object actualStack=stack.newInstance();
        inUse.set(fixture.originalPlayer,actualStack);
        final OriginalVanillaSprintMovementReader.Snapshot move=
            owner.readSprintMovement(screen,1,2);
        final OriginalVanillaSprintKeyReader.Snapshot sprintKey=
            owner.readSprintKeyBinding(screen,1,2);
        check(move!=null && sprintKey!=null &&
              move.sourceTick==1 && sprintKey.sourceTick==1 &&
              move.worldGeneration==2 &&
              sprintKey.worldGeneration==2 &&
              move.forward==1.0f && move.strafe==0.25f &&
              sprintKey.pressed && sprintKey.sprintBindingKnown &&
              !sprintKey.itemUseKnown,
              "R518/R519 source inputs not authenticated on same tick");
        final OriginalVanillaItemUseReader.Snapshot first=
            owner.readOriginalItemUse(screen,1,2);
        check(first!=null && first.sourceTick==1 &&
              first.worldGeneration==2 && first.usingItem &&
              first.itemUseKnown && !first.physicalInputOwned &&
              !first.moduleEnabled,
              "real source player wn.bS()Z use state not authenticated");
        check(owner.readOriginalItemUse(screen,1,2)==null,
              "same source tick replayed");
        check(owner.readOriginalItemUse(screen,2,1)==null,
              "previous generation admitted");
        final AtomicBoolean deniedForeign=new AtomicBoolean(false);
        Thread foreign=new Thread(new Runnable() {
            @Override public void run() {
                deniedForeign.set(owner.readOriginalItemUse(screen,2,2)==null);
            }
        });
        foreign.start();
        foreign.join();
        check(deniedForeign.get(),"foreign thread read actual item use");

        if(mode.equals("released")) {
            inUse.set(fixture.originalPlayer,null);
        } else if(mode.equals("replacement")) {
            // Different item, same original player/source: boolean remains
            // correct; item identity is not silently treated as authority.
            inUse.set(fixture.originalPlayer,stack.newInstance());
        } else if(mode.equals("world")) {
            fixture.world.set(fixture.game,new Object());
        } else if(mode.equals("player")) {
            fixture.player.set(fixture.game,
                fixture.originalPlayer.getClass().newInstance());
        } else if(mode.equals("epoch")) {
            check(owner.readOriginalItemUse(screen,3,1)==null,
                "older generation accepted with later source tick");
        }
        final boolean shouldPass=!mode.equals("world") &&
            !mode.equals("player");
        final OriginalVanillaSprintMovementReader.Snapshot move2=
            owner.readSprintMovement(screen,2,2);
        final OriginalVanillaSprintKeyReader.Snapshot key2=
            owner.readSprintKeyBinding(screen,2,2);
        check((move2!=null)==shouldPass &&
              (key2!=null)==shouldPass,
              "R518/R519 owner source parity lost on second tick");
        final OriginalVanillaItemUseReader.Snapshot second=
            owner.readOriginalItemUse(screen,2,2);
        check((second!=null)==shouldPass,
              "failed source gate or genuine original read");
        if(shouldPass) {
            check(second.sourceTick==2 &&
                  second.worldGeneration==2 &&
                  second.usingItem!=mode.equals("released") &&
                  second.itemUseKnown &&
                  move2.sourceTick==second.sourceTick &&
                  key2.sourceTick==second.sourceTick &&
                  move2.worldGeneration==second.worldGeneration &&
                  key2.worldGeneration==second.worldGeneration &&
                  !second.physicalInputOwned &&
                  !second.moduleEnabled,
                  "read-only vanilla isUsingItem result disagrees");
        }
        check(owner.closeOwned() && owner.retired(),
              "original GuiScreen cleanup not completed");
        check(owner.readOriginalItemUse(screen,3,2)==null,
              "retired owner kept original item-use access");
        boolean foreignRejected=false;
        try {
            OriginalVanillaItemUseReader.admit(Object.class);
        }catch(IllegalArgumentException expected) {
            foreignRejected=true;
        }
        check(foreignRejected,"foreign non-vanilla class admitted");
        System.out.println("R520_ORIGINAL_189_ITEM_USE_SOURCE_PASS "+
            "mode="+mode+" owner=wn method=bS()Z player=bew "+
            "itemKnown=1 sourceTripletJoined=1 "+
            "physicalInputOwned=0 moduleEnabled=0 "+
            "gameWrites=0 noRealMinecraft=1");
    }
}
