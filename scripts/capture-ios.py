#!/usr/bin/env python3
"""Capture the current signed build on the prepared Tiho_* emulator."""
from smoke import *
check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'),'dedicated emulator')
def launch():
    adb('shell','am','start','-n','app.tiho.launcher/.MainActivity');wait(desc='Домой')
def nav(name):tap(desc=name)
def theme(name):
    launch();nav('Настройки');tap('Тема');tap(name,contains=True);nav('Закрыть');wait(desc='Домой')
theme('Светлая');screenshot('tiho-ios-home-light')
nav('Поиск');wait('Calendar');screenshot('tiho-ios-apps-light');tap(desc='Calendar',hold=True);wait('Переименовать');screenshot('tiho-ios-app-menu');tap('Отмена')
nav('Настройки');wait('Тема');screenshot('tiho-ios-settings');nav('Закрыть');nav('Изменить главный экран');screenshot('tiho-ios-edit');nav('Закрыть')
nav('Виджеты');wait('Analog');screenshot('tiho-ios-widgets');tap('Добавить виджет');wait('Поиск виджетов');screenshot('tiho-ios-widget-picker');adb('shell','input','keyevent','4')
theme('Тёмная');screenshot('tiho-ios-home-dark');nav('Поиск');wait('Calendar');screenshot('tiho-ios-apps-dark');nav('Виджеты');wait('Analog');screenshot('tiho-ios-widgets-dark');launch()
print('10 FINAL RELEASE SCREENSHOTS SAVED',flush=True)
