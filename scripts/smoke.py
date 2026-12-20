#!/usr/bin/env python3
"""End-to-end UI checks on a dedicated Tiho_* Android emulator.

Build/install the debug app and widget-fixture first. Never run on a personal phone.
Use --reset for a fresh basic scenario. UI selectors use the app's English language.
"""
import argparse
import os
from pathlib import Path
import re
import subprocess
import time
import xml.etree.ElementTree as ET

SERIAL = os.environ.get("ANDROID_SERIAL", "emulator-5554")
OUT = Path(__file__).resolve().parents[1] / "artifacts"
OUT.mkdir(exist_ok=True)


def adb(*args, binary=False):
    result = subprocess.run(["adb", "-s", SERIAL, *args], capture_output=True, timeout=45)
    if result.returncode:
        raise RuntimeError(result.stderr.decode(errors="replace"))
    return result.stdout if binary else result.stdout.decode(errors="replace")


def tree():
    for _ in range(5):
        result = adb("shell", "uiautomator", "dump", "/data/local/tmp/tiho-ui-dump.xml")
        if "dumped" in result:
            xml = adb("shell", "cat", "/data/local/tmp/tiho-ui-dump.xml")
            dump = "window.xml" if SERIAL == "emulator-5560" else f"window-{SERIAL}.xml"
            (OUT / dump).write_text(xml)
            return ET.fromstring(xml)
        time.sleep(1)
    raise AssertionError("Could not read Android UI hierarchy")


def find(text=None, desc=None, contains=False, root=None):
    root = root if root is not None else tree()
    for node in root.iter("node"):
        value = node.get("content-desc" if desc is not None else "text", "")
        target = desc if desc is not None else text
        if target is not None and ((target.casefold() in value.casefold()) if contains else (target.casefold() == value.casefold())):
            return node
    return None


def wait(text=None, desc=None, contains=False):
    for _ in range(6):
        node = find(text, desc, contains)
        if node is not None:
            return node
        time.sleep(.6)
    screenshot("failure")
    raise AssertionError(f"Missing UI: text={text!r}, desc={desc!r}")


