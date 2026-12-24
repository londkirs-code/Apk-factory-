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
        for node in sorted(items(), key=lambda n: part not in [n.get(a,"").strip("\u200f ") for a in ("text","content-desc")]):
            if any(part in node.get(attr, "") for attr in ("text", "content-desc")):
                x, y, xx, yy = map(int, re.findall(r"\d+", node.get("bounds")))
                adb("shell", "input", "tap", str((x+xx)//2), str((y+yy)//2))
                time.sleep(.4)
                return
        adb("shell", "input", "swipe", "360", "1070", "360", "560", "400")
    print(adb("shell","logcat","-d","-s","Amud:E","AndroidRuntime:E")[-3000:].decode(errors="ignore"))
    raise AssertionError((part, [node.get("text") for node in items()]))

def screen(name, expected):
    tree = items()
    if not any(n.get("package")=="il.co.londkirs.amud" for n in tree):
        print(adb("shell","logcat","-d","-s","Amud:E","AndroidRuntime:E")[-4500:].decode(errors="ignore"))
    for label in expected:
        assert any(label in n.get("text", "") or label == n.get("content-desc") for n in tree), (label, [node.get("text") for node in tree])
    (out / (name + ".png")).write_bytes(adb("exec-out", "screencap", "-p"))

adb("shell", "wm", "size", "720x1600")
adb("shell", "wm", "density", "320")
adb("install", "-r", "Amud-v2.1.apk")
adb("shell", "am", "start", "-W", "-n", "il.co.londkirs.amud/.Main")
screen("welcome", ["בית המדרש שלך"])
tap("המשך")
screen("guide", ["מה לומדים היום"])
tap("המשך")
screen("start", ["יצירת מסלול ראשון"])
tap("מעבר למסלולים")
screen("home", ["הוספת מסלול"])
tap("ספריית המסכתות")
screen("library", ["ברכות"])
tap("ברכות")
screen("study", ["גמרא", "רש״י", "תוספות בעמוד", "מאימתי קורין"])
tap("העמוד הבא")
screen("next",["ב ע״ב"])
tap("העמוד הקודם")
tap("גמרא")
screen("marked", ["מסומן"])
tap("גמרא")
adb("shell", "input", "keyevent", "16")
screen("board", ["עמודים", "חזרות", "תוספות"])
tap("פרקים")
screen("chapters", ["מאימתי", "היה קורא"])
tap("הגדרות")
tap("תצוגה והתאמה אישית")
tap("לילה")
screen("settings-dark", ["לילה", "הנפשות"])
adb("shell", "input", "keyevent", "4")
adb("shell", "input", "keyevent", "4")

def key(code, expected=None):
    adb("shell", "input", "keyevent", str(code))
    time.sleep(.35)
    focused = [n.get("content-desc","") for n in items() if n.get("focused")=="true"]
    print(code, focused)
    if expected:
        assert any(expected in x for x in focused), (code,expected,focused)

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
tap("תצוגת הוויג׳ט")
screen("widget", ["ויג׳ט למסך הבית", "חצי ראשון"])
tap("מעבר למסלול הבא")
screen("widget-next", ["ג ע״א"])
key(4)
tap("מסלולים")
screen("tracks-return", ["חצי ראשון","שני דפים"])
tap("חצי ראשון")
tap("מחצית ראשונה")
screen("half", ["מחצית ראשונה"])
key(16)
key(20,"ד ע״ב")
key(21,"ה ע״א")
key(22,"ד ע״ב")
key(19,"ב ע״א")
key(23)
screen("keypad", ["תוספות בעמוד"])

tap("מסלולים")
screen("progress", ["הושלם להיום"])
adb("shell", "am", "force-stop", "il.co.londkirs.amud")
adb("shell", "am", "start", "-W", "-n", "il.co.londkirs.amud/.Main")
screen("reopen", ["המסלולים שלי", "שני דפים", "הושלם להיום"])
