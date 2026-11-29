#!/usr/bin/env python3
"""APK Factory UI driver: navigate, tap, type and screenshot an Android app over adb.

Works against any adb device: the GitHub Actions emulator (see
.github/workflows/ui-test-apk.yml) or a real phone/emulator on a developer machine.
No third-party Python packages are required.

Two modes:
  scenario  Run a JSON scenario (list of steps) and assert on what is on screen.
  explore   Automatically tap through the app (bounded number of actions),
            screenshot every new screen and detect crashes/ANRs.

Outputs (in --out): screenshots/*.png, ui/*.xml, logcat.txt, report.json,
report.md (renders on GitHub with inline images) and index.html (gallery).
Exit code: 0 = all passed, 1 = a step failed or the app crashed, 2 = setup error.
"""
from __future__ import annotations

import argparse
import hashlib
import html
import json
import os
import re
import shutil
import subprocess
import sys
import time
import xml.etree.ElementTree as ET
from dataclasses import dataclass, field
from pathlib import Path
from typing import Any

DEFAULT_AVOID = (
    r"delete|remove|uninstall|log ?out|sign ?out|reset|wipe|erase|pay|purchase|buy|"
    r"subscribe|send|submit|report abuse|"
    r"מחק|מחיק|הסר|התנתק|יציאה מהחשבון|איפוס|אפס|תשלום|רכישה|קנה|שלח|שליחה|דווח"
)
# Interruptions that are tapped away automatically whenever they cover the screen while a step
# waits for an element (the "UI watcher" pattern). Scenarios add their own with "dismiss".
DEFAULT_DISMISS = [
    {"id": "permission_allow_button", "note": "runtime permission dialog"},
    {"id": "permission_allow_foreground_only_button", "note": "runtime permission dialog"},
    {"id": "aerr_wait", "note": "'isn't responding' system dialog (Wait)"},
]
PERMISSION_DISMISS_IDS = ("permission_allow_button", "permission_allow_foreground_only_button")

KEYCODES = {
    "BACK": 4, "HOME": 3, "ENTER": 66, "TAB": 61, "DEL": 67, "MENU": 82,
    "APP_SWITCH": 187, "SEARCH": 84, "ESCAPE": 111, "DPAD_UP": 19, "DPAD_DOWN": 20,
    "DPAD_LEFT": 21, "DPAD_RIGHT": 22, "DPAD_CENTER": 23,
}


class StepError(Exception):
    pass


class SetupError(Exception):
    pass


# --------------------------------------------------------------------------- adb


class Adb:
    def __init__(self, serial: str | None = None, adb_bin: str | None = None):
        self.adb = adb_bin or shutil.which("adb") or "adb"
        self.serial = serial
        self._dump_cmd = "timeout 25 uiautomator dump /sdcard/apkf-ui.xml"

    def _base(self) -> list[str]:
        return [self.adb] + (["-s", self.serial] if self.serial else [])

    def run(self, *args: str, timeout: float = 60, check: bool = True, binary: bool = False,
            stderr: bool = False):
        proc = subprocess.run(self._base() + list(args), capture_output=True, timeout=timeout)
        if stderr and not binary:
            return (proc.stdout + proc.stderr).decode("utf-8", "replace")
        if check and proc.returncode != 0:
            raise StepError(
                f"adb {' '.join(args)} failed ({proc.returncode}): "
                f"{proc.stderr.decode('utf-8', 'replace').strip() or proc.stdout.decode('utf-8', 'replace').strip()}"
            )
        return proc.stdout if binary else proc.stdout.decode("utf-8", "replace")

    def shell(self, cmd: str, timeout: float = 60, check: bool = True) -> str:
        return self.run("shell", cmd, timeout=timeout, check=check)

    def wait_ready(self, timeout: float = 300) -> None:
        self.run("wait-for-device", timeout=timeout)
        deadline = time.time() + timeout
        while time.time() < deadline:
            if self.shell("getprop sys.boot_completed", check=False).strip() == "1":
                return
            time.sleep(2)
        raise SetupError("device did not finish booting")

    def screen_size(self) -> tuple[int, int]:
        out = self.shell("wm size")
        m = re.findall(r"(\d+)x(\d+)", out)
        if not m:
            raise SetupError(f"cannot read screen size: {out!r}")
        w, h = m[-1]  # "Override size" wins when present
        return int(w), int(h)

    def screenshot(self, path: Path) -> None:
        data = self.run("exec-out", "screencap", "-p", binary=True, timeout=30)
        if not data.startswith(b"\x89PNG"):
            raise StepError("screencap did not return a PNG")
        path.write_bytes(data)

    def ui_xml(self) -> str:
        """Dump the UI hierarchy. Only one UiAutomation client may exist at a time: a dump that
        hung (e.g. while an activity is recreated) leaves a uiautomator process on the device that
        makes every later dump fail. Dumps are therefore time-limited on the device, and stale
        uiautomator processes are killed before each retry."""
        errors: list[str] = []
        for attempt in range(6):
            try:
                out = self.run("shell", self._dump_cmd, check=False, timeout=40, stderr=True)
                if self._dump_cmd.startswith("timeout") and "not found" in out and "dumped" not in out.lower():
                    self._dump_cmd = "uiautomator dump /sdcard/apkf-ui.xml"  # very old device without toybox timeout
                    continue
            except subprocess.TimeoutExpired:
                out = "dump timed out"
            if "dumped" in out.lower():
                xml = self.shell("cat /sdcard/apkf-ui.xml", timeout=20, check=False)
                if "<hierarchy" in xml:
                    return xml[xml.index("<?xml") if "<?xml" in xml else xml.index("<hierarchy"):]
                out = "dump file was empty"
            errors.append(out.strip().splitlines()[-1][:160] if out.strip() else "no output")
            self.shell("pkill -f uiautomator", check=False, timeout=15)
            time.sleep(min(1 + attempt, 4))
        raise StepError("uiautomator dump failed 6 times: " + " | ".join(dict.fromkeys(errors)))

    def foreground_package(self) -> str:
        """Package of the resumed (top) activity. Window focus ("mCurrentFocus") is not used first:
        during transitions, popups and dialogs it briefly points at the launcher or at no app."""
        out = self.shell("dumpsys activity activities", check=False)
        for pat in (r"topResumedActivity=ActivityRecord\{\S+ u\d+ ([\w.]+)/",
                    r"mResumedActivity: ActivityRecord\{\S+ u\d+ ([\w.]+)/",
                    r"ResumedActivity.*?\s([\w.]+)/"):
            m = re.search(pat, out)
            if m:
                return m.group(1)
        out = self.shell("dumpsys window", check=False)
        for key in ("mCurrentFocus", "mFocusedApp"):
            for line in out.splitlines():
                if key in line:
                    m = re.search(r"\s([a-zA-Z0-9_.]+)/", line)
                    if m:
                        return m.group(1)
        out = self.shell("dumpsys activity activities", check=False)
        m = re.search(r"(?:mResumedActivity|topResumedActivity).*?\s([a-zA-Z0-9_.]+)/", out)
        return m.group(1) if m else ""


