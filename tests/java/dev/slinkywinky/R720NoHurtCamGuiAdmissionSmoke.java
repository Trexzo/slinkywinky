package dev.slinkywinky;

/** R720 executable Java8 GUI admission and eight-pair renderer lifetime. */
public final class R720NoHurtCamGuiAdmissionSmoke {
    static void must(boolean yes,String why){
        if(!yes)throw new AssertionError("R720 "+why);
    }
    static void happyEightFrames(){
        Object screen=new Object(),w=new Object(),p=new Object(),input=new Object();
        R717NoHurtCamGuiAdmission a=new R717NoHurtCamGuiAdmission();
        must(!a.arm(screen,new Object(),w,p,input,9,true,true,true),
            "foreign GUI screen admitted");
        must(!a.arm(screen,screen,w,p,input,9,true,true,false),
            "programmatic/no-button start admitted");
        must(a.arm(screen,screen,w,p,input,9,true,true,true),
            "genuine GUI click denied");
        must(!a.arm(screen,screen,w,p,input,9,true,true,true),
            "second GUI click rearmed existing source");
        for(int i=1;i<=R717NoHurtCamGuiAdmission.FRAME_LIMIT;i++){
            must(a.start(w,p,input,9,true,true,true) &&
                a.starts()==i && a.ends()==i-1,
                "original Forge START rejected "+i);
            must(a.end(w,p,input,9,true,true,true,true) &&
                a.starts()==i && a.ends()==i,
                "Forge END rejected "+i);
        }
        must(a.completed() && a.closed() && !a.armed() &&
            !a.start(w,p,input,9,true,true,true),
            "finished GUI trial erroneously reenabled");
    }
    static void denyTransition(String scenario){
        Object screen=new Object(),w=new Object(),p=new Object(),input=new Object();
        R717NoHurtCamGuiAdmission a=new R717NoHurtCamGuiAdmission();
        must(a.arm(screen,screen,w,p,input,4,true,true,true),"arm");
        must(a.start(w,p,input,4,true,true,true),"start");
        boolean accepted;
        if("world".equals(scenario))
            accepted=a.end(new Object(),p,input,4,true,true,true,true);
        else if("player".equals(scenario))
            accepted=a.end(w,new Object(),input,4,true,true,true,true);
        else if("input".equals(scenario))
            accepted=a.end(w,p,new Object(),4,true,true,true,true);
        else if("epoch".equals(scenario))
            accepted=a.end(w,p,input,5,true,true,true,true);
        else if("gui".equals(scenario))
            accepted=a.end(w,p,input,4,true,true,false,true);
        else if("remote".equals(scenario))
            accepted=a.end(w,p,input,4,true,false,true,true);
        else if("sentinel".equals(scenario))
            accepted=a.end(w,p,input,4,true,true,true,false);
        else throw new AssertionError(scenario);
        must(!accepted && a.closed() && !a.completed(),
            scenario+" promoted failed field to receipt");
    }
    static void missingEndRefused(){
        Object screen=new Object(),w=new Object(),p=new Object(),input=new Object();
        R717NoHurtCamGuiAdmission a=new R717NoHurtCamGuiAdmission();
        must(a.arm(screen,screen,w,p,input,1,true,true,true),"arm");
        must(a.start(w,p,input,1,true,true,true),"start");
        must(!a.start(w,p,input,1,true,true,true) &&
            a.closed() && a.starts()==1 && a.ends()==0,
            "missing END was silently accepted");
    }
    static void wrongThreadDenied()throws Exception{
        Object screen=new Object(),w=new Object(),p=new Object(),input=new Object();
        R717NoHurtCamGuiAdmission a=new R717NoHurtCamGuiAdmission();
        final boolean[] denied={false};
        Thread other=new Thread(() -> {
            try{a.arm(screen,screen,w,p,input,1,true,true,true);}
            catch(IllegalStateException expected){denied[0]=true;}
        });
        other.start();other.join(2000L);
        must(!other.isAlive() && denied[0] && !a.armed(),
            "foreign client thread gained GUI authority");
    }
    public static void main(String[] args)throws Exception{
        must(args.length==0,"host args");
        happyEightFrames();
        for(String kind:new String[]{"world","player","input","epoch",
                "gui","remote","sentinel"})denyTransition(kind);
        missingEndRefused();
        wrongThreadDenied();
        System.out.println("R720_JAVA8_REAL_GUI_NO_HURT_CAM_ADMISSION_PASS "+
            "frames=8 deniedTransitions=7 originalRenderer=UNVERIFIED "+
            "persistentNativeModule=OFF");
    }
}
