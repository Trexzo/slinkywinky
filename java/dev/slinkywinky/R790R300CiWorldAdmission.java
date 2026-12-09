package dev.slinkywinky;

import java.io.File;
import java.io.IOException;

/**
 * R790: exact, separately consented R766 native Chest CI profile admission.
 *
 * The existing R300 profile gate remains unchanged for every other client.
 * This pure Java8 helper is not a native module, Minecraft world writer, or
 * general bypass of the original R300 TEMP/dummy game owner.
 */
public final class R790R300CiWorldAdmission {
    public static final String NAME="slinkywinky-r303-independent-forge-R766CI";
    public static final String USER="R303Offline";

    public static final class Result {
        public final boolean admitted;
        public final String reason;
        private Result(boolean ok,String why){admitted=ok;reason=why;}
    }
    private static Result denied(String why){return new Result(false,why);}

    public static Result check(File gameDir,File jvmTemp,String username,
            boolean githubActions,boolean separateConsent,boolean ciProperty,
            boolean sprintObservation,boolean r300Source,
            boolean r301Native,boolean r303World,boolean r751Gui,
            boolean incompatibleProfile) {
        if(!githubActions || !separateConsent || !ciProperty)
            return denied("EXCLUSIVE_CI_CONSENT_MISSING");
        if(!r300Source || !r301Native || !r303World || !r751Gui)
            return denied("REQUIRED_NATIVE_CHEST_SOURCE_MISSING");
        if(!sprintObservation || incompatibleProfile)
            return denied("SOURCE_PROFILE_OVERLAP_OR_SPRINT_MISSING");
        if(!USER.equals(username))
            return denied("DUMMY_GAME_IDENTITY_MISMATCH");
        if(gameDir==null || jvmTemp==null)
            return denied("EXACT_GAME_PATH_MISSING");
        try {
            File tmp=jvmTemp.getCanonicalFile();
            File game=gameDir.getCanonicalFile();
            File exact=new File(tmp,NAME).getCanonicalFile();
            if(!game.equals(exact) || !tmp.equals(game.getParentFile()) ||
               !NAME.equals(game.getName()) ||
               !game.isDirectory())
                return denied("NOT_FRESH_R766_CI_TEMP_CHILD");
        } catch(IOException ex) {
            return denied("UNVERIFIABLE_CANONICAL_GAME_PATH");
        }
        return new Result(true,"EXACT_R766_NATIVE_CHEST_CI_PROFILE");
    }
    private R790R300CiWorldAdmission(){}
}
