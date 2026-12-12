"""R1228: keep all feature CI; avoid 49 unrelated PR workflows per commit.

The exhaustive CTest and key real-game checks stay automatic. Specialist
workflows still run on relevant pushes and by manual workflow dispatch.
"""
from pathlib import Path
import re
import unittest

WF=Path(__file__).resolve().parents[1]/".github"/"workflows"
PULL_REQUEST_KEEP={
    "core.yml","native-attach.yml","windows-jni.yml","forge189.yml",
    "original-189-audit.yml","r1205-original-two-class.yml",
    "r750-real-forge-x11-gui.yml","r1024-real-player-esp-jni-gl.yml",
    "r875-real-item-esp-jni-gl.yml","r1050-real-player-two-world-style-jni.yml",
    "r780-real-forge-chest-x11.yml","r733-real-forge-no-hurt-cam-gui.yml",
}
DEDUPE=set("""forge-headless.yml openslinky-reference-audit.yml
r1029-real-player-screen-jni-gl.yml r1035-real-player-source-style-jni-gl.yml
r1043-real-player-style-world-unload-jni.yml r1056-real-player-two-palette-style-jni.yml
r1064-real-player-dynamic-health-jni.yml r1083-original-vanilla-click-counter.yml
r1090-original-click-return-cooldown-jni.yml r1114-original-vanilla-nohit-field-trial.yml
r1130-original-nohit-cpp-shadow.yml r1187-workflow-syntax.yml
r237-clutch-world-sampler.yml r238-clutch-native-observation.yml
r239-clutch-jni-source.yml r242-clutch-reference-selftest.yml
r247-real-pr2-integration.yml r300-esp-snapshot.yml r302-esp-world.yml
r303-native-chest-render.yml r304-entity-render.yml r305-esp-source-phase.yml
r306-player-screen-projection.yml r307-source-player-render.yml
r308-native-player-style.yml r422-candidate-anti-debuff-static.yml
r423-candidate-event18-dispatch.yml r435-real-world-callsite.yml
r436-real-native-world-phase.yml r437-native-event18-field-admission.yml
r438-native-owner-field-action.yml r501-original-gui-subclass.yml
r503-r504-first-party-gui.yml r697-effects-quarantine.yml
r727-no-hurt-cam-gui.yml r765-chest-esp-gui.yml
r789-ci-crash-gl-evidence.yml r820-exact-world-gui-recovery.yml
r850-x11-driver-parser.yml r945-offline-assets-f4-preflight.yml
r985-actual-x11-and-native-item-count.yml""".split())

def triggers(raw):
    lines=raw.splitlines()
    try:
        index=next(i for i,s in enumerate(lines) if s=="on:")
    except StopIteration:
        return set()
    values=set()
    for line in lines[index+1:]:
        if line and not line.startswith((" ","#","\t")):
            break
        m=re.match(r"^  (push|pull_request|workflow_dispatch|schedule|workflow_call):",line)
        if m:values.add(m.group(1))
    return values

class WorkflowFanout(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.all={p.name:triggers(p.read_text(encoding="utf-8"))
                 for p in WF.glob("*.yml")}
    def test_all_workflows_retained(self):
        self.assertGreaterEqual(len(self.all),70)
        self.assertEqual(len(DEDUPE),41)
        self.assertTrue(DEDUPE.issubset(self.all))
    def test_feature_paths_trigger_push_and_manual_full_run(self):
        for name in sorted(DEDUPE):
            with self.subTest(name=name):
                self.assertIn("push",self.all[name])
                self.assertIn("workflow_dispatch",self.all[name])
                self.assertNotIn("pull_request",self.all[name])
    def test_release_and_real_game_pr_checks_stay_automatic(self):
        for name in sorted(PULL_REQUEST_KEEP):
            with self.subTest(name=name):
                self.assertIn("pull_request",self.all[name])
    def test_pr_fanout_is_bounded(self):
        pr={name for name,events in self.all.items()
            if "pull_request" in events}
        for name in pr-PULL_REQUEST_KEEP:
            with self.subTest(name=name):
                self.assertNotIn("push",self.all[name])
        self.assertLessEqual(len(pr),14)
    def test_main_windows_build_produces_package_and_full_ctest(self):
        body=(WF/"native-attach.yml").read_text(encoding="utf-8")
        self.assertIn("ctest --test-dir build-inject -C Release --output-on-failure",body)
        self.assertIn("slinkywinky-standalone-loader-x64-preview",body)
        self.assertIn("SHA256SUMS.txt",body)
        self.assertIn("slinkywinky-injectable-x64-preview.zip.sha256",body)
        self.assertIn("./tools/build_injector_preview_zip.ps1",body)
        script=(WF.parents[1]/"tools"/"build_injector_preview_zip.ps1").read_text(
            encoding="utf-8")
        self.assertIn("Expand-Archive -LiteralPath $archive",script)
        self.assertIn("R1242 nested artifact SHA mismatch",script)
        self.assertIn("R1242_INJECTOR_PREVIEW_ONLY",script)
        self.assertEqual(script.count("Compress-Archive -LiteralPath $items"),1)
        self.assertEqual(script.count("Expand-Archive -LiteralPath $archive"),1)
        self.assertIn("slinkywinky_no_jump_delay.ps1",script)
        self.assertIn("slinkywinky_no_hurt_cam.ps1",script)
if __name__=="__main__":
    unittest.main()
