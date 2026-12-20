"""Shared UI helpers. Use only on a dedicated Tiho_* Android emulator."""
import os
import re
import time
from pathlib import Path

from smoke import OUT, SERIAL, adb, check, find, screenshot, tap_node, tree

PACKAGE = "app.tiho.launcher"
MAIN = PACKAGE + "/.MainActivity"


def require_test_device():
    if not SERIAL.startswith("emulator-") or not adb("emu", "avd", "name").startswith("Tiho_"):
        raise RuntimeError("Expected a dedicated Tiho_* emulator")
    print("Testing", SERIAL, adb("emu", "avd", "name").splitlines()[0], flush=True)


def bounds(node):
    return tuple(map(int, re.findall(r"-?\d+", node.get("bounds"))))


def center(node):
    x, y, right, bottom = bounds(node)
    return (x + right) // 2, (y + bottom) // 2


def lookup(label, root, partial=False):
    for attr in ("content-desc", "text"):
        for node in root.iter("node"):
            text = node.get(attr, "").casefold()
            if text == label.casefold() or partial and label.casefold() in text:
                return node


def node(label, partial=False, attempts=3):
    for _ in range(attempts):
        root = tree()
        hit = lookup(label, root, partial)
        if hit is not None:
            return hit
        time.sleep(.4)
    screenshot("horizon-failure")
    raise AssertionError(f"Missing {label!r} in {labels(root)!r}")


def labels(root=None):
    if root is None:
        root = tree()
    return [n.get("content-desc") or n.get("text") for n in root.iter("node")
            if n.get("content-desc") or n.get("text")]


def touch(label, partial=False, hold=False):
    tap_node(node(label, partial), hold)


def key(code):
    adb("shell", "input", "keyevent", str(code))
    time.sleep(.4)


def back():
    key(4)


def swipe(x1, y1, x2, y2, ms=330):
    adb("shell", "input", "swipe", *[str(i) for i in (x1, y1, x2, y2, ms)])
    time.sleep(.6)


def tapxy(x, y):
    adb("shell", "input", "tap", str(x), str(y))
    time.sleep(.6)


def device_size():
    return tuple(map(int, re.findall(r"(\d+)x(\d+)", adb("shell", "wm", "size"))[-1]))


def launch():
    adb("shell", "am", "start", "-n", MAIN)
    time.sleep(.7)


def menu():
    touch("Меню главного экрана")


def settings():
    menu()
    touch("Настройки")


def scroll_to(label, partial=False, direction=1):
    width, height = device_size()
    for _ in range(16):
        hit = lookup(label, tree(), partial)
        if hit is not None and bounds(hit)[3] - bounds(hit)[1] > 19:
            return hit
        y1, y2 = int(height * .78), int(height * .35)
        if direction < 0:
            y1, y2 = y2, y1
        swipe(width // 3, y1, width // 3, y2, 550)
    screenshot("horizon-failure")
    raise AssertionError("Cannot reach " + label)


def theme(label):
    launch()
    settings()
    tap_node(scroll_to("Тема меню"))
    touch(label)
    time.sleep(.7)
    launch()


def wallpaper(label):
    menu()
    touch("Обои")
    touch(label)
    touch("Применить")
    time.sleep(.7)


def wait_resumed(component):
    for _ in range(15):
        activities = adb("shell", "dumpsys", "activity", "activities")
        if any(component in line for line in activities.splitlines()
               if "topResumedActivity" in line or "mResumedActivity" in line):
            return True
        time.sleep(.3)
    return False


def input_text(text):
    adb("shell", "input", "text", text)
    time.sleep(.55)


def allow_widget():
    root = tree()
    for label in ("Allow", "Create", "Разрешить", "Создать", "Add widget"):
        hit = lookup(label, root)
        if hit is not None and hit.get("package") != PACKAGE:
            tap_node(hit)
            break


def progress(msg):
    print(msg, flush=True)
