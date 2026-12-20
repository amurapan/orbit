#!/usr/bin/env python3
"""Release APK checks for actions that leave the launcher or change local presentation."""
import sys
from horizon_ui import *


def glance():
    launch()
    root=tree()
    clock=next(n for n in root.iter("node") if re.fullmatch(r"\d{1,2}:\d{2}",n.get("text","")))
    tap_node(clock)
    check(wait_resumed("deskclock"),"Clock opens alarms")
    launch()
    node("Меню главного экрана")
    root=tree()
    date=next(n for n in root.iter("node") if re.match(r"[^,]+, \d",n.get("text","")))
    tap_node(date)
    check(wait_resumed("calendar"),"Date opens the calendar")
    launch()


def drag():
    launch()
    menu()
    touch("Избранное")
    root=tree()
    before=center(lookup("Camera",root))[1]>center(lookup("Calendar",root))[1]
    if not before:
        touch("Ниже · Camera")
        root=tree()
    start=center(lookup("Camera",root))
    end=center(lookup("Calendar",root))
    adb("shell","input","draganddrop",*map(str,(*start,*end,700)))
    time.sleep(.8)
    root=tree()
    check(center(lookup("Camera",root))[1]<center(lookup("Calendar",root))[1],"Drag reorders favorites")
    tap_node(lookup("Ниже · Camera",root))
    back()


def management():
    launch()
    touch("Все приложения")
    touch("Gmail",hold=True)
    touch("Переименовать")
    field=next(n for n in tree().iter("node") if n.get("class")=="android.widget.EditText")
    tap_node(field)
    time.sleep(.5)
    adb("shell","input","keycombination","KEYCODE_CTRL_LEFT","KEYCODE_A")
    input_text("InboxTrial")
    touch("Сохранить")
    check(node("InboxTrial") is not None,"New name appears in the grid")
    touch("Поиск приложений")
    input_text("gmail")
    back()
    hit=node("InboxTrial")
    check(hit is not None,"Search by original name after rename")
    tap_node(hit,hold=True)
    touch("Переименовать")
    touch("Сбросить")
    touch("Gmail",hold=True)
    touch("Скрыть приложение")
    touch("Скрыть")
    root=tree()
    check(lookup("Ничего не найдено",root,True) is not None and
          find(desc="Gmail",root=root) is None,"Hidden app removed from filtered results")
    launch()
    settings()
    tap_node(scroll_to("Скрытые приложения"))
    touch("Gmail")
    check(node("Скрытых приложений нет") is not None,"Unhide from hidden apps page")
    back()
    check(lookup("Скрытые приложения",tree()) is not None,"Settings scroll position survives child page")
    back()
    touch("Все приложения")
    check(node("Gmail") is not None,"App can be restored to the library")
    back()


if __name__=="__main__":
    require_test_device()
    try:
        for test in (glance,drag,management):
            if len(sys.argv)==1 or test.__name__ in sys.argv[1:]:
                progress("Running "+test.__name__)
                test()
        progress("ACTIONS SCENARIO PASSED")
    except Exception:
        screenshot("horizon-actions-failure")
        raise
