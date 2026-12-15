package dev.slinkywinky.instrument;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;

/** R1115: standalone Java8 fake ave/bdb/bew/axu, no Mojang or runtime Attach. */
public final class R1114OriginalVanillaNoHitDelayTrialSmoke {
    private static void check(boolean value,String why) {
        if(!value)throw new AssertionError("R1115 "+why);
    }
    private static final class Fixture {
        final Class<?> gameType,worldType,playerType,screenType;
        final Field worldField,playerField,screenField,singletonField;
        final Object game,world,player;
        final Method setCounter,getCounter;
        Fixture()throws Exception {
            ClassLoader l=R1114OriginalVanillaNoHitDelayTrialSmoke.class.getClassLoader();
            gameType=Class.forName("ave",true,l);
            worldType=Class.forName("bdb",true,l);
            playerType=Class.forName("bew",true,l);
            screenType=Class.forName("axu",true,l);
            game=gameType.newInstance();
            world=worldType.newInstance();
            player=playerType.newInstance();
            singletonField=gameType.getField("INSTANCE");
            worldField=gameType.getField("f");
            playerField=gameType.getField("h");
            screenField=gameType.getField("m");
            singletonField.set(null,game);
            worldField.set(game,world);
            playerField.set(game,player);
            setCounter=gameType.getMethod("fixtureSetCounter",Integer.TYPE);
            getCounter=gameType.getMethod("fixtureReadCounter");
            set(3);
        }
        void set(int value)throws Exception {setCounter.invoke(game,value);}
        int counter()throws Exception{return (Integer)getCounter.invoke(game);}
        OriginalVanillaNoHitDelay189FieldTrial bind()throws Exception {
            return OriginalVanillaNoHitDelay189FieldTrial.bindForIsolatedTrial(
                gameType,gameType.getClassLoader(),true);
        }
    }
    private static OriginalVanillaNoHitDelay189FieldTrial.NativeDecision
    grant(long generation,long nativeGeneration,long seq) {
        return new OriginalVanillaNoHitDelay189FieldTrial.NativeDecision(
            generation,nativeGeneration,seq,true,true,true,true,true,true,true,false);
    }
    private static OriginalVanillaNoHitDelay189FieldTrial.NativeDecision
    grantWith(long seq,boolean isolated,boolean mouse,boolean local,
        boolean requested,boolean active,boolean admitted,
        boolean clear,boolean swing) {
        return new OriginalVanillaNoHitDelay189FieldTrial.NativeDecision(
            1,1,seq,isolated,mouse,local,requested,active,admitted,clear,swing);
    }
    private static void refused(OriginalVanillaNoHitDelay189FieldTrial port,
            OriginalVanillaNoHitDelay189FieldTrial.NativeDecision decision,
            int before)throws Exception {
        boolean denied=false;
        try{port.clearExact(decision,before);}
        catch(IllegalStateException expected){denied=true;}
        check(denied,"ineligible original field transaction was admitted");
    }
    private static void refusedNoWrite(Fixture f,
            OriginalVanillaNoHitDelay189FieldTrial.NativeDecision decision,
            int before)throws Exception {
        OriginalVanillaNoHitDelay189FieldTrial port=f.bind();
        refused(port,decision,before);
        check(f.counter()==3,"denied field transaction modified original field");
        refused(port,grant(1,1,99),3);
        check(f.counter()==3,"revived denied source owner changed original field");
    }
    public static void main(String[] args)throws Exception {
        check(args.length==0,"no executable original game used");
        Fixture happy=new Fixture();
        OriginalVanillaNoHitDelay189FieldTrial port=happy.bind();
        OriginalVanillaNoHitDelay189FieldTrial.Receipt first=
            port.clearExact(grant(1,1,1),3);
        check(first.generation==1 && first.sequence==1 &&
              first.before==3 && first.after==0 &&
              happy.counter()==0 && port.writes()==1,
              "native-authorized exact field action missing");
        happy.set(4);
        OriginalVanillaNoHitDelay189FieldTrial.Receipt second=
            port.clearExact(grant(1,1,2),4);
        check(second.before==4 && second.after==0 &&
              happy.counter()==0 && port.writes()==2,
              "independent new source sequence failed");
        happy.set(3);
        refused(port,grant(1,1,2),3);
        check(happy.counter()==3,"same native event sequence replay caused write");

        refusedNoWrite(new Fixture(),grant(2,1,1),3);
        refusedNoWrite(new Fixture(),grantWith(1,false,true,true,true,true,true,true,false),3);
        refusedNoWrite(new Fixture(),grantWith(1,true,false,true,true,true,true,true,false),3);
        refusedNoWrite(new Fixture(),grantWith(1,true,true,false,true,true,true,true,false),3);
        refusedNoWrite(new Fixture(),grantWith(1,true,true,true,false,true,true,true,false),3);
        refusedNoWrite(new Fixture(),grantWith(1,true,true,true,true,false,true,true,false),3);
        refusedNoWrite(new Fixture(),grantWith(1,true,true,true,true,true,false,true,false),3);
        refusedNoWrite(new Fixture(),grantWith(1,true,true,true,true,true,true,false,false),3);
        refusedNoWrite(new Fixture(),grantWith(1,true,true,true,true,true,true,true,true),3);
        refusedNoWrite(new Fixture(),grant(0,0,1),3);
        refusedNoWrite(new Fixture(),grant(1,1,0),3);
        refusedNoWrite(new Fixture(),grant(1,1,-1),3);
        refusedNoWrite(new Fixture(),grant(1,1,1),2);

        final Fixture modal=new Fixture();
        final OriginalVanillaNoHitDelay189FieldTrial modalPort=modal.bind();
        modal.screenField.set(modal.game,modal.screenType.newInstance());
        refused(modalPort,grant(1,1,1),3);
        check(modal.counter()==3,"GUI opened yet cooldown was cleared");

        final Fixture worldChanged=new Fixture();
        final OriginalVanillaNoHitDelay189FieldTrial changedPort=worldChanged.bind();
        worldChanged.worldField.set(worldChanged.game,worldChanged.worldType.newInstance());
        refused(changedPort,grant(1,1,1),3);
        check(worldChanged.counter()==3,"old world mutated");

        final Fixture playerChanged=new Fixture();
        final OriginalVanillaNoHitDelay189FieldTrial playerPort=playerChanged.bind();
        playerChanged.playerField.set(playerChanged.game,playerChanged.playerType.newInstance());
        refused(playerPort,grant(1,1,1),3);
        check(playerChanged.counter()==3,"old player mutated");

        final Fixture singletonChanged=new Fixture();
        final OriginalVanillaNoHitDelay189FieldTrial singletonPort=singletonChanged.bind();
        singletonChanged.singletonField.set(null,singletonChanged.gameType.newInstance());
        refused(singletonPort,grant(1,1,1),3);
        check(singletonChanged.counter()==3,"stale singleton mutated");

        final Fixture thread=new Fixture();
        final OriginalVanillaNoHitDelay189FieldTrial threadPort=thread.bind();
        final AtomicBoolean foreignRefused=new AtomicBoolean();
        Thread outsider=new Thread(new Runnable() {
            @Override public void run() {
                try{threadPort.clearExact(grant(1,1,1),3);}
                catch(IllegalStateException expected){foreignRefused.set(true);}
                catch(Exception failure){throw new AssertionError(failure);}
            }
        });
        outsider.start();outsider.join(5000L);
        check(!outsider.isAlive() && foreignRefused.get() &&
              thread.counter()==3,"foreign thread mutated original counter");
        check(threadPort.clearExact(grant(1,1,1),3).after==0,
              "foreign attempted action consumed source lease");

        final Fixture limited=new Fixture();
        final OriginalVanillaNoHitDelay189FieldTrial limitedPort=limited.bind();
        for(int i=1;i<=8;i++) {
            limited.set(i);
            check(limitedPort.clearExact(grant(1,1,i),i).after==0,
                  "bounded native action trial was rejected");
        }
        limited.set(9);
        refused(limitedPort,grant(1,1,9),9);
        check(limited.counter()==9 && limitedPort.writes()==8,
              "unbounded native source write was admitted");
        limitedPort.retire();
        refused(limitedPort,grant(1,1,10),9);

        final Fixture missingConsent=new Fixture();
        boolean admissionDenied=false;
        try{OriginalVanillaNoHitDelay189FieldTrial.bindForIsolatedTrial(
            missingConsent.gameType,
            missingConsent.gameType.getClassLoader(),false);}
        catch(IllegalArgumentException expected){admissionDenied=true;}
        check(admissionDenied,"binding without isolated-trial approval");
        System.out.println("R1115_ORIGINAL_VANILLA_NO_HIT_DELAY_FIELD_TRIAL_JAVA8_PASS "+
            "fakeObfuscatedSource=1 nativeAuthority=SIMULATED "+
            "owner/world/player/gui/epoch/replay=ENFORCED boundedWrites=8 "+
            "liveOriginalMinecraft=UNVERIFIED moduleEnabled=0");
    }
}
