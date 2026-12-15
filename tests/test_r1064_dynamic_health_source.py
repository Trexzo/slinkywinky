"""R1064 second-world actual client fixture health -> C++ JNI -> real GL.
Source/mutation tests do not alone demonstrate original standalone parity.
"""
from pathlib import Path
import unittest
ROOT=Path(__file__).resolve().parents[1]
P={
"p":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
"f":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgeR1027RealPlayerScreenFixture.java",
"d":"tools/run_r1056_two_palette_player_style.sh",
"w":".github/workflows/r1064-real-player-dynamic-health-jni.yml"}
REQUIRED={
"p":("R1064_REAL_DYNAMIC_HEALTH_CI_SOURCE_GATE_PASS",
     "r1064Fixture.r1064MutateHealth();","r1064PreviousTick=source.tick;",
     "source.tick<=r1064PreviousTick","source.generation<=r1050FirstGeneration",
     "?10.0f/22.0f:14.0f/22.0f","R1064_REAL_CPP_PLAYER_EVENT7_HEALTH_UPDATED",
     "R1064_REAL_NATIVE_DYNAMIC_HEALTH_GL_PASS",
     "R1075_REAL_SOURCE_PLAYER_HEALTH_SAMPLED",
     "Math.abs(sourceDummy.health-8.0f)>.001f",
     "r1075SourceHealthTick=receipt.tick;",
     "r1075SourceHealthConfirmed=true;",
     "source.tick!=r1075SourceHealthTick",
     "r1075DeferredNativeTicks>12)",
     "Math.abs(player.absorption-(2.0f/8.0f))>.01f"),
"f":("public void r1064MutateHealth()","r1050UnloadedWorlds!=1",
     "mc.theWorld.getEntityByID(ENTITY_ID)!=fixture",
     "!mc.theWorld.playerEntities.contains(fixture)",
     "!mc.isCallingFromMinecraftThread()","fixture.setHealth(8.0f);",
     "Math.abs(fixture.getHealth()-8.0f)>.001f",
     "R1064_REAL_CLIENT_FIXTURE_HEALTH_CHANGED"),
"d":('await_marker "R1075_REAL_SOURCE_PLAYER_HEALTH_SAMPLED"',
     'await_marker "R1064_REAL_CPP_PLAYER_EVENT7_HEALTH_UPDATED"',
     'await_marker "R1064_REAL_NATIVE_DYNAMIC_HEALTH_GL_PASS"',
     "R1064_REAL_MINECRAFT_HEALTH_TRANSITION_PASS",
     "nativeHealth=10/22 nativeAbsorption=2/8 freshNativeTick=1"),
"w":("name: R1064 real Minecraft dynamic Player ESP JNI health across WorldClients",
     "test_r1064_dynamic_health_source.py",
     'SLINKYWINKY_R1064_DYNAMIC_HEALTH_CI: "1"',
     "xvfb-run -a")}
def audit(src):
    failures=[]
    for k,terms in REQUIRED.items():
        for term in terms:
            if term not in src.get(k,""):
                failures.append(k+" missing "+term)
    if src.get("p","").count("r1064Fixture.r1064MutateHealth();")!=1:
        failures.append("must mutate exactly once in second WorldClient")
    if src.get("f","").count("fixture.setHealth(8.0f);")!=1:
        failures.append("must change only one actual source field")
    # A legacy R1027 tick handler has its own thread guard. The new
    # health-writer must independently contain its own source/thread gate.
    fixture=src.get("f","")
    start=fixture.find("public void r1064MutateHealth()")
    end=fixture.find("public ForgeR1027RealPlayerScreenFixture(",start)
    method=fixture[start:end] if start>=0 and end>start else ""
    for term in ("!mc.isCallingFromMinecraftThread()",
                 "r1050UnloadedWorlds!=1",
                 "mc.theWorld.getEntityByID(ENTITY_ID)!=fixture",
                 "!mc.theWorld.playerEntities.contains(fixture)",
                 "Math.abs(fixture.getHealth()-8.0f)>.001f"):
        if term not in method:
            failures.append("R1064 health writer missing scoped guard "+term)
    if "originalStandaloneParity=VERIFIED" in src.get("p",""):
        failures.append("fabricated parity")
    p=src.get("p","")
    start=p.find("private void sampleR300ReadOnlyEsp(")
    end=p.find("private void ",start+10)
    r300=p[start:end] if start>=0 and end>start else ""
    if not r300 or "r1075SourceHealthTick=receipt.tick;" not in r300 or (
        "Math.abs(sourceDummy.health-8.0f)>.001f" not in r300):
        failures.append("real R300 source health proof must occur in genuine client sampler")
    overlay=p.find("final boolean dynamicWorldTwo=")
    if overlay<0 or "if(++r1075DeferredNativeTicks>12)" not in p[overlay:]:
        failures.append("post-write stale JNI rows must be bounded to exactly 12 in GL path")
    w=src.get("w","")
    section=w.split("R1069 real dynamic Player ESP health in two WorldClients",1)
    if len(section)!=2 or 'SLINKYWINKY_R1064_DYNAMIC_HEALTH_CI: "1"' not in section[1].split("      - name:",1)[0]:
        failures.append("real Minecraft game process must enable R1064, not only prefetch")
    d=src.get("d","")
    final=d.split("terms=[",1)
    if len(final)!=2 or final[1].find('"R1050_REAL_SECOND_WORLD_R308_STYLED_JNI_GL_PASS"')>final[1].find('"R1064_REAL_NATIVE_DYNAMIC_HEALTH_GL_PASS"'):
        failures.append("real log source must verify terminal event order")
    return failures
