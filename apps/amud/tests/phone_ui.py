"""Smoke-test the native launcher and capture the study screens at 360 dp."""
import re
import subprocess
import time
import xml.etree.ElementTree as ET
from pathlib import Path

out = Path("previews")
out.mkdir(exist_ok=True)

def adb(*args):
    return subprocess.check_output(["adb", *args])

def items():
    adb("shell", "uiautomator", "dump", "/data/local/tmp/amud.xml")
    return list(ET.fromstring(adb("shell", "cat", "/data/local/tmp/amud.xml")).iter("node"))

def tap(part):
    for attempt in range(10):
        for node in items():
            if any(part in node.get(attr, "") for attr in ("text", "content-desc")):
                x, y, xx, yy = map(int, re.findall(r"\d+", node.get("bounds")))
                adb("shell", "input", "tap", str((x+xx)//2), str((y+yy)//2))
                time.sleep(.4)
                return
        adb("shell", "input", "swipe", "360", "1070", "360", "560", "400")
    raise AssertionError((part, [node.get("text") for node in items()]))

def screen(name, expected):
    tree = items()
    for label in expected:
        assert any(label in n.get("text", "") for n in tree), (label, [node.get("text") for node in tree])
    (out / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))

adb("shell", "wm", "size", "720x1280")
adb("shell", "wm", "density", "320")
adb("install", "-r", "Amud-v1.3.apk")
adb("shell", "am", "start", "-W", "-n", "il.co.londkirs.amud/.Main")
tap("ברכות")
screen("study", ["גמרא", "רש״י", "תוספות בעמוד", "מאימתי קורין"])
tap("גמרא")
screen("marked", ["✓ נלמדה"])
adb("shell", "input", "keyevent", "16")
screen("board", ["עמודים", "חזרות", "תוספות"])
tap("פרקים")
screen("chapters", ["מאימתי", "היה קורא"])
tap("הגדרות")
tap("מצב לילה")
screen("settings-dark", ["מצב לילה"])
adb("shell", "input", "keyevent", "4")

def key(code):
    adb("shell", "input", "keyevent", str(code))
    time.sleep(.22)

tap("הלימוד היום והמסלולים")
tap("הוספת מסלול")
tap("קצב יומי")
tap("חצי עמוד")
tap("חישוב מתאריך")
tap("שמירת המסלול")
tap("הוספת מסלול")
tap("מתחילים")
tap("ג ע״א")
tap("קצב יומי")
tap("שני דפים")
tap("חישוב מתאריך")
tap("שמירת המסלול")
screen("daily", ["חצי עמוד", "שני דפים", "חצי ראשון"])
tap("חצי ראשון")
tap("מחצית ראשונה")
screen("half", ["מחצית ראשונה"])
key(16)
key(20)
key(21)
key(22)
key(19)
key(23)
screen("keypad", ["תוספות בעמוד"])
