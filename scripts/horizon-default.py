#!/usr/bin/env python3
"""Check Android HOME routing after selecting Tiho in the OS dialog on a test AVD."""
from horizon_ui import *

require_test_device()
resolved = adb(
    "shell", "cmd", "package", "resolve-activity", "--brief",
    "-a", "android.intent.action.MAIN",
    "-c", "android.intent.category.HOME",
)
check(MAIN in resolved, "Android resolves HOME to Tiho")
adb("shell", "am", "start", "-a", "android.settings.SETTINGS")
check(wait_resumed("com.android.settings"), "Opened the system Settings app")
key(3)
check(wait_resumed(PACKAGE), "Home key returns to Tiho")
root = tree()
check(lookup("Меню главного экрана", root) is not None, "Home screen is visible")
tap_node(lookup("Меню главного экрана", root))
root = tree()
check(
    lookup("Сделать основным", root) is None and lookup("Избранное", root) is not None,
    "Default launcher stops prompting for the role",
)
back()
progress("HOME ROUTING PASSED")
