package dev.slinkywinky;

/** Real Java8 C++ decision->game Port boundary with zero Minecraft imports. */
public final class R642OwnedSprintActionsSmoke {
    static final class Fake implements R642OwnedSprintActions.Port {
        final Object w=new Object(),p=new Object(),m=new Object();
        boolean sprinting;int writes;
        public Object worldIdentity(){return w;}
        public Object playerIdentity(){return p;}
        public Object movementIdentity(){return m;}
        public boolean readSprinting(){return sprinting;}
        public void writeSprinting(boolean yes) {
            if(!yes)throw new AssertionError("R642 attempted unsourced Sprint OFF");
            sprinting=yes;++writes;
        }
    }
    static void require(boolean good,String why) {
        if(!good)throw new AssertionError("R642 "+why);
    }
    static R642OwnedSprintActions.Input input(long tick,boolean allow,
            boolean selected,boolean proposal,boolean sprinting) {
        return new R642OwnedSprintActions.Input(
            7,tick,7,allow,selected,true,true,true,
            true,true,true,true,proposal,sprinting);
    }
    public static void main(String[] args)throws Exception {
        require(args.length==0,"host inputs");
        R642OwnedSprintActions gate=new R642OwnedSprintActions();
        Fake player=new Fake();
        require(!gate.apply(input(1,false,true,true,true),player).admitted &&
                player.writes==0,"default source action not OFF");
        require(!gate.apply(input(1,true,false,true,true),player).admitted &&
                player.writes==0,"unsolicited GUI selection gained authority");
        require(!gate.apply(new R642OwnedSprintActions.Input(
                    7,1,7,true,true,true,true,true,
                    true,false,true,true,true,true),player).admitted,
                "inactive native owner gained gameplay writes");
        require(gate.apply(input(1,true,true,false,false),player).admitted &&
                player.writes==0,"native no-proposal wrote Sprint");
        require(gate.apply(input(2,true,true,true,true),player).wroteSprinting &&
                player.writes==1 && player.sprinting,
                "native C++ proposal was not written on admitted source");
        require(!gate.apply(input(2,true,true,true,true),player).admitted &&
                player.writes==1,"repeated original tick wrote twice");
        require(gate.apply(input(3,true,true,true,true),player).alreadySprinting &&
                player.writes==1,"vanilla sprint already ON was overwritten");
        gate.release();
        require(player.sprinting && player.writes==1,
                "disable clobbered real Minecraft Sprint value");
        require(gate.apply(input(4,true,true,true,true),player).alreadySprinting,
                "re-arming existing player state did not preserve vanilla");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {gate.apply(input(5,true,true,true,true),player);}
            catch(IllegalStateException expected){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        require(!wrong.isAlive() && foreign[0],
                "foreign source thread changed Sprint");
        gate.close();
        boolean retired=false;
        try {gate.apply(input(6,true,true,true,true),player);}
        catch(IllegalStateException expected){retired=true;}
        require(retired && gate.closed() && gate.writes()==1,
                "retired native Sprint owner wrote player field");
        require(!R641FourthNativeSprintProfile.approved(
                  false,"1",true) &&
                !R641FourthNativeSprintProfile.approved(
                  true,"0",true) &&
                !R641FourthNativeSprintProfile.approved(
                  true,"1",false) &&
                R641FourthNativeSprintProfile.approved(
                  true,"1",true),
                "fourth-module distinct consent bypassed");
        System.out.println("R642_FOURTH_REAL_SPRINT_ACTION_JAVA8_PASS "+
            "nativeSource=1 distinctConsent=1 writes=1 "+
            "noSyntheticKeys=1 defaultModeUnaffected=1");
    }
}
