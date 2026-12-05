#!/usr/bin/env python3
"""R81 acceptance checks. Never calls GitHub, Java, JNI, Attach or Minecraft."""
import importlib.util
import json
import os
from pathlib import Path
import tempfile
import unittest
from unittest.mock import patch

HERE = Path(__file__).resolve().parent
SPEC = importlib.util.spec_from_file_location(
    "original_189_live_render_acceptance",
    HERE / "original_189_live_render_acceptance.py")
harness = importlib.util.module_from_spec(SPEC)
SPEC.loader.exec_module(harness)

P = harness.PREFLIGHT + "\n" + harness.PREFLIGHT_RELEASED + "\n"
C = (harness.RESTORED + "\n" + harness.CALLBACK +
     " owner=synthetic#1\n" + harness.RELEASED + "\n")
W = (harness.RESTORED + "\n" + harness.CALLBACK +
     " owner=synthetic#1\n" + harness.STABLE + "\n" +
     harness.RELEASED + "\n")


O = (harness.RESTORED + "\n" + harness.CALLBACK +
     " owner=synthetic#1\n" + harness.STABLE + "\n" +
     harness.OVERLAY + "\n" + harness.RELEASED + "\n")

M = (harness.RESTORED + "\n" + harness.R92_CALLBACK +
     " owner=synthetic#1\n" + harness.R92_STABLE + "\n" +
     harness.R92_OVERLAY + "\n" + harness.RELEASED + "\n")


R99 = (harness.RESTORED + "\n" + harness.R99_CALLBACK +
       " owner=synthetic#1\n" + harness.R99_STABLE + "\n" +
       harness.R99_RETAINED + "\n" + harness.RELEASED + "\n")


R103 = (harness.RESTORED + "\n" + harness.R103_CALLBACK +
        " owner=synthetic#1\n" + harness.R103_STABLE +
        " attempts=8 current=8 absent=0 invalid=0 changed=0 stable=true"
        " window=exact-original owner=render-thread foreground=0"
        " background=8 refused=0 width=854 height=480\n" + harness.R103_WINDOW + "\n" +
        harness.RELEASED + "\n")


R100 = (harness.RESTORED + "\n"
        + harness.R100_CALLBACK + " accepted=42 owner=synthetic#1\n"
        + harness.R100_STABLE + " attempts=42 current=42 absent=0 "
          "invalid=0 changed=0 stable=true shown=34 actions=4 refused=0 "
          "tab=1 focus=17 preview=1 stop=operator\n"
        + harness.R100_OPERATOR + "\n" + harness.RELEASED + "\n")


V = (harness.RESTORED + "\n" + harness.R93_CALLBACK +
     " owner=synthetic#1\n" + harness.R93_STABLE + "\n" +
     harness.R93_VISIBILITY + "\n" + harness.RELEASED + "\n")


U = (harness.RESTORED + "\n"
     + harness.R94_CALLBACK + " accepted=42 owner=synthetic#1\n"
     + harness.R94_STABLE + " attempts=42 current=42 absent=0 invalid=0 "
       "changed=0 stable=true shown=12 hidden=22 toggles=3 stop=operator\n"
     + harness.R94_VISIBILITY + " frames=42 toggles=3 shown=12 hidden=22 "
       "stop=operator\n" + harness.RELEASED + "\n")


K = (U.replace("toggles=3","toggles=2")
     .replace(harness.R94_VISIBILITY,
              "R95_INPUT_SOURCE_AUDIT keys=2 events=0\n" + harness.R94_VISIBILITY))


R476 = (harness.R476_RESTORED + "\n" +
        harness.R477_PLAYER + "\n" +
        harness.R476_CANARY + "\n" +
        harness.RELEASED + "\n")

R478 = (harness.R478_RESTORED + "\n" +
        harness.R478_ACTION + "\n" +
        harness.RELEASED + "\n")

R482 = (harness.R478_RESTORED + "\n" +
        harness.R482_ACTION + "\n" +
        harness.RELEASED + "\n")


