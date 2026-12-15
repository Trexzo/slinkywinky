package dev.slinkywinky;

/**
 * R710: malformed source fields must be rejected before the first
 * blindness or portal write. Uses only synthetic Java 8 field Ports.
 */
public final class R710EffectsPrewriteValidationSmoke {
    static final class Port implements AntiDebuffFieldActions.Port {
        Object world=new Object(),player=new Object(),movement=new Object();
        final Object foreignWorld=new Object();
        boolean present=true,driftDuringRead;
        int worldReads,blind=42,blindWrites,portalWrites;
        float portal=0.25f,prev=0.125f;
        public Object worldIdentity(){
            ++worldReads;
            return driftDuringRead && worldReads>=2?foreignWorld:world;
        }
        public Object playerIdentity(){return player;}
        public boolean blindnessEffectPresent(){return present;}
        public int blindnessDuration(){return blind;}
        public void setBlindnessDuration(int n){
            must(n==0,"blindness setter shape");blind=n;++blindWrites;
        }
        public float timeInPortal(){return portal;}
        public float prevTimeInPortal(){return prev;}
        public void setTimeInPortal(float n){
            must(n==0f,"portal setter shape");portal=n;
        }
        public void setPrevTimeInPortal(float n){
            must(n==0f,"previous portal setter");prev=n;++portalWrites;
        }
    }
    static void must(boolean yes,String reason){
        if(!yes)throw new AssertionError("R710 "+reason);
    }
    static R666OwnedAntiDebuffSourceActions.Input frame(
            boolean blind,boolean portal){
        return new R666OwnedAntiDebuffSourceActions.Input(
            5,1,5,true,true,true,true,true,true,true,true,true,
            blind,portal);
    }
    static void expectQuarantine(Port port,String reason){
        R666OwnedAntiDebuffSourceActions owner=
            new R666OwnedAntiDebuffSourceActions();
        boolean threw=false;
        try{owner.apply(frame(true,true),port,port.movement);}
        catch(IllegalStateException expected){threw=true;}
        must(threw && owner.closed() && owner.writeFailures()==1 &&
            port.blindWrites==0 && port.portalWrites==0,
            reason+" performed partial write or failed to quarantine");
    }
    static void negativeBlindnessDuration(){
        Port port=new Port();port.blind=-12;
        expectQuarantine(port,"negative blindness duration");
        must(port.blind==-12,"altered invalid duration");
    }
    static void invalidCurrentPortal(){
        Port port=new Port();port.portal=Float.NaN;
        expectQuarantine(port,"NaN current portal");
        must(Float.isNaN(port.portal) && port.blind==42,
            "invalid portal changed blindness");
    }
    static void invalidPreviousPortal(){
        Port port=new Port();port.prev=Float.POSITIVE_INFINITY;
        expectQuarantine(port,"infinite previous portal");
        must(Float.isInfinite(port.prev) && port.blind==42,
            "infinite portal changed blindness");
    }
    static void changedOwnerDuringFieldRead(){
        Port port=new Port();port.driftDuringRead=true;
        expectQuarantine(port,"source drift in preflight");
        must(port.blind==42 && port.portal==0.25f,
            "preflight identity drift wrote field");
    }
    static void zeroDurationCanClearPortalOnly(){
        Port port=new Port();port.blind=0;
        R666OwnedAntiDebuffSourceActions owner=
            new R666OwnedAntiDebuffSourceActions();
        R666OwnedAntiDebuffSourceActions.Receipt result=
            owner.apply(frame(true,true),port,port.movement);
        must(result.admitted && !result.blindnessWritten &&
            result.portalWritten && port.blindWrites==0 &&
            port.portalWrites==1,"zero-duration proposed phantom write");
        owner.close();
    }
    static void disabledEffectDoesNotReadInvalidField(){
        Port port=new Port();port.blind=-15;port.portal=0.25f;
        R666OwnedAntiDebuffSourceActions owner=
            new R666OwnedAntiDebuffSourceActions();
        R666OwnedAntiDebuffSourceActions.Receipt result=
            owner.apply(frame(false,true),port,port.movement);
        must(result.admitted && !result.blindnessWritten &&
            result.portalWritten && port.blind==-15 &&
            port.blindWrites==0,
            "disabled blindness setting overwrote inactive field");
        owner.close();
    }
    public static void main(String[] args){
        must(args.length==0,"no host arguments");
        negativeBlindnessDuration();
        invalidCurrentPortal();
        invalidPreviousPortal();
        changedOwnerDuringFieldRead();
        zeroDurationCanClearPortalOnly();
        disabledEffectDoesNotReadInvalidField();
        System.out.println("R710_EFFECTS_ATOMIC_PREFLIGHT_JAVA8_PASS "+
            "poison=4 refused=beforeWrite partialWrites=0 "+
            "originalEvent18=UNVERIFIED");
    }
}
