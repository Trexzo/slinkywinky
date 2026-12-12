"""R1055: executable offline tests for strictly Maven-network-only Gradle retries.

The mock named gradle is local and temporary. No real Minecraft,
JNI, external Maven or native source is mocked in runtime acceptance.
"""
from pathlib import Path
import os
import subprocess
import tempfile
import unittest

ROOT=Path(__file__).resolve().parents[1]
SCRIPT=ROOT/"tools/run_r1055_gradle_network_retry.sh"
MOCK=r"""#!/usr/bin/env python3
import os,sys
from pathlib import Path
counter=Path(os.environ['R1055_SELFTEST_COUNTER'])
count=int(counter.read_text())+1 if counter.exists() else 1
counter.write_text(str(count))
kind=os.environ['R1055_SELFTEST_CASE']
if kind=='transient_once' and count>=2:
    print('MOCK_GRADLE_SUCCESS_ON_SECOND_ATTEMPT')
    sys.exit(0)
if kind=='always_success':
    print('MOCK_GRADLE_FIRST_ATTEMPT_OK')
    sys.exit(0)
if kind=='compile_fail':
    print('error: cannot find symbol in Java source')
    sys.exit(17)
if kind=='non_maven_524':
    print('https://unrelated.invalid/x status code 524')
    sys.exit(18)
if kind=='game_started':
    print('[Client thread/INFO] actual Minecraft game launch begun')
if kind in ('transient_once','exhausted','game_started'):
    print("Could not GET 'https://maven.minecraftforge.net/net/minecraftforge/gradle/ForgeGradle/2.1-SNAPSHOT/maven-metadata.xml'. Received status code 524 from server")
    sys.exit(19)
sys.exit(70)
"""

class MavenOnlyRetry(unittest.TestCase):
    def run_mock(self,kind):
        with tempfile.TemporaryDirectory(prefix="r1055-maven-test-") as root:
            d=Path(root)
            mock=d/"gradle"
            mock.write_text(MOCK,encoding="utf-8")
            mock.chmod(0o755)
            counter=d/"attempts"
            env=os.environ.copy()
            env.update({
                "PATH":str(d)+os.pathsep+env.get("PATH",""),
                "R1055_SELFTEST_COUNTER":str(counter),
                "R1055_SELFTEST_CASE":kind,
            })
            run=subprocess.run(
                ["bash",str(SCRIPT),"--","gradle","--no-daemon","-p",
                 "experimental/forge189","help","--stacktrace"],
                cwd=str(ROOT),env=env,text=True,stdout=subprocess.PIPE,
                stderr=subprocess.STDOUT,timeout=55,check=False)
            return run.returncode,run.stdout,int(counter.read_text()) if counter.exists() else 0

    def test_three_failed_ci_profiles_use_same_strict_wrapper(self):
        origins={
            "build":ROOT/".github/workflows/forge189.yml",
            "screen":ROOT/"tools/run_r1027_real_player_screen.sh",
            "x11":ROOT/"tools/run_r738_x11_input.sh",
        }
        for kind,origin in origins.items():
            source=origin.read_text(encoding="utf-8")
            self.assertIn(
                "bash tools/run_r1055_gradle_network_retry.sh -- gradle --no-daemon",
                source,(kind,str(origin)))
        self.assertIn("timeout --signal=TERM 600s",
                      origins["screen"].read_text(encoding="utf-8"))
        self.assertIn("timeout --signal=TERM 600s",
                      origins["x11"].read_text(encoding="utf-8"))

    def test_ci_does_not_weaken_existing_game_acceptance_markers(self):
        screen=(ROOT/"tools/run_r1027_real_player_screen.sh").read_text(encoding="utf-8")
        x11=(ROOT/"tools/run_r738_x11_input.sh").read_text(encoding="utf-8")
        self.assertIn(
            'await_marker "R1029_REAL_MINECRAFT_189_PLAYER_2D_JNI_GL_CI_PASS"',
            screen)
        self.assertIn(
            'await_marker "R738_REAL_FORGE_X11_GUI_RENDER_EIGHT_FRAMES_CI_PASS"',
            x11)
        self.assertIn(
            "R738_REAL_FORGE_X11_GUI_BUTTON_CALLBACK_ACK",x11)

    def test_exact_source_has_bounded_network_only_retry(self):
        source=SCRIPT.read_text(encoding="utf-8")
        for needle in (
            "for attempt in 1 2 3; do",
            "result=",
            r"maven\.minecraftforge\.net",
            "status code (429|500|502|503|504|524)",
            "game_started=0",
            "R1055_GRADLE_FAILURE_PRESERVED",
            "R1055_MAVEN_TRANSIENT_NETWORK_RETRY",
        ):
            self.assertIn(needle,source)
        self.assertNotIn("|| true",source)

    def test_maven_524_retries_and_can_succeed(self):
        code,log,count=self.run_mock("transient_once")
        self.assertEqual((code,count),(0,2),log)
        self.assertIn("R1055_MAVEN_TRANSIENT_NETWORK_RETRY attempt=1",log)
        self.assertIn("MOCK_GRADLE_SUCCESS_ON_SECOND_ATTEMPT",log)

    def test_nonnetwork_compile_failure_is_not_replayed(self):
        code,log,count=self.run_mock("compile_fail")
        self.assertEqual((code,count),(17,1),log)
        self.assertIn("R1055_GRADLE_FAILURE_PRESERVED",log)
        self.assertNotIn("R1055_MAVEN_TRANSIENT_NETWORK_RETRY",log)

    def test_unrelated_http_524_is_not_replayed(self):
        code,log,count=self.run_mock("non_maven_524")
        self.assertEqual((code,count),(18,1),log)

    def test_started_game_even_if_maven_524_must_not_replay(self):
        code,log,count=self.run_mock("game_started")
        self.assertEqual((code,count),(19,1),log)
        self.assertIn("gameStarted=1",log)

    def test_maven_524_exhaustion_preserves_failure(self):
        code,log,count=self.run_mock("exhausted")
        self.assertEqual((code,count),(19,3),log)
        self.assertIn("R1055_GRADLE_FAILURE_PRESERVED attempt=3",log)

    def test_successful_command_is_not_replayed(self):
        code,log,count=self.run_mock("always_success")
        self.assertEqual((code,count),(0,1),log)

    def test_fail_closed_missing_delimiter(self):
        proc=subprocess.run(["bash",str(SCRIPT),"gradle","help","noop"],
                            cwd=str(ROOT),stdout=subprocess.PIPE,
                            stderr=subprocess.STDOUT,text=True,timeout=5,
                            check=False)
        self.assertEqual(proc.returncode,64)
        self.assertIn("R1055_GRADLE_NETWORK_RETRY_REFUSED",proc.stdout)

if __name__=="__main__":
    unittest.main()
