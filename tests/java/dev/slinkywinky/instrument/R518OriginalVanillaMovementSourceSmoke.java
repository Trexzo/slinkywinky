package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicBoolean;

/** Source-shaped original Minecraft 1.8.9 movement-only audit.
 * Fake bytecode classes, NO JNI and NO original Minecraft process. */
public final class R518OriginalVanillaMovementSourceSmoke {
    private static void check(boolean yes,String message) {
        if(!yes)throw new AssertionError("R518 "+message);
    }
    public static void main(String[] args)throws Exception {
        check(args.length<=1,"unexpected args");
        final String mode=args.length==0?"ok":args[0];
        check(mode.equals("ok") || mode.equals("bounds") ||
              mode.equals("world") || mode.equals("player") ||
              mode.equals("thread") || mode.equals("missing") ||
              mode.equals("replay"),"unknown mode");
        final R469OriginalNoHurtCamPortSmoke.Fixture fixture=
            new R469OriginalNoHurtCamPortSmoke.Fixture(
                false,false,true,true);
        final Class<?> axu=Class.forName("axu",true,fixture.loader);
        final Class<?> gui=OriginalVanillaGuiSubclassInstaller
            .defineAfterAdmission(axu,fixture.gameClass);
        final Object screen=gui.newInstance();
        final OriginalVanillaScreenOwnerPort owner=
            OriginalVanillaScreenOwnerPort.bind(
                fixture.gameClass,fixture.loader,gui);
        check(owner.open(screen) &&
              owner.actionSourceFor(screen),
              "original GuiScreen/world/player owner not admitted");
        final Field rawInput=fixture.originalPlayer.getClass().getField("b");
        final Object input=rawInput.get(fixture.originalPlayer);
        final Field strafe=input.getClass().getField("a");
        final Field forward=input.getClass().getField("b");
        forward.setFloat(input,1.0f);
        strafe.setFloat(input,0.25f);
        final OriginalVanillaSprintMovementReader.Snapshot first=
            owner.readSprintMovement(screen,1,2);
        check(first!=null && first.sourceTick==1 &&
              first.worldGeneration==2 &&
              first.forward==1.0f && first.strafe==0.25f &&
              !first.sprintKeyKnown && !first.itemUseKnown,
              "real source movement not admitted, or unknown keys inferred");
        final OriginalVanillaSprintMovementReader.Snapshot replay=
            owner.readSprintMovement(screen,1,2);
        check(replay==null,"same source tick replayed");
        final OriginalVanillaSprintMovementReader.Snapshot stale=
            owner.readSprintMovement(screen,2,1);
        check(stale==null,"stale world generation admitted");
        final AtomicBoolean deniedForeign=new AtomicBoolean(false);
        Thread foreign=new Thread(new Runnable() {
            @Override public void run() {
                deniedForeign.set(
                    owner.readSprintMovement(screen,2,2)==null);
            }
        });
        foreign.start();
        foreign.join();
        check(deniedForeign.get(),"foreign owner read admitted");

        if(mode.equals("bounds")) {
            forward.setFloat(input,Float.NaN);
            check(owner.readSprintMovement(screen,2,2)==null,
                  "nonfinite source movement accepted");
            forward.setFloat(input,1.0001f);
            check(owner.readSprintMovement(screen,2,2)==null,
                  "out-of-range source movement accepted");
            forward.setFloat(input,0.5f);
            strafe.setFloat(input,-1.0f);
        } else if(mode.equals("world")) {
            fixture.world.set(fixture.game,new Object());
            check(owner.readSprintMovement(screen,2,2)==null,
                  "world replacement retained movement admission");
            fixture.world.set(fixture.game,fixture.originalWorld);
        } else if(mode.equals("player")) {
            fixture.player.set(fixture.game,
                fixture.originalPlayer.getClass().newInstance());
            check(owner.readSprintMovement(screen,2,2)==null,
                  "player replacement retained movement admission");
            fixture.player.set(fixture.game,fixture.originalPlayer);
        } else if(mode.equals("missing")) {
            rawInput.set(fixture.originalPlayer,null);
            check(owner.readSprintMovement(screen,2,2)==null,
                  "missing vanilla input became zero movement");
            rawInput.set(fixture.originalPlayer,input);
        } else if(mode.equals("thread")) {
            check(deniedForeign.get(),"thread check failed");
        } else if(mode.equals("replay")) {
            check(owner.readSprintMovement(screen,1,2)==null,
                  "replayed original source accepted");
        }
        final OriginalVanillaSprintMovementReader.Snapshot second=
            owner.readSprintMovement(screen,2,2);
        check(second!=null && second.sourceTick==2 &&
              second.worldGeneration==2 &&
              second.forward==(mode.equals("bounds")?0.5f:1.0f) &&
              second.strafe==(mode.equals("bounds")?-1.0f:0.25f) &&
              !second.sprintKeyKnown && !second.itemUseKnown,
              "same owner movement could not recover safely");
        check(owner.closeOwned() && owner.retired(),
              "original screen cleanup not completed");
        check(owner.readSprintMovement(screen,3,2)==null,
              "retired owner kept source movement binding");
        boolean refused=false;
        try {
            OriginalVanillaSprintMovementReader.admit(Object.class);
        }catch(IllegalArgumentException expected){refused=true;}
        check(refused,"foreign class admitted as original vanilla");
        System.out.println("R518_ORIGINAL_189_MOVEMENT_SOURCE_PASS "+
            "mode="+mode+" player=bew movement=beu sourceFields=a,b "+
            "keyKnown=0 itemUseKnown=0 gameWrites=0 noRealMinecraft=1");
    }
}
