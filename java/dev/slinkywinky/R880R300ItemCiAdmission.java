package dev.slinkywinky;

import java.io.File;
import java.io.IOException;

/**
 * R880: the R861 Item ESP game test gets its own exact canonical
 * temporary profile rather than bypassing the older R300 isolation.
 *
 * Pure Java 8. This does not grant writes to Item ESP or modify the
 * default/historical R300 profile.
 */
public final class R880R300ItemCiAdmission {
    public static final String NAME="slinkywinky-r304-independent-forge-R861CI";
    public static final String USER="R304Offline";
    public static final class Result {
        public final boolean admitted;
        public final String reason;
        private Result(boolean ok,String message){admitted=ok;reason=message;}
    }
    private static Result denied(String why){return new Result(false,why);}

    public static Result check(File gameDir,File jvmTemp,String username,
            boolean githubActions,boolean separatelyConsented,
            boolean r861Selected,boolean sprintObservation,
            boolean r300Sampler,boolean r301Native,boolean r303Render,
            boolean r304Render,boolean r304World,boolean overlappingProfile) {
        if(!githubActions || !separatelyConsented || !r861Selected)
            return denied("EXCLUSIVE_R861_ITEM_CI_CONSENT_MISSING");
        if(!sprintObservation || !r300Sampler || !r301Native ||
           !r303Render || !r304Render || !r304World)
            return denied("REQUIRED_FIRST_PARTY_ITEM_SOURCE_MISSING");
        if(overlappingProfile)
            return denied("CONFLICTING_REAL_GAME_MODULE_PROFILE");
        if(!USER.equals(username))
            return denied("R861_DUMMY_SESSION_MISMATCH");
        if(gameDir==null || jvmTemp==null)
            return denied("R861_MISSING_TEMP_GAME_PATH");
        try {
            File tmp=jvmTemp.getCanonicalFile();
            File game=gameDir.getCanonicalFile();
            File exact=new File(tmp,NAME).getCanonicalFile();
            if(!game.equals(exact) || !tmp.equals(game.getParentFile()) ||
               !NAME.equals(game.getName()) || !game.isDirectory())
                return denied("R861_NOT_EXACT_CANONICAL_TEMP_CHILD");
        } catch(IOException ex) {
            return denied("R861_UNVERIFIABLE_CANONICAL_PATH");
        }
        return new Result(true,"EXACT_NATIVE_ITEM_ESP_CI_WORLD");
    }
    private R880R300ItemCiAdmission(){}
}
