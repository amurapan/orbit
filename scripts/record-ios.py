#!/usr/bin/env python3
"""Record the native icon dock and page transitions on an isolated emulator."""
from smoke import *
check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'),'dedicated emulator')
scale=adb('shell','settings','get','global','animator_duration_scale').strip()
try:
    adb('shell','settings','put','global','animator_duration_scale','1')
    adb('shell','am','start','-n','app.tiho.launcher/.MainActivity');wait(desc='Домой')
    r=tree();positions={}
    for name in ['Домой','Виджеты','Поиск','Настройки']:
        node=[n for n in r.iter('node') if n.get('content-desc')==name][-1]
        x1,y1,x2,y2=map(int,re.findall(r'\d+',node.get('bounds')))
        positions[name]=(str((x1+x2)//2),str((y1+y2)//2))
    recording=subprocess.Popen(['adb','-s',SERIAL,'shell','screenrecord','--bit-rate','6000000','--time-limit','22','/data/local/tmp/tiho-ios-motion.mp4'],stdout=subprocess.PIPE,stderr=subprocess.PIPE)
    time.sleep(2)
    for name in ['Виджеты','Поиск','Домой','Настройки']:
        adb('shell','input','tap',*positions[name]);time.sleep(1.8)
    adb('shell','input','keyevent','4');time.sleep(1.8)
    for name in ['Поиск','Виджеты','Домой']:
        adb('shell','input','tap',*positions[name]);time.sleep(1.8)
    recording.communicate(timeout=35)
    check(recording.returncode==0,'screen recording completed')
    adb('pull','/data/local/tmp/tiho-ios-motion.mp4',str(OUT/'tiho-ios-motion.mp4'))
    check((OUT/'tiho-ios-motion.mp4').stat().st_size>50000,'video contains recorded frames')
finally:
    if scale=='null':adb('shell','settings','delete','global','animator_duration_scale')
    else:adb('shell','settings','put','global','animator_duration_scale',scale)
print('IOS MOTION VIDEO SAVED',flush=True)
