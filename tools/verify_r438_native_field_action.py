#!/usr/bin/env python3
"""R438: a C++ one-shot E18 claim admits the positive world field action.

First-party CI callback, NOT the original Slinky native injector.
"""
import argparse
from pathlib import Path
import re
import verify_r436_real_world_phase as r436
import verify_r435_world_callsite as r435
SUB="R439_NATIVE_ANTI_DEBUFF_EVENT18_SUBSCRIBER_PASS"
CXX="R438_CXX_NATIVE_EVENT18_CLAIMED"
JAVA="R437_FIRST_PARTY_NATIVE_EVENT18_CONSUMED"
DIRECT="R438_NATIVE_OWNER_DIRECT_FIELD_ACTION_PASS"
WRITE="R416_SAME_JNI_OWNER_REAL_FIELDS_PASS"
CPP_REPLAY="R438_CXX_DUPLICATE_EVENT18_DENIED_PASS"
TITLE_SETTINGS="R443_TITLE_GUI_NATIVE_SETTINGS_PASS blindness=true nausea=true owner=R390"
WORLD_SETTINGS="R443_REAL_WORLD_NATIVE_GUI_SETTINGS_RETAINED_PASS blindness=true nausea=true generation=0"
FORGED_SETTINGS="R443_FORGED_ANTI_DEBUFF_SETTINGS_DENIED_PASS claim=UNCONSUMED fields_unchanged=true"
PREWORLD="R442_PREWORLD_GUI_SELECTION_STAGED_PASS enabled=true native_event18_initial=true original_callback=UNVERIFIED"
PREWORLD_DUP="R442_DUPLICATE_PREWORLD_SELECTION_DENIED_PASS"
SYNC_ON="R441_NATIVE_GUI_SELECTION_SYNC_PASS gen=1 tick=1 enabled=true subscribers=1 original_owner=UNVERIFIED"
SYNC_OFF="R441_NATIVE_GUI_SELECTION_SYNC_PASS gen=1 tick=4 enabled=false subscribers=0 original_owner=UNVERIFIED"
DUP_SYNC="R441_DUPLICATE_NATIVE_GUI_SYNC_DENIED_PASS"
DISABLED_CLAIM="R441_DISABLED_NATIVE_SUBSCRIBER_CLAIM_DENIED_PASS"
SUB_TAMPER="R440_NATIVE_SUBSCRIBER_TAMPER_AND_LEGACY_DENIED_PASS"
BRIDGE_REPLAY="R438_REPLAYED_NATIVE_PHASE_RECEIPT_DENIED_PASS"
UNPERMITTED="R438_UNPERMITTED_NATIVE_PHASE_ACTION_DENIED_PASS"
GUI_NAUSEA_OFF="R444_WORLD_NATIVE_SETTINGS_GUI_ACK setting=nausea enabled=false blindness=true nausea=false generation=1"
GUI_NAUSEA_ON="R444_WORLD_NATIVE_SETTINGS_GUI_ACK setting=nausea enabled=true blindness=true nausea=true generation=1"
FIELD_NAUSEA_OFF="R444_WORLD_GUI_NAUSEA_OFF_FIELD_ACTION_PASS gen=1 tick=3 blindness=0 portal=retained original_hook=UNVERIFIED"
STALE_GUI_KEY="R444_CLOSED_WORLD_SETTINGS_GUI_KEY_REJECTED_PASS native_state_unchanged=true"
NAUSEA_REENABLED="R444_WORLD_GUI_NAUSEA_REENABLED_PASS blindness=true nausea=true generation=1"
GUI_BLIND_OFF="R444_WORLD_NATIVE_SETTINGS_GUI_ACK setting=blindness enabled=false blindness=false nausea=true generation=1"
GUI_BLIND_ON="R444_WORLD_NATIVE_SETTINGS_GUI_ACK setting=blindness enabled=true blindness=true nausea=true generation=1"
FIELD_BLIND_OFF="R445_WORLD_GUI_BLINDNESS_OFF_FIELD_ACTION_PASS gen=1 tick=4 blindness=retained portal=0 previous_portal=0 original_hook=UNVERIFIED"
BLIND_REENABLED="R445_WORLD_GUI_BLINDNESS_REENABLED_PASS blindness=true nausea=true generation=1"
LEGACY_NEG="R416_DISABLED_NATIVE_OWNER_DENIED_PASS"
SHUTDOWN="R416_GUI_TO_REAL_WORLD_CLEAN_SHUTDOWN_PASS"
EXPECT={
 SUB:r"R439_NATIVE_ANTI_DEBUFF_EVENT18_SUBSCRIBER_PASS gen=(\d+) tick=(\d+) recipient=1 original_callback=UNVERIFIED$",
 CXX:r"R438_CXX_NATIVE_EVENT18_CLAIMED gen=(\d+) tick=(\d+) one_shot=true original_hook=UNVERIFIED$",
 JAVA:r"R437_FIRST_PARTY_NATIVE_EVENT18_CONSUMED gen=(\d+) tick=(\d+) original_hook=UNVERIFIED$",
 DIRECT:r"R438_NATIVE_OWNER_DIRECT_FIELD_ACTION_PASS gen=(\d+) tick=(\d+) synthetic_source=NOT_REQUIRED original_hook=UNVERIFIED$",
 WRITE:r"R416_SAME_JNI_OWNER_REAL_FIELDS_PASS gui_id=1 native_generation=1 event18=FIRST_PARTY_NATIVE original_event18=UNVERIFIED blindness=0 portal=0 previous_portal=0$",
 CPP_REPLAY:r"R438_CXX_DUPLICATE_EVENT18_DENIED_PASS fields_unchanged=true$",
 BRIDGE_REPLAY:r"R438_REPLAYED_NATIVE_PHASE_RECEIPT_DENIED_PASS$",
 UNPERMITTED:r"R438_UNPERMITTED_NATIVE_PHASE_ACTION_DENIED_PASS$",
}
def validate(log):
    r436.validate(log)
    if "R437_REAL_CALLSITE_EVENT18_EXTRA_FIELD_GATE_PASS" in log:
        raise ValueError("R438 unexpectedly used the legacy R437 positive path")
    if "R416_REPLAYED_SOURCE_RECEIPT_DENIED_PASS" in log:
        raise ValueError("R438 attempted legacy synthetic replay acceptance")
    for marker in list(EXPECT)+[SUB_TAMPER,LEGACY_NEG,
                                SYNC_ON,SYNC_OFF,DUP_SYNC,DISABLED_CLAIM,
                                PREWORLD,PREWORLD_DUP,TITLE_SETTINGS,
                                WORLD_SETTINGS,FORGED_SETTINGS,
                                GUI_NAUSEA_OFF,GUI_NAUSEA_ON,
                                FIELD_NAUSEA_OFF,NAUSEA_REENABLED,
                                GUI_BLIND_OFF,GUI_BLIND_ON,
                                FIELD_BLIND_OFF,BLIND_REENABLED,STALE_GUI_KEY]:
        required=4 if marker==STALE_GUI_KEY else (
            3 if marker in (SUB,CXX,JAVA) else 1)
        if log.count(marker)!=required:
            raise ValueError("R438 missing/duplicate native field evidence "+marker)
    for marker,pattern in EXPECT.items():
        for line in (x for x in log.splitlines() if marker in x):
            if "[Client thread/INFO]" not in line or not re.search(pattern,line.strip()):
                raise ValueError("R438 invalid origin/source/receipt "+marker)
            if marker in (SUB,CXX,JAVA):
                if "[dev.slinkywinky.forgegui.R435RunTickAgent:" not in line:
                    raise ValueError("R438 native source not system javaagent")
            else:
                if "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:" not in line:
                    raise ValueError("R438 field admission not GUI JNI world owner")
    for marker,owner in (
        (TITLE_SETTINGS,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof$R401FourNativeScreen:fixtureNativeAntiDebuffSettingKeys:"),
        (WORLD_SETTINGS,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:"),
        (FORGED_SETTINGS,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r443AssertForgedSettingsDenied:"),
        (GUI_NAUSEA_OFF,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof$R444WorldSettingsScreen:keyTyped:"),
        (GUI_NAUSEA_ON,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof$R444WorldSettingsScreen:keyTyped:"),
        (FIELD_NAUSEA_OFF,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:"),
        (NAUSEA_REENABLED,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:"),
        (GUI_BLIND_OFF,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof$R444WorldSettingsScreen:keyTyped:"),
        (GUI_BLIND_ON,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof$R444WorldSettingsScreen:keyTyped:"),
        (FIELD_BLIND_OFF,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:"),
        (BLIND_REENABLED,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:"),
        (PREWORLD,
         "[dev.slinkywinky.forgegui.R435RunTickAgent:stageAntiDebuffSelection:"),
        (PREWORLD_DUP,
         "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r401FourNativeTick:")
    ):
        line=next(x for x in log.splitlines() if marker in x)
        if ("[Client thread/INFO]" not in line or owner not in line or
            not line.strip().endswith(marker)):
            raise ValueError("R442 preworld GUI owner evidence invalid")
    stale_lines=[x for x in log.splitlines() if STALE_GUI_KEY in x]
    if (len(stale_lines)!=4 or any(
        "[Client thread/INFO]" not in line or
        "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r444WorldSettingsKey:"
            not in line or not line.strip().endswith(STALE_GUI_KEY)
        for line in stale_lines)):
        raise ValueError("R445 post-close settings input not rejected")
    def claim_pos(marker,tick):
        exact=marker+" gen=1 tick="+str(tick)+" "
        if log.count(exact)!=1:
            raise ValueError("R445 missing/duplicate native tick claim "+exact)
        return log.index(exact)
    stale=[m.start() for m in re.finditer(re.escape(STALE_GUI_KEY),log)]
    if not (log.index(GUI_NAUSEA_OFF)<stale[0]<
            claim_pos(SUB,3)<claim_pos(CXX,3)<claim_pos(JAVA,3)<
            log.index(FIELD_NAUSEA_OFF)<log.index(GUI_NAUSEA_ON)<
            stale[1]<log.index(NAUSEA_REENABLED)<
            log.index(GUI_BLIND_OFF)<stale[2]<
            claim_pos(SUB,4)<claim_pos(CXX,4)<claim_pos(JAVA,4)<
            log.index(FIELD_BLIND_OFF)<log.index(GUI_BLIND_ON)<
            stale[3]<log.index(BLIND_REENABLED)):
        raise ValueError("R445 source claims, GUI settings and close order drift")
    if not (log.index(TITLE_SETTINGS)<log.index(PREWORLD)<
            log.index(PREWORLD_DUP)<log.index(r435.PRE)<
            log.index(WORLD_SETTINGS)):
        raise ValueError("R443 settings not retained across GUI to world")
    if not (log.index(PREWORLD)<log.index(PREWORLD_DUP)<log.index(r435.PRE)):
        raise ValueError("R442 native selection was not staged before world update")
    # R441: both state transitions must originate on the authenticated
    # Minecraft owner thread. Never infer subscriber state from a bare label.
    for marker in (SYNC_ON,SYNC_OFF):
        line=next(x for x in log.splitlines() if marker in x)
        if ("[Client thread/INFO]" not in line or
            "[dev.slinkywinky.forgegui.R435RunTickAgent:syncAntiDebuffSelection:"
              not in line or not line.strip().endswith(marker)):
            raise ValueError("R441 native selection was not owner-issued")
    for marker in (DUP_SYNC,DISABLED_CLAIM):
        line=next(x for x in log.splitlines() if marker in x)
        if ("[Client thread/INFO]" not in line or
            "[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:"
              not in line or not line.strip().endswith(marker)):
            raise ValueError("R441 negative selection not game-thread asserted")
    subscriber=re.search(EXPECT[SUB],next(x for x in log.splitlines() if SUB in x)).groups()
    cxx=re.search(EXPECT[CXX],next(x for x in log.splitlines() if CXX in x)).groups()
    java=re.search(EXPECT[JAVA],next(x for x in log.splitlines() if JAVA in x)).groups()
    direct=re.search(EXPECT[DIRECT],next(x for x in log.splitlines() if DIRECT in x)).groups()
    if cxx!=subscriber or cxx!=java or cxx!=direct or cxx!=("1","1"):
        raise ValueError("R438 cross-layer native generation/tick mismatch")
    # R445: three distinct native event18 claims from the same source
    # subscriber. The two independent settings are each tested against
    # a *new* native event18 phase; no claim can be reused across ticks.
    for marker in (SUB,CXX,JAVA):
        lines=[x for x in log.splitlines() if marker in x]
        matched=[re.search(EXPECT[marker],line).groups() for line in lines]
        if matched!=[("1","1"),("1","3"),("1","4")]:
            raise ValueError("R445 native claims not ticks 1,3,4")
    if not (log.index("R436_NATIVE_WORLD_POST gen=1 tick=2 events=18")<
            log.index(SUB_TAMPER)<log.index(BRIDGE_REPLAY)<
            log.index("R436_NATIVE_WORLD_PRE gen=1 tick=3") and
            log.index("R436_NATIVE_WORLD_POST gen=1 tick=3 events=18")<
            log.index(UNPERMITTED)<log.index(GUI_NAUSEA_OFF)<
            log.index(NAUSEA_REENABLED)<
            log.index("R436_NATIVE_WORLD_PRE gen=1 tick=4") and
            log.index("R436_NATIVE_WORLD_POST gen=1 tick=4 events=18")<
            log.index(GUI_BLIND_OFF)<log.index(FIELD_BLIND_OFF)<
            log.index(BLIND_REENABLED)<log.index(SYNC_OFF)<
            log.index(DISABLED_CLAIM)<
            log.index(LEGACY_NEG)<log.index(r436.RETIRE)):
        raise ValueError("R444 owner actions outside their real game tick")
    if not (log.index("R436_NATIVE_WORLD_POST gen=1 tick=1 events=18")<
            log.index(r435.WORLD)<log.index(WORLD_SETTINGS)<
            log.index(SYNC_ON)<log.index(DUP_SYNC)<
            log.index(FORGED_SETTINGS)<log.index(SUB)<log.index(CXX)<log.index(JAVA)<
            log.index(DIRECT)<log.index(CPP_REPLAY)<log.index(WRITE)<
            log.index(SUB_TAMPER)<log.index(BRIDGE_REPLAY)<log.index(UNPERMITTED)<
            log.index(GUI_NAUSEA_OFF)<
            claim_pos(SUB,3)<claim_pos(CXX,3)<claim_pos(JAVA,3)<
            log.index(FIELD_NAUSEA_OFF)<log.index(GUI_NAUSEA_ON)<
            log.index(NAUSEA_REENABLED)<log.index(GUI_BLIND_OFF)<
            claim_pos(SUB,4)<claim_pos(CXX,4)<claim_pos(JAVA,4)<
            log.index(FIELD_BLIND_OFF)<log.index(GUI_BLIND_ON)<
            log.index(BLIND_REENABLED)<log.index(SYNC_OFF)<
            log.index(DISABLED_CLAIM)<
            log.index(LEGACY_NEG)<log.index(r436.RETIRE)<
            log.index(SHUTDOWN)):
        raise ValueError("R438 JNI claim, replay and owner-phase order")
    if "original_injector=NOT_TESTED" not in log or (
            "original_event18=SIMULATED" not in log):
        raise ValueError("R438 original-client provenance incorrectly elevated")
    return "R438_REAL_NATIVE_CXX_EVENT18_FIELD_ACTION_PASS gen=1 tick=1 replay=DENIED source=FIRST_PARTY_NATIVE"

def fixture():
    src=r436.fixture()
    base="[16:53:15] [Client thread/INFO]: "
    a=lambda marker:base+"[dev.slinkywinky.forgegui.R435RunTickAgent:consumeEvent18ForWorld:190]: "+marker
    sync=lambda marker:base+"[dev.slinkywinky.forgegui.R435RunTickAgent:syncAntiDebuffSelection:240]: "+marker
    stage=lambda marker:base+"[dev.slinkywinky.forgegui.R435RunTickAgent:stageAntiDebuffSelection:166]: "+marker
    b=lambda marker:base+"[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:620]: "+marker
    gui=lambda marker:base+"[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r401FourNativeTick:400]: "+marker
    titleSettings=lambda marker:base+"[dev.slinkywinky.forgegui.R212ForgeGuiInputProof$R401FourNativeScreen:fixtureNativeAntiDebuffSettingKeys:1500]: "+marker
    worldSettings=lambda marker:base+"[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r416WorldTick:555]: "+marker
    forgedSettings=lambda marker:base+"[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r443AssertForgedSettingsDenied:490]: "+marker
    worldGuiKey=lambda marker:base+"[dev.slinkywinky.forgegui.R212ForgeGuiInputProof$R444WorldSettingsScreen:keyTyped:1111]: "+marker
    # R452: post-close negative events originate in the game owner's
    # r444WorldSettingsKey gate, not the normal world-tick source.
    # Preserve strict validation and fix only the artificial fixture.
    staleGuiKey=lambda marker:base+"[dev.slinkywinky.forgegui.R212ForgeGuiInputProof:r444WorldSettingsKey:1122]: "+marker
    initial_line=next(x for x in src.splitlines() if r435.PRE in x)
    src=src.replace(initial_line,"\n".join(
        [titleSettings(TITLE_SETTINGS),stage(PREWORLD),
         gui(PREWORLD_DUP),initial_line]),1)
    claim=[
        worldSettings(WORLD_SETTINGS),
        sync(SYNC_ON),
        b(DUP_SYNC),
        forgedSettings(FORGED_SETTINGS),
        a(SUB+" gen=1 tick=1 recipient=1 original_callback=UNVERIFIED"),
        a(CXX+" gen=1 tick=1 one_shot=true original_hook=UNVERIFIED"),
        a(JAVA+" gen=1 tick=1 original_hook=UNVERIFIED"),
        b(DIRECT+" gen=1 tick=1 synthetic_source=NOT_REQUIRED original_hook=UNVERIFIED"),
        b(CPP_REPLAY+" fields_unchanged=true"),
        b(WRITE+" gui_id=1 native_generation=1 event18=FIRST_PARTY_NATIVE original_event18=UNVERIFIED blindness=0 portal=0 previous_portal=0")
    ]
    if src.count(r435.ACTION)!=1:raise AssertionError("R438 fixture missing R416 field pass")
    action_line=next(x for x in src.splitlines() if r435.ACTION in x)
    src=src.replace(action_line,"\n".join(claim),1)
    # Place each proof at the matching Minecraft tick boundary rather
    # than fabricating one contiguous test transcript near world teardown.
    def insert_after_tick(source,tick,added):
        lines=source.splitlines()
        native_post=r436.POST+"1 tick="+str(tick)+" events=18"
        matching=[i for i,line in enumerate(lines) if native_post in line]
        if len(matching)!=1 or matching[0]+1>=len(lines) or (
            not lines[matching[0]+1].endswith(r435.POST)):
            raise AssertionError("R444 fixture missing paired Minecraft tick "+str(tick))
        index=matching[0]+2
        return "\n".join(lines[:index]+added+lines[index:])
    src=insert_after_tick(src,2,[b(SUB_TAMPER),b(BRIDGE_REPLAY)])
    src=insert_after_tick(src,3,[
        b(UNPERMITTED),worldGuiKey(GUI_NAUSEA_OFF),staleGuiKey(STALE_GUI_KEY),
        a(SUB+" gen=1 tick=3 recipient=1 original_callback=UNVERIFIED"),
        a(CXX+" gen=1 tick=3 one_shot=true original_hook=UNVERIFIED"),
        a(JAVA+" gen=1 tick=3 original_hook=UNVERIFIED"),
        b(FIELD_NAUSEA_OFF),worldGuiKey(GUI_NAUSEA_ON),
        staleGuiKey(STALE_GUI_KEY),b(NAUSEA_REENABLED)])
    src=insert_after_tick(src,4,[
        worldGuiKey(GUI_BLIND_OFF),staleGuiKey(STALE_GUI_KEY),
        a(SUB+" gen=1 tick=4 recipient=1 original_callback=UNVERIFIED"),
        a(CXX+" gen=1 tick=4 one_shot=true original_hook=UNVERIFIED"),
        a(JAVA+" gen=1 tick=4 original_hook=UNVERIFIED"),
        b(FIELD_BLIND_OFF),worldGuiKey(GUI_BLIND_ON),
        staleGuiKey(STALE_GUI_KEY),b(BLIND_REENABLED),
        sync(SYNC_OFF),b(DISABLED_CLAIM),b(LEGACY_NEG)])
    if src.count(r436.RETIRE)!=1:
        raise AssertionError("R438 fixture missing retirement")
    shutdown_line=next(x for x in src.splitlines() if SHUTDOWN in x)
    src=src.replace(shutdown_line,shutdown_line+
        " original_event18=SIMULATED original_injector=NOT_TESTED",1)
    return src

def selftest():
    ok=fixture()
    assert validate(ok).startswith("R438_REAL_NATIVE_CXX_EVENT18_FIELD_ACTION_PASS")
    sync_line=next(x for x in ok.splitlines() if SYNC_OFF in x)
    retire_line=next(x for x in ok.splitlines() if r436.RETIRE in x)
    stale_after_shutdown=ok.replace(sync_line+"\n","",1).replace(
        retire_line,retire_line+"\n"+sync_line,1)
    negatives=[
        stale_after_shutdown,
        ok.replace(GUI_BLIND_OFF,"ABSENT",1),
        ok.replace(GUI_BLIND_ON,"ABSENT",1),
        ok.replace(FIELD_BLIND_OFF,"ABSENT",1),
        ok.replace(BLIND_REENABLED,"ABSENT",1),
        ok.replace("setting=blindness enabled=false blindness=false nausea=true",
                   "setting=blindness enabled=false blindness=false nausea=false",1),
        ok.replace("gen=1 tick=4 recipient=1 original_callback=UNVERIFIED",
                   "gen=1 tick=5 recipient=1 original_callback=UNVERIFIED",1),
        ok.replace("gen=1 tick=4 one_shot=true original_hook=UNVERIFIED",
                   "gen=1 tick=2 one_shot=true original_hook=UNVERIFIED",1),
        ok.replace("gen=1 tick=4 original_hook=UNVERIFIED",
                   "gen=2 tick=4 original_hook=UNVERIFIED",1),
        ok.replace("blindness=retained portal=0 previous_portal=0",
                   "blindness=0 portal=0 previous_portal=0",1),
        ok.replace("R436_NATIVE_WORLD_PRE gen=1 tick=3",
                   "R436_NATIVE_WORLD_PRE gen=1 tick=4",1),
        ok.replace("R436_NATIVE_WORLD_POST gen=1 tick=3",
                   "R436_NATIVE_WORLD_POST gen=1 tick=4",1),
        ok.replace(STALE_GUI_KEY,"ABSENT",1),
        ok.replace(GUI_NAUSEA_OFF,"ABSENT",1),
        ok.replace(GUI_NAUSEA_ON,"ABSENT",1),
        ok.replace(FIELD_NAUSEA_OFF,"ABSENT",1),
        ok.replace(NAUSEA_REENABLED,"ABSENT",1),
        ok.replace("setting=nausea enabled=false blindness=true nausea=false",
                   "setting=nausea enabled=false blindness=false nausea=false",1),
        ok.replace("gen=1 tick=3 recipient=1 original_callback=UNVERIFIED",
                   "gen=1 tick=4 recipient=1 original_callback=UNVERIFIED",1),
        ok.replace("gen=1 tick=3 one_shot=true",
                   "gen=1 tick=2 one_shot=true",1),
        ok.replace("gen=1 tick=3 original_hook=UNVERIFIED",
                   "gen=2 tick=3 original_hook=UNVERIFIED",1),
        ok.replace("portal=retained original_hook=UNVERIFIED",
                   "portal=cleared original_hook=UNVERIFIED",1),
        ok.replace("R444WorldSettingsScreen:keyTyped:",
                   "UnverifiedWorldScreen:keyTyped:",1),
        ok.replace(TITLE_SETTINGS,"ABSENT",1),
        ok.replace(WORLD_SETTINGS,"ABSENT",1),
        ok.replace(FORGED_SETTINGS,"ABSENT",1),
        ok.replace("R212ForgeGuiInputProof:r443AssertForgedSettingsDenied:",
                   "ForeignOwner:r443AssertForgedSettingsDenied:",1),
        ok.replace(PREWORLD,"ABSENT",1),ok.replace(PREWORLD_DUP,"ABSENT",1),
        ok.replace("native_event18_initial=true",
                   "native_event18_initial=false",1),
        ok.replace("R435RunTickAgent:stageAntiDebuffSelection:",
                   "ForeignAgent:stageAntiDebuffSelection:",1),
        ok.replace(SYNC_ON,"ABSENT",1),ok.replace(SYNC_OFF,"ABSENT",1),
        ok.replace(DUP_SYNC,"ABSENT",1),ok.replace(DISABLED_CLAIM,"ABSENT",1),
        ok.replace("enabled=true subscribers=1",
                   "enabled=false subscribers=0",1),
        ok.replace("enabled=false subscribers=0",
                   "enabled=true subscribers=1",1),
        ok.replace("R435RunTickAgent:syncAntiDebuffSelection:",
                   "UnverifiedAgent:syncAntiDebuffSelection:",1),
        ok.replace(SUB_TAMPER,"ABSENT",1),
        ok.replace(SUB,"ABSENT",1),
        ok.replace("recipient=1 original_callback=UNVERIFIED",
                   "recipient=0 original_callback=UNVERIFIED",1),
        ok.replace(CXX,"ABSENT",1),ok.replace(JAVA,"ABSENT",1),
        ok.replace(DIRECT,"ABSENT",1),ok.replace(WRITE,"ABSENT",1),
        ok.replace(CPP_REPLAY,"ABSENT",1),ok.replace(BRIDGE_REPLAY,"ABSENT",1),
        ok.replace(UNPERMITTED,"ABSENT",1),
        ok.replace(CXX,CXX+"\n"+CXX,1),
        ok.replace("one_shot=true","one_shot=false",1),
        ok.replace("synthetic_source=NOT_REQUIRED","synthetic_source=REQUIRED",1),
        ok.replace("event18=FIRST_PARTY_NATIVE","event18=SIMULATED",1),
        ok.replace("gen=1 tick=1 synthetic_source=",
                   "gen=1 tick=2 synthetic_source=",1),
        ok.replace("gen=1 tick=1 one_shot=",
                   "gen=2 tick=1 one_shot=",1),
        ok.replace("original_hook=UNVERIFIED","original_hook=VERIFIED",1),
        ok.replace("fields_unchanged=true","fields_unchanged=false",1),
        ok.replace("original_injector=NOT_TESTED","original_injector=VERIFIED",1),
        ok.replace("R436_NATIVE_WORLD_POST gen=1 tick=1 events=18",
                   "R436_NATIVE_WORLD_POST gen=1 tick=2 events=18",1),
        ok.replace("[Client thread/INFO]: [dev.slinkywinky.forgegui.R435RunTickAgent:consume",
                   "[Worker thread/INFO]: [dev.slinkywinky.forgegui.R435RunTickAgent:consume",1),
        ok.replace("R212ForgeGuiInputProof:r416WorldTick:620",
                   "ForgedWorldOwner:r416WorldTick:620",1),
        ok.replace("BUILD SUCCESSFUL","BUILD FAILED",1),
        ok.replace(SHUTDOWN,"SHUTDOWN_ABSENT",1)
    ]
    for n,forged in enumerate(negatives):
        try:validate(forged)
        except ValueError:continue
        raise AssertionError("R438 forged native admission accepted "+str(n))
    print("R438_NATIVE_FIELD_%d_NEGATIVE_CONTROLS_PASS"%len(negatives))
if __name__=="__main__":
    cli=argparse.ArgumentParser()
    args=cli.add_mutually_exclusive_group(required=True)
    args.add_argument("--selftest",action="store_true")
    args.add_argument("--log",type=Path)
    opt=cli.parse_args()
    if opt.selftest:selftest()
    else:print(validate(opt.log.read_text(encoding="utf-8",errors="replace")))
