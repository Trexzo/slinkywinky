package dev.slinkywinky;

/**
 * Java8 pure source-lease acceptance: three standard controls unchanged,
 * Sprint fourth optional ONLY with extra consent, Anti Debuff hard OFF.
 */
public final class R646OptionalFourthNativeMenuSmoke {
    static void require(boolean good,String why) {
        if(!good)throw new AssertionError("R646 "+why);
    }
    public static void main(String[] args)throws Exception {
        require(args.length==0,"host inputs");
        Object menu=new Object(),game=new Object(),world=new Object(),
            player=new Object(),input=new Object();
        R556ThreeNativeMenuLease lease=new R556ThreeNativeMenuLease(
            menu,game,world,player,input,17);
        require(!lease.admitDormantRows(17,17,true,true,false,false),
            "old three-native row admitted fourth action");
        require(!lease.admitOptionalSprintRow(17,17,false,
                true,true,false,false),
            "missing separate fourth-module consent admitted");
        require(!lease.admitOptionalSprintRow(16,17,true,
                true,true,false,false),
            "stale Sprint JNI owner admitted");
        require(!lease.admitOptionalSprintRow(17,16,true,
                true,true,false,false),
            "stale Anti Debuff JNI owner admitted");
        require(!lease.admitOptionalSprintRow(17,17,true,
                false,true,false,false),
            "active but unrequested Sprint admitted");
        require(!lease.admitOptionalSprintRow(17,17,true,
                true,true,true,false),
            "fourth control implicitly enabled Anti Debuff");
        require(lease.admitOptionalSprintRow(17,17,true,
                true,true,false,false),
            "real extra-consented native Sprint active readback denied");
        require(lease.admitOptionalSprintRow(17,17,true,
                false,false,false,false),
            "native fourth Sprint OFF source not accepted");
        require(lease.admitDormantRows(17,17,false,false,false,false),
            "three-module OFF-only state regressed");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try {lease.admitOptionalSprintRow(
                17,17,true,true,true,false,false);}
            catch(IllegalStateException right){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        require(!wrong.isAlive() && foreign[0],
            "foreign fourth-module GUI source gained authority");
        lease.close();
        require(!lease.admitOptionalSprintRow(17,17,true,
                true,true,false,false),
            "closed original fourth GUI owner accepted new clicks");
        System.out.println("R646_NATIVE_FOURTH_GUI_EXTRA_CONSENT_JAVA8_PASS "+
            "defaultThree=unchanged Sprint=conditional AntiDebuff=OFF "+
            "foreignOwnerDenied=1 originalGameplayParity=0");
    }
}
