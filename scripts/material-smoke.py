#!/usr/bin/env python3
"""Material 3 regression checks on a dedicated Tiho emulator, after basic/widgets.
Uses Pillow to compare the rendered clock container across color palettes.
"""
from smoke import *
from PIL import Image

check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'), 'dedicated emulator')
home();tap(desc='Settings');tap('Theme');tap('Light');home()
screenshot('m3-home-dynamic')
colors=[]
for palette in ('Sage','Plum'):
    tap(desc='Settings');tap(palette);home();screenshot('m3-home-'+palette.lower())
    colors.append(Image.open(OUT/('m3-home-'+palette.lower()+'.png')).getpixel((360,270)))
check(colors[0]!=colors[1], 'manual palettes change the rendered Material color roles')
tap(desc='Settings');tap('Wallpaper colors');home();screenshot('m3-home-system')
check(Image.open(OUT/'m3-home-dynamic.png').getpixel((360,270))==Image.open(OUT/'m3-home-system.png').getpixel((360,270)), 'wallpaper palette restores the system colors')
tap(desc='Settings');adb('shell','input','keyevent','4');wait('Home')
check(find('Settings') is None,'system Back returns from settings to home')
tap('Search');tap(desc='Search apps');adb('shell','input','text','cal');wait('Calendar')
adb('shell','input','keyevent','4');check(find('Calendar') is not None,'Back dismisses the keyboard without losing search')
adb('shell','input','keyevent','4');wait('Home')
print('MATERIAL SCENARIO PASSED',flush=True)
