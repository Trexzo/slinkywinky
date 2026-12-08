package dev.slinkywinky;

/** Real Java8 non-Minecraft Port tests for future local Forge field source. */
public final class R666OwnedAntiDebuffSourceActionsSmoke {
    static final class Fake implements AntiDebuffFieldActions.Port {
        final Object world=new Object(),player=new Object(),movement=new Object();
        int blindDuration=50,blindWrites,portalWrites;
        float portal=0.4f,prev=0.2f;
        public Object worldIdentity(){return world;}
        public Object playerIdentity(){return player;}
        public boolean blindnessEffectPresent(){return blindDuration>0;}
        public int blindnessDuration(){return blindDuration;}
        public void setBlindnessDuration(int ticks){
            if(ticks!=0)throw new AssertionError("R666 invalid blindness write");
            blindDuration=0;++blindWrites;
        }
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float value){
            if(value!=0f)throw new AssertionError("R666 invalid portal write");
            portal=value;
        }
        public void setPrevTimeInPortal(float value){
            if(value!=0f)throw new AssertionError("R666 invalid portal write");
            prev=value;++portalWrites;
        }
    }
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R666 "+why);
    }
    static R666OwnedAntiDebuffSourceActions.Input frame(
            long tick,boolean consent,boolean selected,
            boolean nativeActive,boolean blind,boolean portal) {
        return new R666OwnedAntiDebuffSourceActions.Input(
            4,tick,4,consent,selected,true,true,true,
            selected,nativeActive,true,true,blind,portal);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"no host arguments");
        Fake game=new Fake();
        R666OwnedAntiDebuffSourceActions gate=
            new R666OwnedAntiDebuffSourceActions();
        must(!gate.apply(frame(1,false,true,true,true,true),
              game,game.movement).admitted,
            "effect source wrote without separate consent");
        must(!gate.apply(frame(1,true,false,false,true,true),
              game,game.movement).admitted,
            "effect source wrote before original GUI click");
        must(!gate.apply(frame(1,true,true,false,true,true),
              game,game.movement).admitted,
            "unacknowledged native module wrote effects");
        must(game.blindWrites==0 && game.portalWrites==0,
            "refused source unexpectedly mutated potion");
        final R666OwnedAntiDebuffSourceActions.Receipt accepted=
            gate.apply(frame(1,true,true,true,true,true),
                game,game.movement);
        must(accepted.admitted && accepted.blindnessWritten &&
             accepted.portalWritten && game.blindWrites==1 &&
             game.portalWrites==1 && game.blindDuration==0 &&
             game.portal==0f && game.prev==0f,
            "original field adapter failed to write both source effects");
        must(!gate.apply(frame(1,true,true,true,true,true),
              game,game.movement).admitted,
            "duplicate genuine source tick replayed");
        must(gate.apply(frame(2,true,true,true,true,true),
              game,game.movement).admitted &&
             game.blindWrites==1 && game.portalWrites==1,
            "already-cleared native effects were written again");
        gate.release();
        must(game.blindDuration==0 && game.portal==0f,
            "release overwrote vanilla-managed potion duration");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try{gate.close();}
            catch(IllegalStateException expected){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        must(!wrong.isAlive() && foreign[0],
            "foreign source thread could retire native effects owner");
        gate.close();
        must(gate.closed() && gate.blindnessWrites()==1 &&
             gate.portalWrites()==1,
            "bounded original effects owner counters wrong");
        must(!R665FifthNativeAntiDebuffProfile.approved(false,"1",true) &&
             !R665FifthNativeAntiDebuffProfile.approved(true,"0",true) &&
             !R665FifthNativeAntiDebuffProfile.approved(true,"1",false) &&
             R665FifthNativeAntiDebuffProfile.approved(true,"1",true),
            "fifth native effect consent improperly inherited");
        System.out.println("R666_FIFTH_NATIVE_ANTIDEBUFF_FIELDS_JAVA8_PASS "+
            "blindnessWrites=1 portalWrites=1 source=Forge_surrogate "+
            "originalEvent18=UNVERIFIED");
    }
}