# --------------------------------------------------------------------------- UI tree


@dataclass
class Node:
    attrs: dict[str, str]
    bounds: tuple[int, int, int, int]

    @property
    def text(self) -> str:
        return self.attrs.get("text", "")

    @property
    def desc(self) -> str:
        return self.attrs.get("content-desc", "")

    @property
    def rid(self) -> str:
        return self.attrs.get("resource-id", "")

    @property
    def cls(self) -> str:
        return self.attrs.get("class", "")

    @property
    def package(self) -> str:
        return self.attrs.get("package", "")

    def flag(self, name: str) -> bool:
        return self.attrs.get(name) == "true"

    @property
    def center(self) -> tuple[int, int]:
        x1, y1, x2, y2 = self.bounds
        return (x1 + x2) // 2, (y1 + y2) // 2

    @property
    def area(self) -> int:
        x1, y1, x2, y2 = self.bounds
        return max(0, x2 - x1) * max(0, y2 - y1)

    def label(self) -> str:
        short_id = self.rid.split(":id/")[-1] if self.rid else ""
        bits = [b for b in (self.text, self.desc, short_id and f"#{short_id}") if b]
        return (" / ".join(bits) or self.cls.split(".")[-1])[:80]


def parse_nodes(xml: str) -> list[Node]:
    root = ET.fromstring(xml)
    nodes = []
    for el in root.iter("node"):
        m = re.match(r"\[(-?\d+),(-?\d+)\]\[(-?\d+),(-?\d+)\]", el.get("bounds", ""))
        if not m:
            continue
        nodes.append(Node(dict(el.attrib), tuple(int(v) for v in m.groups())))  # type: ignore[arg-type]
    return nodes


def matches(node: Node, sel: dict[str, Any]) -> bool:
    exact = bool(sel.get("exact", False))

    def cmp(value: str, wanted: str) -> bool:
        value = strip_bidi(value)
        if exact:
            # Apps often decorate labels ("♻️  איפוס", "✓ גמרא", "הבא ←"): ignore leading/trailing
            # emoji, symbols and spaces unless the wanted text itself contains them.
            return value == wanted or strip_decor(value) == strip_decor(wanted)
        return wanted.casefold() in value.casefold()

    if "text" in sel and not cmp(node.text, str(sel["text"])):
        return False
    if "desc" in sel and not cmp(node.desc, str(sel["desc"])):
        return False
    if "any" in sel:  # text OR content-desc OR resource-id
        w = str(sel["any"])
        if not (cmp(node.text, w) or cmp(node.desc, w) or cmp(node.rid, w)):
            return False
    if "id" in sel:
        w = str(sel["id"])
        if not (node.rid == w or node.rid.endswith(":id/" + w)):
            return False
    if "class" in sel and not node.cls.endswith(str(sel["class"])):
        return False
    if "regex" in sel and not re.search(str(sel["regex"]), node.text + "\n" + node.desc):
        return False
    if node.area == 0:
        return False
    return True


_BIDI_MARKS = dict.fromkeys(map(ord, "\u200e\u200f\u061c\u202a\u202b\u202c\u202d\u202e\u2066\u2067\u2068\u2069"))


_DECOR = re.compile(r"^[\W_]+|[\W_]+$", re.UNICODE)


def strip_decor(text: str) -> str:
    return _DECOR.sub("", text)


def strip_bidi(text: str) -> str:
    """Remove invisible direction marks apps add for RTL layout, so 'Pasta' matches '\u200fPasta'."""
    return text.translate(_BIDI_MARKS)


SELECTOR_KEYS = ("text", "desc", "id", "any", "class", "regex")


def visible_summary(nodes: list[Node], limit: int = 12) -> str:
    """Short list of the texts currently on screen, for failure messages."""
    seen: list[str] = []
    for n in nodes:
        t = (strip_bidi(n.text) or strip_bidi(n.desc)).strip().replace("\n", " ")
        if t and t[:40] not in seen:
            seen.append(t[:40])
    return "; ".join(seen[:limit]) or "(no text on screen)"


def step_detail(step: dict[str, Any]) -> str:
    return str(step.get("note") or describe_selector(step) or ", ".join(
        f"{k}={v!r}" for k, v in step.items() if k not in ("action", "optional", "screenshot")))


def has_selector(step: dict[str, Any]) -> bool:
    return any(k in step for k in SELECTOR_KEYS)


def describe_selector(step: dict[str, Any]) -> str:
    return ", ".join(f"{k}={step[k]!r}" for k in SELECTOR_KEYS if k in step)


# --------------------------------------------------------------------------- runner


@dataclass
class StepResult:
    index: int
    action: str
    detail: str
    status: str  # passed | failed | skipped (optional step failed) | blocked (not run after a failure)
    seconds: float
    error: str = ""
    screenshot: str = ""


@dataclass
class Report:
    app: str
    package: str
    mode: str
    device: dict[str, str] = field(default_factory=dict)
    steps: list[StepResult] = field(default_factory=list)
    screens: list[dict[str, str]] = field(default_factory=list)
    crashes: list[str] = field(default_factory=list)
    warnings: list[str] = field(default_factory=list)
    started: float = field(default_factory=time.time)
    finished: float = 0.0

    @property
    def passed(self) -> bool:
        return not self.crashes and all(s.status != "failed" for s in self.steps)


