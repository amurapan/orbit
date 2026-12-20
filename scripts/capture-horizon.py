#!/usr/bin/env python3
"""Save real, full-resolution screencaps of Tiho 2.0. Use a Russian Tiho_* test installation."""
import sys
from horizon_ui import *


def capture(name):
    time.sleep(.9)
    screenshot("horizon-"+name)
    progress("Captured "+name)


def primary():
    launch()
    node("Меню главного экрана")
    wallpaper("Озеро")
    capture("01-home")
    menu()
    capture("04-menu")
    touch("Обои")
    node("Применить")
    capture("05-wallpapers")
    touch("Маяк")
    touch("Применить")
    capture("02-coast")
    wallpaper("Дюны")
    capture("03-dunes")
    wallpaper("Озеро")


def pages():
    theme("Тёмная")
    touch("Все приложения")
    root=tree()
    if lookup("Сетка",root) is not None:
        tap_node(lookup("Сетка",root))
    node("Список")
    capture("06-apps")
    touch("Список")
    capture("07-list")
    touch("Сетка")
    back()
    menu()
    touch("Избранное")
    node("Выбрать приложения")
    capture("08-favorites")
    touch("Выбрать приложения")
    node("Готово")
    capture("09-selection")
    back()
    back()
    settings()
    node("Главный экран")
    capture("10-settings")
    back()
    touch("Виджеты")
    root=tree()
    capture("11-widgets")
    if lookup("показать месяц",root,True) is not None:
        tap_node(lookup("показать месяц",root,True))
        capture("12-month")
        touch("показать неделю",True)
    touch("Добавить виджет")
    node("Поиск виджетов")
    capture("13-picker")
    back()
    back()
    theme("Светлая")
    touch("Все приложения")
    node("Список")
    capture("14-light")
    back()
    settings()
    node("Главный экран")
    capture("15-settings-light")
    back()
    theme("Тёмная")


def widgets():
    launch()
    touch("Виджеты")
    root=tree()
    hit=next(n for n in root.iter("node") if n.get("content-desc","").startswith("Настройки виджета · "))
    tap_node(hit)
    root=tree()
    if lookup("На главный экран",root) is None:
        raise AssertionError("Start with the first widget on the widgets page only")
    tap_node(lookup("На главный экран",root))
    back()
    node("Меню главного экрана")
    capture("16-widget-home")
    touch("Виджеты")
    hit=next(n for n in tree().iter("node") if n.get("content-desc","").startswith("Настройки виджета · "))
    tap_node(hit)
    touch("Убрать с главного экрана")
    back()


def details():
    launch()
    touch("Поиск приложений")
    time.sleep(1.2)
    input_text("ka")
    root=tree()
    if lookup("Камера",root) is None:
        raise AssertionError("Use Russian as the Android language for the search capture")
    capture("17-search")
    launch()
    touch("Камера",hold=True)
    node("Переименовать")
    capture("18-actions")
    touch("Закрыть")
    wallpaper("Графит")
    node("Меню главного экрана")
    capture("19-graphite")
    wallpaper("Озеро")


if __name__=="__main__":
    require_test_device()
    for section in (primary,pages,widgets,details):
        if len(sys.argv)==1 or section.__name__ in sys.argv[1:]:
            section()
    progress("CAPTURE COMPLETE")
