package dev.slinkywinky;

/** R382: source-event-18 Anti Debuff direct writes on disposable state. */
public final class AntiDebuffFieldActionsSmoke {
    private static void must(boolean condition,String message) {
        if(!condition)throw new AssertionError("R382: "+message);
    }
    private static final class Fake implements AntiDebuffFieldActions.Port {
        final Object world=new Object(),player=new Object();
        boolean effectPresent, ignorePotionWrite;
        int duration,blindWrites,portalWrites;
        float portal,prev;
        Fake(boolean effect,int ticks,float now,float before) {
            effectPresent=effect;duration=ticks;portal=now;prev=before;
        }
        @Override public Object worldIdentity(){return world;}
        @Override public Object playerIdentity(){return player;}
        @Override public boolean blindnessEffectPresent(){return effectPresent;}
        @Override public int blindnessDuration(){return duration;}
        @Override public void setBlindnessDuration(int ticks) {
            ++blindWrites;
            if(!ignorePotionWrite)duration=ticks;
        }
        @Override public float timeInPortal(){return portal;}
        @Override public float prevTimeInPortal(){return prev;}
        @Override public void setTimeInPortal(float value){
            ++portalWrites;portal=value;
        }
        @Override public void setPrevTimeInPortal(float value){
            ++portalWrites;prev=value;
        }
    }
    private static void refuse(Runnable call,String message){
        boolean refused=false;
        try{call.run();}
        catch(IllegalStateException|IllegalArgumentException expected){refused=true;}
        must(refused,message);
    }
    public static void main(String[] args)throws Exception{
        AntiDebuffFieldActions actions=new AntiDebuffFieldActions();
        Fake first=new Fake(true,120,0.5F,0.2F);
        must(!actions.apply(first,10,17,true,true,true,true).admitted,
            "wrong event 17 was allowed");
        must(!actions.apply(first,10,18,false,true,true,true).admitted,
            "unverified event 18 was allowed");
        must(!actions.apply(first,10,18,true,false,true,true).admitted,
            "deselected module was allowed");
        must(first.duration==120 && first.portal==0.5F &&
             first.blindWrites==0 && first.portalWrites==0,
             "unauthorized source phase modified original player fields");
        AntiDebuffFieldActions.Result got=
            actions.apply(first,10,18,true,true,true,true);
        must(got.admitted && got.blindnessDurationCleared &&
             got.portalFieldsCleared && got.generation==10 &&
             first.duration==0 && first.portal==0.0F &&
             first.prev==0.0F && first.blindWrites==1 &&
             first.portalWrites==2,
             "source-event-18 dual field action failed");
        System.out.println("R382_SOURCE_EVENT18_BLINDNESS_AND_NAUSEA_WRITES_PASS");

        Fake absent=new Fake(false,30,0.3F,0.7F);
        AntiDebuffFieldActions other=new AntiDebuffFieldActions();
        got=other.apply(absent,4,18,true,true,true,false);
        must(got.admitted && !got.blindnessDurationCleared &&
             !got.portalFieldsCleared && absent.duration==30 &&
             absent.blindWrites==0 && absent.portalWrites==0,
             "absent blindness effect must not be modified");
        got=other.apply(absent,4,18,true,true,false,true);
        must(got.admitted && !got.blindnessDurationCleared &&
             got.portalFieldsCleared && absent.portal==0F &&
             absent.prev==0F && absent.blindWrites==0,
             "nausea-only path modified potion");
        System.out.println("R382_INDEPENDENT_FLAGS_AND_ABSENT_POTION_PASS");

        got=actions.apply(first,10,18,true,true,false,false);
        must(got.admitted && !got.blindnessDurationCleared &&
             !got.portalFieldsCleared,
             "both-disabled settings performed a write");
        Fake changed=new Fake(true,15,0.4F,0.4F);
        refuse(()->actions.apply(changed,10,18,true,true,true,true),
            "player swap with unchanged world epoch accepted");
        refuse(()->actions.apply(changed,9,18,true,true,true,true),
            "stale world generation accepted");
        must(changed.blindWrites==0 && changed.portalWrites==0,
            "stale identity was mutated");
        must(actions.apply(changed,11,18,true,true,true,true).admitted &&
             changed.duration==0 && changed.prev==0F,
             "new-world source generation rejected");
        System.out.println("R382_WORLD_GENERATION_AND_PLAYER_OWNERSHIP_PASS");

        Fake unconfirmed=new Fake(true,7,0.8F,0.8F);
        unconfirmed.ignorePotionWrite=true;
        AntiDebuffFieldActions broken=new AntiDebuffFieldActions();
        refuse(()->broken.apply(unconfirmed,6,18,true,true,true,true),
            "dropped blindness field write accepted");
        must(unconfirmed.blindWrites==1 && unconfirmed.portalWrites==0,
            "partial blindness write caused nausea mutation");
        unconfirmed.ignorePotionWrite=false;
        must(broken.apply(unconfirmed,6,18,true,true,true,true).admitted &&
             unconfirmed.duration==0 && unconfirmed.portal==0F,
             "verified retry did not complete source actions");
        final boolean[] foreign={false};
        Thread t=new Thread(()->{
            try{broken.apply(unconfirmed,6,18,true,true,true,true);}
            catch(IllegalStateException expected){foreign[0]=true;}
        });
        t.start();t.join(4000);
        must(!t.isAlive() && foreign[0] &&
             unconfirmed.blindWrites==2,
             "wrong thread modified original player");
        broken.retire();
        refuse(()->broken.apply(unconfirmed,7,18,true,true,true,true),
            "retired module was activated");
        System.out.println("R382_FAILED_WRITE_RETRY_AND_OWNER_SHUTDOWN_PASS");

        // Exact Java archive does not restore removed potion duration
        // or portal distortion when disabled/world-unloaded.
        actions.retire();
        must(actions.isClosed() && changed.duration==0 &&
             changed.portal==0F && changed.prev==0F,
             "retirement invented an original-source restoration");
        System.out.println("R382_SOURCE_NO_RESTORE_BEHAVIOR_PASS");
    }
    private AntiDebuffFieldActionsSmoke(){}
}