class R1064SourceContract(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={k:(ROOT/path).read_text(encoding="utf-8") for k,path in P.items()}
    def test_contract(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,k,old,new,scope=None):
        s=self.good[k]
        start=s.index(scope) if scope is not None else 0
        at=s.find(old,start)
        self.assertGreaterEqual(at,0,(k,old,scope))
        a=dict(self.good)
        a[k]=s[:at]+new+s[at+len(old):]
        self.assertTrue(audit(a),(k,old,scope))
    def test_real_field_write(self):
        self.mutate("f","fixture.setHealth(8.0f);","/* no real write */")
    def test_correct_second_world(self):
        self.mutate("f","r1050UnloadedWorlds!=1","false")
    def test_exact_native_source(self):
        self.mutate("f","mc.theWorld.getEntityByID(ENTITY_ID)!=fixture","false")
    def test_owner_thread(self):
        # The same guard also exists in the older R1027 tick handler:
        # only mutate the new R1064 health-source owner method.
        self.mutate("f","!mc.isCallingFromMinecraftThread()","false",
                    scope="public void r1064MutateHealth()")
    def test_native_fresh_tick(self):
        self.mutate("p","source.tick<=r1064PreviousTick","false")
    def test_health_must_be_native_result(self):
        self.mutate("p","?10.0f/22.0f:14.0f/22.0f","?14.0f/22.0f:14.0f/22.0f")
    def test_real_gl_must_finish(self):
        self.mutate("p","R1064_REAL_NATIVE_DYNAMIC_HEALTH_GL_PASS","R1064_FAKE_GL")
    def test_evidence_runner(self):
        self.mutate("d",'await_marker "R1064_REAL_CPP_PLAYER_EVENT7_HEALTH_UPDATED"',
                         'await_marker "FAKE_R1064"')
    def test_real_minecraft(self):
        self.mutate("w","xvfb-run -a","echo fake-game")
    def test_actual_game_process_is_opted_in(self):
        self.mutate("w","R1069 real dynamic Player ESP health in two WorldClients","fake detached fixture trial")
    def test_live_r300_source_health_must_be_eight(self):
        self.mutate("p","Math.abs(sourceDummy.health-8.0f)>.001f",
                    "false")
    def test_source_has_read_back_from_next_real_tick(self):
        self.mutate("p","r1075SourceHealthTick=receipt.tick;",
                    "r1075SourceHealthTick=r1064PreviousTick;")
    def test_native_absorption_uses_changed_current_health(self):
        # The source C++ PlayerEspController computes absorption=extra/health;
        # raw 2 after changed health 8 means native 2/8, not 2/12.
        self.mutate("p","Math.abs(player.absorption-(2.0f/8.0f))>.01f",
                    "Math.abs(player.absorption-(2.0f/12.0f))>.01f")
    def test_native_stale_catchup_is_bounded(self):
        self.mutate("p","r1075DeferredNativeTicks>12)",
                    "r1075DeferredNativeTicks>120000)")
    def test_native_stale_catchup_cannot_relax_to_thirteen(self):
        self.mutate("p","r1075DeferredNativeTicks>12)",
                    "r1075DeferredNativeTicks>13)")
    def test_real_log_requires_source_before_jni(self):
        self.mutate("d",'await_marker "R1075_REAL_SOURCE_PLAYER_HEALTH_SAMPLED"',
                    'await_marker "FAKE_R1075_SOURCE"')
    def test_no_original_parity(self):
        a=dict(self.good)
        a["p"]+="\noriginalStandaloneParity=VERIFIED\n"
        self.assertTrue(audit(a))
if __name__=="__main__":
    unittest.main()
