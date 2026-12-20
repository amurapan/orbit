#!/usr/bin/env python3
"""Exercise user-selected photos and real Storage Access Framework export/import on Tiho_API35."""
import json
import sys
from horizon_ui import *


def pick_file(name):
    def document(rows):
        # DocumentsUI exposes image tiles through a description. The separate
        # "Preview the file …" button contains the same name and must be skipped.
        hit=next((n for n in rows.iter("node")
                  if n.get("content-desc","").casefold().startswith(name.casefold())),None)
        return hit if hit is not None else find(text=name,contains=True,root=rows)
    root=tree()
    hit=document(root)
    if hit is None:
        drawer=next((n for n in root.iter("node") if n.get("content-desc","") in
                     ("Show roots","Open navigation drawer","Open from","Открыть меню")),None)
        if drawer is not None:
            tap_node(drawer)
            choices=[n for n in tree().iter("node") if n.get("text") in ("Downloads","Загрузки")]
            if choices:tap_node(choices[-1])
        hit=document(tree())
        if hit is None:raise AssertionError("No file "+name)
    tap_node(hit)
    time.sleep(.9)


def photo():
    image=Path(__file__).resolve().parents[1]/"app/src/main/res/drawable-nodpi/lake.webp"
    name="TihoBackdropQA.webp"
    target="/sdcard/Download/"+name
    if name in adb("shell","ls","/sdcard/Download").splitlines():
        raise RuntimeError("Test input already present")
    try:
        adb("push",str(image),target)
        adb("shell","am","broadcast","-a","android.intent.action.MEDIA_SCANNER_SCAN_FILE","-d","file://"+target)
        launch()
        wallpaper("Маяк")
        for cancel in (True,False):
            menu()
            touch("Обои")
            touch("Фото")
            pick_file("TihoBackdropQA")
            root=tree()
            check(lookup("Выбрать другое фото",root) is not None and lookup("Фото",root).get("selected")=="true","Local image rendered as preview")
            screenshot("horizon-photo-preview")
            if cancel:
                back()
                menu()
                touch("Обои")
                check(node("Маяк").get("selected")=="true","Cancel discards selected image")
                back()
            else:
                touch("Применить")
        adb("shell","rm","-f",target)
        adb("shell","am","force-stop",PACKAGE)
        launch()
        menu()
        touch("Обои")
        check(node("Фото").get("selected")=="true","Wallpaper is independent of source after restart")
        back()
        wallpaper("Озеро")
    finally:
        adb("shell","rm","-f",target)


def backup():
    name="tiho-backup.json"
    target="/sdcard/Download/"+name
    if name in adb("shell","ls","/sdcard/Download").splitlines():
        raise RuntimeError("Existing backup will not be overwritten")
    launch()
    wallpaper("Маяк")
    settings()
    tap_node(scroll_to("Сохранить настройки"))
    touch("Save")
    time.sleep(1.2)
    data=json.loads(adb("shell","cat",target))
    check(data.get("format")=="tiho" and data["settings"]["wallpaper"]=="coast","System file picker exports current wallpaper")
    check(len(data["favorites"])>=5 and all("id" not in w for w in data["widgetLayouts"]),"Export preserves favorites without live widget IDs")
    launch()
    wallpaper("Дюны")
    settings()
    tap_node(scroll_to("Восстановить из файла"))
    pick_file(name)
    touch("Восстановить")
    time.sleep(1)
    launch()
    menu()
    touch("Обои")
    check(node("Маяк").get("selected")=="true","Import restores previous scene")
    touch("Озеро")
    touch("Применить")
    touch("Виджеты")
    check(node("Analog") is not None,"Import retains the existing Google Clock widget")
    launch()
    adb("shell","rm","-f",target)


if __name__=="__main__":
    require_test_device()
    try:
        for test in (photo,backup):
            if len(sys.argv)==1 or test.__name__ in sys.argv[1:]:
                progress("Running "+test.__name__)
                test()
        progress("FILES SCENARIO PASSED")
    except Exception:
        screenshot("horizon-files-failure")
        raise
