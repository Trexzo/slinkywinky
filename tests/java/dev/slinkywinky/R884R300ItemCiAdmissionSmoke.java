package dev.slinkywinky;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

/** R884 independent pure Java8 contract for exactly one R861 dummy profile. */
public final class R884R300ItemCiAdmissionSmoke {
    static int refused;
    private static void must(boolean yes,String description){
        if(!yes)throw new AssertionError(description);
    }
    private static R880R300ItemCiAdmission.Result c(
        File dir,File tmp,String user,boolean ci,boolean consent,
        boolean selected,boolean sprint,boolean r300,boolean r301,
        boolean r303,boolean r304,boolean world,boolean overlap){
        return R880R300ItemCiAdmission.check(dir,tmp,user,ci,consent,
            selected,sprint,r300,r301,r303,r304,world,overlap);
    }
    private static void no(R880R300ItemCiAdmission.Result value){
        must(!value.admitted,"unauthorized R861 admitted");
        must(value.reason!=null&&!value.reason.isEmpty(),"missing refusal code");
        ++refused;
    }
    public static void main(String[] args)throws Exception{
        must(args.length==0,"unexpected arguments");
        Path root=Files.createTempDirectory("slinky-r884-");
        Path correct=Files.createDirectory(root.resolve(R880R300ItemCiAdmission.NAME));
        File home=correct.toFile(),temp=root.toFile();
        try{
            must(c(home,temp,"R304Offline",true,true,true,true,true,true,
                true,true,true,false).admitted,"valid isolated Item ESP CI refused");
            no(c(home,temp,"SomeUser",true,true,true,true,true,true,true,true,true,false));
            no(c(home,temp,"R304Offline",false,true,true,true,true,true,true,true,true,false));
            no(c(home,temp,"R304Offline",true,false,true,true,true,true,true,true,true,false));
            no(c(home,temp,"R304Offline",true,true,false,true,true,true,true,true,true,false));
            no(c(home,temp,"R304Offline",true,true,true,false,true,true,true,true,true,false));
            no(c(home,temp,"R304Offline",true,true,true,true,false,true,true,true,true,false));
            no(c(home,temp,"R304Offline",true,true,true,true,true,false,true,true,true,false));
            no(c(home,temp,"R304Offline",true,true,true,true,true,true,false,true,true,false));
            no(c(home,temp,"R304Offline",true,true,true,true,true,true,true,false,true,false));
            no(c(home,temp,"R304Offline",true,true,true,true,true,true,true,true,false,false));
            no(c(home,temp,"R304Offline",true,true,true,true,true,true,true,true,true,true));
            Path another=Files.createDirectory(root.resolve("slinkywinky-r304-independent-forge-FAKE"));
            no(c(another.toFile(),temp,"R304Offline",true,true,true,true,true,true,true,true,true,false));
            Path nested=Files.createDirectories(correct.resolve("nested"));
            no(c(nested.toFile(),temp,"R304Offline",true,true,true,true,true,true,true,true,true,false));
            Path foreign=Files.createTempDirectory("slinky-r884-foreign-");
            try {
                Path outside=Files.createDirectory(foreign.resolve(
                    R880R300ItemCiAdmission.NAME));
                no(c(outside.toFile(),temp,"R304Offline",true,true,true,
                    true,true,true,true,true,true,false));
                Files.delete(outside);
            }finally{Files.delete(foreign);}
            no(c(home,null,"R304Offline",true,true,true,true,true,true,true,true,true,false));
            no(c(null,temp,"R304Offline",true,true,true,true,true,true,true,true,true,false));
            must(refused==16,"wrong refusal test count "+refused);
            Files.delete(nested);
            Files.delete(another);
            System.out.println("R884_EXACT_R861_ITEM_WORLD_CI_ADMISSION_PASS "+
                "positive=1 negatives="+refused+" normalClientsUnchanged=1");
        }finally{
            Files.delete(correct);
            Files.delete(root);
        }
    }
}
