#!/usr/bin/env python3
"""Capture real Russian text UI on the dedicated 720x1280 Tiho emulator.
Expects onboarded English UI and a Google Clock Analog widget.
"""
from smoke import *

check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'), 'dedicated emulator')
home()
if find('Lens') is not None:
    tap('Lens', hold=True); tap('Rename'); tap('Reset')
if find('Chrome') is not None:
    tap('Chrome', hold=True); tap('Remove from home')
tap('Widgets'); wait('Analog')
tap(desc='Widget options: Analog'); tap('Resize height')
before = next(n.get('text') for n in tree().iter('node') if n.get('text','').startswith('Height: '))
tap('Larger'); tap('Save'); wait('Analog')
tap(desc='Widget options: Analog'); tap('Resize height')
after = next(n.get('text') for n in tree().iter('node') if n.get('text','').startswith('Height: '))
check(before != after, 'text resize controls change and persist real widget height')
tap('Smaller'); tap('Save')
adb('shell','input','tap','360','660'); time.sleep(1)
check('com.google.android.deskclock' in adb('shell','dumpsys','activity','activities').split('topResumedActivity=')[-1].split('\n')[0], 'Google Clock widget still opens its provider')
home(); tap(desc='Settings'); tap('Theme'); tap('Light', contains=True)
for _ in range(22):
    if find('Language') is not None: break
    adb('shell','input','swipe','40','1000','40','650','550')
tap('Language'); tap('Русский'); tap(desc='Закрыть'); wait('Домой'); screenshot('tiho-text-home-light')
tap('Поиск'); wait('Приложения'); screenshot('tiho-text-apps')
adb('shell','input','keyevent','4'); wait('Домой')
tap(desc='Изменить главный экран'); wait('Ваш экран'); screenshot('tiho-text-edit'); tap(desc='Закрыть')
tap('Виджеты'); wait('Analog'); screenshot('tiho-text-widgets')
tap('Добавить виджет'); wait('Поиск виджетов'); screenshot('tiho-text-widget-picker'); adb('shell','input','keyevent','4')
tap(desc='Настройки'); wait('Тема'); screenshot('tiho-text-settings')
tap('Тема'); tap('Тёмная'); tap(desc='Закрыть'); wait('Домой'); screenshot('tiho-text-home-dark')
tap('Поиск'); wait('Приложения'); screenshot('tiho-text-apps-dark')
adb('shell','input','keyevent','4'); wait('Домой'); tap(desc='Настройки'); tap('Тема'); tap('Светлая'); tap(desc='Закрыть')
print('TEXT SCREENSHOTS SAVED', flush=True)
