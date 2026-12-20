#!/usr/bin/env python3
"""Exercise the real Android host protocol with the bundled provider on Tiho_API35."""
from horizon_ui import *


def widgets():
    launch()
    touch("Виджеты")


def widget_options(label):
    return scroll_to("Настройки виджета · "+label)


def add(label,home=False):
    if home:
        launch()
        menu()
    else:
        widgets()
    touch("Добавить виджет")
    tap_node(scroll_to(label,partial=True))
    allow_widget()


def delete(label):
    widgets()
    tap_node(widget_options(label))
    touch("Удалить виджет")
    touch("Удалить")


def counter(label):
    widgets()
    hit=widget_options(label)
    root=tree()
    # The new card may be below the fold.
    if lookup("Increment",root) is None:
        tap_node(scroll_to("Increment"))
    else:
        tap_node(lookup("Increment",root))
    check(node("Counter: 1") is not None,"Provider receives its click PendingIntent")


def lifecycle():
    label="Configured counter"
    add(label,home=True)
    touch("Cancel widget")
    root=tree()
    check(lookup("Добавить виджет",root) is not None,"Cancel returns to widget picker")
    back()
    root=tree()
    check(lookup("Counter: 0",root) is None and lookup("Отменить добавление виджета",root) is None,"Canceled configuration leaves no widget")
    add(label,home=True)
    touch("Save widget")
    root=tree()
    check(lookup("Меню главного экрана",root) is not None and lookup("Counter: 0",root) is not None,"Configured widget added to home")
    tap_node(lookup("Increment",root))
    check(node("Counter: 1") is not None,"Home widget handles clicks")
    widgets()
    tap_node(widget_options(label))
    touch("Изменить высоту")
    before=node("Высота виджета").get("text")
    touch("Больше")
    touch("Сохранить")
    tap_node(widget_options(label))
    touch("Изменить высоту")
    after=node("Высота виджета").get("text")
    check(before!=after,"New size persists")
    touch("Отмена")
    tap_node(widget_options(label))
    touch("Настройки виджета")
    touch("Save widget")
    tap_node(widget_options(label))
    touch("Убрать с главного экрана")
    launch()
    check(lookup("Counter: 1",tree()) is None,"Unpin removes only the home copy")
    adb("shell","am","force-stop",PACKAGE)
    time.sleep(.65)
    widgets()
    check(widget_options(label) is not None and scroll_to("Counter: 1") is not None,"Widget survives a process restart")
    delete(label)
    widgets()
    root=tree()
    check(lookup(label,root) is None and lookup("Analog",root) is not None,"Deletion keeps the user's original clock")
    launch()


def scrolling():
    label="Scrollable tasks"
    add(label)
    tap_node(widget_options(label))
    touch("Переместить выше")
    widgets()
    root=tree()
    check(lookup("Task 1",root) is not None,"Collection widget is bound")
    before=lookup("Настройки виджета · "+label,root).get("bounds")
    items=next(n for n in root.iter("node") if n.get("resource-id","").endswith(":id/items"))
    x1,y1,x2,y2=bounds(items)
    swipe((x1+x2)//2,y2-12,(x1+x2)//2,y1+12,540)
    root=tree()
    check(lookup("Task 1",root) is None,"Collection has scrolled")
    check(lookup("Настройки виджета · "+label,root).get("bounds")==before, "Host did not take the widget gesture")
    delete(label)
    launch()


def pins():
    adb("shell","am","start","-n","app.tiho.fixture/.PinActivity")
    touch("Request shortcut pin")
    touch("Добавить")
    launch()
    touch("Counter shortcut")
    check(node("Request widget pin") is not None,"Externally pinned shortcut launches")
    touch("Request widget pin")
    touch("Добавить")
    allow_widget()
    node("Меню главного экрана")
    launch()
    touch("Increment")
    check(node("Counter: 1") is not None,"Externally pinned widget is interactive")
    touch("Counter shortcut",hold=True)
    touch("Удалить ярлык")
    touch("Удалить")
    launch()
    check(lookup("Counter shortcut",tree()) is None and "app.tiho.fixture" in adb("shell","pm","list","packages","app.tiho.fixture"),"Removing a pinned shortcut retains the provider")
    delete("Test counter")
    launch()


if __name__=="__main__":
    import sys
    require_test_device()
    if "app.tiho.fixture" not in adb("shell","pm","list","packages","app.tiho.fixture"):
        raise RuntimeError("Install the widget-fixture module first")
    try:
        for test in (lifecycle,scrolling,pins):
            if len(sys.argv)==1 or test.__name__ in sys.argv[1:]:
                progress("Running "+test.__name__)
                test()
        progress("WIDGET SCENARIO PASSED")
    except Exception:
        screenshot("horizon-widgets-failure")
        raise
