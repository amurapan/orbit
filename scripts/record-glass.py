#!/usr/bin/env python3
"""Record the actual native transitions. No compositing or mock UI."""
from smoke import *
check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu','avd','name'),'dedicated emulator')
scale=adb('shell','settings','get','global','animator_duration_scale').strip()
try:
    adb('shell','settings','put','global','animator_duration_scale','1')
    adb('shell','am','start','-n','app.tiho.launcher/.MainActivity');wait('Домой')
    recording=subprocess.Popen(['adb','-s',SERIAL,'shell','screenrecord','--bit-rate','6000000','--time-limit','22','/data/local/tmp/tiho-glass-motion.mp4'],stdout=subprocess.PIPE,stderr=subprocess.PIPE)
    time.sleep(2)
    for x,y,delay in [(360,1160,1.8),(560,1160,1.8),(160,1160,1.8),(640,178,2.0)]:
        adb('shell','input','tap',str(x),str(y));time.sleep(delay)
    adb('shell','input','keyevent','4');time.sleep(1.8)
    for x in [360,560,160]:
        adb('shell','input','tap',str(x),'1160');time.sleep(1.8)
    stdout,stderr=recording.communicate(timeout=35)
    check(recording.returncode==0,'screen recording completed')
finally:
    if scale=='null':adb('shell','settings','delete','global','animator_duration_scale')
    else:adb('shell','settings','put','global','animator_duration_scale',scale)
adb('pull','/data/local/tmp/tiho-glass-motion.mp4',str(OUT/'tiho-glass-motion.mp4'))
check((OUT/'tiho-glass-motion.mp4').stat().st_size>50000,'video contains recorded frames')
print('NATIVE MOTION VIDEO SAVED',flush=True)
