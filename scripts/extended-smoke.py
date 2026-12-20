#!/usr/bin/env python3
"""Extra checks on the dedicated emulator, after smoke.py basic and widgets."""
import argparse
import json
import re
import time
from smoke import adb, tree, find, wait, tap, tap_node, home, screenshot, check, allow_binding, OUT, SERIAL

def scroll_to(label):
    for _ in range(22):
        if find(label) is not None:return
        adb("shell","input","swipe","40","1000","40","650","550")
    raise AssertionError("Missing scroll target: "+label)

def appearance():
    home();tap(desc="Settings");tap("Theme");tap("Dark",contains=True)
    home();screenshot("home-dark");check(find("Home") is not None,"dark theme renders")
    tap(desc="Settings");screenshot("settings-dark");tap("Theme");tap("Light",contains=True)
    scroll_to("Language");tap("Language");tap("Русский")
    tap(desc="Закрыть");wait("Домой");screenshot("home-russian");check(find("Виджеты") is not None,"Russian localization applies immediately")
    tap(desc="Настройки");scroll_to("Язык");tap("Язык");tap("English");home()
    adb("shell","settings","put","system","font_scale","1.5")
    time.sleep(2);home();screenshot("home-large-text");check(find("Home") is not None,"navigation remains available with large text")
    adb("shell","settings","put","system","font_scale","1.0")
    adb("shell","settings","put","system","accelerometer_rotation","0")
    adb("shell","settings","put","system","user_rotation","1")
    time.sleep(2);home();screenshot("home-landscape");check(find("Home") is not None,"launcher supports landscape")
    adb("shell","settings","put","system","user_rotation","0")
    time.sleep(2);home()
    print("APPEARANCE SCENARIO PASSED",flush=True)

def pins():
    output=adb("shell","cmd","package","set-home-activity","app.tiho.launcher/.MainActivity")
    check("Success" in output,"Android accepts Tiho as default home")
    adb("shell","input","keyevent","3");wait("Home")
    adb("shell","am","start","-n","app.tiho.fixture/.PinActivity");tap("Request shortcut pin")
    tap("Add");home();scroll_to("Counter shortcut")
    check(find("Counter shortcut") is not None,"external app can pin shortcut")
    tap("Counter shortcut")
    check(find("Request widget pin") is not None,"pinned shortcut launches its target")
    tap("Request widget pin");tap("Add");home();tap("Widgets")
    check(find("Test counter") is not None,"external app can pin a real widget")
    home();scroll_to("Counter shortcut");tap("Counter shortcut",hold=True);tap("Remove shortcut");tap("Remove")
    check(find("Counter shortcut") is None,"shortcut removal does not uninstall its app")
    check("app.tiho.fixture" in adb("shell","pm","list","packages","app.tiho.fixture"),"shortcut provider remains installed")
    print("PIN SCENARIO PASSED",flush=True)

def backup():
    home();tap(desc="Settings");tap("Theme");tap("Light",contains=True)
    scroll_to("Back up settings");tap("Back up settings")
    tap("Save")
    time.sleep(1)
    payload=adb("shell","cat","/sdcard/Download/tiho-backup.json")
    data=json.loads(payload)
    check(data["format"]=="tiho" and data["version"]==1,"Storage Access Framework exports a valid backup")
    (OUT/"test-backup.json").write_text(payload)
    check(all("id" not in layout for layout in data["widgetLayouts"]),"exported backup contains no live widget IDs")
    home();tap(desc="Settings");tap("Theme");tap("Dark",contains=True)
    check(find("Dark") is not None,"theme changed after export")
    scroll_to("Restore from a file");tap("Restore from a file")
    tap("tiho-backup.json")
    tap("Restore")
    home();tap(desc="Settings")
    check(find("Light") is not None,"Storage Access Framework restores the exported theme")
    home();tap("Widgets");scroll_to("Test counter")
    check(find("Test counter") is not None,"restoring settings preserves local widget bindings")
    home()
    print("BACKUP SCENARIO PASSED",flush=True)

def scrolling():
    home();tap("Widgets");tap("Add a widget",contains=True);tap("Search widgets")
    adb("shell","input","text","scroll");time.sleep(1);adb("shell","input","keyevent","4")
    tap("Scrollable tasks");allow_binding();scroll_to("Scrollable tasks")
    tap(desc="Widget options: Scrollable tasks");tap("Move up")
    wait("Task 1")
    before=wait(desc="Widget options: Scrollable tasks").get("bounds")
    node=next(n for n in tree().iter("node") if n.get("resource-id","").endswith(":id/items"))
    x1,y1,x2,y2=map(int,re.findall(r"\d+",node.get("bounds")));x=str((x1+x2)//2)
    adb("shell","input","swipe",x,str(y2-12),x,str(y1+12),"500")
    check(find("Task 1") is None,"collection widget scrolls its own content")
    after=wait(desc="Widget options: Scrollable tasks").get("bounds")
    check(before==after,"outer page does not steal the widget scroll")
    screenshot("scrollable-widget")
    adb("shell","input","swipe","50","1000","50","350","400")
    header=find(desc="Widget options: Scrollable tasks")
    check(header is None or header.get("bounds")!=before,"outer page still scrolls from widget gutter")
    print("SCROLL SCENARIO PASSED",flush=True)

if __name__=="__main__":
    p=argparse.ArgumentParser();p.add_argument("scenario",choices=["appearance","pins","backup","scroll"]);args=p.parse_args()
    check(SERIAL.startswith("emulator-") and "Tiho_" in adb("emu","avd","name"),"dedicated Tiho emulator selected")
    {"appearance":appearance,"pins":pins,"backup":backup,"scroll":scrolling}[args.scenario]()
