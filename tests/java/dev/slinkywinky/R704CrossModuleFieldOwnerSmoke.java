package dev.slinkywinky;

/**
 * R704 finite No Hurt Cam + Anti Debuff field-owner isolation.
 * Both game Ports are disposable; original renderer is NOT executed.
 */
public final class R704CrossModuleFieldOwnerSmoke {
    static final class Hurt implements NoHurtCamFieldActions.Port {
        final Object w,p;
        int max=7,writes;
        Hurt(Object world,Object player){w=world;p=player;}
        public Object worldIdentity(){return w;}
        public Object playerIdentity(){return p;}
        public int readMaxHurtTime(){return max;}
        public void writeMaxHurtTime(int value){
            must(value>=0,"negative hurtTime");max=value;++writes;
        }
    }
    static final class Effects implements AntiDebuffFieldActions.Port {
        final Object w,p,movement=new Object();
        int blind=40,blindWrites;
        float portal=0.5f,prev=0.25f;
        boolean failPrev;
        Effects(Object world,Object player){w=world;p=player;}
        public Object worldIdentity(){return w;}
        public Object playerIdentity(){return p;}
        public boolean blindnessEffectPresent(){return blind>0;}
        public int blindnessDuration(){return blind;}
        public void setBlindnessDuration(int value){
            must(value==0,"blindness");blind=value;++blindWrites;
        }
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float value){
            must(value==0f,"portal");portal=value;
        }
        public void setPrevTimeInPortal(float value){
            must(value==0f,"prevPortal");
            if(failPrev)throw new IllegalStateException("R704 failed field Port");
            prev=value;
        }
    }
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R704 "+why);
    }
    static R666OwnedAntiDebuffSourceActions.Input frame(long tick,boolean active){
        return new R666OwnedAntiDebuffSourceActions.Input(
            19,tick,19,active,active,true,true,true,
            active,active,true,true,true,true);
    }
    static void crossModuleLifetime(){
        Object world=new Object(),player=new Object();
        Hurt hurtPort=new Hurt(world,player);
        Effects effectPort=new Effects(world,player);
        NoHurtCamFieldActions hurt=new NoHurtCamFieldActions();
        R666OwnedAntiDebuffSourceActions effects=
            new R666OwnedAntiDebuffSourceActions();
        must(hurt.preRender(hurtPort,19,true,true,true).wroteSentinel &&
            hurtPort.max==NoHurtCamFieldActions.SENTINEL,
            "renderer sentinel not selected");
        must(effects.apply(frame(1,true),effectPort,effectPort.movement).admitted &&
            effectPort.blind==0 && effectPort.portal==0f &&
            hurtPort.max==NoHurtCamFieldActions.SENTINEL,
            "effects overwrote unrelated render field");
        effects.release();
        must(hurt.release(hurtPort,19,true).restoredOriginal &&
            hurtPort.max==7,"No Hurt Cam old field not restored");
        effectPort.blind=50;effectPort.portal=0.25f;
        must(!effects.apply(frame(1,true),effectPort,effectPort.movement).admitted,
            "re-enabled effects replayed old tick");
        must(!effects.apply(frame(2,false),effectPort,effectPort.movement).admitted &&
            effectPort.blind==50 && hurtPort.max==7,
            "disabled effects field mutated another module");
        must(hurt.preRender(hurtPort,19,true,true,true).wroteSentinel,
            "second render frame not admitted");
        must(effects.apply(frame(2,true),effectPort,effectPort.movement).admitted &&
            effectPort.blind==0 && hurtPort.max==NoHurtCamFieldActions.SENTINEL,
            "fresh native action damaged independent render field");
        must(hurt.release(hurtPort,19,true).restoredOriginal && hurtPort.max==7,
            "second No Hurt Cam cleanup failed");
        hurt.close(hurtPort,19,true);effects.close();
        must(hurt.isClosed() && effects.closed(),"owners still active");
    }
    static void failedEffectsMustNotStrandRenderer(){
        Object world=new Object(),player=new Object();
        Hurt hurtPort=new Hurt(world,player);
        Effects effectPort=new Effects(world,player);effectPort.failPrev=true;
        NoHurtCamFieldActions hurt=new NoHurtCamFieldActions();
        R666OwnedAntiDebuffSourceActions effects=
            new R666OwnedAntiDebuffSourceActions();
        must(hurt.preRender(hurtPort,19,true,true,true).wroteSentinel,
            "second scenario render not admitted");
        boolean fault=false;
        try{effects.apply(frame(1,true),effectPort,effectPort.movement);}
        catch(IllegalStateException expected){fault=true;}
        must(fault && effects.closed() &&
            hurtPort.max==NoHurtCamFieldActions.SENTINEL &&
            effectPort.blind==0,"field failure claimed renderer success");
        must(hurt.release(hurtPort,19,true).restoredOriginal &&
            hurtPort.max==7 && !hurt.hasPendingRestore(),
            "effects failure stranded MAX sentinel");
        hurt.close(hurtPort,19,true);
    }
    public static void main(String[] args){
        must(args.length==0,"external host args");
        crossModuleLifetime();
        failedEffectsMustNotStrandRenderer();
        System.out.println("R704_CROSS_MODULE_FIELD_OWNER_JAVA8_PASS "+
            "modules=NoHurtCam+AntiDebuff originalRenderer=NOT_EXECUTED "+
            "originalEvent18=UNVERIFIED");
    }
}
