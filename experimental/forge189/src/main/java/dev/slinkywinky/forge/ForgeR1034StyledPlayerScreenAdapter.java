package dev.slinkywinky.forge;

import dev.slinkywinky.EspNativeReadOnlyPreview;
import dev.slinkywinky.EspWorldSnapshotSampler;
import dev.slinkywinky.PlayerEspScreenProjection;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * R1034: explicitly independent *CI-only* R308 source-style trial.
 * Dummy player, relationship facts and RGB are controlled test inputs,
 * never inferred from live Minecraft users or original GUI settings.
 * It stages first-party R308 C++ JNI settings before source event 0.
 * Style/screen row alignment is consumed only after native event 7.
 */
public final class ForgeR1034StyledPlayerScreenAdapter {
    private static final UUID DUMMY=UUID.fromString(
        "bc748516-34b8-4d01-a2fe-34106d2ab5fc");
    private static final float RED=.20f,GREEN=.65f,BLUE=.90f;
    private static final float LINE_WIDTH=1.5f;
    // R1056: a SECOND deliberately synthetic source-style transaction
    // on world 2. Not commercial original settings or real user palette.
    private static final float R1056_RED=.80f,R1056_GREEN=.30f,R1056_BLUE=.15f;
    private static final float R1056_LINE_WIDTH=2.25f;

    private ForgeR1034StyledPlayerScreenAdapter(){}

    private static void ciOnly(){
        if(!"true".equals(System.getenv("GITHUB_ACTIONS"))||
           !"1".equals(System.getenv("SLINKYWINKY_R1027_PLAYER_SCREEN_CI"))||
           !"1".equals(System.getenv("SLINKYWINKY_R1034_STYLED_SCREEN_CI"))||
           !Boolean.getBoolean("slinkywinky.r1027RealPlayerScreenCi")||
           !Boolean.getBoolean("slinkywinky.r1034StyledPlayerScreenCi"))
            throw new IllegalStateException("R1034 diagnostic style CI authorization denied");
    }

    /** Source order, including self, is mandatory for C++ player stages. */
    public static boolean stage(
            EspNativeReadOnlyPreview nativeSession,
            EspNativeReadOnlyPreview.Result observed,
            EspWorldSnapshotSampler.Receipt source){
        ciOnly();
        if(nativeSession==null||observed==null||source==null||
           source.players.isEmpty()||source.players.size()>2)
            throw new IllegalStateException("R1034 unexpected CI source roster");
        final List<EspNativeReadOnlyPreview.SourcePlayerStyle> styles=
            new ArrayList<EspNativeReadOnlyPreview.SourcePlayerStyle>();
        int self=0,dummy=0;
        for(EspWorldSnapshotSampler.Player row:source.players){
            if(row==null||row.uuid==null)
                throw new IllegalStateException("R1034 missing source UUID");
            if(row.self)++self;
            else if(DUMMY.equals(row.uuid))++dummy;
            else throw new IllegalStateException("R1034 unrelated real player source");
            // Controlled CI palette only. No friend/target/name data derived
            // from actual users; keep first-party JNI output authoritative.
            styles.add(new EspNativeReadOnlyPreview.SourcePlayerStyle(
                row.uuid,0,false,.25f,.75f,.95f));
        }
        if(self!=1||dummy>1||source.players.size()!=self+dummy)
            throw new IllegalStateException("R1034 duplicate or missing CI source owner");
        final EspNativeReadOnlyPreview.SourceStyleSettings diagnostic=
            new EspNativeReadOnlyPreview.SourceStyleSettings(
                1,false,false,true,true,true,true,LINE_WIDTH,
                new float[]{1f,.8f,0f},
                new float[]{.2f,1f,.2f},
                new float[]{RED,GREEN,BLUE});
        nativeSession.stageScreenStyle(observed,source,diagnostic,styles);
        return dummy==1;
    }

