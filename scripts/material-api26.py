#!/usr/bin/env python3
"""Upgrade/fallback check on the existing dedicated API 26 test emulator."""
from smoke import *
check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'),'dedicated emulator')
check(adb('shell','getprop','ro.build.version.sdk').strip()=='26','Android 8 selected')
adb('install','--no-incremental','-r','artifacts/tiho-1.1.0.apk')
home();check(find('Calendar') is not None and find('Lens') is not None,'upgrade retains favorites and alias on Android 8')
tap(desc='Settings');wait('Default palette');check(find('Default palette') is not None,'older Android offers the static Material palette')
tap('Theme');tap('Dark');home();screenshot('material-api26-dark')
tap('Search');tap(desc='Search apps');adb('shell','input','text','cal');wait('Calendar');check(find('Calendar') is not None,'search results remain visible with the Android 8 keyboard')
adb('shell','input','keyevent','4');adb('shell','input','keyevent','4');home();tap('Widgets')
check(find('Task 1') is not None or find('Counter: 1') is not None or find('Counter: 0') is not None,'existing RemoteViews render after upgrade on Android 8')
screenshot('material-api26-widgets')
tap(desc='Settings');tap('Theme');tap('Light');home();screenshot('material-api26-light')
print('ANDROID 8 MATERIAL SCENARIO PASSED',flush=True)
