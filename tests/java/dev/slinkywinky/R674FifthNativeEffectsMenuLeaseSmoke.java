package dev.slinkywinky;

/** One Java8 menu owner exercises each 3/4/5 native-state combination. */
public final class R674FifthNativeEffectsMenuLeaseSmoke {
    static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R674 "+why);
    }
    public static void main(String[] args)throws Exception {
        must(args.length==0,"host arguments not allowed");
        Object menu=new Object(),game=new Object(),w=new Object(),
            p=new Object(),input=new Object();
        R556ThreeNativeMenuLease lease=new R556ThreeNativeMenuLease(
            menu,game,w,p,input,9);
        must(lease.admitDormantRows(9,9,false,false,false,false),
            "three native mode lost strict OFF rows");
        must(!lease.admitDormantRows(9,9,false,false,true,true),
            "default three-module native effects state became actionable");
        must(!lease.admitOptionalFifthRows(9,9,false,false,
                false,false,true,true),
            "missing fifth consent admitted effects field write");
        must(!lease.admitOptionalFifthRows(9,9,false,true,
                true,true,true,true),
            "fourth Sprint became active without separate consent");
        must(!lease.admitOptionalFifthRows(9,8,true,true,
                true,true,true,true),
            "foreign native effects epoch admitted");
        must(!lease.admitOptionalFifthRows(9,9,true,true,
                true,true,false,true),
            "effects active without native requested ACK");
        must(lease.admitOptionalFifthRows(9,9,false,true,
                false,false,true,true),
            "independently consented effects-only native GUI denied");
        must(lease.admitOptionalFifthRows(9,9,true,true,
                true,true,true,true),
            "both fourth/fifth separately consented effects GUI denied");
        must(lease.admitOptionalFifthRows(9,9,false,true,
                false,false,false,false),
            "fifth native GUI OFF state erroneously refused");
        final boolean[] foreign={false};
        Thread wrong=new Thread(() -> {
            try{lease.admitOptionalFifthRows(9,9,true,true,
                true,true,true,true);}
            catch(IllegalStateException right){foreign[0]=true;}
        });
        wrong.start();wrong.join(2000L);
        must(!wrong.isAlive() && foreign[0],
            "foreign JNI owner was given original GUI authority");
        lease.close();
        must(!lease.admitOptionalFifthRows(9,9,true,true,
                true,true,true,true),
            "retired native effects GUI reused old world");
        System.out.println("R674_FIFTH_NATIVE_EFFECTS_GUI_JAVA8_PASS "+
            "defaultThree=OFF independentFourth=1 fifth=1 "+
            "originalEvent18=UNVERIFIED");
    }
}
