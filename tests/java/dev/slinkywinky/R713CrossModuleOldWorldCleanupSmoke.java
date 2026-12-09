package dev.slinkywinky;

/**
 * R713 a held original-render No Hurt Cam sentinel must be restored by its
 * own old-player Port after the fifth effects owner rejects a new player.
 * Uses disposable field Ports; original renderer is not executed.
 */
public final class R713CrossModuleOldWorldCleanupSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R713 "+why);
    }
    public static void main(String[] args){
        must(args.length==0,"host args");
        Object world=new Object(),player=new Object();
        R704CrossModuleFieldOwnerSmoke.Hurt oldHurtPort=
            new R704CrossModuleFieldOwnerSmoke.Hurt(world,player);
        R704CrossModuleFieldOwnerSmoke.Effects oldEffectsPort=
            new R704CrossModuleFieldOwnerSmoke.Effects(world,player);
        NoHurtCamFieldActions hurt=new NoHurtCamFieldActions();
        R666OwnedAntiDebuffSourceActions effects=
            new R666OwnedAntiDebuffSourceActions();
        must(hurt.preRender(oldHurtPort,19,true,true,true).wroteSentinel &&
            oldHurtPort.max==NoHurtCamFieldActions.SENTINEL,
            "old renderer sentinel missing");
        must(effects.apply(R704CrossModuleFieldOwnerSmoke.frame(1,true),
            oldEffectsPort,oldEffectsPort.movement).admitted &&
            oldEffectsPort.blindWrites==1 &&
            oldHurtPort.max==NoHurtCamFieldActions.SENTINEL,
            "old client effects admission modified render field");
        effects.release();
        Object nextWorld=new Object(),nextPlayer=new Object();
        R704CrossModuleFieldOwnerSmoke.Hurt newHurtPort=
            new R704CrossModuleFieldOwnerSmoke.Hurt(nextWorld,nextPlayer);
        R704CrossModuleFieldOwnerSmoke.Effects newEffectsPort=
            new R704CrossModuleFieldOwnerSmoke.Effects(nextWorld,nextPlayer);
        must(!effects.apply(R704CrossModuleFieldOwnerSmoke.frame(2,true),
                newEffectsPort,newEffectsPort.movement).admitted &&
            effects.closed() && effects.lineageRefusals()==1 &&
            newEffectsPort.blindWrites==0 && newHurtPort.max==7,
            "old world silently supplied new effects write authority");
        must(hurt.release(oldHurtPort,19,true).restoredOriginal &&
            oldHurtPort.max==7 && !hurt.hasPendingRestore(),
            "old No Hurt Cam restore was stranded after effects retirement");
        hurt.close(oldHurtPort,19,true);
        NoHurtCamFieldActions newHurt=new NoHurtCamFieldActions();
        must(newHurt.preRender(newHurtPort,20,true,true,true).wroteSentinel &&
            newHurtPort.max==NoHurtCamFieldActions.SENTINEL,
            "independent next-world renderer failed");
        must(newHurt.release(newHurtPort,20,true).restoredOriginal &&
            newHurtPort.max==7 && oldHurtPort.max==7,
            "new world cleanup corrupted old player");
        newHurt.close(newHurtPort,20,true);
        System.out.println("R713_CROSS_MODULE_OLD_WORLD_CLEANUP_JAVA8_PASS "+
            "oldPlayerRestored=1 crossWorldWrite=0 "+
            "originalRenderer=NOT_EXECUTED originalEvent18=UNVERIFIED");
    }
}
