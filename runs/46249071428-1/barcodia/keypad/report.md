# UI test — barcodia (scenario)

**Result:** ❌ FAILED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 69.1s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 3.16s |
| 2 | wait | seconds=3 | ✅ | 3.03s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.05s |
| 4 | tap | text='דילוג' | ✅ | 3.04s |
| 5 | wait | seconds=2 | ✅ | 2.03s |
| 6 | tap | text='While using the app' | ✅ | 3.04s |
| 7 | wait | seconds=2 | ✅ | 2.03s |
| 8 | key | key='KEYCODE_0' | ✅ | 0.86s |
| 9 | wait_for | text='קיצורי מקשים' | ✅ | 2.3s |
| 10 | screenshot | name='01-keys-list' | ✅ | 2.97s |
| 11 | key | key='KEYCODE_SOFT_RIGHT' | ✅ | 0.85s |
| 12 | wait | seconds=1 | ✅ | 1.03s |
| 13 | key | key='KEYCODE_2' | ✅ | 0.85s |
| 14 | wait_for | text='יצירת ברקוד' | ✅ | 2.05s |
| 15 | screenshot | name='02-create-by-key-2' | ✅ | 2.31s |
| 16 | key | key='KEYCODE_3' | ✅ | 0.85s |
| 17 | wait_for | text='חיפוש בתוכן' | ✅ | 2.04s |
| 18 | key | key='KEYCODE_4' | ✅ | 0.85s |
| 19 | wait_for | text='מדריך והסברים' | ✅ | 2.02s |
| 20 | key | key='KEYCODE_9' | ✅ | 0.85s |
| 21 | wait_for | text='גישה מהירה לסריקה' | ✅ | 2.05s |
| 22 | screenshot | name='03-settings-by-key-9' | ✅ | 2.27s |
| 23 | key | key='KEYCODE_1' | ✅ | 0.85s |
| 24 | wait_for | text='רציפה' | ✅ | 2.02s |
| 25 | key | key='KEYCODE_7' | ✅ | 0.85s |
| 26 | wait_for | text='רציפה: פועל' | ✅ | 2.03s |
| 27 | screenshot | name='04-scanner-continuous-by-7' | ✅ | 2.26s |
| 28 | key | key='KEYCODE_DPAD_DOWN' | ✅ | 0.85s |
| 29 | key | key='KEYCODE_DPAD_DOWN' | ✅ | 0.86s |
| 30 | screenshot | name='05-dpad-focus' | ✅ | 2.28s |
| 31 | assert_foreground |  | ❌ — foreground app is com.google.android.apps.nexuslauncher, expected com.londkirs.barcodia | 0.03s |

## Screenshots

**001-01-keys-list.png**

<img src="screenshots/001-01-keys-list.png" width="270">

**002-02-create-by-key-2.png**

<img src="screenshots/002-02-create-by-key-2.png" width="270">

**003-03-settings-by-key-9.png**

<img src="screenshots/003-03-settings-by-key-9.png" width="270">

**004-04-scanner-continuous-by-7.png**

<img src="screenshots/004-04-scanner-continuous-by-7.png" width="270">

**005-05-dpad-focus.png**

<img src="screenshots/005-05-dpad-focus.png" width="270">

**006-step31-assert_foreground-FAILED.png**

<img src="screenshots/006-step31-assert_foreground-FAILED.png" width="270">

**007-final.png**

<img src="screenshots/007-final.png" width="270">
