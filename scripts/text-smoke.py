#!/usr/bin/env python3
"""Checks changed text controls and IME navigation on a dedicated Tiho emulator.
Requires onboarded English UI, Camera and Calendar. Does not clear app data.
"""
from smoke import *

check(SERIAL.startswith('emulator-') and 'Tiho_' in adb('emu', 'avd', 'name'), 'dedicated emulator')
home(); tap(desc='Settings'); tap('Theme'); tap('Light', contains=True)
tap('Home text size'); tap('Larger'); tap('Save')
home(); screenshot('text-size-larger')
tap(desc='Settings'); tap('Home text size'); tap('Smaller'); tap('Save')
tap('Clock'); home()
check(not any(re.fullmatch(r'\d{1,2}:\d{2}', n.get('text', '')) for n in tree().iter('node')), 'text toggle turns off the clock')
tap(desc='Settings'); tap('Clock'); home()
check(any(re.fullmatch(r'\d{1,2}:\d{2}', n.get('text', '')) for n in tree().iter('node')), 'text toggle restores the clock')
tap('Search'); tap(desc='Search apps'); adb('shell', 'input', 'text', 'cal'); wait('Calendar')
check(find('Home') is None, 'search hides bottom navigation while keyboard is open')
screenshot('text-search-keyboard')
adb('shell', 'input', 'keyevent', '4'); wait('Home')
check(find('Calendar') is not None, 'Back dismisses keyboard and keeps search results')
adb('shell', 'input', 'keyevent', '4'); wait('Home')
tap(desc='Settings'); tap('Theme'); tap('Dark', contains=True); home(); screenshot('text-home-dark')
tap(desc='Settings'); tap('Theme'); tap('Light', contains=True); home()
print('TEXT CONTROLS SCENARIO PASSED', flush=True)
