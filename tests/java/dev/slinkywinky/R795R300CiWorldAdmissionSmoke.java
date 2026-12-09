package dev.slinkywinky;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/** R795: fail-closed Java8 tests of exact CI-only R300 ownership. */
public final class R795R300CiWorldAdmissionSmoke {
    static int refused;
    static void yes(boolean value,String reason) {
        if(!value)throw new AssertionError("R795 "+reason);
    }
    static void denied(R790R300CiWorldAdmission.Result result,String reason){
        yes(!result.admitted,"unauthorized "+reason);
        yes(result.reason!=null&&!result.reason.isEmpty(),"no denial code");
        ++refused;
    }
    static R790R300CiWorldAdmission.Result check(File d,File temp,
            String user,boolean ci,boolean consent,boolean chosen,
            boolean sprint,boolean r300,boolean r301,boolean r303,
            boolean gui,boolean overlapping){
        return R790R300CiWorldAdmission.check(d,temp,user,ci,consent,chosen,
            sprint,r300,r301,r303,gui,overlapping);
    }
    public static void main(String[] args)throws Exception{
        yes(args.length==0,"host args");
        Path root=Files.createTempDirectory("slinky-r795-");
        Path correct=Files.createDirectory(root.resolve(
            R790R300CiWorldAdmission.NAME));
        File home=correct.toFile(),tmp=root.toFile();
        try{
            R790R300CiWorldAdmission.Result pass=check(home,tmp,
                "R303Offline",true,true,true,true,true,true,true,true,false);
            yes(pass.admitted,"exact real-world CI game profile rejected");
            denied(check(home,tmp,"OtherPlayer",true,true,true,true,true,
                true,true,true,false),"foreign Minecraft account");
            denied(check(home,tmp,"R303Offline",false,true,true,true,true,
                true,true,true,false),"ordinary user");
            denied(check(home,tmp,"R303Offline",true,false,true,true,true,
                true,true,true,false),"consent");
            denied(check(home,tmp,"R303Offline",true,true,false,true,true,
                true,true,true,false),"profile");
            denied(check(home,tmp,"R303Offline",true,true,true,false,true,
                true,true,true,false),"sprint");
            denied(check(home,tmp,"R303Offline",true,true,true,true,false,
                true,true,true,false),"R300");
            denied(check(home,tmp,"R303Offline",true,true,true,true,true,
                false,true,true,false),"JNI");
            denied(check(home,tmp,"R303Offline",true,true,true,true,true,
                true,false,true,false),"local-world profile");
            denied(check(home,tmp,"R303Offline",true,true,true,true,true,
                true,true,false,false),"GUI");
            denied(check(home,tmp,"R303Offline",true,true,true,true,true,
                true,true,true,true),"overlapping module");
            Path lookalike=Files.createDirectory(root.resolve(
                R790R300CiWorldAdmission.NAME+"-copy"));
            denied(check(lookalike.toFile(),tmp,"R303Offline",true,true,
                true,true,true,true,true,true,false),"lookalike game dir");
            Path nested=Files.createDirectories(correct.resolve("nested"));
            denied(check(nested.toFile(),tmp,"R303Offline",true,true,true,
                true,true,true,true,true,false),"nested game dir");
            Path sibling=Files.createTempDirectory("slinky-r795-sibling-");
            try {
                Path outside=Files.createDirectory(sibling.resolve(
                    R790R300CiWorldAdmission.NAME));
                denied(check(outside.toFile(),tmp,"R303Offline",true,true,
                    true,true,true,true,true,true,false),"foreign TEMP root");
                Files.delete(outside);
            }finally{Files.delete(sibling);}
            denied(check(null,tmp,"R303Offline",true,true,true,true,true,
                true,true,true,false),"null dir");
            denied(check(home,null,"R303Offline",true,true,true,true,true,
                true,true,true,false),"null TEMP");
            Files.delete(nested);
            Files.delete(lookalike);
            yes(refused==15,"missing negative exact-gate cases: "+refused);
            System.out.println("R795_EXACT_NATIVE_CHEST_CI_WORLD_GATE_PASS "+
                "positive=1 negatives="+refused+" userProfilesUnaffected=1");
        }finally{
            Files.delete(correct);
            Files.delete(root);
        }
    }
}
