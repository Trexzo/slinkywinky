#!/usr/bin/env python3
"""R1040: prove all legacy Forge 1.8.9 Mesa/X11 CI package installs use
a stable supported Ubuntu image, not moving ubuntu-latest (26.04).
Run per real-game CI workflow and through executable mutation tests.
This does not claim gameplay, original-client or graphics pixel parity.
"""
from pathlib import Path
import re
import unittest

ROOT=Path(__file__).resolve().parents[1]
PINNED=(
    ".github/workflows/r1024-real-player-esp-jni-gl.yml",
    ".github/workflows/r1029-real-player-screen-jni-gl.yml",
    ".github/workflows/r1035-real-player-source-style-jni-gl.yml",
    ".github/workflows/r780-real-forge-chest-x11.yml",
    ".github/workflows/r875-real-item-esp-jni-gl.yml",
    ".github/workflows/r750-real-forge-x11-gui.yml",
    ".github/workflows/r733-real-forge-no-hurt-cam-gui.yml",
    ".github/workflows/r1043-real-player-style-world-unload-jni.yml",
    ".github/workflows/r1050-real-player-two-world-style-jni.yml",
    ".github/workflows/r1056-real-player-two-palette-style-jni.yml",
)
PKG="sudo apt-get install -y xvfb x11-xserver-utils"
def jobs(text):
    # YAML job headers are always two-space indented and work on plain
    # Python 3 without YAML package or untrusted code execution.
    headers=list(re.finditer(r"(?m)^  ([a-z0-9_-]+):[ ]*$",text))
    for ix,found in enumerate(headers):
        after=headers[ix+1].start() if ix+1<len(headers) else len(text)
        yield found.group(1),text[found.end():after]

def audit(files):
    problems=[]
    for path in PINNED:
        data=files.get(path,"")
        if not data:
            problems.append(path+": missing workflow")
            continue
        selected=[(name,job) for name,job in jobs(data)
                  if PKG in job]
        if len(selected)!=1:
            problems.append(path+": missing or duplicated actual apt-X11 real game job")
            continue
        name,job=selected[0]
        if "    runs-on: ubuntu-24.04" not in job or (
            len(re.findall(r"(?m)^    runs-on: ",job))!=1):
            problems.append(path+": "+name+": no single stable 24.04 CI runner")
        # Reject executable runner selection only. An explanatory
        # comment stating why "ubuntu-latest" is unsafe is not an
        # actual GitHub Actions runner configuration.
        if re.search(r"(?m)^    runs-on: ubuntu-latest\s*$",job):
            problems.append(path+": "+name+": moving 26.04 runner is unsafe")
        if "sudo apt-get update -qq" not in job:
            problems.append(path+": missing real package index refresh")
        # Extract the actual apt command. An explanatory comment mentioning
        # a package cannot satisfy real dependency installation.
        commands=re.findall(r"(?m)^\s+sudo apt-get install -y ([^\n]+)$",job)
        package_names=set(commands[0].split()) if len(commands)==1 else set()
        if not {"xvfb","x11-xserver-utils","libopenal1",
                "libgl1-mesa-dri"}.issubset(package_names):
            problems.append(path+": incomplete actual Mesa/X11/OpenAL apt install")
        if "xvfb-run -a" not in job:
            problems.append(path+": missing real Xvfb game run")
        if "R1040:" not in job:
            problems.append(path+": missing runner compatibility justification")
    return problems

class R1040StableMinecraftGameRunner(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.good={p:(ROOT/p).read_text(encoding="utf-8")
                  for p in PINNED}
    def test_exact_mesa_x11_game_jobs_stably_pinned(self):
        self.assertEqual(audit(self.good),[])
    def mutate(self,path,old,new):
        changed=dict(self.good)
        self.assertIn(old,changed[path])
        changed[path]=changed[path].replace(old,new,1)
        self.assertTrue(audit(changed),(path,old,new))
    def test_item_esp_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[4],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_styled_esp_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[2],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_chest_esp_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[3],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_original_real_3d_player_esp_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[0],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_original_real_2d_player_esp_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[1],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_real_x11_input_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[5],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_real_no_hurt_cam_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[6],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_real_styled_world_unload_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[7],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_two_real_worldclients_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[8],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_two_palette_real_worldclients_ubuntu26_regression_rejected(self):
        self.mutate(PINNED[9],"runs-on: ubuntu-24.04",
                    "runs-on: ubuntu-latest")
    def test_styled_player_injecting_fake_runner_rejected(self):
        self.mutate(PINNED[2],"    runs-on: ubuntu-24.04",
                    "    runs-on: ubuntu-24.04\n    runs-on: ubuntu-latest")
    def test_without_real_minecraft_graphics_rejected(self):
        self.mutate(PINNED[4],"xvfb-run -a","echo skipped-real-render")
    def test_without_real_libopenal_apt_rejected(self):
        self.mutate(PINNED[4],"libxtst6 libopenal1",
                    "libxtst6 libaudio-not-installed")
    def test_without_real_index_refresh_rejected(self):
        self.mutate(PINNED[4],"sudo apt-get update -qq","echo offline")
    def test_without_explanatory_dependency_regression_rejected(self):
        self.mutate(PINNED[2],"R1040:","no-source-compatibility-record:")

if __name__=="__main__":
    unittest.main()
