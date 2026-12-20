#!/usr/bin/env python3
"""Capture real Russian UI on the dedicated test emulator after regression scenarios."""
from smoke import *
check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'),'dedicated emulator')
home();tap('Widgets')
for label in ('Scrollable tasks','Test counter'):
    if find(desc='Widget options: '+label) is not None:
        tap(desc='Widget options: '+label);tap('Remove widget');tap('Remove')
home()
if find('Lens') is not None:
    tap('Lens',hold=True);tap('Rename');tap('Reset')
if find('Chrome') is not None:
    tap('Chrome',hold=True);tap('Remove from home')
tap(desc='Settings');tap('Theme');tap('Light')
for _ in range(22):
    if find('Language') is not None:break
    adb('shell','input','swipe','40','1000','40','650','550')
tap('Language');tap('Русский');tap(desc='Закрыть');wait('Домой');screenshot('tiho-material-home-light')
tap('Поиск');wait('Приложения');screenshot('tiho-material-apps')
adb('shell','input','keyevent','4');wait('Домой');tap('Виджеты');wait('Добавить виджет');screenshot('tiho-material-widgets')
tap('Добавить виджет');wait('Поиск виджетов');screenshot('tiho-material-widget-picker');adb('shell','input','keyevent','4')
tap(desc='Настройки');wait('Цвета из обоев');screenshot('tiho-material-settings');tap('Тема');tap('Тёмная');tap(desc='Закрыть');wait('Домой');screenshot('tiho-material-home-dark')
print('MATERIAL SCREENSHOTS SAVED',flush=True)
