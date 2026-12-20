#!/usr/bin/env python3
"""Record the release APK on a Russian-language test image with one or more widgets."""
import shutil
import subprocess
from horizon_ui import *

require_test_device()
path="/data/local/tmp/tiho-horizon-tour.mp4"
result=OUT/"tiho-horizon-tour.mp4"
native=OUT/"horizon-native-tour.mp4"
scale=adb("shell","settings","get","global","animator_duration_scale").strip()
recording=None
try:
    adb("shell","settings","put","global","animator_duration_scale","1")
    launch()
    root=tree()
    home_menu=center(lookup("Меню главного экрана",root))
    widgets=center(lookup("Виджеты",root))
    all_apps=center(lookup("Все приложения",root))
    w,h=device_size()
    tapxy(*home_menu)
    scene=center(node("Обои"))
    tapxy(*scene)
    root=tree()
    lake=center(lookup("Озеро",root))
    dunes=center(lookup("Дюны",root))
    coast=center(lookup("Маяк",root))
    apply=center(lookup("Применить",root))
    tapxy(*lake)
    tapxy(*apply)
    node("Меню главного экрана")
    # Warm up the installed packages and cache outside the take.
    tapxy(*all_apps)
    view_switch=center(node("Список"))
    back()
    tapxy(*widgets)
    month=center(node("показать месяц",True))
    back()
    node("Меню главного экрана")
    recording=subprocess.Popen(["adb","-s",SERIAL,"shell","screenrecord",
        "--bit-rate","8000000","--time-limit","30",path],stdout=subprocess.PIPE,stderr=subprocess.PIPE)
    started=time.monotonic()
    time.sleep(2.1)
    tapxy(*home_menu)
    time.sleep(.65)
    tapxy(*scene)
    time.sleep(.55)
    tapxy(*dunes)
    time.sleep(1.1)
    tapxy(*coast)
    time.sleep(1.1)
    tapxy(*apply)
    time.sleep(1.5)
    progress("Opening library at %.2f s"%(time.monotonic()-started))
    swipe(w//2,int(.58*h),w//2,int(.28*h),260)
    time.sleep(.85)
    tapxy(*view_switch)
    time.sleep(.8)
    tapxy(*view_switch)
    time.sleep(.6)
    back()
    time.sleep(.75)
    progress("Opening widgets at %.2f s"%(time.monotonic()-started))
    tapxy(*widgets)
    time.sleep(.85)
    tapxy(*month)
    time.sleep(1.1)
    tapxy(*month)
    time.sleep(.5)
    back()
    time.sleep(.75)
    progress("Restoring scene at %.2f s"%(time.monotonic()-started))
    tapxy(*home_menu)
    time.sleep(.6)
    tapxy(*scene)
    time.sleep(.6)
    tapxy(*lake)
    time.sleep(.8)
    tapxy(*apply)
    progress("Tour finished at %.2f s"%(time.monotonic()-started))
    output,error=recording.communicate(timeout=50)
    if recording.returncode:raise RuntimeError(output.decode()+error.decode())
    adb("pull",path,str(native))
    check(native.stat().st_size>100000,"Substantial MP4 recorded")
    check(lookup("Меню главного экрана",tree()) is not None,"Tour returned home")
    adb("shell","rm","-f",path)
finally:
    if scale=="null":adb("shell","settings","delete","global","animator_duration_scale")
    else:adb("shell","settings","put","global","animator_duration_scale",scale)

# Android skips idle frames. Export a fixed-rate copy for players and leave
# the last screen visible for a moment, retaining the original file for QA.
if shutil.which("ffmpeg"):
    subprocess.run([
        "ffmpeg","-nostdin","-v","error","-y","-threads","2","-i",str(native),
        "-map","0:v:0","-map_metadata","-1","-an",
        "-vf","fps=30,tpad=stop_mode=clone:stop_duration=1.5",
        "-pix_fmt","yuv420p","-c:v","libx264","-threads","3",
        "-crf","15","-preset","medium","-profile:v","high","-level:v","4.1",
        "-movflags","+faststart",str(result)
    ],check=True)
else:
    shutil.copyfile(native,result)
