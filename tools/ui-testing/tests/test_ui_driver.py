#!/usr/bin/env python3
"""Offline tests for ui_driver.py using a fake adb device (no emulator needed)."""
import json
import sys
import tempfile
import unittest
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parents[1]))
import ui_driver as d  # noqa: E402

PKG = "com.example.demo"
HOME = f"""<?xml version='1.0' encoding='UTF-8' standalone='yes' ?><hierarchy rotation="0">
<node class="android.widget.FrameLayout" package="{PKG}" text="" resource-id="" content-desc="" clickable="false" enabled="true" bounds="[0,0][1080,2400]">
<node class="android.widget.TextView" package="{PKG}" text="שלום עולם" resource-id="{PKG}:id/title" content-desc="" clickable="false" enabled="true" bounds="[0,100][1080,200]"/>
<node class="android.widget.Button" package="{PKG}" text="Settings" resource-id="{PKG}:id/settings" content-desc="" clickable="true" enabled="true" bounds="[100,300][500,400]"/>
<node class="android.widget.Button" package="{PKG}" text="Delete all" resource-id="{PKG}:id/del" content-desc="" clickable="true" enabled="true" bounds="[100,500][500,600]"/>
<node class="android.widget.EditText" package="{PKG}" text="" resource-id="{PKG}:id/search" content-desc="Search" clickable="true" enabled="true" bounds="[100,700][900,800]"/>
</node></hierarchy>"""
SETTINGS = HOME.replace("שלום עולם", "Settings screen").replace('text="Settings"', 'text="Back home"')
PNG = b"\x89PNG\r\n\x1a\nfake"


class FakeAdb(d.Adb):
    def __init__(self):
        super().__init__("fake", "adb")
        self.cmds = []
        self.screen = HOME
        self.crash = ""

    def run(self, *args, timeout=60, check=True, binary=False, stderr=False):
        self.cmds.append(args)
        if args[:2] == ("exec-out", "screencap"):
            return PNG
        if args[0] == "logcat":
            return self.crash if "crash" in args else ""
        if args[0] == "shell":
            return self.shell_out(args[1])
        return b"" if binary else ""

    def shell_out(self, cmd):
        if cmd.startswith("timeout ") and "uiautomator dump" in cmd:
            cmd = cmd.split(" ", 2)[2]
        if cmd.startswith("uiautomator dump"):
            return "UI hierchary dumped to: /sdcard/apkf-ui.xml"
        if cmd.startswith("cat /sdcard/apkf-ui.xml"):
            return self.screen
        if cmd == "wm size":
            return "Physical size: 1080x2400"
        if cmd.startswith("getprop sys.boot_completed"):
            return "1"
        if cmd.startswith("input tap"):
            x, y = map(int, cmd.split()[2:4])
            if 100 <= x <= 500 and 300 <= y <= 400:
                self.screen = SETTINGS if self.screen == HOME else HOME
        if cmd == "dumpsys window":
            return f"  mCurrentFocus=Window{{abc u0 {PKG}/{PKG}.MainActivity}}"
        return ""