    /**
     * R1056: second-world only CI native style; unlike merely painting
     * another color, actually restage first-party C++ JNI R308 owner
     * settings BEFORE source event0 of the new real WorldClient.
     * The source roster must contain exactly one local owner and the
     * synthetic known UUID; no actual multiplayer identity is accepted.
     */
    public static boolean stageSecondWorld(
            EspNativeReadOnlyPreview nativeSession,
            EspNativeReadOnlyPreview.Result observed,
            EspWorldSnapshotSampler.Receipt source){
        ciOnly();
        r1056Only();
        if(nativeSession==null||observed==null||source==null||
           source.players.isEmpty()||source.players.size()>2||
           observed.generation!=source.generation)
            throw new IllegalStateException("R1056 native world-two stage lacks source");
        final List<EspNativeReadOnlyPreview.SourcePlayerStyle> styles=
            new ArrayList<EspNativeReadOnlyPreview.SourcePlayerStyle>();
        int self=0,dummy=0;
        for(EspWorldSnapshotSampler.Player row:source.players){
            if(row==null||row.uuid==null)
                throw new IllegalStateException("R1056 absent player UUID");
            if(row.self)++self;
            else if(DUMMY.equals(row.uuid))++dummy;
            else throw new IllegalStateException("R1056 foreign player roster");
            styles.add(new EspNativeReadOnlyPreview.SourcePlayerStyle(
                row.uuid,0,false,.25f,.75f,.95f));
        }
        // A newly created real WorldClient can briefly contain only
        // the local player before the separately registered R1027
        // fixture inserts the one known dummy. Restage in C++ but do
        // not claim a positive 2-player row or GL style acceptance
        // until that actual source entity appears.
        if(self!=1||dummy>1||source.players.size()!=self+dummy)
            throw new IllegalStateException("R1056 foreign or duplicated source roster");
        final EspNativeReadOnlyPreview.SourceStyleSettings second=
            new EspNativeReadOnlyPreview.SourceStyleSettings(
                1,false,false,true,true,true,true,R1056_LINE_WIDTH,
                new float[]{1f,.8f,0f},
                new float[]{.2f,1f,.2f},
                new float[]{R1056_RED,R1056_GREEN,R1056_BLUE});
        nativeSession.stageScreenStyle(observed,source,second,styles);
        return dummy==1;
    }

    private static void r1056Only(){
        if(!"true".equals(System.getenv("GITHUB_ACTIONS"))||
           !"1".equals(System.getenv("SLINKYWINKY_R1056_TWO_PALETTE_CI"))||
           !"1".equals(System.getenv("SLINKYWINKY_R1050_TWO_WORLD_CI"))||
           !Boolean.getBoolean("slinkywinky.r1056TwoPaletteCi")||
           !Boolean.getBoolean("slinkywinky.r1050TwoWorldStyledCi"))
            throw new IllegalStateException(
                "R1056 second-world JNI color transaction CI consent denied");
    }

    /**
     * Native R308 owner/settings/identity proof before real Forge GL.
     * The original style UI, relationship colors and commercial pixels
     * remain UNVERIFIED. Nonempty actual source geometry is required.
     */
    public static int drawVerified(
            PlayerEspScreenProjection.Frame frame,
            EspNativeReadOnlyPreview.ScreenPlan geometry,
            EspNativeReadOnlyPreview.SourceStylePlan style,
            float partialTicks){
        return drawVerified(frame,geometry,style,partialTicks,false);
    }

    /** R1056: read actual native R308 second-world palette and line width. */
    public static int drawVerified(
            PlayerEspScreenProjection.Frame frame,
            EspNativeReadOnlyPreview.ScreenPlan geometry,
            EspNativeReadOnlyPreview.SourceStylePlan style,
            float partialTicks,boolean secondWorldPalette){
        ciOnly();
        if(secondWorldPalette)r1056Only();
        if(frame==null||geometry==null||style==null||
           geometry.players.size()!=1||style.rows.size()!=1||
           geometry.worldToken!=style.worldToken||
           geometry.playerToken!=style.playerToken||
           geometry.generation!=style.generation||
           geometry.tick!=style.tick||
           !style.showBox||!style.showHealth||
           !style.filled||!style.hurtEffect||
           (!secondWorldPalette &&
              Math.abs(style.lineWidth-LINE_WIDTH)>.00001f)||
           (secondWorldPalette &&
              Math.abs(style.lineWidth-R1056_LINE_WIDTH)>.00001f))
            throw new IllegalStateException("R1034 native styled source/settings mismatch");
        final EspNativeReadOnlyPreview.SourceDrawStyle row=style.rows.get(0);
        if(row==null||row.target||
           (!secondWorldPalette &&
             (Math.abs(row.red-RED)>.00001f||
              Math.abs(row.green-GREEN)>.00001f||
              Math.abs(row.blue-BLUE)>.00001f))||
           (secondWorldPalette &&
             (Math.abs(row.red-R1056_RED)>.00001f||
              Math.abs(row.green-R1056_GREEN)>.00001f||
              Math.abs(row.blue-R1056_BLUE)>.00001f)))
            throw new IllegalStateException("R1034 native R308 RGB source diverged");
        final List<PlayerEspScreenProjection.StyledRect> aligned=
            frame.projectStyledSource(geometry,style);
        if(aligned.size()!=1||aligned.get(0).style!=row)
            throw new IllegalStateException("R1034 clipped native row style misalignment");
        ForgePlayerEspScreenRenderer.drawStyled(frame,geometry,style,partialTicks);
        return aligned.size();
    }
}
