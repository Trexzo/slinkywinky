package dev.slinkywinky;

import java.io.File;
import java.nio.file.Files;

/** R1032 real Java 8 source-profile admission executable negative matrix.
 * Never launches Minecraft or writes to normal game directories. */
public final class R1032PlayerScreenCiAdmissionSmoke {
    private static void must(boolean ok,String message){
        if(!ok)throw new AssertionError("R1032 "+message);
    }
    private static boolean accepted(File game,File tmp,String user,
        int flags,boolean overlap) {
        return R1032PlayerScreenCiAdmission.check(
            game,tmp,user,
            (flags&1)!=0, (flags&2)!=0, (flags&4)!=0,
            (flags&8)!=0, (flags&16)!=0, (flags&32)!=0,
            (flags&64)!=0, (flags&128)!=0, (flags&256)!=0,
            (flags&512)!=0, (flags&1024)!=0, (flags&2048)!=0,
            (flags&4096)!=0, (flags&8192)!=0,
            overlap).admitted;
    }
    public static void main(String[] args) throws Exception{
        must(args.length==0,"unexpected arguments");
        File tmp=Files.createTempDirectory("slinky-r1032-screen-").toFile();
        File exact=new File(tmp,R1032PlayerScreenCiAdmission.NAME);
        try {
            must(exact.mkdir(),"exact game dir creation");
            must(accepted(exact,tmp,R1032PlayerScreenCiAdmission.USER,
                16383,false),"exact CI profile rejected");
            int negative=0;
            for(int flags=0;flags<16384;flags++){
                boolean admitted=accepted(exact,tmp,
                    R1032PlayerScreenCiAdmission.USER,flags,false);
                if(flags==16383)must(admitted,"all flags unexpectedly rejected");
                else {must(!admitted,"partial feature flags admitted "+flags);negative++;}
            }
            must(negative==16383,"all 16383 denied bit combinations");
            must(!accepted(exact,tmp,R1032PlayerScreenCiAdmission.USER,
                16383,true),"overlapping CI profiles admitted");
            must(!accepted(exact,tmp,"real-account",16383,false),
                "ordinary account admitted");
            must(!accepted(tmp,tmp,R1032PlayerScreenCiAdmission.USER,
                16383,false),"TEMP root admitted");
            must(!accepted(new File(tmp,"not-owned"),tmp,
                R1032PlayerScreenCiAdmission.USER,16383,false),
                "unowned gameDir admitted");
            must(!accepted(null,tmp,R1032PlayerScreenCiAdmission.USER,
                16383,false),"null gameDir admitted");
            System.out.println("R1032_JAVA8_PLAYER_SCREEN_CI_ADMISSION_PASS "+
                "positive=1 deniedFlags=16383 overlapRefused=1 "+
                "ordinaryUserRejected=1 exactCanonicalTempOnly=1");
        } finally {
            if(exact.isDirectory())must(exact.delete(),"delete exact gameDir");
            must(tmp.delete(),"delete temp root");
        }
    }
}
