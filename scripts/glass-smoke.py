#!/usr/bin/env python3
"""Glass UI regression + real captures on a dedicated Tiho_* 720x1280 emulator.
Expects Russian UI, Camera/Calendar favorites and an Analog Google Clock widget.
"""
from smoke import *

check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'),'dedicated emulator')
def ru_home():
    adb('shell','am','start','-n','app.tiho.launcher/.MainActivity');wait('Домой')
def setting(title):
    for _ in range(22):
        if find(title) is not None:return
        adb('shell','input','swipe','40','1000','40','650','550')
    raise AssertionError('Missing setting: '+title)
def theme(label):
    ru_home();tap(desc='Настройки');tap('Тема');tap(label,contains=True);tap(desc='Закрыть');wait('Домой')

ru_home();check(find('Camera') is not None and find('Calendar') is not None,'upgrade keeps favorites')
theme('Светлая');screenshot('tiho-glass-home-light')
tap(desc='Настройки');check(find('Тихо') is not None,'settings identity has readable text');screenshot('tiho-glass-settings')
tap(desc='Прозрачность');check(find(desc='Прозрачность').get('checked')=='false','transparency can be disabled');tap(desc='Закрыть');screenshot('glass-reduced-transparency')
tap(desc='Настройки');tap(desc='Прозрачность');tap(desc='Плавные анимации');check(find(desc='Плавные анимации').get('checked')=='false','motion can be disabled');tap(desc='Закрыть');tap('Поиск');wait('Приложения');tap('Домой');tap(desc='Настройки');tap(desc='Плавные анимации');tap(desc='Закрыть')
check(find('Домой') is not None,'navigation works with motion disabled')
tap('Поиск');wait('Приложения');screenshot('tiho-glass-apps');tap(desc='Поиск приложений');adb('shell','input','text','cal');wait('Calendar')
check(find('Домой') is None,'keyboard hides dock');screenshot('glass-search-keyboard');adb('shell','input','keyevent','4');wait('Домой');check(find('Calendar') is not None,'Back preserves search results');adb('shell','input','keyevent','4');wait('Домой')
tap('Поиск');tap(desc='На главный экран: Chrome');tap('Домой');check(find('Chrome') is not None,'plus pins app');tap('Поиск');tap(desc='Убрать с главного: Chrome');tap('Домой');check(find('Chrome') is None,'checkmark removes favorite')
tap(desc='Изменить главный экран');tap(desc='Выше: Camera');tap(desc='Закрыть');r=tree();names=[n.get('text') for n in r.iter('node') if n.get('text') in ['Camera','Calendar']];check(names==['Camera','Calendar'],'icon actions reorder favorites')
tap(desc='Изменить главный экран');tap(desc='Ниже: Camera');screenshot('tiho-glass-edit');tap(desc='Закрыть');tap('Camera');time.sleep(1);active=adb('shell','dumpsys','activity','activities');check('com.android.camera' in active or 'com.google.android.GoogleCamera' in active,'favorite opens app');ru_home()
tap('Виджеты');wait('Analog');screenshot('tiho-glass-widgets');tap(desc='Настройки виджета: Analog');tap('Изменить высоту')
before=next(n.get('text') for n in tree().iter('node') if n.get('text','').startswith('Высота: '));tap('Больше');tap('Сохранить');tap(desc='Настройки виджета: Analog');tap('Изменить высоту');after=next(n.get('text') for n in tree().iter('node') if n.get('text','').startswith('Высота: '));check(before!=after,'widget resizes and persists');tap('Меньше');tap('Сохранить')
adb('shell','input','tap','360','660');time.sleep(1);active=adb('shell','dumpsys','activity','activities');check('com.google.android.deskclock' in active.split('topResumedActivity=')[-1].split('\n')[0],'real widget opens provider')
ru_home();tap('Виджеты');tap('Добавить виджет');wait('Поиск виджетов');screenshot('tiho-glass-widget-picker');adb('shell','input','keyevent','4')
theme('Тёмная');screenshot('tiho-glass-home-dark');tap('Поиск');wait('Приложения');screenshot('tiho-glass-apps-dark');tap('Виджеты');wait('Analog');screenshot('tiho-glass-widgets-dark')
# Android's system setting must also be respected; restore the emulator's prior setting.
scale=adb('shell','settings','get','global','animator_duration_scale').strip()
adb('shell','settings','put','global','animator_duration_scale','0');ru_home();tap('Поиск');wait('Приложения');check(find('Calendar') is not None,'system-disabled animation remains usable')
if scale=='null':adb('shell','settings','delete','global','animator_duration_scale')
else:adb('shell','settings','put','global','animator_duration_scale',scale)
ru_home();adb('shell','am','force-stop','app.tiho.launcher');ru_home();check(find('Calendar') is not None,'favorites survive restart');tap('Виджеты');check(find('Analog') is not None,'widget survives restart');ru_home()
print('GLASS SCENARIO PASSED',flush=True)