class DriverTests(unittest.TestCase):
    def setUp(self):
        self.tmp = Path(tempfile.mkdtemp())
        self.adb = FakeAdb()
        self.r = d.Runner(self.adb, self.tmp, PKG, "demo", "scenario")
        self.r.collect_device_info()

    def test_selectors(self):
        nodes = d.parse_nodes(HOME)
        self.assertTrue(any(d.matches(n, {"text": "שלום"}) for n in nodes))
        self.assertTrue(any(d.matches(n, {"id": "settings"}) for n in nodes))
        self.assertTrue(any(d.matches(n, {"any": "search"}) for n in nodes))
        self.assertFalse(any(d.matches(n, {"text": "Sett", "exact": True}) for n in nodes))
        deco = d.Node({"text": "♻️  איפוס", "class": "b"}, (0, 0, 9, 9))
        self.assertTrue(d.matches(deco, {"text": "איפוס", "exact": True}))
        title = d.Node({"text": "איפוס האיסוף", "class": "t"}, (0, 0, 9, 9))
        self.assertFalse(d.matches(title, {"text": "איפוס", "exact": True}))
        rlm = d.Node({"text": "\u200fPasta", "class": "x"}, (0, 0, 10, 10))
        self.assertTrue(d.matches(rlm, {"text": "Pasta", "exact": True}))

    def test_point_fraction_and_pixels(self):
        self.assertEqual(self.r.point(0.5, 0.25), (540, 600))
        self.assertEqual(self.r.point(10, 20), (10, 20))

    def test_scenario_tap_and_assert(self):
        steps = [
            {"action": "assert_text", "text": "שלום עולם"},
            {"action": "tap", "text": "Settings"},
            {"action": "assert_text", "text": "Settings screen"},
            {"action": "screenshot", "name": "settings"},
            {"action": "assert_text", "text": "nope", "timeout": 0.1, "optional": True},
        ]
        results = [self.r.run_step(i, s) for i, s in enumerate(steps, 1)]
        self.assertEqual([x.status for x in results], ["passed"] * 4 + ["skipped"])
        self.assertIn(("shell", "input tap 300 350"), self.adb.cmds)
        self.assertTrue(results[3].screenshot.endswith("settings.png"))

    def test_failed_step_gets_screenshot(self):
        res = self.r.run_step(1, {"action": "tap", "text": "Missing", "timeout": 0.1})
        self.assertEqual(res.status, "failed")
        self.assertIn("FAILED", res.screenshot)

    def test_explore_avoids_dangerous_buttons(self):
        self.r.explore(6)
        tapped = [s.detail for s in self.r.report.steps if s.action == "explore-tap"]
        self.assertTrue(tapped)
        self.assertFalse(any("Delete" in t for t in tapped))
        self.assertGreaterEqual(len(self.r.report.screens), 2)

    def test_crash_detection_and_reports(self):
        self.adb.crash = f"E/AndroidRuntime( 123): FATAL EXCEPTION: main\nE/AndroidRuntime( 123): Process: {PKG}, PID: 123\n"
        self.r.check_crash()
        self.assertEqual(len(self.r.report.crashes), 1)
        self.r.check_crash()  # same line is not reported twice
        self.assertEqual(len(self.r.report.crashes), 1)
        d.write_reports(self.r.report, self.tmp, "log")
        data = json.loads((self.tmp / "report.json").read_text(encoding="utf-8"))
        self.assertFalse(data["passed"])
        self.assertIn("Crashes", (self.tmp / "report.md").read_text(encoding="utf-8"))

    def test_type_escapes_ascii_and_rejects_hebrew_without_ime(self):
        self.r.type_text("a b&c")
        self.assertIn(("shell", "input text a%sb\\&c"), self.adb.cmds)
        with self.assertRaises(d.StepError):
            self.r.type_text("שלום")

    def test_example_scenarios_are_valid(self):
        known = {"launch", "stop", "force_stop", "clear_data", "wait", "sleep", "wait_for", "wait_gone", "tap", "click",
                 "long_press", "double_tap", "type", "key", "press", "back", "home", "swipe", "scroll_to", "screenshot",
                 "assert_text", "assert_visible", "assert_not_visible", "assert_no_text", "assert_foreground", "dump",
                 "rotate", "open_url", "grant", "shell", "explore", "push", "section"}
        root = Path(__file__).resolve().parents[3]
        files = list((root / "tools/ui-testing/scenarios").glob("*.json")) + list(root.glob("apps/*/ui-tests/*.json")) + list(root.glob("ui-tests/*/*.json"))
        self.assertTrue(files)
        for f in files:
            data = json.loads(f.read_text(encoding="utf-8"))
            for step in data["steps"]:
                self.assertIn(step["action"], known, f"{f}: {step}")


