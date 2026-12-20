#!/usr/bin/env python3
"""Native Russian app labels on the stock Google APIs image. Use a fresh Tiho_* AVD."""
from horizon_ui import *

require_test_device()
width, height = device_size()
density = adb("shell", "wm", "density")
override = re.search(r"Override density: (\d+)", density)
initial = override.group(1) if override else "reset"
names = ["Телефон", "Сообщения", "Chrome", "Фото", "Камера"]

try:
    for dp in (320, 340, 360, 390, 411):
        adb("shell", "wm", "density", str(round(width * 160 / dp)))
        time.sleep(2)
        launch()
        node("Меню главного экрана")
        root = tree()
        cells = [find(text=title, root=root) for title in names]
        check(all(cell is not None for cell in cells), f"{dp} dp includes all five Russian labels")
        rects = [bounds(cell) for cell in cells]
        check(len(set((r[1], r[3]) for r in rects)) == 1, f"{dp} dp keeps labels on the same baseline")
        check(all(a[2] <= b[0] for a, b in zip(rects, rects[1:])), f"{dp} dp separates neighbor labels")
        screenshot(f"horizon-names-{dp}")
    print("LABEL SCENARIO PASSED", flush=True)
finally:
    adb("shell", "wm", "density", initial)
    time.sleep(1.6)
    launch()
