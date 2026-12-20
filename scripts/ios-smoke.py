#!/usr/bin/env python3
"""Native UI regression/captures on the prepared Russian Tiho_* demo emulator."""
from smoke import *
check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'),'dedicated emulator')
def nav(name):tap(desc=name)
def launch():
    adb('shell','am','start','-n','app.tiho.launcher/.MainActivity');wait(desc='Домой')
def theme(name):
    launch();nav('Настройки');tap('Тема');tap(name,contains=True);nav('Закрыть');wait(desc='Домой')
def setting(title):
    for _ in range(15):
        if find(title) is not None:return
        adb('shell','input','swipe','40','1000','40','600','450')
    raise AssertionError(title)
def menu(name):tap(desc=name,hold=True)
launch();check(find('Calendar') is not None and find('Camera') is not None,'upgrade preserves favorites')
theme('Светлая')
# Add real installed apps to this isolated demonstration home via the actual menu.
nav('Поиск')
for name in ['Chrome','Clock','Contacts']:
    menu(name)
    if find('На главный экран') is not None:tap('На главный экран')
    else:tap('Отмена')
nav('Домой');check(find('Contacts') is not None,'long press menu pins apps to icon grid');screenshot('tiho-ios-home-light')
menu('Chrome');tap('Убрать с главного');check(find('Chrome') is None,'home menu removes favorite');nav('Поиск');menu('Chrome');tap('На главный экран')
screenshot('tiho-ios-apps-light')
r=tree();cal=find(desc='Calendar',root=r);cam=find(desc='Camera',root=r)
check(cal is not None and cam is not None and re.findall(r'\d+',cal.get('bounds'))[1]==re.findall(r'\d+',cam.get('bounds'))[1],'app library uses a grid')
menu('Calendar');screenshot('tiho-ios-app-menu');tap('Отмена')
tap(desc='Поиск приложений');adb('shell','input','text','cal');wait('Calendar');check(find(desc='Домой') is None,'keyboard hides dock');adb('shell','input','keyevent','4');wait(desc='Домой');check(find('Calendar') is not None,'Back retains filtered results');adb('shell','input','keyevent','4');wait(desc='Домой')
nav('Настройки');screenshot('tiho-ios-settings');tap(desc='Прозрачность');check(find(desc='Прозрачность').get('checked')=='false','transparency off');tap(desc='Прозрачность');tap(desc='Плавные анимации');check(find(desc='Плавные анимации').get('checked')=='false','motion off');tap(desc='Плавные анимации')
setting('Порядок приложений');tap('Порядок приложений');tap(desc='Выше: Camera');nav('Закрыть');r=tree();names=[n.get('text') for n in r.iter('node') if n.get('text') in ['Camera','Calendar']];check(names==['Camera','Calendar'],'favorites can be reordered')
nav('Настройки');setting('Порядок приложений');tap('Порядок приложений');tap(desc='Ниже: Camera');screenshot('tiho-ios-edit');nav('Закрыть')
tap(desc='Camera');time.sleep(1);active=adb('shell','dumpsys','activity','activities');check('com.android.camera' in active or 'com.google.android.GoogleCamera' in active,'icon opens application');launch()
nav('Виджеты');wait('Analog');screenshot('tiho-ios-widgets');tap(desc='Настройки виджета: Analog');tap('Изменить высоту');before=next(n.get('text') for n in tree().iter('node') if n.get('text','').startswith('Высота: '));tap('Больше');tap('Сохранить');tap(desc='Настройки виджета: Analog');tap('Изменить высоту');after=next(n.get('text') for n in tree().iter('node') if n.get('text','').startswith('Высота: '));check(before!=after,'widget resize persists');tap('Меньше');tap('Сохранить')
adb('shell','input','tap','360','550');time.sleep(1);active=adb('shell','dumpsys','activity','activities');check('com.google.android.deskclock' in active.split('topResumedActivity=')[-1].split('\n')[0],'real widget opens provider');launch()
nav('Виджеты');tap('Добавить виджет');wait('Поиск виджетов');screenshot('tiho-ios-widget-picker');adb('shell','input','keyevent','4')
theme('Тёмная');screenshot('tiho-ios-home-dark');nav('Поиск');screenshot('tiho-ios-apps-dark');nav('Виджеты');screenshot('tiho-ios-widgets-dark');launch()
adb('shell','am','force-stop','app.tiho.launcher');launch();check(find('Contacts') is not None,'favorites survive restart');nav('Виджеты');check(find('Analog') is not None,'widget survives restart');launch()
print('IOS DESIGN SCENARIO PASSED',flush=True)
