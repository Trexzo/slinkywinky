package dev.slinkywinky;

/**
 * Actual C++ JNI Sprint policy -> Java8 owned-game-port one action.
 * The Port is intentionally a mock because authentic Minecraft requires
 * an operator-supervised local world. No physical input is fabricated.
 */
public final class R653RealNativeSprintGamePortSmoke {
    static final class Port implements R642OwnedSprintActions.Port {
        final Object world=new Object(),player=new Object(),movement=new Object();
        boolean sprinting;int writes;
        public Object worldIdentity(){return world;}
        public Object playerIdentity(){return player;}
        public Object movementIdentity(){return movement;}
        public boolean readSprinting(){return sprinting;}
        public void writeSprinting(boolean enabled){
            if(!enabled)throw new AssertionError("R653 native Sprint forced OFF");
            sprinting=true;++writes;
        }
    }
    static void require(boolean good,String why){
        if(!good)throw new AssertionError("R653 "+why);
    }
    public static void main(String[] args) throws Exception {
        require(args.length==0,"runtime args not accepted");
        SprintObservationProbe nativeOwner=new SprintObservationProbe();
        R642OwnedSprintActions actions=new R642OwnedSprintActions();
        Port game=new Port();
        try {
            for(String module:SprintObservationProbe.expandedControlledModuleNames())
                nativeOwner.setModuleEnabled(module,false);
            nativeOwner.setSettings(false,true,true,true);
            nativeOwner.setModuleEnabled(SprintObservationProbe.MODULE_NAME,true);
            final long now=Math.max(1000L,System.nanoTime()/1000000L);
            final SprintObservationProbe.ModuleDecision d=
                nativeOwner.observeModules(
                    new long[]{now,3},
                    new int[]{3,0,0,0,0,0,0,0},
                    new double[]{0,64,0,0,64,0},
                    new float[]{0f,0f},
                    new float[]{0f,0.5f,0.1f},
                    new int[]{1,0,0,0,-1},
                    new float[]{1f,1f,1f});
            final SprintObservationProbe.ControlState sprint=
                nativeOwner.moduleState(SprintObservationProbe.MODULE_NAME);
            require(sprint.requestedEnabled && sprint.activeInWorld &&
                sprint.worldGeneration==3 && d.sprint.admitted &&
                d.sprint.worldReady && d.sprint.proposeSetSprinting &&
                !d.hasJumpTicks && !d.replaceInput,
                "real native C++ lateral Sprint proposal unavailable");
            require(!actions.apply(new R642OwnedSprintActions.Input(
                    3,1,sprint.worldGeneration,false,true,true,true,true,
                    sprint.requestedEnabled,sprint.activeInWorld,
                    d.sprint.admitted,d.sprint.worldReady,
                    d.sprint.proposeSetSprinting,true),game).wroteSprinting &&
                    game.writes==0,
                "real native C++ input bypassed fourth-module consent");
            final R642OwnedSprintActions.Receipt admitted=actions.apply(
                new R642OwnedSprintActions.Input(
                    3,1,sprint.worldGeneration,true,true,true,true,true,
                    sprint.requestedEnabled,sprint.activeInWorld,
                    d.sprint.admitted,d.sprint.worldReady,
                    d.sprint.proposeSetSprinting,true),game);
            require(admitted.admitted && admitted.wroteSprinting &&
                game.sprinting && game.writes==1,
                "verified C++ source did not write exactly one owned action");
            nativeOwner.setModuleEnabled(SprintObservationProbe.MODULE_NAME,false);
            require(!nativeOwner.moduleState(
                SprintObservationProbe.MODULE_NAME).requestedEnabled &&
                !nativeOwner.moduleState(
                SprintObservationProbe.ANTI_DEBUFF).requestedEnabled &&
                !nativeOwner.moduleState(
                SprintObservationProbe.NO_JUMP_DELAY).requestedEnabled &&
                !nativeOwner.moduleState(
                SprintObservationProbe.NO_SLOW).requestedEnabled,
                "fourth module OFF cross-enabled another native gameplay policy");
            actions.release();
            require(game.sprinting && game.writes==1,
                "stopping optional Sprint overwrote vanilla owner state");
            System.out.println(
                "R653_CPP_JNI_SPRINT_TO_OWNED_GAME_PORT_JAVA8_PASS "+
                "nativeOwners=1 actionWrites=1 distinctConsent=1 "+
                "existingThreeOFF=1 noKeyInjection=1 noRealMinecraft=1");
        }finally{
            actions.close();
            nativeOwner.close();
        }
    }
}