class ReceiptChecks(unittest.TestCase):
    def test_r482_eight_frame_source_operator_receipts_are_strict(self):
        option="--no-hurt-cam-render-action=8"
        self.assertEqual(len(harness.STAGES["eight-frame"]),4)
        self.assertEqual(harness.STAGES["eight-frame"][-1][0],option)
        self.assertEqual(len(harness.validate_receipt(option,R482)),3)
        harness.validate_loader_receipt(option,123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-no-hurt-cam-action-r482\n")
        for invalid in (
            R482.replace(harness.R478_RESTORED,""),
            R482.replace(harness.R482_ACTION,""),
            R482.replace("entered=8","entered=7"),
            R482.replace("paired=8","paired=7"),
            R482.replace("restored=exact","restored=unverified"),
            R482.replace("source=ave.h:bew.pr.av","source=ave.h:bew.pr.aa"),
            R482.replace(harness.R482_ACTION,harness.R482_ACTION+"_FAKE"),
            R482.replace(harness.R482_ACTION,
                         harness.R482_ACTION+"\n"+harness.R482_ACTION),
            R482.replace(harness.R478_RESTORED+"\n"+harness.R482_ACTION,
                         harness.R482_ACTION+"\n"+harness.R478_RESTORED),
            R482.replace(harness.R482_ACTION+"\n"+harness.RELEASED,
                         harness.RELEASED+"\n"+harness.R482_ACTION),
            R482+R482,
            R482+"R478_OLD_PLAYER_RESTORE_UNCERTAIN_NO_DETACH\n",
            R482+"R478_ORIGINAL_NO_HURT_CAM_ACTION_UNVERIFIED\n",
            R482+"R478_ORIGINAL_RENDERER_RESTORE_UNCERTAIN\n",
            R482+"R478_CLEANUP_WORKER_UNAVAILABLE_NO_DETACH\n",
            R482+"Exception in thread main\n",
        ):
            self.assertNotEqual(invalid,R482,
                "R482 invalid receipt fixture did not change")
            with self.subTest(invalid=invalid),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(option,invalid)
        for other,log in (
            (option,R478),
            (option,R476),
            ("--no-hurt-cam-render-action=1",R482),
            ("--no-hurt-cam-render-canary=8",R482),
        ):
            with self.subTest(mode=other),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(other,log)
        # Native loader mode acknowledgement is not original game
        # evidence and must have the identical PID + exact R482 mode.
        with self.assertRaises(harness.ReceiptError):
            harness.validate_loader_receipt(option,123,
                "ATTACH_RESULT=SUCCESS pid=123 mode=render-no-hurt-cam-action-r478\n")
        self.assertEqual(harness.run([
            "--loader","unused","--jdk8","unused","--pid","123",
            "--target-stdout-log","unused","--mode","eight-frame"]),0)

    def test_r478_operator_one_frame_action_evidence_fails_closed(self):
        option="--no-hurt-cam-render-action=1"
        self.assertEqual(len(harness.STAGES["action-trial"]),4)
        self.assertEqual(harness.STAGES["action-trial"][-1][0],option)
        self.assertEqual(len(harness.validate_receipt(option,R478)),3)
        harness.validate_loader_receipt(option,123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-no-hurt-cam-action-r478\n")
        # A previous PASS from a read-only canary is not an action receipt;
        # the operator must also see a distinct exact fresh target-JVM line.
        for invalid in (
            R478.replace(harness.R478_RESTORED,""),
            R478.replace(harness.R478_ACTION,""),
            R478.replace("entered=1","entered=0"),
            R478.replace("paired=1","paired=0"),
            R478.replace("restored=exact","restored=uncertain"),
            R478.replace("source=ave.h:bew.pr.av","source=ave.h:bew.pr.ax"),
            R478.replace(harness.R478_ACTION,harness.R478_ACTION+"_FAKE"),
            R478.replace(harness.R478_RESTORED,
                         harness.R478_RESTORED+"_FAKE"),
            R478.replace(harness.R478_RESTORED+"\n"+harness.R478_ACTION,
                         harness.R478_ACTION+"\n"+harness.R478_RESTORED),
            R478.replace(harness.R478_ACTION+"\n"+harness.RELEASED,
                         harness.RELEASED+"\n"+harness.R478_ACTION),
            R478.replace(harness.R478_ACTION,
                         harness.R478_ACTION+"\n"+harness.R478_ACTION),
            R478+R478,
            R478+"R478_OLD_PLAYER_RESTORE_UNCERTAIN_NO_DETACH\n",
            R478+"R478_ORIGINAL_RENDERER_RESTORE_UNCERTAIN\n",
            R478+"R478_ORIGINAL_NO_HURT_CAM_ACTION_UNVERIFIED\n",
            R478+"R478_CLEANUP_WORKER_UNAVAILABLE_NO_DETACH\n",
            R478+"ATTACH_RESULT=SUCCESS pid=123\n",
        ):
            self.assertNotEqual(invalid,R478,"R478 negative control unchanged")
            with self.subTest(invalid=invalid),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(option,invalid)
        for other,log in (
            ("--no-hurt-cam-render-canary=8",R478),
            ("--render-callback=8",R478),
            (option,R476),
            (option,C),
        ):
            with self.subTest(mode=other),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(other,log)
        # The supervised CLI defaults to plan-only; no automatic original
        # JVM Attach or synthetic action permission is permitted.
        self.assertEqual(harness.run([
            "--loader","unused","--jdk8","unused","--pid","123",
            "--target-stdout-log","unused","--mode","action-trial"]),0)

    def test_r476_readonly_canary_receipts_are_strict_and_ordered(self):
        option="--no-hurt-cam-render-canary=8"
        self.assertEqual(len(harness.STAGES["canary"]),3)
        self.assertEqual(harness.STAGES["canary"][-1][0],option)
        self.assertEqual(len(harness.validate_receipt(option,R476)),4)
        harness.validate_loader_receipt(option,123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-no-hurt-cam-canary-r476\n")
        for invalid in (
            R476.replace(harness.R476_RESTORED,""),
            R476.replace(harness.R476_CANARY,""),
            R476.replace(harness.R477_PLAYER,""),
            R476.replace("enter=8 exit=8","enter=8 exit=7"),
            R476.replace("source=ave.h:bew.pr.av",
                         "source=ave.h:bew.pr.ax"),
            R476.replace(harness.R477_PLAYER,
                         harness.R477_PLAYER+"_FAKE"),
            R476.replace(harness.R477_PLAYER,
                         harness.R477_PLAYER+"\n"+harness.R477_PLAYER),
            R476.replace(harness.R477_PLAYER+"\n"+harness.R476_CANARY,
                         harness.R476_CANARY+"\n"+harness.R477_PLAYER),
            R476.replace("entered=8","entered=7"),
            R476.replace("paired=8","paired=7"),
            R476.replace("fieldWrites=0","fieldWrites=1"),
            R476.replace("moduleActions=0","moduleActions=1"),
            R476.replace(harness.R476_CANARY,harness.R476_CANARY+"_FAKE"),
            R476.replace(harness.R476_RESTORED,
                         harness.R476_RESTORED+"_FAKE"),
            R476.replace(harness.R476_RESTORED+"\n"+harness.R477_PLAYER,
                         harness.R477_PLAYER+"\n"+harness.R476_RESTORED),
            R476.replace(harness.R476_CANARY+"\n"+harness.RELEASED,
                         harness.RELEASED+"\n"+harness.R476_CANARY),
            R476.replace(harness.R476_CANARY,
                         harness.R476_CANARY+"\n"+harness.R476_CANARY),
            R476+R476,
            R476+"R476_ORIGINAL_RENDERER_RESTORE_UNCERTAIN\n",
            R476+"R476_ORIGINAL_RENDER_CANARY_UNVERIFIED\n",
            R476+"ATTACH_RESULT=SUCCESS pid=123\n",
        ):
            # A negative test which silently produces the original valid
            # sample proves nothing. Fail before checking the classifier.
            self.assertNotEqual(invalid,R476,
                "R477 invalid fixture must mutate the complete receipt")
            with self.subTest(invalid=invalid),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(option,invalid)
        for other,log in (
            ("--render-callback=8",R476),
            ("--render-context=8",R476),
            (option,C),
        ):
            with self.subTest(mode=other),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(other,log)
        # Default is PLAN ONLY; no local JVM or game Attach is permitted.
        self.assertEqual(harness.run([
            "--loader","unused","--jdk8","unused","--pid","123",
            "--target-stdout-log","unused","--mode","canary"]),0)

    @unittest.skipUnless(os.name=="nt", "R95 actual Win32 focus gate requires Windows")
    def test_r95_sendinput_refuses_process_without_original_game_window(self):
        from windows_r95_scoped_insert import send_isolated_insert
        with tempfile.TemporaryDirectory() as temporary:
            root=Path(temporary)
            game=root/"game"
            game.mkdir()
            (game/"options.txt").write_text("fullscreen:false\\n",encoding="ascii")
            # The Python test process is NOT an original Minecraft 1.8.9
            # window. No SendInput is permitted under any circumstances.
            with self.assertRaisesRegex(RuntimeError,
                                        "window not uniquely identified"):
                send_isolated_insert(os.getpid(),root)

    def test_r95_insert_source_receipt_and_sandbox_binding_collision(self):
        self.assertEqual(len(harness.validate_receipt("--render-visibility=manual",K)),5)
        for modified in (
            K.replace("keys=2","keys=1"),
            K.replace("events=0","events=1"),
            K.replace("R95_INPUT_SOURCE_AUDIT","R95_INPUT_SOURCE_FAKED"),
        ):
            self.assertNotEqual(modified,K)
        from windows_r95_scoped_insert import check_offline_insert_collision
        with tempfile.TemporaryDirectory() as root:
            folder=Path(root)/"game"
            folder.mkdir()
            options=folder/"options.txt"
            options.write_text("key_key.jump:210\n",encoding="utf-8")
            with self.assertRaises(RuntimeError):
                check_offline_insert_collision(Path(root))
            options.write_text("key_key.jump:57\n",encoding="utf-8")
            check_offline_insert_collision(Path(root))

    def test_r94_manual_exact_dynamic_counters_and_fake_receipt_refusal(self):
        self.assertEqual(len(harness.validate_receipt("--render-visibility=manual",U)),5)
        harness.validate_loader_receipt(
            "--render-visibility=manual",123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-manual-r94\n")
        for incorrect in (
            U.replace(" accepted=42 "," accepted=43 "),
            U.replace(" attempts=42 "," attempts=43 "),
            U.replace(" current=42 "," current=43 "),
            U.replace(" shown=12 "," shown=13 "),
            U.replace(" hidden=22 "," hidden=23 "),
            U.replace(" toggles=3 "," toggles=1 "),
            U.replace(" stop=operator"," stop=limit"),
            U.replace(harness.R94_VISIBILITY, "R94_OPERATOR_VISIBILITY_UNVERIFIED"),
            U.replace(harness.R94_VISIBILITY,harness.R94_VISIBILITY+"_FAKE"),
            U.replace(harness.R94_STABLE+" attempts=42",
                      harness.R94_STABLE+" attempts=2048"),
            U+U,
            U+"R94_WGL_CONTEXT_UNVERIFIED\n",
        ):
            with self.subTest(bad=incorrect),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt("--render-visibility=manual",incorrect)
        for mode,log in (
            ("--render-visibility=manual",V),
            ("--render-visibility=72",U),
            ("--render-overlay=72",U),
        ):
            with self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(mode,log)

    def test_r93_show_hide_show_receipts_are_ordered_and_fail_closed(self):
        self.assertEqual(len(harness.validate_receipt("--render-visibility=72",V)),5)
        harness.validate_loader_receipt(
            "--render-visibility=72",123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-visibility-r93\n")
        for forged in (
            V.replace(harness.R93_VISIBILITY,""),
            V.replace("shown=48","shown=49"),
            V.replace("hidden=16","hidden=15"),
            V.replace("current=72","current=71"),
            V.replace("accepted=72","accepted=73"),
            V.replace(harness.R93_VISIBILITY,harness.R93_VISIBILITY+"_FAKE"),
            V.replace(harness.R93_STABLE+"\n"+harness.R93_VISIBILITY,
                      harness.R93_VISIBILITY+"\n"+harness.R93_STABLE),
            V.replace(harness.R93_VISIBILITY,
                      harness.R93_VISIBILITY+"\n"+harness.R93_VISIBILITY),
            V+V,
            V+"R93_WGL_CONTEXT_UNVERIFIED\n",
            V+"R93_MENU_VISIBILITY_UNVERIFIED\n",
        ):
            with self.subTest(forged=forged),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt("--render-visibility=72",forged)
        for mode,log in (
            ("--render-visibility=72",M),
            ("--render-visibility=72",O),
            ("--render-overlay=72",V),
            ("--render-overlay=8",V),
        ):
            with self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(mode,log)

    def test_r103_exact_original_render_window_audit_receipts(self):
        self.assertEqual(len(harness.validate_receipt("--render-window-audit=8",R103)),5)
        self.assertEqual(len(harness.STAGES["window"]),4)
        harness.validate_loader_receipt("--render-window-audit=8",123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-window-audit-r103\n")
        for invalid in (
            R103.replace("foreground=0","foreground=1"),
            R103.replace("background=8","background=7"),
            R103.replace("width=854","width=9000"),
            R103.replace("height=480","height=100"),
            R103.replace("height=480","height=480_FAKE"),
            R103.replace("current=8","current=7"),
            R103.replace("invalid=0","invalid=1"),
            R103.replace("stable=true","stable=false"),
            R103.replace("refused=0","refused=1"),
            R103.replace("owner=render-thread","owner=unsafe"),
            R103.replace("accepted=8","accepted=9"),
            R103.replace("owner=synthetic#1","owner=synthetic#0"),
            R103.replace(harness.R103_WINDOW,""),
            R103.replace(harness.R103_WINDOW,
                         harness.R103_WINDOW+"_FAKE"),
            R103.replace(harness.R103_STABLE+" attempts=8",
                         harness.R103_STABLE+" attempts=80"),
            R103.replace(harness.R103_WINDOW,
                         harness.R103_WINDOW+"\n"+harness.R103_WINDOW),
            R103.replace(harness.R103_STABLE,
                         "R101_WGL_CONTEXT_UNVERIFIED"),
            R103+harness.R103_WINDOW+"\n",
            R103+R103,
        ):
            with self.subTest(invalid=invalid),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt("--render-window-audit=8",invalid)
        for mode,record in (
            ("--render-window-audit=8",R100),
            ("--render-context=8",R103),
            ("--render-menu=operator",R103),
        ):
            with self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(mode,record)

    def test_r100_true_external_operator_receipt_and_negative_controls(self):
        self.assertEqual(len(harness.validate_receipt("--render-menu=operator",R100)),5)
        self.assertEqual(len(harness.STAGES["operator"]),7)
        harness.validate_loader_receipt(
            "--render-menu=operator",123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-menu-r100\n")
        for invalid in (
            R100.replace("accepted=42","accepted=43"),
            R100.replace("attempts=42","attempts=43"),
            R100.replace("current=42","current=43"),
            R100.replace("shown=34","shown=35"),
            R100.replace("actions=4","actions=3"),
            R100.replace("refused=0","refused=1"),
            R100.replace("tab=1","tab=0"),
            R100.replace("focus=17","focus=18"),
            R100.replace("preview=1","preview=0"),
            R100.replace("stop=operator","stop=limit"),
            R100.replace(harness.R100_OPERATOR,
                         harness.R100_OPERATOR+"_FAKE"),
            R100.replace(harness.R100_STABLE+" attempts=42",
                         harness.R100_STABLE+" attempts=2048"),
            R100.replace(harness.R100_OPERATOR,
                         harness.R100_OPERATOR+"\n"+harness.R100_OPERATOR),
            R100.replace(harness.R100_STABLE+" attempts=42",
                         "R100_WGL_CONTEXT_UNVERIFIED attempts=42"),
            R100+R100,
            R100+"R100_OPERATOR_MENU_UNVERIFIED\n",
        ):
            with self.subTest(invalid=invalid),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt("--render-menu=operator",invalid)
        for mode,log in (
            ("--render-menu=operator",M),
            ("--render-retained=72",R100),
            ("--render-visibility=manual",R100),
        ):
            with self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(mode,log)
        # These are *external* operator actions, not JVM-internal R99 scripts.
        self.assertEqual([a for a,_ in harness.STAGES["operator"]][-1],
                         "--render-menu=operator")

    def test_r99_pinned_retained_64_frame_local_navigation_receipts(self):
        self.assertEqual(len(harness.validate_receipt("--render-retained=72",R99)),5)
        harness.validate_loader_receipt(
            "--render-retained=72",123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-retained-r99\n")
        self.assertEqual(len(harness.STAGES["retained"]),6)
        for invalid in (
            R99.replace(harness.R99_RETAINED,""),
            R99.replace("accepted=72","accepted=8"),
            R99.replace("frames=64","frames=63"),
            R99.replace("actions=4","actions=3"),
            R99.replace("tab=1","tab=0"),
            R99.replace("focus=17","focus=1"),
            R99.replace("retained=true","retained=false"),
            R99.replace("current=72","current=71"),
            R99.replace("invalid=0","invalid=1"),
            R99.replace(harness.R99_RETAINED,harness.R99_RETAINED+"_FAKE"),
            R99.replace(harness.R99_STABLE+"\n"+harness.R99_RETAINED,
                        harness.R99_RETAINED+"\n"+harness.R99_STABLE),
            R99.replace(harness.R99_RETAINED,
                        harness.R99_RETAINED+"\n"+harness.R99_RETAINED),
            R99+R99,
            R99+"R99_RETAINED_MENU_UNVERIFIED\n",
            R99+"R99_WGL_CONTEXT_UNVERIFIED\n",
        ):
            with self.subTest(invalid=invalid),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt("--render-retained=72",invalid)
        for mode,log in (
            ("--render-retained=72",M),
            ("--render-overlay=72",R99),
            ("--render-visibility=manual",R99),
        ):
            with self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(mode,log)

    def test_r92_exact_72_callback_64_frame_receipts_and_negative_controls(self):
        self.assertEqual(len(harness.validate_receipt("--render-overlay=72",M)),5)
        harness.validate_loader_receipt(
            "--render-overlay=72",123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-overlay-r92\n")
        for invalid in (
            M.replace(harness.R92_OVERLAY,""),
            M.replace("accepted=72","accepted=8"),
            M.replace("frames=64","frames=63"),
            M.replace("current=72","current=71"),
            M.replace("invalid=0","invalid=1"),
            M.replace("stable=true","stable=false"),
            M.replace(harness.R92_OVERLAY,harness.R92_OVERLAY+"_FAKE"),
            M.replace(harness.R92_STABLE+"\n"+harness.R92_OVERLAY,
                      harness.R92_OVERLAY+"\n"+harness.R92_STABLE),
            M.replace(harness.R92_OVERLAY,
                      harness.R92_OVERLAY+"\n"+harness.R92_OVERLAY),
            M + M,
            M + "R92_WGL_CONTEXT_UNVERIFIED\n",
            M + "R92_MULTIFRAME_OVERLAY_UNVERIFIED\n",
        ):
            with self.subTest(invalid=invalid),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt("--render-overlay=72",invalid)
        for option,log in (
            ("--render-overlay=72",O),
            ("--render-overlay=8",M),
            ("--render-context=8",M),
        ):
            with self.assertRaises(harness.ReceiptError):
                harness.validate_receipt(option,log)

    def test_r91_overlay_receipts_are_fresh_strict_and_separate(self):
        self.assertEqual(len(harness.validate_receipt("--render-overlay=8",O)),5)
        for malformed in (
            O.replace(harness.OVERLAY,""),
            O.replace(harness.OVERLAY,harness.OVERLAY+"_FAKE"),
            O.replace(harness.OVERLAY,harness.OVERLAY.replace("frames=1","frames=2")),
            O.replace(harness.STABLE+"\n"+harness.OVERLAY,
                      harness.OVERLAY+"\n"+harness.STABLE),
            O+O,
            O.replace(harness.OVERLAY,harness.OVERLAY+"\n"+
                      harness.OVERLAY),
            O+"R91_RENDER_OVERLAY_UNVERIFIED\n",
        ):
            with self.subTest(log=malformed),self.assertRaises(harness.ReceiptError):
                harness.validate_receipt("--render-overlay=8",malformed)
        with self.assertRaises(harness.ReceiptError):
            harness.validate_receipt("--render-context=8",O)
        with self.assertRaises(harness.ReceiptError):
            harness.validate_receipt("--render-overlay=8",W)
        harness.validate_loader_receipt(
            "--render-overlay=8",123,
            "ATTACH_RESULT=SUCCESS pid=123 mode=render-overlay-r91\n")

    def test_valid_stages(self):
        self.assertEqual(len(harness.validate_receipt("--render-preflight",P)),2)
        self.assertEqual(len(harness.validate_receipt("--render-callback=8",C)),3)
        self.assertEqual(len(harness.validate_receipt("--render-context=8",W)),4)

    def test_exact_stdout_receipt_lines_resist_prefix_and_suffix_collisions(self):
        wrong = [
            ("--render-preflight",P.replace("PREFLIGHT_PASS","PREFLIGHT_PASS_FAKE")),
            ("--render-preflight","[INFO] "+P),
            ("--render-preflight","fake"+P),
            ("--render-callback=8",C.replace("accepted=8","accepted=80")),
            ("--render-callback=8",C.replace("accepted=8","accepted=8x")),
            ("--render-callback=8",C.replace("owner=synthetic#1","owner=synthetic")),
            ("--render-callback=8",C.replace("owner=synthetic#1","owner=synthetic#0")),
            ("--render-callback=8",C.replace(
                harness.RESTORED,harness.RESTORED+"_FAKE")),
            ("--render-callback=8",C.replace(
                harness.RELEASED,harness.RELEASED+"_FAKE")),
            ("--render-context=8",W.replace("stable=true","stable=trueee")),
            ("--render-context=8",W.replace("current=8","current=80")),
            ("--render-context=8",W.replace("changed=0","changed=00")),
        ]
        for option, log in wrong:
            with self.subTest(option=option, log=log):
                with self.assertRaises(harness.ReceiptError):
                    harness.validate_receipt(option,log)

    def test_conflicting_fake_receipt_even_after_true_receipt_is_denied(self):
        for option, good, counterfeit in [
            ("--render-preflight",P,"noise "+harness.PREFLIGHT+"\n"),
            ("--render-callback=8",C,harness.CALLBACK+"0 owner=bad#5\n"),
            ("--render-context=8",W,harness.STABLE+"_TRAILING\n")
        ]:
            with self.subTest(option=option):
                with self.assertRaises(harness.ReceiptError):
                    harness.validate_receipt(option,good+counterfeit)

    def test_windows_crlf_and_owner_with_spaces_are_accepted(self):
        callback=C.replace("synthetic#1","Client thread#23")
        for option,log in [
            ("--render-preflight",P),("--render-callback=8",callback),
            ("--render-context=8",W.replace("synthetic#1","Client thread#23"))
        ]:
            with self.subTest(option=option):
                self.assertEqual(
                    tuple(harness.STAGES["context"][
                        ("--render-preflight","--render-callback=8","--render-context=8").index(option)
                    ][1]),
                    harness.validate_receipt(option,log.replace("\n","\r\n")))

    def test_old_or_partial_receipts_never_pass(self):
        for option, text in [
            ("--render-preflight",""),
            ("--render-preflight",harness.PREFLIGHT+"\n"),
            ("--render-preflight",harness.PREFLIGHT_RELEASED+"\n"),
            ("--render-preflight",harness.PREFLIGHT_RELEASED+"\n"+harness.PREFLIGHT+"\n"),
            ("--render-callback=8",harness.RESTORED+"\n"),
            ("--render-callback=8",harness.CALLBACK+"\n"),
            ("--render-context=8",C),
            ("--render-context=8",harness.STABLE),
            ("--render-context=8",harness.RESTORED+"\n"+harness.STABLE),
            ("--render-callback=8",harness.RESTORED+"\n"+harness.CALLBACK+"\n"),
            ("--render-context=8",harness.RESTORED+"\n"+harness.CALLBACK+"\n"+harness.STABLE+"\n"),
            ("--render-callback=8",harness.RELEASED+"\n"+harness.RESTORED+"\n"+harness.CALLBACK+"\n"),
            ("--render-context=8",harness.RELEASED+"\n"+harness.RESTORED+"\n"+harness.CALLBACK+"\n"+harness.STABLE+"\n"),
            ("--render-preflight",P+P),
            ("--render-callback=8",C+C),
            ("--render-context=8",W+W)
        ]:
            with self.subTest(option=option,text=text):
                with self.assertRaises(harness.ReceiptError):
                    harness.validate_receipt(option,text)

    def test_overlapping_diagnostic_stages_do_not_count_as_fresh_proof(self):
        for option, text in [
            ("--render-preflight",P+C),
            ("--render-callback=8",P+C),
            ("--render-context=8",P+W)
        ]:
            with self.subTest(option=option):
                with self.assertRaises(harness.ReceiptError):
                    harness.validate_receipt(option,text)

    def test_negative_target_markers_win_over_positive(self):
        for bad in harness.NEGATIVE:
            with self.subTest(bad=bad):
                with self.assertRaises(harness.ReceiptError):
                    harness.validate_receipt("--render-context=8",W+bad+"\n")

    def test_loader_receipt_must_match_exact_pid_and_diagnostic_mode(self):
        for option in ("--render-preflight","--render-callback=8",
                       "--render-context=8"):
            valid=("ATTACH_RESULT=SUCCESS pid=123 mode="+
                   harness.LOADER_MODES[option]+"\n")
            harness.validate_loader_receipt(option,123,valid)
            invalid=[
                valid.replace("pid=123 ","pid=1234 "),
                valid.replace("pid=123 ","pid=12 "),
                valid.replace("SUCCESS","FAIL"),
                valid.replace("mode="+harness.LOADER_MODES[option],
                              "mode=some-other-diagnostic"),
                valid+"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n",
                "noise "+valid,
                valid.replace("\n"," trailing text\n"),
                valid.replace("pid=123 ","pid=123x "),
            ]
            for output in invalid:
                with self.subTest(option=option,output=output):
                    with self.assertRaises(harness.ReceiptError):
                        harness.validate_loader_receipt(option,123,output)

    def test_external_attach_receipt_cannot_substitute_target_log(self):
        with self.assertRaises(harness.ReceiptError):
            harness.validate_receipt("--render-callback=8",
                                     C+"ATTACH_RESULT=SUCCESS pid=123\n")

    def test_only_one_original_vanilla_main(self):
        self.assertEqual(
            harness.check_target_listing(
                "123 net.minecraft.client.main.Main [minecraft-candidate]\n",123),
            "net.minecraft.client.main.Main [minecraft-candidate]")
        for listing,pid in [
            ("123 net.minecraft.client.main.Main\n",124),
            ("",123),
            ("123 net.minecraft.client.main.Main\n456 net.minecraft.client.main.Main\n",123),
            ("123 GradleStart\n",123),
            ("123 net.minecraft.client.main.MainMalicious\n",123),
            ("123 net.minecraft.client.main.Main\n456 GradleStart\n",123),
            ("123 net.minecraft.client.main.Main\n456 net.minecraft.launchwrapper.Launch\n",123)
        ]:
            with self.subTest(listing=listing):
                with self.assertRaises(harness.ReceiptError):
                    harness.check_target_listing(listing,pid)

    def test_only_appended_bytes_count(self):
        with tempfile.TemporaryDirectory() as folder:
            log=Path(folder)/"stdout.log"
            log.write_bytes((P+C).encode())
            baseline=log.stat().st_size
            with log.open("ab") as stream:
                stream.write(W.encode())
            self.assertEqual(harness.read_appended(log,baseline),W)
            self.assertEqual(len(harness.validate_receipt(
                "--render-context=8",harness.read_appended(log,baseline))),4)
            log.write_text("rotated",encoding="utf-8")
            with self.assertRaises(harness.ReceiptError):
                harness.read_appended(log,baseline)

    def test_target_stdout_evidence_window_is_bounded(self):
        with tempfile.TemporaryDirectory() as folder:
            log=Path(folder)/"target-stdout.log"
            log.write_bytes(b"x"*(harness.MAX_STAGE_STDOUT_BYTES+1))
            with self.assertRaises(harness.ReceiptError):
                harness.read_appended(log,0)

    def test_replaced_log_with_larger_stale_receipts_is_denied(self):
        with tempfile.TemporaryDirectory() as folder:
            log=Path(folder)/"stdout.log"
            replacement=Path(folder)/"replacement.log"
            log.write_text(P,encoding="utf-8")
            original=log.stat()
            replacement.write_text(P+C+W,encoding="utf-8")
            replacement.replace(log)
            with self.assertRaises(harness.ReceiptError):
                harness.read_appended(log,original.st_size,original)

    @unittest.skipUnless(os.name=="nt", "R82 simulated --execute requires Windows")
    def test_execute_mocked_three_stage_acceptance_emits_sanitized_report(self):
        # Mock ONLY the external loader process; do not start a JVM or game.
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            report=root/"r82-evidence.json"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                self.assertNotIn("SLINKYWINKY_ATTACH_TEST",kwargs["env"])
                self.assertNotIn("SLINKYWINKY_EXPERIMENTAL_HOOK",kwargs["env"])
                self.assertEqual(cmd[0],str(loader.resolve()))
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                self.assertEqual(cmd[1],"attach")
                self.assertEqual(cmd[2],"123")
                option=cmd[-1]
                attached.append(option)
                stage={"--render-preflight":P,
                       "--render-callback=8":C,
                       "--render-context=8":W}[option]
                with log.open("a",encoding="utf-8") as output:
                    output.write(stage)
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            with patch.object(harness,"process_birth_token",return_value=8123456789), \
                 patch.object(harness,"verify_original_client_jar",return_value=(1,2,3,4)), \
                 patch.object(harness.subprocess,"run",side_effect=fake):
                result=harness.run([
                    "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                    "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                    "--mode","context","--execute","--report",str(report)])
            self.assertEqual(result,0)
            self.assertEqual(attached,
                             ["--render-preflight","--render-callback=8",
                              "--render-context=8"])
            data=json.loads(report.read_text(encoding="utf-8"))
            self.assertEqual(len(data["stages"]),3)
            self.assertFalse(data["visual_game_acceptance"])
            self.assertFalse(data["in_game_menu_verified"])
            self.assertNotIn("pointer",report.read_text(encoding="utf-8"))

    @unittest.skipUnless(os.name=="nt", "R91 synthetic overlay requires Windows")
    def test_r91_four_stage_overlay_attach_gate_and_receipts(self):
        # Fully simulated Attach and JVM stdout: NEVER start Minecraft.
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            report=root/"r91-evidence.json"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                self.assertNotIn("SLINKYWINKY_ATTACH_TEST",kwargs["env"])
                self.assertNotIn("SLINKYWINKY_EXPERIMENTAL_HOOK",kwargs["env"])
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_OVERLAY"),"1")
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                self.assertEqual(cmd[1],"attach")
                self.assertEqual(cmd[2],"123")
                option=cmd[-1]
                attached.append(option)
                stage={"--render-preflight":P,
                       "--render-callback=8":C,
                       "--render-context=8":W,
                       "--render-overlay=8":O}[option]
                with log.open("a",encoding="utf-8") as output:
                    output.write(stage)
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            with patch.object(harness,"process_birth_token",return_value=81), \
                 patch.object(harness,"verify_original_client_jar",return_value=(1,2,3,4)), \
                 patch.object(harness.subprocess,"run",side_effect=fake):
                result=harness.run([
                    "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                    "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                    "--mode","overlay","--execute","--report",str(report)])
            self.assertEqual(result,0)
            self.assertEqual(attached,
                             ["--render-preflight","--render-callback=8",
                              "--render-context=8","--render-overlay=8"])
            data=json.loads(report.read_text(encoding="utf-8"))
            self.assertEqual(len(data["stages"]),4)
            self.assertEqual(data["stages"][-1]["mode"],"--render-overlay=8")
            self.assertFalse(data["visual_game_acceptance"])
            self.assertFalse(data["in_game_menu_verified"])

    @unittest.skipUnless(os.name=="nt", "R92 synthetic multiframe requires Windows")
    def test_r92_five_stage_multiframe_attach_gate_and_receipts(self):
        # Fully simulated Attach and JVM stdout: NEVER start Minecraft.
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            report=root/"r92-evidence.json"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                self.assertNotIn("SLINKYWINKY_ATTACH_TEST",kwargs["env"])
                self.assertNotIn("SLINKYWINKY_EXPERIMENTAL_HOOK",kwargs["env"])
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_OVERLAY"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_MULTIFRAME"),"1")
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                self.assertEqual(cmd[1],"attach")
                self.assertEqual(cmd[2],"123")
                option=cmd[-1]
                attached.append(option)
                stage={"--render-preflight":P,
                       "--render-callback=8":C,
                       "--render-context=8":W,
                       "--render-overlay=8":O,
                       "--render-overlay=72":M}[option]
                with log.open("a",encoding="utf-8") as output:
                    output.write(stage)
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            with patch.object(harness,"process_birth_token",return_value=81), \
                 patch.object(harness,"verify_original_client_jar",return_value=(1,2,3,4)), \
                 patch.object(harness.subprocess,"run",side_effect=fake):
                result=harness.run([
                    "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                    "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                    "--mode","multiframe","--execute","--report",str(report)])
            self.assertEqual(result,0)
            self.assertEqual(attached,
                             ["--render-preflight","--render-callback=8",
                              "--render-context=8","--render-overlay=8",
                              "--render-overlay=72"])
            data=json.loads(report.read_text(encoding="utf-8"))
            self.assertEqual(len(data["stages"]),5)
            self.assertEqual(data["stages"][-1]["mode"],"--render-overlay=72")
            self.assertFalse(data["visual_game_acceptance"])
            self.assertFalse(data["in_game_menu_verified"])

    @unittest.skipUnless(os.name=="nt", "R93 synthetic visibility requires Windows")
    def test_r93_six_stage_visibility_attach_and_release(self):
        # Fully simulated Attach and JVM stdout: NEVER start Minecraft.
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            report=root/"r93-evidence.json"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                self.assertNotIn("SLINKYWINKY_ATTACH_TEST",kwargs["env"])
                self.assertNotIn("SLINKYWINKY_EXPERIMENTAL_HOOK",kwargs["env"])
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_OVERLAY"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_VISIBILITY"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_MULTIFRAME"),"1")
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                self.assertEqual(cmd[1],"attach")
                self.assertEqual(cmd[2],"123")
                option=cmd[-1]
                attached.append(option)
                stage={"--render-preflight":P,
                       "--render-callback=8":C,
                       "--render-context=8":W,
                       "--render-overlay=8":O,
                       "--render-overlay=72":M,
                       "--render-visibility=72":V}[option]
                with log.open("a",encoding="utf-8") as output:
                    output.write(stage)
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            with patch.object(harness,"process_birth_token",return_value=81), \
                 patch.object(harness,"verify_original_client_jar",return_value=(1,2,3,4)), \
                 patch.object(harness.subprocess,"run",side_effect=fake):
                result=harness.run([
                    "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                    "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                    "--mode","visibility","--execute","--report",str(report)])
            self.assertEqual(result,0)
            self.assertEqual(attached,
                             ["--render-preflight","--render-callback=8",
                              "--render-context=8","--render-overlay=8",
                              "--render-overlay=72","--render-visibility=72"])
            data=json.loads(report.read_text(encoding="utf-8"))
            self.assertEqual(len(data["stages"]),6)
            self.assertEqual(data["stages"][-1]["mode"],"--render-visibility=72")
            self.assertFalse(data["visual_game_acceptance"])
            self.assertFalse(data["in_game_menu_verified"])

    @unittest.skipUnless(os.name=="nt", "R94 synthetic operator control requires Windows")
    def test_r94_seven_stage_manual_visibility_and_pid_controls(self):
        # Fully simulated Attach and JVM stdout: NEVER start Minecraft.
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            report=root/"r94-evidence.json"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                self.assertNotIn("SLINKYWINKY_ATTACH_TEST",kwargs["env"])
                self.assertNotIn("SLINKYWINKY_EXPERIMENTAL_HOOK",kwargs["env"])
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_OVERLAY"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_VISIBILITY"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_MANUAL"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_MULTIFRAME"),"1")
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                self.assertEqual(cmd[1],"attach")
                self.assertEqual(cmd[2],"123")
                option=cmd[-1]
                attached.append(option)
                if option in ("--toggle-visibility","--stop-visibility"):
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+option[2:]+"\n","")
                stage={"--render-preflight":P,
                       "--render-callback=8":C,
                       "--render-context=8":W,
                       "--render-overlay=8":O,
                       "--render-overlay=72":M,
                       "--render-visibility=72":V,
                       "--render-visibility=manual":U}[option]
                with log.open("a",encoding="utf-8") as output:
                    output.write(stage)
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            with patch.object(harness,"process_birth_token",return_value=81), \
                 patch.object(harness,"verify_original_client_jar",return_value=(1,2,3,4)), \
                 patch.object(harness.subprocess,"run",side_effect=fake):
                result=harness.run([
                    "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                    "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                    "--mode","manual","--execute","--report",str(report)])
            self.assertEqual(result,0)
            self.assertEqual(attached,
                             ["--render-preflight","--render-callback=8",
                              "--render-context=8","--render-overlay=8",
                              "--render-overlay=72","--render-visibility=72",
                              "--render-visibility=manual",
                              "--toggle-visibility","--toggle-visibility",
                              "--toggle-visibility","--stop-visibility"])
            data=json.loads(report.read_text(encoding="utf-8"))
            self.assertEqual(len(data["stages"]),7)
            self.assertEqual(data["stages"][-1]["mode"],"--render-visibility=manual")
            self.assertFalse(data["visual_game_acceptance"])
            self.assertFalse(data["in_game_menu_verified"])

    @unittest.skipUnless(os.name=="nt", "R95 synthetic original foreground key requires Windows")
    def test_r95_seven_stage_original_only_insert_key_and_stop(self):
        # Fully simulated Attach and JVM stdout: NEVER start Minecraft.
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            report=root/"r95-evidence.json"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                self.assertNotIn("SLINKYWINKY_ATTACH_TEST",kwargs["env"])
                self.assertNotIn("SLINKYWINKY_EXPERIMENTAL_HOOK",kwargs["env"])
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_OVERLAY"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_VISIBILITY"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_MANUAL"),"1")
                self.assertEqual(kwargs["env"].get("SLINKYWINKY_RENDER_MULTIFRAME"),"1")
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                self.assertEqual(cmd[1],"attach")
                self.assertEqual(cmd[2],"123")
                option=cmd[-1]
                attached.append(option)
                if option in ("--toggle-visibility","--stop-visibility"):
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+option[2:]+"\n","")
                stage={"--render-preflight":P,
                       "--render-callback=8":C,
                       "--render-context=8":W,
                       "--render-overlay=8":O,
                       "--render-overlay=72":M,
                       "--render-visibility=72":V,
                       "--render-visibility=manual":K}[option]
                with log.open("a",encoding="utf-8") as output:
                    output.write(stage)
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            with patch.object(harness,"process_birth_token",return_value=81), \
                 patch.object(harness,"verify_original_client_jar",return_value=(1,2,3,4)), \
                 patch.object(harness.subprocess,"run",side_effect=fake), \
                 patch.object(harness,"send_isolated_insert",return_value=2) as injected:
                result=harness.run([
                    "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                    "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                    "--mode","key","--execute","--report",str(report)])
            self.assertEqual(result,0)
            injected.assert_called_once()
            called_args,called_kwargs=injected.call_args
            self.assertEqual(called_kwargs,{})
            self.assertEqual(called_args[0],123)
            # Windows CI may resolve the same temp directory through its
            # 8.3 short alias or its long canonical name. Compare directory
            # identity, never a path spelling.
            self.assertTrue(called_args[1].samefile(root))
            self.assertEqual(attached,
                             ["--render-preflight","--render-callback=8",
                              "--render-context=8","--render-overlay=8",
                              "--render-overlay=72","--render-visibility=72",
                              "--render-visibility=manual","--stop-visibility"])
            data=json.loads(report.read_text(encoding="utf-8"))
            self.assertEqual(len(data["stages"]),7)
            self.assertEqual(data["stages"][-1]["mode"],"--render-visibility=manual")
            self.assertFalse(data["visual_game_acceptance"])
            self.assertFalse(data["in_game_menu_verified"])

    @unittest.skipUnless(os.name=="nt", "R82 simulated failure requires Windows")
    def test_execute_mocked_restoration_failure_never_starts_wgl_stage(self):
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                option=cmd[-1]
                attached.append(option)
                with log.open("a",encoding="utf-8") as output:
                    output.write(P if option=="--render-preflight" else
                                 "R75_RESTORE_UNCERTAIN_NO_REATTACH\n")
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            with patch.object(harness,"process_birth_token",return_value=8123456789), \
                 patch.object(harness,"verify_original_client_jar",return_value=(1,2,3,4)), \
                 patch.object(harness.subprocess,"run",side_effect=fake):
                with self.assertRaises(harness.ReceiptError):
                    harness.run([
                        "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                        "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                        "--mode","context","--execute"])
            self.assertEqual(attached,["--render-preflight",
                                       "--render-callback=8"])

    @unittest.skipUnless(os.name=="nt", "R84 PID reuse fixture requires Windows")
    def test_pid_recycling_between_preflight_and_callback_refused(self):
        # Both list calls return the SAME PID, yet its kernel birth token
        # changes. Never Attach to the new JVM after preflight has completed.
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                option=cmd[-1]
                attached.append(option)
                with log.open("a",encoding="utf-8") as output:
                    output.write(P)
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            # Startup, preflight pre-Attach, post-Attach, post-receipt,
            # then mismatched creation token before callback Attach.
            births=[101,101,101,101,202]
            with patch.object(harness,"process_birth_token",
                              side_effect=births) as check_birth, \
                 patch.object(harness,"verify_original_client_jar",return_value=(1,2,3,4)), \
                 patch.object(harness.subprocess,"run",side_effect=fake):
                with self.assertRaisesRegex(harness.ReceiptError,"replaced/restarted"):
                    harness.run([
                        "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                        "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                        "--mode","context","--execute"])
            self.assertEqual(check_birth.call_count,5)
            self.assertEqual(attached,["--render-preflight"])

    def test_local_client_jar_rejects_wrong_size_and_digest(self):
        with tempfile.TemporaryDirectory() as folder:
            client=Path(folder)/"1.8.9.jar"
            client.write_bytes(b"forged")
            with self.assertRaisesRegex(harness.ReceiptError,"original vanilla"):
                harness.verify_original_client_jar(client)
            # Even an exact-length but counterfeit JAR must fail both pins.
            with client.open("wb") as stream:
                stream.truncate(harness.PINNED_VANILLA_189_BYTES)
            with self.assertRaisesRegex(harness.ReceiptError,"digest mismatch"):
                harness.verify_original_client_jar(client)

    @unittest.skipUnless(os.name=="nt", "Simulated live Attach requires Windows")
    def test_original_jar_swap_between_stages_refuses_callback_attach(self):
        with tempfile.TemporaryDirectory() as folder:
            root=Path(folder)
            loader=root/"slinkywinky_loader.exe"
            java=root/"jdk8"/"bin"/"java.exe"
            tools=root/"jdk8"/"lib"/"tools.jar"
            log=root/"target-stdout.log"
            client=root/"fixture-original-client.jar"
            java.parent.mkdir(parents=True)
            tools.parent.mkdir(parents=True)
            for file in (loader,java,tools,log,client):
                file.touch()
            attached=[]
            def fake(cmd,**kwargs):
                if cmd[1]=="list":
                    return harness.subprocess.CompletedProcess(
                        cmd,0,"123 net.minecraft.client.main.Main\n","")
                option=cmd[-1]
                attached.append(option)
                with log.open("a",encoding="utf-8") as output:
                    output.write(P)
                return harness.subprocess.CompletedProcess(
                    cmd,0,"ATTACH_RESULT=SUCCESS pid=123 mode="+
                    harness.LOADER_MODES[option]+"\n","")
            same=(1,2,3,4)
            changed=(1,2,3,5)
            # Initial SHA, pre-R73 SHA, post-R73 SHA, then changed pre-R75 SHA.
            with patch.object(harness,"verify_original_client_jar",
                              side_effect=[same,same,same,changed]), \
                 patch.object(harness,"process_birth_token",return_value=101), \
                 patch.object(harness.subprocess,"run",side_effect=fake):
                with self.assertRaisesRegex(harness.ReceiptError,"replaced"):
                    harness.run([
                        "--loader",str(loader),"--jdk8",str(root/"jdk8"),
                        "--pid","123","--target-stdout-log",str(log),
                    "--original-client-jar",str(client),
                        "--mode","context","--execute"])
            self.assertEqual(attached,["--render-preflight"])

    def test_explicit_birth_token_comparison_is_fail_closed(self):
        with patch.object(harness,"process_birth_token",return_value=222):
            harness.require_same_process(123,222)
            with self.assertRaises(harness.ReceiptError):
                harness.require_same_process(123,111)

    def test_plan_never_launches_attach_or_reads_process(self):
        with patch.object(harness.subprocess,"run",
                          side_effect=AssertionError("plan started a subprocess")):
            result=harness.run([
                "--loader","Z:/nonexistent/slinkywinky_loader.exe",
                "--jdk8","Z:/nonexistent/java8","--pid","500",
                "--target-stdout-log","Z:/nonexistent/game.log",
                "--mode","context"])
        self.assertEqual(result,0)

    def test_execute_rejects_unsupported_environment(self):
        if harness.os.name=="nt":
            self.skipTest("Windows runner checks tested separately")
        with patch.object(harness.subprocess,"run",
                          side_effect=AssertionError("executed on non-Windows")):
            with self.assertRaises(harness.ReceiptError):
                harness.run([
                    "--loader","Z:/untrusted.exe","--jdk8","Z:/java8",
                    "--pid","500","--target-stdout-log","Z:/game.log",
                    "--execute"])

    def test_invalid_pid_and_timeout_are_refused(self):
        common=["--loader","fake","--jdk8","fake","--target-stdout-log","fake"]
        for pid in ("0","-1","4294967296"):
            with self.subTest(pid=pid):
                with self.assertRaises(harness.ReceiptError):
                    harness.run(common+["--pid",pid])
        for timeout in ("0","14","61"):
            with self.subTest(timeout=timeout):
                with self.assertRaises(harness.ReceiptError):
                    harness.run(common+["--pid","10","--timeout-seconds",timeout])


if __name__=="__main__":
    unittest.main()
