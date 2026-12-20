#!/usr/bin/env python3
"""Real screen-size and font-scale checks. Restore all overrides on exit."""
from horizon_ui import *

require_test_device()
size=adb("shell","wm","size")
density=adb("shell","wm","density")
font=adb("shell","settings","get","system","font_scale").strip()
def original(command):
    match=re.search(r"Override [a-z]+: (\S+)",command)
    return match.group(1) if match else "reset"


def check_layout(size_px,dpi,scale,label,single_row):
    adb("shell","wm","size",size_px)
    adb("shell","wm","density",str(dpi))
    adb("shell","settings","put","system","font_scale",str(scale))
    time.sleep(1.7)
    launch()
    node("Меню главного экрана")
    root=tree()
    width,height=map(int,size_px.split("x"))
    keys=["Меню главного экрана","Поиск приложений","Все приложения","Виджеты","Calendar","Camera","Clock","Contacts","Chrome"]
    for keyname in keys:
        item=lookup(keyname,root)
        if item is None:
            screenshot("horizon-layout-failure")
            raise AssertionError("Missing "+keyname+" on "+label)
        x1,y1,x2,y2=bounds(item)
        if not(0<=x1<x2<=width and 0<=y1<y2<=height):
            raise AssertionError("Out of bounds "+keyname+" on "+label)
    check(min(bounds(lookup(k,root))[1] for k in keys[1:4])>max(bounds(lookup(k,root))[3] for k in keys[4:]),label+" bottom controls separate from favorite icons")
    if single_row:
        check(len({bounds(lookup(k,root))[1] for k in keys[4:]})==1,label+" five aligned favorites")
    screenshot("horizon-"+label)
    if label in ("large-type","landscape"):
        tap_node(lookup("Все приложения",root))
        check(node("Приложения") is not None,label+" library header visible")
        screenshot("horizon-"+label+"-apps")
        back()
        menu()
        touch("Обои")
        node("Применить")
        screenshot("horizon-"+label+"-wallpapers")
        back()


try:
    launch()
    wallpaper("Дюны")
    check_layout("720x1280",340,1.0,"compact",True)
    check_layout("1280x720",280,1.0,"landscape",True)
    check_layout("720x1500",280,1.55,"large-type",False)
    check_layout("1080x2340",420,1.0,"tall",True)
    print("LAYOUT SCENARIO PASSED",flush=True)
finally:
    adb("shell","wm","size",original(size))
    adb("shell","wm","density",original(density))
    if font=="null":adb("shell","settings","delete","system","font_scale")
    else:adb("shell","settings","put","system","font_scale",font)
    time.sleep(2)
    launch()
    wallpaper("Озеро")