class ScrollingAdb(FakeAdb):
    """A long list inside a ScrollView (only rows inside the viewport are dumped), plus an
    optional consent dialog that covers the screen until it is accepted."""
    ROW_H = 200
    VIEW = (300, 2100)  # scroll container top/bottom

    def __init__(self, rows=25, consent=False):
        super().__init__()
        self.rows = [f"Row {i}" for i in range(rows)]
        self.offset = 0
        self.consent = consent
        self.down_y = None

    def max_offset(self):
        return max(0, len(self.rows) * self.ROW_H - (self.VIEW[1] - self.VIEW[0]))

    def xml(self):
        top, bottom = self.VIEW
        rows = []
        for i, text in enumerate(self.rows):
            y1 = top + i * self.ROW_H - self.offset
            y2 = y1 + self.ROW_H
            if y2 <= top or y1 >= bottom:
                continue
            y1, y2 = max(y1, top), min(y2, bottom)
            rows.append(f'<node class="android.widget.TextView" package="{PKG}" text="{text}" resource-id="" content-desc="" '
                        f'clickable="true" enabled="true" scrollable="false" bounds="[0,{y1}][1080,{y2}]"/>')
        consent = ""
        if self.consent:
            consent = (f'<node class="android.widget.TextView" package="{PKG}" text="לפני שמתחילים" resource-id="" content-desc="" clickable="false" enabled="true" bounds="[100,900][980,1000]"/>'
                       f'<node class="android.widget.Button" package="{PKG}" text="הבנתי ומסכים" resource-id="" content-desc="" clickable="true" enabled="true" bounds="[100,1500][980,1600]"/>')
        return (f'<?xml version="1.0"?><hierarchy><node class="android.widget.FrameLayout" package="{PKG}" text="" resource-id="" content-desc="" clickable="false" enabled="true" bounds="[0,0][1080,2400]">'
                f'<node class="android.widget.ScrollView" package="{PKG}" text="" resource-id="" content-desc="" clickable="false" enabled="true" scrollable="true" bounds="[0,{self.VIEW[0]}][1080,{self.VIEW[1]}]">'
                + "".join(rows) + "</node>" + consent + "</node></hierarchy>")

    def shell_out(self, cmd):
        if cmd.startswith("cat /sdcard/apkf-ui.xml"):
            return self.xml()
        if cmd.startswith("input tap") and self.consent:
            x, y = map(int, cmd.split()[2:4])
            if 1500 <= y <= 1600:
                self.consent = False
            return ""
        if cmd.startswith("input motionevent DOWN"):
            parts = [c.strip() for c in cmd.split(";")]
            ys = [int(c.split()[-1]) for c in parts if c.startswith("input motionevent")]
            if not self.consent:
                self.offset = min(self.max_offset(), max(0, self.offset + (ys[0] - ys[-1])))
            return ""
        return super().shell_out(cmd)


class FlakyDumpAdb(FakeAdb):
    """The first dumps fail like a stale UiAutomation registration; pkill clears it."""
    def __init__(self):
        super().__init__()
        self.stale = True
        self.killed = 0

    def shell_out(self, cmd):
        if "uiautomator dump" in cmd and self.stale:
            return "ERROR: UiAutomationService already registered!"
        if cmd.startswith("pkill -f uiautomator"):
            self.killed += 1
            self.stale = False
            return ""
        return super().shell_out(cmd)


class TransitionAdb(FakeAdb):
    """Window focus says launcher (a transition), the activity stack says our app."""
    def __init__(self, shade=False):
        super().__init__()
        self.shade = shade
        self.collapsed = 0

    def shell_out(self, cmd):
        if cmd == "dumpsys activity activities":
            return f"  topResumedActivity=ActivityRecord{{1a2b u0 {PKG}/.MainActivity t12}}"
        if cmd == "dumpsys window":
            return "  mCurrentFocus=Window{abc u0 com.google.android.apps.nexuslauncher/.Launcher}"
        if cmd.startswith("cat /sdcard/apkf-ui.xml") and self.shade:
            return ('<?xml version="1.0"?><hierarchy><node class="android.widget.FrameLayout" package="com.android.systemui" '
                    'text="Bluetooth" resource-id="" content-desc="" clickable="true" enabled="true" bounds="[0,0][1080,900]"/></hierarchy>')
        if cmd == "cmd statusbar collapse":
            self.collapsed += 1
            self.shade = False
            return ""
        return super().shell_out(cmd)