def tap_node(node, hold=False):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", node.get("bounds")))
    x, y = str((x1+x2)//2), str((y1+y2)//2)
    adb("shell", "input", *( ["swipe",x,y,x,y,"850"] if hold else ["tap",x,y]))
    time.sleep(.5)


def tap(text=None, desc=None, contains=False, hold=False):
    tap_node(wait(text,desc,contains),hold)


def screenshot(name):
    (OUT/f"{name}.png").write_bytes(adb("exec-out","screencap","-p",binary=True))


def home():
    adb("shell","am","start","-n","app.tiho.launcher/.MainActivity")
    wait("Home")


def check(condition, message):
    if not condition:
        screenshot("failure")
        raise AssertionError(message)
    print("PASS:",message,flush=True)


def basic(reset):
    if reset:
        adb("shell","pm","clear","app.tiho.launcher")
    adb("shell","am","start","-n","app.tiho.launcher/.MainActivity")
    if reset:
        wait("Make yourself at home",contains=True)
    if find("Make yourself at home",contains=True) is not None:
        screenshot("welcome")
        tap("Make yourself at home",contains=True)
    wait("Home")
    tap("Search")
    for name in ["Camera","Calendar","Chrome"]:
        if find(desc="Add to home: "+name) is not None:
            tap(desc="Add to home: "+name)
    tap("Home")
    check(find("Camera") is not None,"favorites appear on home")
    screenshot("home-light")
    tap("Search")
    tap(desc="Search apps")
    adb("shell","input","text","cam")
    time.sleep(1)
    adb("shell","input","keyevent","4")
    wait("Camera")
    check(find("Chrome") is None,"search filters unrelated apps")
    tap("Camera")
    current=adb("shell","dumpsys","activity","activities")
    check("com.android.camera" in current or "com.google.android.GoogleCamera" in current,"launches the selected app")
    home()
    tap("Camera",hold=True)
    tap("Rename")
    # The dialog selects the current name when its EditText gains focus.
    node=next(n for n in tree().iter("node") if n.get("class")=="android.widget.EditText")
    tap_node(node)
    adb("shell","input","keyevent","123")
    adb("shell","input","keyevent",*( ["67"] * len(node.get("text","")) ))
    adb("shell","input","text","Lens")
    tap("Save")
    wait("Lens")
    check(find("Lens") is not None,"renames a favorite")
    tap("Search")
    tap(desc="Search apps")
    adb("shell","input","text","Camera")
    check(find("Lens") is not None,"renamed app remains searchable by original name")
    home()
    tap("Lens",hold=True)
    tap("Hide app")
    tap("Hide")
    check(find("Lens") is None,"hiding removes app from home")
    tap("Search")
    tap(desc="Search apps")
    adb("shell","input","text","Camera")
    check(find("Lens") is None,"hidden apps do not leak into search")
    home()
    tap(desc="Settings")
    for _ in range(5):
        if find("Hidden apps") is not None:break
        adb("shell","input","swipe","360","1000","360","350","250")
    tap("Hidden apps")
    tap("Lens")
    check(find("Lens") is None,"hidden app can be restored")
    home()
    tap("Search")
    tap(desc="Search apps")
    adb("shell","input","text","Lens")
    time.sleep(1)
    adb("shell","input","keyevent","4")
    tap(desc="Add to home: Lens")
    home()
    adb("shell","am","force-stop","app.tiho.launcher")
    home()
    check(find("Lens") is not None,"favorite and alias survive process death")
    tap(desc="Edit home screen")
    tap(desc="Move up: Lens")
    tap(desc="Close")
    screenshot("home-customized")
    print("BASIC SCENARIO PASSED",flush=True)


def allow_binding():
    root=tree()
    for label in ["Allow","ALLOW","Create","CREATE"]:
        node=find(label,root=root)
        if node is not None:
            tap_node(node)
            return


def choose_widget(label):
    tap("Add a widget",contains=True)
    tap("Search widgets")
    adb("shell","input","text","counter")
    time.sleep(1)
    adb("shell","input","keyevent","4")
    tap(label)


def widgets():
    home();tap("Widgets");choose_widget("Test counter")
    allow_binding()
    wait("Counter: 0")
    tap("Increment")
    check(find("Counter: 1") is not None,"real RemoteViews click updates widget")
    screenshot("widgets-live")
    adb("shell","am","force-stop","app.tiho.launcher");home();tap("Widgets")
    check(find("Counter: 1") is not None,"widget binding and content survive process death")
    tap(desc="Widget options: Test counter");tap("Also show on home")
    home()
    for _ in range(4):
        if find("Counter: 1") is not None:break
        adb("shell","input","swipe","360","1000","360","400","250")
    check(find("Counter: 1") is not None,"widget can be pinned to home")
    tap("Widgets");tap(desc="Widget options: Test counter");tap("Resize height")
    tap("Larger");tap("Save")
    check(find("Counter: 1") is not None,"widget remains live after resizing")
    choose_widget("Configured counter");allow_binding();tap("Cancel widget")
    check(find("Configured counter") is None,"canceled configuration does not leave an empty widget")
    choose_widget("Configured counter");allow_binding()
    wait("Save widget")
    # am kill may protect the default home process. Use the dedicated emulator's
    # root shell to simulate OS process death without force-stopping its task.
    adb("root");adb("wait-for-device")
    pid=adb("shell","pidof","app.tiho.launcher").strip()
    check(pid.isdigit(),"host process identified before configuration interruption")
    adb("shell","kill","-9",pid)
    time.sleep(.5)
    check(adb("shell","pidof app.tiho.launcher || true").strip()!=pid,"original host process really ended during configuration")
    tap("Save widget")
    for _ in range(4):
        if find("Configured counter") is not None:break
        adb("shell","input","swipe","360","1000","360","400","250")
    check(find("Configured counter") is not None,"required provider configuration survives host process death")
    tap(desc="Widget options: Configured counter");tap("Remove widget");tap("Remove")
    check(find("Configured counter") is None,"deleting removes hosted widget")
    print("WIDGET SCENARIO PASSED",flush=True)


if __name__=="__main__":
    parser=argparse.ArgumentParser();parser.add_argument("scenario",choices=["basic","widgets"]);parser.add_argument("--reset",action="store_true");args=parser.parse_args()
    check(SERIAL.startswith("emulator-") and "Tiho_" in adb("emu","avd","name"),"dedicated Tiho emulator selected")
    basic(args.reset) if args.scenario=="basic" else widgets()
