package dev.slinkywinky;
import java.io.File;

/** No Minecraft, JNI, file writes or Java Attach. */
public final class R546ThreeNativeProfileSmoke {
    private static void must(boolean yes,String why) {
        if(!yes)throw new AssertionError("R546 "+why);
    }
    private static boolean good(boolean triple,boolean agent,
            String r539Consent,String r546Consent,String username,File dir) {
        return R546ThreeNativeProfile.approved(triple,agent,true,true,true,
            r539Consent,r546Consent,username,dir);
    }
    public static void main(String[] args) throws Exception {
        must(args.length==0,"no user input allowed");
        File temp=new File(System.getProperty("java.io.tmpdir")).getCanonicalFile();
        File dir=new File(temp,"slinkywinky-r539-independent-forge-R546Acceptance");
        must(good(true,true,"1","1","R539Offline",dir),"valid profile denied");
        must(!good(false,true,"1","1","R539Offline",dir),"extra mode not gated");
        must(!good(true,false,"1","1","R539Offline",dir),"agent not gated");
        must(!good(true,true,"0","1","R539Offline",dir),"base consent bypassed");
        must(!good(true,true,"1","0","R539Offline",dir),"new consent bypassed");
        must(!good(true,true,"1","true","R539Offline",dir),"inexact consent");
        must(!good(true,true,"1","1","Player",dir),"real user admitted");
        must(!good(true,true,"1","1","R539Offline",new File(dir,"child")),
            "nested directory admitted");
        must(!good(true,true,"1","1","R539Offline",
            new File(temp,"slinkywinky-r546-independent-forge-invalid")),
            "foreign profile admitted");
        must(!R546ThreeNativeProfile.approved(true,true,true,false,true,
            "1","1","R539Offline",dir),"jump missing but accepted");
        must(!R546ThreeNativeProfile.approved(true,true,true,true,false,
            "1","1","R539Offline",dir),"hit missing but accepted");
        System.out.println("R546_THREE_NATIVE_PROFILE_JAVA8_PASS "+
            "positive=1 negatives=10 noGameWrites=1");
    }
}
