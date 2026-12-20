#!/usr/bin/env python3
"""Check large fonts and rotation on the prepared Tiho_* emulator."""
from smoke import *
check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'), 'dedicated emulator')
previous={('system','font_scale'):adb('shell','settings','get','system','font_scale').strip(),('system','accelerometer_rotation'):adb('shell','settings','get','system','accelerometer_rotation').strip(),('system','user_rotation'):adb('shell','settings','get','system','user_rotation').strip()}
try:
    adb('shell','settings','put','system','font_scale','2.0')
    adb('shell','am','start','-n','app.tiho.launcher/.MainActivity');wait(desc='Домой')
    screenshot('ios-font-200')
    tap(desc='Поиск');wait('Приложения');check(find('Calendar') is not None, '200 percent font keeps app list accessible')
    tap(desc='Домой');tap(desc='Настройки');wait('Тема');screenshot('ios-font-200-settings');tap(desc='Закрыть')
    adb('shell','settings','put','system','font_scale','1.0')
    adb('shell','settings','put','system','accelerometer_rotation','0')
    adb('shell','settings','put','system','user_rotation','1')
    time.sleep(2);wait(desc='Домой');screenshot('ios-landscape');tap(desc='Поиск');wait('Приложения');check(find('Calendar') is not None, 'landscape navigation and app list')
finally:
    for (namespace,key), value in previous.items():
        if value=='null':adb('shell','settings','delete',namespace,key)
        else:adb('shell','settings','put',namespace,key,value)
    adb('shell','am','start','-n','app.tiho.launcher/.MainActivity')
print('LAYOUT CHECKS PASSED',flush=True)
