package dev.slinkywinky;

import java.io.File;
import java.nio.file.Files;
import java.util.concurrent.atomic.AtomicInteger;

/** R1022: real Java8 exact TEMP Player ESP admission test, no game process. */
public final class R1022PlayerCiAdmissionSmoke {
    private static void must(boolean value,String why){
        if(!value)throw new AssertionError("R1022 "+why);
    }
    private static boolean accepted(File game,File tmp,String user,
        boolean gh,boolean consent,boolean selected,boolean sprint,
        boolean sampler,boolean nativeJni,boolean chest,boolean entity,
        boolean world,boolean conflict){
        return R1022PlayerCiAdmission.check(game,tmp,user,gh,consent,
            selected,sprint,sampler,nativeJni,chest,entity,world,conflict).admitted;
    }
    public static void main(String[] args) throws Exception {
        must(args.length==0,"host args");
        File temp=Files.createTempDirectory("slinky-r1022-admission-").toFile();
        File game=new File(temp,R1022PlayerCiAdmission.NAME);
        try {
            must(game.mkdir(),"exact gameDir create");
            must(accepted(game,temp,R1022PlayerCiAdmission.USER,
                true,true,true,true,true,true,true,true,true,false),
                "exact CI world rejected");
            AtomicInteger denied=new AtomicInteger();
            for(int flags=0;flags<512;flags++) {
                boolean result=accepted(game,temp,R1022PlayerCiAdmission.USER,
                    (flags&1)!=0,(flags&2)!=0,(flags&4)!=0,
                    (flags&8)!=0,(flags&16)!=0,(flags&32)!=0,
                    (flags&64)!=0,(flags&128)!=0,(flags&256)!=0,false);
                if(result)must(flags==511,"unauthorized profile admitted "+flags);
                else denied.incrementAndGet();
            }
            must(denied.get()==511,"all 511 unauthorized flag combinations");
            must(!accepted(game,temp,R1022PlayerCiAdmission.USER,
                true,true,true,true,true,true,true,true,true,true),
                "overlap admitted");
            must(!accepted(game,temp,"ordinary-player",
                true,true,true,true,true,true,true,true,true,false),
                "normal user admitted");
            must(!accepted(temp,temp,R1022PlayerCiAdmission.USER,
                true,true,true,true,true,true,true,true,true,false),
                "TEMP root admitted");
            must(!accepted(new File(temp,"other"),temp,R1022PlayerCiAdmission.USER,
                true,true,true,true,true,true,true,true,true,false),
                "wrong gameDir admitted");
            System.out.println("R1022_JAVA8_PLAYER_CI_ADMISSION_PASS "+
                "positive=1 deniedFlags=511 overlapsRejected=1 "+
                "ordinaryUserRejected=1 exactCanonicalTempOnly=1");
        } finally {
            if(game.isDirectory())must(game.delete(),"remove test gameDir");
            must(temp.delete(),"remove test temp directory");
        }
    }
}
