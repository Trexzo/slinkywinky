"""R1032 explicit canonical Player ESP event7 CI admission contracts.
Pure source mutation tests plus actual Java8 2^14 authorization matrix in
GitHub Actions. Never substitutes for real 1.8.9 runtime acceptance.
"""
from pathlib import Path
import unittest

ROOT=Path(__file__).resolve().parents[1]
PATHS={
 "admission":"java/dev/slinkywinky/R1032PlayerScreenCiAdmission.java",
 "smoke":"tests/java/dev/slinkywinky/R1032PlayerScreenCiAdmissionSmoke.java",
 "preview":"experimental/forge189/src/main/java/dev/slinkywinky/forge/ForgePreview.java",
 "driver":"tools/run_r1027_real_player_screen.sh",
 "workflow":".github/workflows/r1029-real-player-screen-jni-gl.yml",
}
REQUIRED={
 "admission":(
    'public final class R1032PlayerScreenCiAdmission',
    'NAME="slinkywinky-r307-independent-forge-R1027CI"',
    'USER="R307Offline"',
    'EXCLUSIVE_R1027_PLAYER_SCREEN_CI_CONSENT_MISSING',
    'REQUIRED_FIRST_PARTY_R299_EVENT7_SCREEN_SOURCE_MISSING',
    'CONFLICTING_REAL_GAME_MODULE_PROFILE',
    'R1027_NOT_EXACT_CANONICAL_TEMP_CHILD',
    'File tmp=jvmTemp.getCanonicalFile();',
    'File game=gameDir.getCanonicalFile();',
    'File expected=new File(tmp,NAME).getCanonicalFile();',
    '!game.equals(expected)',
    '!tmp.equals(game.getParentFile())',
    '!NAME.equals(game.getName())',
    '!game.isDirectory()',
    'EXACT_R1027_NATIVE_PLAYER_EVENT7_SCREEN',
 ),
 "smoke":(
    'for(int flags=0;flags<16384;flags++)',
    'negative==16383',
    'R1032_JAVA8_PLAYER_SCREEN_CI_ADMISSION_PASS',
    '16383,true',
    '16383,false',
 ),
 "preview":(
    'import dev.slinkywinky.R1032PlayerScreenCiAdmission;',
    'final R1032PlayerScreenCiAdmission.Result accepted=',
    'R1032PlayerScreenCiAdmission.check(',
    'R1032_EXACT_R300_SCREEN_CI_ADMISSION',
    'if(!accepted.admitted)',
    'SLINKYWINKY_R1027_PLAYER_SCREEN_CI',
 ),
 "driver":(
    'await_marker "R1032_EXACT_R300_SCREEN_CI_ADMISSION status=PASS"',
    '"R1032_EXACT_R300_SCREEN_CI_ADMISSION status=PASS",',
    'R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS',
 ),
 "workflow":(
    'R1032PlayerScreenCiAdmissionSmoke',
    'java/dev/slinkywinky/R1032PlayerScreenCiAdmission.java',
    'tests/java/dev/slinkywinky/R1032PlayerScreenCiAdmissionSmoke.java',
    'test_r1032_player_screen_ci_source.py',
    'R1029 native PlayerESP event7 projected visible rect and 64 actual GL frames',
 ),
}
def audit(source):
    errors=[]
    for key,terms in REQUIRED.items():
        data=source.get(key,"")
        for term in terms:
            if term not in data:errors.append(key+" missing "+term)
    preview=source.get("preview","")
    prefix="} else if(R1027_REAL_SCREEN_CI) {"
    if preview.count(prefix)!=1:
        errors.append("one exclusive exact R1032 Player ESP screen admission branch")
    else:
        section=preview.split(prefix,1)[1].split(
            "} else if(!SPRINT_OBSERVATION||R212_ACTION_TEST",1)[0]
        for term in (
            "R1032PlayerScreenCiAdmission.check(",
            "mc.mcDataDir",
            'new java.io.File(System.getProperty("java.io.tmpdir"))',
            'R1027_REAL_SCREEN_CI',
            'SPRINT_OBSERVATION,R300_ESP_READONLY',
            'R301_NATIVE_ESP_READONLY,R303_CHEST_RENDER',
            'R304_ENTITY_RENDER,R305_SOURCE_PHASES',
            'R305_LOCAL_WORLD_TEST,R306_PLAYER_2D',
            'R306_LOCAL_WORLD_TEST,R307_SOURCE_SCREEN',
            'R307_LOCAL_WORLD_TEST',
            'R1022_REAL_PLAYER_CI||R861_REAL_ITEM_CI',
            'if(!accepted.admitted)',
        ):
            if term not in section:
                errors.append("R1032 scoped native screen admission lost "+term)
    if preview.count("R1032_EXACT_R300_SCREEN_CI_ADMISSION")!=1:
        errors.append("admission witness must be emitted once")
    for key in ("admission","smoke","preview"):
        for bad in ("originalCommercialRenderer=VERIFIED",
                    "originalNetworkPlayer=VERIFIED",
                    "all66ModulesVerified=1"):
            if bad in source.get(key,""):
                errors.append(key+" falsely claims original standalone parity "+bad)
    driver=source.get("driver","")
    if driver.count('await_marker "R1032_EXACT_R300_SCREEN_CI_ADMISSION status=PASS"')!=1:
        errors.append("real run must await exact source admission")
    return errors


