package dev.slinkywinky;

import java.io.File;
import java.io.IOException;

/**
 * R1032: exclusive CI-only real Forge R299->event7 R307 Player ESP
 * screen acceptance. This checks an EXACT canonical disposable JVM
 * temp-child, not a path prefix or any normal Minecraft instance.
 */
public final class R1032PlayerScreenCiAdmission {
    public static final String NAME="slinkywinky-r307-independent-forge-R1027CI";
    public static final String USER="R307Offline";

    public static final class Result {
        public final boolean admitted;
        public final String reason;
        private Result(boolean admitted,String reason){
            this.admitted=admitted;this.reason=reason;
        }
    }
    private static Result denied(String why){return new Result(false,why);}

    public static Result check(File gameDir,File jvmTemp,String username,
            boolean github,boolean separateConsent,boolean selected,
            boolean sprint,boolean worldSampler,boolean nativeJni,
            boolean chestRenderer,boolean entityRenderer,
            boolean sourcePhases,boolean localSourceWorld,
            boolean playerScreen,boolean playerScreenWorld,
            boolean sourceProjection,boolean projectionWorld,
            boolean overlappingProfile) {
        if(!github||!separateConsent||!selected)
            return denied("EXCLUSIVE_R1027_PLAYER_SCREEN_CI_CONSENT_MISSING");
        if(!sprint||!worldSampler||!nativeJni||!chestRenderer||
           !entityRenderer||!sourcePhases||!localSourceWorld||
           !playerScreen||!playerScreenWorld||!sourceProjection||
           !projectionWorld)
            return denied("REQUIRED_FIRST_PARTY_R299_EVENT7_SCREEN_SOURCE_MISSING");
        if(overlappingProfile)
            return denied("CONFLICTING_REAL_GAME_MODULE_PROFILE");
        if(!USER.equals(username))
            return denied("R1027_DUMMY_SESSION_MISMATCH");
        if(gameDir==null||jvmTemp==null)
            return denied("R1027_MISSING_TEMP_GAME_PATH");
        try {
            File tmp=jvmTemp.getCanonicalFile();
            File game=gameDir.getCanonicalFile();
            File expected=new File(tmp,NAME).getCanonicalFile();
            if(!game.equals(expected)||!tmp.equals(game.getParentFile())||
               !NAME.equals(game.getName())||!game.isDirectory())
                return denied("R1027_NOT_EXACT_CANONICAL_TEMP_CHILD");
        } catch(IOException failure) {
            return denied("R1027_UNVERIFIABLE_CANONICAL_PATH");
        }
        return new Result(true,"EXACT_R1027_NATIVE_PLAYER_EVENT7_SCREEN");
    }
    private R1032PlayerScreenCiAdmission(){}
}
