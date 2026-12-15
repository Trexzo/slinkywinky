package dev.slinkywinky.instrument;

/** R523 pure Java8 denial-schema negative controls. No JNI or game runtime. */
public final class R523OriginalSprintSourceJoinSmoke {
    private static void check(boolean yes,String why) {
        if(!yes)throw new AssertionError("R523 "+why);
    }
    private static long[] good() {
        return new long[]{1,17,3,2,7,25,1,
            Float.floatToRawIntBits(0.25f)&0xffffffffL,
            Float.floatToRawIntBits(-1.0f)&0xffffffffL,
            1,0,1,0,0,0,0,0,1};
    }
    public static void main(String[] args) {
        check(args.length==0,"unexpected arguments");
        final long[] expected={2,7,good()[7],good()[8],1,0};
        check(OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            expected,good(),3,2,7),"same owner denied receipt rejected");
        final String[] cases={
            "status","request","candidate","tick","world","catalog",
            "enable","forward","strafe","key","item","source",
            "physical","permission","dispatch","ack","active","denied"
        };
        for(int i=0;i<18;i++) {
            final long[] tampered=good();
            tampered[i]=i==1?0:(tampered[i]==0?1:0);
            check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
                expected,tampered,3,2,7),"forged "+cases[i]+" admitted");
        }
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            null,good(),3,2,7),"missing source accepted");
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            new long[]{2,7,1},good(),3,2,7),"truncated source accepted");
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            expected,new long[11],3,2,7),"legacy R517 receipt accepted");
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            expected,good(),2,2,7),"wrong requested candidate");
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            expected,good(),3,3,7),"wrong original owner tick");
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            expected,good(),3,2,8),"wrong generation");
        final long[] stale=expected.clone();
        stale[0]=1;
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            stale,good(),3,2,7),"stale input tick");
        final long[] unknown=expected.clone();
        unknown[4]=2;
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            unknown,good(),3,2,7),"invalid input boolean");
        final long[] badBits=expected.clone();
        badBits[2]=-1;
        check(!OriginalVanillaGuiWglFrameEvidence.r523SourceDenialValid(
            badBits,good(),3,2,7),"illegal float bits");
        System.out.println("R523_SOURCE_MATCHED_ORIGINAL_GUI_DENIAL_PASS "+
            "negativeCases=27 originalClient=0 physicalInputOwned=0 "+
            "nativeActions=0 noRealMinecraft=1");
    }
}