class ExactPlayerScreenCiAdmission(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={name:(ROOT/path).read_text(encoding="utf-8")
                  for name,path in PATHS.items()}
    def test_exact_source_admission_complete(self):
        self.assertEqual(audit(self.good),[])
    def reject(self,key,old,new,scoped=False):
        changed=dict(self.good)
        source=changed[key]
        if scoped:
            marker="} else if(R1027_REAL_SCREEN_CI) {"
            self.assertIn(marker,source)
            before,rest=source.split(marker,1)
            part,after=rest.split(
                "} else if(!SPRINT_OBSERVATION||R212_ACTION_TEST",1)
            self.assertIn(old,part)
            changed[key]=(before+marker+
                          part.replace(old,new,1)+
                          "} else if(!SPRINT_OBSERVATION||R212_ACTION_TEST"+after)
        else:
            self.assertIn(old,source)
            changed[key]=source.replace(old,new,1)
        self.assertTrue(audit(changed),(key,old,new))
    def test_deny_unapproved_game_directory(self):
        self.reject("admission","!game.equals(expected)","false")
    def test_require_canonical_temp_parent(self):
        self.reject("admission","!tmp.equals(game.getParentFile())","false")
    def test_require_exact_profile_basename(self):
        self.reject("admission","!NAME.equals(game.getName())","false")
    def test_reject_normal_minecraft_profile(self):
        self.reject("admission",'USER="R307Offline"','USER="regular-account"')
    def test_unique_real_source_guard(self):
        self.reject("preview","R1032PlayerScreenCiAdmission.check(",
                    "alwaysAdmitted(",scoped=True)
    def test_cannot_reuse_item_ci(self):
        self.reject("preview","R1022_REAL_PLAYER_CI||R861_REAL_ITEM_CI",
                    "R1022_REAL_PLAYER_CI||false",scoped=True)
    def test_cannot_skip_native_source_phases(self):
        self.reject("preview","R304_ENTITY_RENDER,R305_SOURCE_PHASES",
                    "R304_ENTITY_RENDER,false",scoped=True)
    def test_separate_r307_screen_projection_required(self):
        self.reject("preview","R306_LOCAL_WORLD_TEST,R307_SOURCE_SCREEN",
                    "R306_LOCAL_WORLD_TEST,false",scoped=True)
    def test_unadmitted_player_cannot_start(self):
        self.reject("preview","if(!accepted.admitted)",
                    "if(false)",scoped=True)
    def test_live_game_must_await_admission(self):
        self.reject("driver",
                    'await_marker "R1032_EXACT_R300_SCREEN_CI_ADMISSION status=PASS"',
                    'echo "mock screen gate"')
    def test_java_16383_negative_flag_masks_required(self):
        self.reject("smoke","for(int flags=0;flags<16384;flags++)",
                    "for(int flags=0;flags<16;flags++)")
    def test_java_canonical_path_rejection_required(self):
        self.reject("admission","!game.isDirectory()","false")
    def test_real_gl_workflow_remains_required(self):
        self.reject("workflow",
                    "R1029 native PlayerESP event7 projected visible rect and 64 actual GL frames",
                    "R1029 skip game")
    def test_exact_admission_can_not_be_claimed_original_runtime(self):
        src=dict(self.good)
        src["preview"]+= "\noriginalCommercialRenderer=VERIFIED\n"
        self.assertTrue(audit(src))


if __name__=="__main__":
    unittest.main()