class RootFixTests(unittest.TestCase):
    def test_foreground_uses_resumed_activity_not_window_focus(self):
        adb = TransitionAdb()
        self.assertEqual(adb.foreground_package(), PKG)

    def test_notification_shade_is_collapsed(self):
        adb = TransitionAdb(shade=True)
        r = d.Runner(adb, Path(tempfile.mkdtemp()), PKG, "demo", "scenario")
        r.collect_device_info()
        r.settle = lambda *_: None
        res = r.run_step(1, {"action": "tap", "text": "Settings", "timeout": 3})
        self.assertEqual(res.status, "passed", res.error)
        self.assertEqual(adb.collapsed, 1)

    def test_stale_uiautomator_is_killed_and_dump_recovers(self):
        adb = FlakyDumpAdb()
        orig = d.time.sleep
        d.time.sleep = lambda *_: None
        try:
            xml = adb.ui_xml()
        finally:
            d.time.sleep = orig
        self.assertIn("<hierarchy", xml)
        self.assertEqual(adb.killed, 1)

    def setUp(self):
        self.tmp = Path(tempfile.mkdtemp())

    def runner(self, adb):
        r = d.Runner(adb, self.tmp, PKG, "demo", "scenario")
        r.collect_device_info()
        r.settle = lambda *_: None
        return r

    def test_tap_finds_element_below_the_fold_by_scrolling(self):
        adb = ScrollingAdb(rows=25)
        r = self.runner(adb)
        res = r.run_step(1, {"action": "tap", "text": "Row 20", "exact": True, "timeout": 2})
        self.assertEqual(res.status, "passed", res.error)
        self.assertGreater(adb.offset, 0)
        # ...and back up again for an element above the viewport
        res = r.run_step(2, {"action": "assert_text", "text": "Row 1", "exact": True, "timeout": 2})
        self.assertEqual(res.status, "passed", res.error)

    def test_missing_element_reports_what_is_on_screen(self):
        r = self.runner(ScrollingAdb(rows=3))
        res = r.run_step(1, {"action": "assert_text", "text": "Nope", "timeout": 1})
        self.assertEqual(res.status, "failed")
        self.assertIn("on screen:", res.error)
        self.assertIn("Row 0", res.error)

    def test_scroll_can_be_disabled_per_step(self):
        adb = ScrollingAdb(rows=25)
        r = self.runner(adb)
        res = r.run_step(1, {"action": "assert_text", "text": "Row 20", "exact": True, "timeout": 1, "scroll": False})
        self.assertEqual(res.status, "failed")
        self.assertEqual(adb.offset, 0)

    def test_consent_dialog_is_dismissed_by_watcher(self):
        adb = ScrollingAdb(rows=5, consent=True)
        r = self.runner(adb)
        r.dismissers.append({"text": "הבנתי ומסכים"})
        res = r.run_step(1, {"action": "tap", "text": "Row 2", "exact": True, "timeout": 3})
        self.assertEqual(res.status, "passed", res.error)
        self.assertFalse(adb.consent)
        self.assertEqual(sum(r.dismissed.values()), 1)

    def test_failure_blocks_rest_of_section_only(self):
        sc = self.tmp / "sc.json"
        sc.write_text(json.dumps({"steps": [
            {"action": "section", "name": "first"},
            {"action": "assert_text", "text": "Missing", "timeout": 0.1, "scroll": False},
            {"action": "assert_text", "text": "Row 0"},
            {"action": "section", "name": "independent"},
            {"action": "assert_text", "text": "Row 0", "exact": True},
        ]}), encoding="utf-8")
        adb = ScrollingAdb(rows=3)
        d.Adb.__init__  # keep linters quiet
        orig = d.Adb
        d.Adb = lambda serial=None: adb  # main() builds its own Adb
        try:
            rc = d.main(["--package", PKG, "--scenario", str(sc), "--out", str(self.tmp / "o")])
        finally:
            d.Adb = orig
        data = json.loads((self.tmp / "o" / "report.json").read_text(encoding="utf-8"))
        statuses = [s["status"] for s in data["steps"] if s["action"] != "screenshot"]
        self.assertEqual(rc, 1)
        self.assertEqual(statuses[:5], ["passed", "failed", "blocked", "passed", "passed"])

    def test_setup_failure_blocks_all_sections(self):
        sc = self.tmp / "sc2.json"
        sc.write_text(json.dumps({"steps": [
            {"action": "assert_text", "text": "Missing", "timeout": 0.1, "scroll": False},
            {"action": "section", "name": "a"},
            {"action": "assert_text", "text": "Row 0"},
        ]}), encoding="utf-8")
        adb = ScrollingAdb(rows=3)
        orig = d.Adb
        d.Adb = lambda serial=None: adb
        try:
            d.main(["--package", PKG, "--scenario", str(sc), "--out", str(self.tmp / "o2")])
        finally:
            d.Adb = orig
        data = json.loads((self.tmp / "o2" / "report.json").read_text(encoding="utf-8"))
        self.assertEqual([s["status"] for s in data["steps"]][:3], ["failed", "blocked", "blocked"])


if __name__ == "__main__":
    unittest.main()