class Runner:
    def __init__(self, adb: Adb, out: Path, package: str, app: str, mode: str,
                 shot_every_step: bool = False, avoid: str = DEFAULT_AVOID):
        self.adb = adb
        self.out = out
        self.package = package
        self.shots = out / "screenshots"
        self.ui = out / "ui"
        self.shots.mkdir(parents=True, exist_ok=True)
        self.ui.mkdir(parents=True, exist_ok=True)
        self.report = Report(app=app, package=package, mode=mode)
        self.shot_every_step = shot_every_step
        self.avoid = re.compile(avoid, re.IGNORECASE) if avoid else None
        self.counter = 0
        self.size = (1080, 1920)
        self._seen_crash_lines: set[str] = set()
        self.scenario_dir = Path.cwd()
        self.auto_allow_permissions = True
        self.auto_scroll = True
        self.dismissers: list[dict[str, Any]] = [dict(d) for d in DEFAULT_DISMISS]
        self.dismissed: dict[str, int] = {}
        self._motionevent_ok: bool | None = None

    # ---------------------------------------------------------------- helpers
    def slug(self, name: str) -> str:
        s = re.sub(r"[^A-Za-z0-9֐-׿_-]+", "-", name).strip("-")
        return s[:60] or "shot"

    def shot(self, name: str) -> str:
        self.counter += 1
        fname = f"{self.counter:03d}-{self.slug(name)}.png"
        self.adb.screenshot(self.shots / fname)
        try:
            (self.ui / fname.replace(".png", ".xml")).write_text(self.adb.ui_xml(), encoding="utf-8")
        except Exception as exc:  # UI dump is best effort for screenshots
            self.report.warnings.append(f"UI dump for {fname} failed: {exc}")
        return f"screenshots/{fname}"

    def nodes(self) -> list[Node]:
        return parse_nodes(self.adb.ui_xml())

    @staticmethod
    def pick(nodes: list[Node], sel: dict[str, Any]) -> Node | None:
        found = [n for n in nodes if matches(n, sel)]
        if not found:
            return None
        idx = int(sel.get("index", 0))
        return found[idx] if idx < len(found) else None

    def find(self, sel: dict[str, Any]) -> Node | None:
        """Look on the current screen only (no scrolling)."""
        return self.pick(self.nodes(), sel)

    def handle_interruptions(self, nodes: list[Node] | None = None) -> bool:
        """Tap a known interruption (permission dialog, consent screen, ...) if one is visible."""
        if nodes is None:
            nodes = self.nodes()
        # The notification shade / quick settings pulled down over the app (e.g. by a swipe that
        # started near the top edge): close it instead of failing the step.
        pkgs = {n.package for n in nodes}
        if nodes and self.package not in pkgs and "com.android.systemui" in pkgs and len(pkgs) <= 2 \
                and self.dismissed.get("notification shade", 0) < 10:
            self.dismissed["notification shade"] = self.dismissed.get("notification shade", 0) + 1
            self.adb.shell("cmd statusbar collapse", check=False)
            self.settle(0.8)
            return True
        if not self.dismissers:
            return False
        for sel in self.dismissers:
            hit = next((n for n in nodes if matches(n, {k: v for k, v in sel.items() if k != "note"})), None)
            if hit is None:
                continue
            key = str(sel.get("note") or describe_selector(sel))
            if self.dismissed.get(key, 0) >= 25:
                return False  # something keeps coming back; let the step fail with a clear message
            self.dismissed[key] = self.dismissed.get(key, 0) + 1
            self.tap_xy(*hit.center)
            self.settle(1.0)
            return True
        return False

    def wait_for(self, sel: dict[str, Any], timeout: float, scroll: bool | None = None) -> Node:
        """Wait until the element is on screen. Interruptions are dismissed on the way and, when the
        element is not visible, the main scrollable container is searched (like Espresso scrollTo)."""
        scroll = self.auto_scroll if scroll is None else scroll
        start = time.time()
        deadline = start + timeout
        scrolled = False
        nodes: list[Node] = []
        while True:
            nodes = self.nodes()
            if self.handle_interruptions(nodes):
                continue
            node = self.pick(nodes, sel)
            if node:
                return node
            now = time.time()
            if scroll and not scrolled and (now - start >= min(1.5, timeout / 2) or now >= deadline):
                scrolled = True
                node = self.scroll_search(sel, nodes=nodes)
                if node:
                    return node
                continue
            if now >= deadline:
                how = " (also searched by scrolling)" if scrolled else ""
                raise StepError(f"element not found within {timeout:g}s{how}: {describe_selector(sel)}"
                                f" | on screen: {visible_summary(nodes)}")
            time.sleep(0.7)

    # ---------------------------------------------------------------- scrolling
    def scrollable_container(self, nodes: list[Node]) -> Node | None:
        cands = [n for n in nodes if n.flag("scrollable") and n.area > 0 and n.package == self.package]
        if not cands:
            cands = [n for n in nodes if n.flag("scrollable") and n.area > 0]
        return max(cands, key=lambda n: n.area) if cands else None

    @staticmethod
    def fingerprint(nodes: list[Node]) -> str:
        return hashlib.sha1("\n".join(f"{n.text}|{n.desc}|{n.rid}|{n.bounds}" for n in nodes).encode()).hexdigest()

    def drag(self, x: int, y1: int, y2: int) -> None:
        """Vertical drag that ends with the finger resting, so the list does not fling past items.
        Uses `input motionevent` (Android 10+); falls back to a slow `input swipe`."""
        if self._motionevent_ok is not False:
            steps = 6
            moves = "; ".join(f"input motionevent MOVE {x} {y1 + (y2 - y1) * k // steps}" for k in range(1, steps + 1))
            out = self.adb.shell(f"input motionevent DOWN {x} {y1}; {moves}; sleep 0.25; "
                                 f"input motionevent MOVE {x} {y2}; input motionevent UP {x} {y2}", check=False)
            if self._motionevent_ok is None:
                self._motionevent_ok = "Error" not in out and "Unknown" not in out and "usage" not in out.lower()
            if self._motionevent_ok:
                self.settle(0.4)
                return
        self.adb.shell(f"input swipe {x} {y1} {x} {y2} 900")
        self.settle(0.6)

    def drag_container(self, cont: Node, direction: str, fraction: float = 0.5) -> None:
        """direction 'up' = finger moves up = reveals content further down."""
        x1, y1, x2, y2 = cont.bounds
        cx, h = (x1 + x2) // 2, y2 - y1
        low, high = y1 + int(h * (0.5 + fraction / 2)), y1 + int(h * (0.5 - fraction / 2))
        if direction == "up":
            self.drag(cx, low, high)
        else:
            self.drag(cx, high, low)

    def scroll_search(self, sel: dict[str, Any], first: str = "up", max_swipes: int = 10,
                      nodes: list[Node] | None = None, budget: float = 45.0) -> Node | None:
        nodes = nodes if nodes is not None else self.nodes()
        node = self.pick(nodes, sel)
        if node:
            return node
        cont = self.scrollable_container(nodes)
        if cont is None:
            return None
        t_end = time.time() + budget
        order = (first, "down" if first == "up" else "up")
        for n_dir, direction in enumerate(order):
            last = self.fingerprint(nodes)
            limit = max_swipes if n_dir == 0 else max_swipes * 2  # coming back covers the first pass too
            for _ in range(limit):
                if time.time() > t_end:
                    return None
                self.drag_container(cont, direction)
                nodes = self.nodes()
                if self.handle_interruptions(nodes):
                    nodes = self.nodes()
                node = self.pick(nodes, sel)
                if node:
                    return self.bring_into_view(node, sel)
                fp = self.fingerprint(nodes)
                if fp == last:
                    break  # reached the end in this direction
                last = fp
                cont = self.scrollable_container(nodes) or cont
        return None

    def bring_into_view(self, node: Node, sel: dict[str, Any]) -> Node:
        """If the element sits at the very edge of the list, move it towards the middle before acting."""
        cont = self.scrollable_container(self.nodes())
        if cont is None:
            return node
        x1, y1, x2, y2 = cont.bounds
        h = max(1, y2 - y1)
        cy = node.center[1]
        if y1 + h * 0.12 <= cy <= y2 - h * 0.12 and node.bounds[3] - node.bounds[1] > 8:
            return node
        delta = cy - (y1 + y2) // 2
        delta = max(-int(h * 0.4), min(int(h * 0.4), delta))
        mid = (y1 + y2) // 2
        self.drag((x1 + x2) // 2, mid + delta // 2, mid - delta // 2)
        return self.find(sel) or node

    def point(self, x: Any, y: Any) -> tuple[int, int]:
        """Pixels, or a fraction of the screen when given as a float in [0, 1] (e.g. 0.5)."""
        w, h = self.size

        def conv(v: Any, total: int) -> int:
            if isinstance(v, float) and 0.0 <= v <= 1.0:
                return int(v * total)
            return int(float(v))

        return conv(x, w), conv(y, h)

    def tap_xy(self, x: int, y: int) -> None:
        self.adb.shell(f"input tap {x} {y}")

    def check_crash(self) -> None:
        if not self.package:
            return
        out = self.adb.run("logcat", "-d", "-b", "crash", "-v", "brief", check=False, timeout=30)
        main = self.adb.run("logcat", "-d", "-v", "brief", "-s", "ActivityManager:E", "AndroidRuntime:E", check=False, timeout=30)
        blob = out + "\n" + main
        pkg = re.escape(self.package)
        patterns = [rf"Process: {pkg}\b", rf"ANR in {pkg}\b", rf"FATAL EXCEPTION.*\n.*{pkg}"]
        for line in blob.splitlines():
            if any(re.search(p, line) for p in patterns) and line not in self._seen_crash_lines:
                self._seen_crash_lines.add(line)
                kind = "ANR" if "ANR in" in line else "Crash"
                context = self._crash_context(blob, line)
                self.report.crashes.append(f"{kind}: {line.strip()}\n{context}")

    @staticmethod
    def _crash_context(blob: str, line: str) -> str:
        lines = blob.splitlines()
        try:
            i = lines.index(line)
        except ValueError:
            return ""
        return "\n".join(lines[max(0, i - 2): i + 25])

    # ---------------------------------------------------------------- setup
    def collect_device_info(self) -> None:
        props = {
            "model": "ro.product.model", "sdk": "ro.build.version.sdk",
            "release": "ro.build.version.release", "abi": "ro.product.cpu.abi",
            "locale": "persist.sys.locale",
        }
        for k, p in props.items():
            self.report.device[k] = self.adb.shell(f"getprop {p}", check=False).strip()
        w, h = self.adb.screen_size()
        self.size = (w, h)
        self.report.device["screen"] = f"{w}x{h}"

    def prepare_device(self, disable_animations: bool = True) -> None:
        self.adb.shell("input keyevent 224", check=False)  # wake
        self.adb.shell("wm dismiss-keyguard", check=False)
        self.adb.shell("input keyevent 82", check=False)  # unlock menu
        if disable_animations:
            for key in ("window_animation_scale", "transition_animation_scale", "animator_duration_scale"):
                self.adb.shell(f"settings put global {key} 0", check=False)
        # A slow CI emulator often shows "Pixel Launcher / System UI isn't responding" over the app.
        # Hide such dialogs (crashes and ANRs are still detected from logcat); the "dismiss"
        # watcher taps "Wait" if one shows up anyway.
        self.adb.shell("settings put global hide_error_dialogs 1", check=False)
        self.adb.shell("settings put secure anr_show_background 0", check=False)
        self.adb.run("logcat", "-c", check=False)
        self.adb.run("logcat", "-b", "crash", "-c", check=False)

    def launch(self) -> None:
        if not self.package:
            raise StepError("no package known; pass --package or --apk")
        out = self.adb.shell(
            f"monkey -p {self.package} -c android.intent.category.LAUNCHER 1", check=False
        )
        if "No activities found" in out or "monkey aborted" in out:
            raise StepError(f"cannot launch {self.package}: {out.strip()}")
        self.settle(2.5)
        for _ in range(3):  # permission / consent dialogs right after launch
            if not self.handle_interruptions():
                break

    def settle(self, seconds: float = 1.0) -> None:
        time.sleep(seconds)

    # ---------------------------------------------------------------- scenario
    def run_step(self, i: int, step: dict[str, Any]) -> StepResult:
        action = str(step.get("action", "")).lower()
        detail = step_detail(step)
        t0 = time.time()
        res = StepResult(i, action, str(detail), "passed", 0.0)
        try:
            self.do(action, step)
            self.check_crash()
        except StepError as exc:
            res.status = "skipped" if step.get("optional") else "failed"
            res.error = str(exc)
        res.seconds = round(time.time() - t0, 2)
        want_shot = step.get("screenshot", self.shot_every_step) or res.status == "failed"
        if action != "screenshot" and want_shot:
            try:
                res.screenshot = self.shot(f"step{i}-{action}" + ("-FAILED" if res.status == "failed" else ""))
            except Exception as exc:
                self.report.warnings.append(f"screenshot after step {i} failed: {exc}")
        if action == "screenshot" and res.status == "passed":
            res.screenshot = self._last_named
        return res

    _last_named = ""

    def do(self, action: str, s: dict[str, Any]) -> None:
        timeout = float(s.get("timeout", 10))
        if action == "launch":
            if s.get("clear_data"):
                self.adb.shell(f"pm clear {self.package}", check=False)
            if s.get("restart", True):
                self.adb.shell(f"am force-stop {self.package}", check=False)
            self.launch()
            if s.get("wait_for"):
                self.wait_for({"any": s["wait_for"]}, timeout)
        elif action in ("stop", "force_stop"):
            self.adb.shell(f"am force-stop {self.package}")
        elif action == "clear_data":
            self.adb.shell(f"pm clear {self.package}")
        elif action in ("wait", "sleep"):
            time.sleep(float(s.get("seconds", 1)))
        elif action == "wait_for":
            self.wait_for(s, timeout, scroll=s.get("scroll"))
        elif action == "wait_gone":
            deadline = time.time() + timeout
            while self.find(s):
                if time.time() > deadline:
                    raise StepError(f"still visible after {timeout:g}s: {describe_selector(s)}")
                time.sleep(0.7)
        elif action in ("tap", "click", "long_press", "double_tap"):
            if has_selector(s):
                x, y = self.wait_for(s, timeout, scroll=s.get("scroll")).center
            elif "x" in s and "y" in s:
                x, y = self.point(s["x"], s["y"])
            else:
                raise StepError(f"{action} needs a selector (text/id/desc/any) or x,y")
            if action == "long_press":
                ms = int(s.get("ms", 900))
                self.adb.shell(f"input swipe {x} {y} {x} {y} {ms}")
            elif action == "double_tap":
                self.tap_xy(x, y)
                self.tap_xy(x, y)
            else:
                self.tap_xy(x, y)
            self.settle(float(s.get("settle", 1.0)))
        elif action == "type":
            field = None
            if has_selector(s):
                field = self.wait_for(s, timeout, scroll=s.get("scroll"))
                self.tap_xy(*field.center)
                self.settle(0.5)
            if s.get("clear"):
                self.clear_field(field, int(s.get("clear_count", 60)))
            self.type_text(str(s.get("value", s.get("input", ""))))
            if s.get("enter"):
                self.adb.shell("input keyevent 66")
            if s.get("hide_keyboard", False):
                self.adb.shell("input keyevent 111")
            self.settle(0.6)
        elif action in ("key", "press"):
            key = str(s.get("key", "BACK")).upper()
            code = KEYCODES.get(key, key)
            self.adb.shell(f"input keyevent {code}")
            self.settle(float(s.get("settle", 0.8)))
        elif action == "back":
            self.adb.shell("input keyevent 4")
            self.settle(float(s.get("settle", 0.8)))
        elif action == "home":
            self.adb.shell("input keyevent 3")
            self.settle(0.8)
        elif action == "swipe":
            self.swipe(s)
        elif action == "scroll_to":
            sel = {k: s[k] for k in SELECTOR_KEYS + ("exact", "index") if k in s}
            if not self.scroll_search(sel, first=str(s.get("direction", "up")), max_swipes=int(s.get("max_swipes", 10))):
                raise StepError(f"not found after scrolling: {describe_selector(sel)} | on screen: {visible_summary(self.nodes())}")
        elif action == "screenshot":
            self._last_named = self.shot(str(s.get("name", "screenshot")))
        elif action in ("assert_text", "assert_visible"):
            self.wait_for(s, float(s.get("timeout", 5)), scroll=s.get("scroll"))
        elif action in ("assert_not_visible", "assert_no_text"):
            time.sleep(float(s.get("delay", 0.5)))
            if self.find(s):
                raise StepError(f"unexpectedly visible: {describe_selector(s)}")
        elif action == "assert_foreground":
            # Poll briefly: right after a tap/back the activity stack can still be switching, and a
            # permission dialog may be in front (it is dismissed like in wait_for).
            deadline = time.time() + float(s.get("timeout", 5))
            while True:
                fg = self.adb.foreground_package()
                if fg == self.package:
                    break
                if fg and "permissioncontroller" in fg or fg in ("android", "com.android.systemui"):
                    self.handle_interruptions()
                if time.time() >= deadline:
                    raise StepError(f"foreground app is {fg or 'unknown'}, expected {self.package}")
                time.sleep(0.8)
        elif action == "dump":
            name = self.slug(str(s.get("name", "ui")))
            (self.ui / f"{name}.xml").write_text(self.adb.ui_xml(), encoding="utf-8")
        elif action == "rotate":
            rot = {"portrait": 0, "landscape": 1, "reverse_portrait": 2, "reverse_landscape": 3}
            val = rot.get(str(s.get("to", "portrait")), 0)
            self.adb.shell("settings put system accelerometer_rotation 0")
            self.adb.shell(f"settings put system user_rotation {val}")
            self.settle(1.5)
            w, h = self.adb.screen_size()
            self.size = (min(w, h), max(w, h)) if val % 2 == 0 else (max(w, h), min(w, h))
        elif action == "open_url":
            url = str(s["url"]).replace("'", "")
            self.adb.shell(f"am start -a android.intent.action.VIEW -d '{url}' {self.package}", check=False)
            self.settle(2)
        elif action == "grant":
            self.adb.shell(f"pm grant {self.package} {s['permission']}")
        elif action == "shell":
            out = self.adb.shell(str(s["cmd"]), check=not s.get("ignore_errors"))
            if s.get("expect") and str(s["expect"]) not in out:
                raise StepError(f"shell output does not contain {s['expect']!r}: {out[:300]!r}")
        elif action == "push":
            # Copy a fixture file (path relative to the scenario file) onto the device,
            # then ask MediaStore to index it so system file pickers can show it.
            src = (self.scenario_dir / str(s["src"])).resolve()
            if not src.is_file():
                raise StepError(f"push: fixture not found: {src}")
            dest = str(s.get("dest", "/sdcard/Download/" + src.name))
            self.adb.shell(f"mkdir -p '{dest.rsplit('/', 1)[0]}'", check=False)
            self.adb.run("push", str(src), dest, timeout=120)
            if s.get("media_scan", dest.startswith("/sdcard/")):
                self.adb.shell(f"am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d 'file://{dest}'", check=False)
                self.adb.shell("content call --uri content://media --method scan_volume --arg external_primary", check=False, timeout=90)
                self.settle(1.5)
        elif action == "explore":
            self.explore(int(s.get("max_actions", 25)))
        else:
            raise StepError(f"unknown action: {action!r}")

    def focused_field(self, near: Node | None) -> Node | None:
        nodes = [n for n in self.nodes() if n.cls.endswith("EditText")]
        if near is not None:
            same = [n for n in nodes if n.bounds == near.bounds]
            if same:
                return same[0]
        focused = [n for n in nodes if n.flag("focused")]
        return focused[0] if focused else (nodes[0] if len(nodes) == 1 else None)

    def clear_field(self, field: Node | None, count: int) -> None:
        """Empty the focused text field and verify it. Apps can swallow single key events (shortcuts,
        custom key handling), so several methods are tried and the result is checked."""
        before = self.focused_field(field)
        old = before.text if before else ""
        n = max(count, len(old) + 2)
        attempts = (
            ["input keycombination 113 29", "input keyevent 67"],                     # Ctrl+A, Delete
            ["input keyevent 123", "input keyevent " + " ".join(["67"] * n)],          # End, Backspace…
            ["input keyevent 122", "input keyevent " + " ".join(["112"] * n)],         # Home, Forward-delete…
        )
        for cmds in attempts:
            for c in cmds:
                self.adb.shell(c, check=False)
            self.settle(0.4)
            after = self.focused_field(field)
            if before is None or after is None:
                return  # nothing to verify against (no field identified)
            if not old or strip_bidi(after.text) != strip_bidi(old):
                return  # emptied (an empty field may show its hint as text)
        raise StepError(f"could not clear the text field: it still contains {old!r}")

    def swipe(self, s: dict[str, Any]) -> None:
        w, h = self.size
        if "direction" in s and has_selector(s):
            # Drag across a specific element (e.g. a SeekBar): from its centre to one edge.
            node = self.wait_for(s, float(s.get("timeout", 10)))
            x1b, y1b, x2b, y2b = node.bounds
            cx, cy = node.center
            pad = 4
            ends = {"left": (x1b + pad, cy), "right": (x2b - pad, cy), "up": (cx, y1b + pad), "down": (cx, y2b - pad)}
            d = str(s["direction"]).lower()
            if d not in ends:
                raise StepError(f"bad swipe direction {d!r}")
            start = (cx, cy) if s.get("from_center", True) else ends[{"left": "right", "right": "left", "up": "down", "down": "up"}[d]]
            x1, y1 = start
            x2, y2 = ends[d]
        elif "direction" in s:
            d = str(s["direction"]).lower()
            cx, cy = w // 2, h // 2
            dx, dy = int(w * 0.35), int(h * 0.3)
            # "up" = finger moves up = content scrolls down (reveals items below)
            vec = {"up": (cx, cy + dy, cx, cy - dy), "down": (cx, cy - dy, cx, cy + dy),
                   "left": (cx + dx, cy, cx - dx, cy), "right": (cx - dx, cy, cx + dx, cy)}
            if d not in vec:
                raise StepError(f"bad swipe direction {d!r}")
            x1, y1, x2, y2 = vec[d]
        else:
            x1, y1 = self.point(s["x1"], s["y1"])
            x2, y2 = self.point(s["x2"], s["y2"])
        self.adb.shell(f"input swipe {x1} {y1} {x2} {y2} {int(s.get('ms', 350))}")
        self.settle(float(s.get("settle", 0.8)))

    def type_text(self, text: str) -> None:
        if not text:
            return
        if not text.isascii():
            # `input text` only supports ASCII. Fall back to the ADBKeyBoard IME
            # broadcast if that IME is installed; otherwise fail clearly.
            ime = self.adb.shell("ime list -s", check=False)
            if "com.android.adbkeyboard" not in ime:
                raise StepError(
                    "non-ASCII text (e.g. Hebrew) needs the ADBKeyBoard IME; "
                    "use ASCII text or install ADBKeyBoard (see docs/UI_TESTING.md)"
                )
            self.adb.shell("ime set com.android.adbkeyboard/.AdbIME", check=False)
            import base64
            b64 = base64.b64encode(text.encode("utf-8")).decode()
            self.adb.shell(f"am broadcast -a ADB_INPUT_B64 --es msg {b64}")
            return
        escaped = re.sub(r"([\\\"'`$&|;<>()*~?!#\[\]{}])", r"\\\1", text).replace(" ", "%s")
        self.adb.shell(f"input text {escaped}")

    # ---------------------------------------------------------------- explore
    def screen_signature(self, nodes: list[Node]) -> str:
        parts = []
        for n in nodes:
            if n.package != self.package:
                continue
            txt = n.text if (n.flag("clickable") or n.cls.endswith("Button")) else ""
            parts.append(f"{n.cls}|{n.rid}|{txt[:30]}|{n.desc[:30]}")
        return hashlib.sha1("\n".join(sorted(parts)).encode()).hexdigest()[:12]

    def candidates(self, nodes: list[Node]) -> list[Node]:
        out = []
        h = self.size[1]
        for n in nodes:
            if n.package != self.package or not n.flag("enabled"):
                continue
            if not (n.flag("clickable") or n.flag("long-clickable") or n.flag("checkable")):
                continue
            if n.area < 400 or n.area > self.size[0] * h * 0.8:
                continue
            words = f"{n.text} {n.desc} {n.rid}"
            if self.avoid and self.avoid.search(words):
                continue
            out.append(n)
        # Prefer labelled elements, top-to-bottom.
        out.sort(key=lambda n: (0 if (n.text or n.desc) else 1, n.bounds[1], n.bounds[0]))
        return out

    def explore(self, max_actions: int) -> None:
        tried: dict[str, set[str]] = {}
        seen: dict[str, str] = {}
        relaunches = 0
        stuck = 0
        t0 = time.time()
        for step in range(max_actions):
            fg = self.adb.foreground_package()
            if fg and fg != self.package:
                path = self.shot(f"left-app-to-{fg}")
                self.report.steps.append(StepResult(len(self.report.steps) + 1, "explore", f"left app to {fg}", "passed", 0, screenshot=path))
                self.adb.shell("input keyevent 4")
                self.settle(1)
                if self.adb.foreground_package() != self.package:
                    relaunches += 1
                    if relaunches > 5:
                        self.report.warnings.append("explore: app kept leaving the foreground; stopping")
                        break
                    self.launch()
                self.check_crash()
                continue
            try:
                nodes = self.nodes()
            except StepError as exc:
                self.report.warnings.append(f"explore: {exc}")
                self.settle(1)
                continue
            sig = self.screen_signature(nodes)
            if sig not in seen:
                path = self.shot(f"screen-{len(seen) + 1}")
                seen[sig] = path
                self.report.screens.append({"signature": sig, "screenshot": path, "found_at_action": str(step)})
            todo = [n for n in self.candidates(nodes) if self.node_key(n) not in tried.setdefault(sig, set())]
            if not todo:
                stuck += 1
                if stuck > 6:
                    break
                self.adb.shell("input keyevent 4")
                self.settle(1)
                if self.adb.foreground_package() != self.package:
                    relaunches += 1
                    if relaunches > 5:
                        break
                    self.launch()
                continue
            stuck = 0
            target = todo[0]
            tried[sig].add(self.node_key(target))
            r = StepResult(len(self.report.steps) + 1, "explore-tap", target.label(), "passed", 0)
            t = time.time()
            self.tap_xy(*target.center)
            self.settle(1.2)
            self.check_crash()
            r.seconds = round(time.time() - t, 2)
            if self.report.crashes:
                r.status = "failed"
                r.error = "app crashed after this tap"
                r.screenshot = self.shot("crash-after-" + target.label())
                self.report.steps.append(r)
                break
            self.report.steps.append(r)
        self.report.warnings.append(
            f"explore: {len(seen)} distinct screens, {sum(len(v) for v in tried.values())} elements tapped, "
            f"{relaunches} relaunches, {time.time() - t0:.0f}s"
        )

    @staticmethod
    def node_key(n: Node) -> str:
        return f"{n.rid}|{n.text[:40]}|{n.desc[:40]}|{n.cls}|{n.bounds[0]//20},{n.bounds[1]//20}"


# --------------------------------------------------------------------------- reports


def write_reports(r: Report, out: Path, logcat: str) -> None:
    r.finished = time.time()
    (out / "logcat.txt").write_text(logcat, encoding="utf-8")
    data = {
        "app": r.app, "package": r.package, "mode": r.mode, "passed": r.passed,
        "device": r.device, "duration_seconds": round(r.finished - r.started, 1),
        "crashes": r.crashes, "warnings": r.warnings, "screens": r.screens,
        "steps": [s.__dict__ for s in r.steps],
        "screenshots": sorted(p.name for p in (out / "screenshots").glob("*.png")),
    }
    (out / "report.json").write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")

    icon = {"passed": "✅", "failed": "❌", "skipped": "⚠️", "blocked": "⏭️"}
    md = [f"# UI test — {r.app} ({r.mode})", "",
          f"**Result:** {'✅ PASSED' if r.passed else '❌ FAILED'}  ",
          f"**Package:** `{r.package}`  ",
          f"**Device:** {r.device.get('model', '?')} · Android {r.device.get('release', '?')} (API {r.device.get('sdk', '?')}) · {r.device.get('screen', '?')}  ",
          f"**Duration:** {data['duration_seconds']}s", ""]
    if r.crashes:
        md += ["## Crashes / ANRs", ""] + [f"```\n{c[:3000]}\n```" for c in r.crashes] + [""]
    if r.steps:
        md += ["## Steps", "", "| # | Action | Detail | Result | Time |", "|---|---|---|---|---|"]
        for s in r.steps:
            det = s.detail.replace("|", "\\|")[:90]
            err = f" — {s.error.replace('|', '/')[:160]}" if s.error else ""
            md.append(f"| {s.index} | {s.action} | {det} | {icon.get(s.status, s.status)}{err} | {s.seconds}s |")
        md.append("")
    if r.warnings:
        md += ["## Notes", ""] + [f"- {w}" for w in r.warnings] + [""]
    md += ["## Screenshots", ""]
    for name in data["screenshots"]:
        md += [f"**{name}**", "", f'<img src="screenshots/{name}" width="270">', ""]
    (out / "report.md").write_text("\n".join(md), encoding="utf-8")

    cards = "\n".join(
        f'<figure><a href="screenshots/{html.escape(n)}"><img src="screenshots/{html.escape(n)}" loading="lazy"></a>'
        f"<figcaption>{html.escape(n)}</figcaption></figure>" for n in data["screenshots"]
    )
    rows = "\n".join(
        f"<tr class='{s.status}'><td>{s.index}</td><td>{html.escape(s.action)}</td><td>{html.escape(s.detail)}</td>"
        f"<td>{s.status}</td><td>{html.escape(s.error)}</td></tr>" for s in r.steps
    )
    crashes = "".join(f"<pre>{html.escape(c)}</pre>" for c in r.crashes)
    (out / "index.html").write_text(f"""<!doctype html><meta charset="utf-8">
<title>UI test — {html.escape(r.app)}</title>
<style>body{{font-family:system-ui,sans-serif;margin:24px;background:#f6f7f9}}
.grid{{display:flex;flex-wrap:wrap;gap:16px}}figure{{margin:0;background:#fff;padding:8px;border-radius:8px;box-shadow:0 1px 3px #0002}}
img{{width:240px;display:block}}figcaption{{font-size:12px;margin-top:4px}}table{{border-collapse:collapse;background:#fff}}
td,th{{border:1px solid #ddd;padding:4px 8px;font-size:13px;text-align:left}}tr.failed{{background:#fde8e8}}tr.skipped{{background:#fff7e0}}
pre{{background:#222;color:#eee;padding:12px;overflow:auto}}</style>
<h1>UI test — {html.escape(r.app)} ({html.escape(r.mode)}): {'PASSED' if r.passed else 'FAILED'}</h1>
<p>Package <code>{html.escape(r.package)}</code> · {html.escape(json.dumps(r.device, ensure_ascii=False))}</p>
{crashes}<table><tr><th>#</th><th>Action</th><th>Detail</th><th>Result</th><th>Error</th></tr>{rows}</table>
<h2>Screenshots</h2><div class="grid">{cards}</div>""", encoding="utf-8")


# --------------------------------------------------------------------------- APK helpers


def find_sdk_tool(name: str) -> str | None:
    if shutil.which(name):
        return shutil.which(name)
    for root in filter(None, [os.environ.get("ANDROID_HOME"), os.environ.get("ANDROID_SDK_ROOT"), "/usr/local/lib/android/sdk"]):
        hits = sorted(Path(root).glob(f"build-tools/*/{name}")) + sorted(Path(root).glob(f"cmdline-tools/*/bin/{name}"))
        if hits:
            return str(hits[-1])
    return None


def package_from_apk(apk: Path) -> str:
    aapt = find_sdk_tool("aapt2") or find_sdk_tool("aapt")
    if aapt:
        out = subprocess.run([aapt, "dump", "badging", str(apk)], capture_output=True, text=True).stdout
        m = re.search(r"package: name='([^']+)'", out)
        if m:
            return m.group(1)
    analyzer = find_sdk_tool("apkanalyzer")
    if analyzer:
        out = subprocess.run([analyzer, "manifest", "application-id", str(apk)], capture_output=True, text=True).stdout.strip()
        if out:
            return out.splitlines()[-1]
    return ""


def install_apk(adb: Adb, apk: Path, grant: bool) -> str:
    before = set(adb.shell("pm list packages -3", check=False).split())
    args = ["install", "-r", "-t"] + (["-g"] if grant else []) + [str(apk)]
    out = adb.run(*args, timeout=240, check=False)
    if "Success" not in out:
        # Signature mismatch with an older install: uninstall and retry once.
        pkg = package_from_apk(apk)
        if pkg and "INSTALL_FAILED_UPDATE_INCOMPATIBLE" in out:
            adb.run("uninstall", pkg, check=False)
            out = adb.run(*args, timeout=240, check=False)
        if "Success" not in out:
            raise SetupError(f"APK install failed: {out.strip()}")
    pkg = package_from_apk(apk)
    if not pkg:
        after = set(adb.shell("pm list packages -3", check=False).split())
        new = sorted(after - before)
        pkg = new[0].replace("package:", "") if new else ""
    return pkg


# --------------------------------------------------------------------------- main


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--serial", help="adb device serial (default: the only connected device)")
    ap.add_argument("--apk", type=Path, help="install this APK before testing")
    ap.add_argument("--package", default="", help="application id (auto-detected from --apk)")
    ap.add_argument("--app", default="", help="display name for reports")
    ap.add_argument("--scenario", type=Path, help="JSON scenario file")
    ap.add_argument("--explore", type=int, default=0, metavar="N",
                    help="after the scenario (or alone) auto-explore with up to N taps")
    ap.add_argument("--out", type=Path, default=Path("ui-test-results"))
    ap.add_argument("--no-grant", action="store_true", help="do not auto-grant runtime permissions")
    ap.add_argument("--screenshot-every-step", action="store_true")
    ap.add_argument("--avoid", default=DEFAULT_AVOID, help="regex of labels explore must never tap ('' = none)")
    ap.add_argument("--no-launch", action="store_true", help="do not auto-launch before an explore-only run")
    args = ap.parse_args(argv)

    scenario: dict[str, Any] = {}
    if args.scenario:
        scenario = json.loads(args.scenario.read_text(encoding="utf-8"))
        if not isinstance(scenario.get("steps"), list):
            print(f"::error::{args.scenario}: scenario must contain a 'steps' list", file=sys.stderr)
            return 2
    if not args.scenario and not args.explore:
        args.explore = 30

    adb = Adb(args.serial)
    args.out.mkdir(parents=True, exist_ok=True)
    package = args.package or scenario.get("package", "")
    mode = "+".join(m for m, on in (("scenario", bool(args.scenario)), ("explore", bool(args.explore))) if on)
    try:
        adb.wait_ready()
        if args.apk:
            grant = not args.no_grant and scenario.get("grant_permissions", True)
            installed = install_apk(adb, args.apk, grant)
            package = package or installed
        if not package:
            raise SetupError("could not determine the package; pass --package")
    except (SetupError, StepError, subprocess.TimeoutExpired) as exc:
        print(f"::error::UI test setup failed: {exc}", file=sys.stderr)
        (args.out / "setup-error.txt").write_text(str(exc), encoding="utf-8")
        return 2

    runner = Runner(adb, args.out, package, args.app or scenario.get("name", package), mode,
                    shot_every_step=bool(args.screenshot_every_step or scenario.get("screenshot_every_step")),
                    avoid=scenario.get("avoid", args.avoid))
    if args.scenario:
        runner.scenario_dir = args.scenario.resolve().parent
    runner.auto_allow_permissions = bool(scenario.get("auto_allow_permissions", True))
    runner.auto_scroll = bool(scenario.get("auto_scroll", True))
    if not runner.auto_allow_permissions:
        runner.dismissers = [d for d in runner.dismissers if d.get("id") not in PERMISSION_DISMISS_IDS]
    extra = scenario.get("dismiss", [])
    if isinstance(extra, dict):
        extra = [extra]
    runner.dismissers.extend(d for d in extra if isinstance(d, dict) and has_selector(d))
    runner.prepare_device(disable_animations=scenario.get("disable_animations", True))
    runner.collect_device_info()

    try:
        steps = scenario.get("steps", [])
        stop_on_failure = scenario.get("stop_on_failure", True)
        # After a failure the rest of the current section is not run (no cascade of errors).
        # Steps before the first "section" are setup: if setup fails, nothing after it runs.
        # A section with "critical": true behaves the same way.
        blocked_by = 0
        critical = True
        last_section_index = 0
        for i, step in enumerate(steps, 1):
            action = str(step.get("action", "")).lower()
            if action == "section":
                name = str(step.get("name", ""))
                previous_failed = bool(blocked_by) or any(x.status == "failed" for x in runner.report.steps
                                                            if x.index > last_section_index)
                last_section_index = i
                if blocked_by and critical:
                    runner.report.steps.append(StepResult(i, "section", name, "blocked", 0,
                                                          f"not run: setup/critical step {blocked_by} failed"))
                    continue
                blocked_by = 0
                critical = bool(step.get("critical", False))
                runner.report.steps.append(StepResult(i, "section", name, "passed", 0))
                print(f"--- section: {name}", flush=True)
                if previous_failed:
                    # Leave the state of a failed section behind (open dialog, search text, ...).
                    for k, rs in enumerate(scenario.get("section_reset", []), 1):
                        r = runner.run_step(i, dict(rs, optional=True, screenshot=False))
                        print(f"    reset {k}: {r.status} {r.error}".rstrip(), flush=True)
                continue
            if blocked_by:
                runner.report.steps.append(StepResult(i, action, step_detail(step), "blocked", 0,
                                                      f"not run: step {blocked_by} failed"))
                continue
            res = runner.run_step(i, step)
            runner.report.steps.append(res)
            mark = {"passed": "ok", "failed": "FAIL", "skipped": "skip"}[res.status]
            print(f"[{mark}] {i:02d} {res.action} {res.detail} {res.error}".rstrip(), flush=True)
            if runner.report.crashes:
                print("App crashed — remaining steps are not run.", flush=True)
                blocked_by = i
                for j, rest in enumerate(steps[i:], i + 1):
                    runner.report.steps.append(StepResult(j, str(rest.get("action", "")), step_detail(rest),
                                                          "blocked", 0, f"not run: app crashed at step {i}"))
                break
            if res.status == "failed" and stop_on_failure:
                blocked_by = i
        if args.explore and not runner.report.crashes:
            if not steps and not args.no_launch:
                runner.launch()
            print(f"Exploring up to {args.explore} actions…", flush=True)
            runner.explore(args.explore)
        if not runner.report.steps or runner.report.steps[-1].action != "screenshot":
            runner.shot("final")
    except (StepError, subprocess.TimeoutExpired) as exc:
        runner.report.warnings.append(f"aborted: {exc}")
        runner.report.steps.append(StepResult(len(runner.report.steps) + 1, "abort", "", "failed", 0, str(exc)))
    finally:
        for what, count in runner.dismissed.items():
            runner.report.warnings.append(f"auto-dismissed {what} ×{count}")
        runner.check_crash()
        logcat = adb.run("logcat", "-d", "-v", "threadtime", check=False, timeout=60)
        write_reports(runner.report, args.out, logcat)

    r = runner.report
    failed = [x for x in r.steps if x.status == "failed"]
    blocked = sum(1 for x in r.steps if x.status == "blocked")
    if failed:
        print(f"First failure: step {failed[0].index} {failed[0].action} {failed[0].detail} — {failed[0].error}")
    if blocked:
        print(f"{blocked} later steps were not run because of the failure.")
    print(f"\nResult: {'PASSED' if r.passed else 'FAILED'} — {len(r.steps)} steps, "
          f"{len(list((args.out / 'screenshots').glob('*.png')))} screenshots, {len(r.crashes)} crashes")
    return 0 if r.passed else 1


if __name__ == "__main__":
    sys.exit(main())
