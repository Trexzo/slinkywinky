package dev.slinkywinky;

import java.io.File;
import java.io.IOException;

/**
 * R1022: exact canonical CI-only real Forge Player ESP admission.
 * A local WorldClient dummy entity is the ONLY authorized test fixture;
 * this gate never grants player-module game/world/packet writes.
 */
public final class R1022PlayerCiAdmission {
    public static final String NAME="slinkywinky-r304-independent-forge-R1022CI";
    public static final String USER="R304Offline";
    public static final class Result {
        public final boolean admitted;
        public final String reason;
        private Result(boolean ok,String reason) {
            admitted=ok;this.reason=reason;
        }
    }
    private static Result denied(String why){return new Result(false,why);}
    public static Result check(File gameDir,File jvmTemp,String username,
            boolean github,boolean consent,boolean selected,
            boolean sprint,boolean sampler,boolean nativeJni,
            boolean chestRenderer,boolean entityRenderer,
            boolean localWorld,boolean overlappingProfile) {
        if(!github||!consent||!selected)
            return denied("EXCLUSIVE_R1022_PLAYER_CI_CONSENT_MISSING");
        if(!sprint||!sampler||!nativeJni||!chestRenderer||
           !entityRenderer||!localWorld)
            return denied("REQUIRED_FIRST_PARTY_R299_SOURCE_MISSING");
        if(overlappingProfile)
            return denied("CONFLICTING_REAL_GAME_MODULE_PROFILE");
        if(!USER.equals(username))
            return denied("R1022_DUMMY_SESSION_MISMATCH");
        if(gameDir==null||jvmTemp==null)
            return denied("R1022_MISSING_TEMP_GAME_PATH");
        try {
            File tmp=jvmTemp.getCanonicalFile();
            File game=gameDir.getCanonicalFile();
            File expected=new File(tmp,NAME).getCanonicalFile();
            if(!game.equals(expected)||!tmp.equals(game.getParentFile())||
               !NAME.equals(game.getName())||!game.isDirectory())
                return denied("R1022_NOT_EXACT_CANONICAL_TEMP_CHILD");
        } catch(IOException failure) {
            return denied("R1022_UNVERIFIABLE_CANONICAL_PATH");
        }
        return new Result(true,"EXACT_R1022_CLIENT_PLAYER_FIXTURE");
    }
    private R1022PlayerCiAdmission(){}
}
