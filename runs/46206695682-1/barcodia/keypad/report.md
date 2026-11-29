# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 65.4s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 3.81s |
| 2 | wait | seconds=3 | ✅ | 3.02s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 10.04s |
| 4 | tap | text='דילוג' | ✅ | 2.98s |
| 5 | wait | seconds=2 | ✅ | 2.02s |
| 6 | tap | text='While using the app' | ✅ | 2.97s |
| 7 | wait | seconds=2 | ✅ | 2.03s |
| 8 | key | key='KEYCODE_0' | ✅ | 0.85s |
| 9 | wait_for | text='קיצורי מקשים' | ✅ | 1.98s |
| 10 | screenshot | name='01-keys-list' | ✅ | 2.21s |
| 11 | key | key='KEYCODE_SOFT_RIGHT' | ✅ | 0.85s |
| 12 | wait | seconds=1 | ✅ | 1.15s |
| 13 | key | key='KEYCODE_2' | ✅ | 0.93s |
| 14 | wait_for | text='יצירת ברקוד' | ✅ | 1.99s |
| 15 | screenshot | name='02-create-by-key-2' | ✅ | 2.19s |
| 16 | key | key='KEYCODE_3' | ✅ | 0.84s |
| 17 | wait_for | text='חיפוש בתוכן' | ✅ | 1.98s |
| 18 | key | key='KEYCODE_4' | ✅ | 0.96s |
| 19 | wait_for | text='מדריך והסברים' | ✅ | 1.98s |
| 20 | key | key='KEYCODE_9' | ✅ | 0.84s |
| 21 | wait_for | text='גישה מהירה לסריקה' | ✅ | 1.99s |
| 22 | screenshot | name='03-settings-by-key-9' | ✅ | 2.17s |
| 23 | key | key='KEYCODE_1' | ✅ | 0.84s |
| 24 | wait_for | text='רציפה' | ✅ | 1.98s |
| 25 | key | key='KEYCODE_7' | ✅ | 0.84s |
| 26 | wait_for | text='רציפה: פועל' | ✅ | 1.99s |
| 27 | screenshot | name='04-scanner-continuous-by-7' | ✅ | 2.16s |
| 28 | key | key='KEYCODE_DPAD_DOWN' | ✅ | 0.84s |
| 29 | key | key='KEYCODE_DPAD_DOWN' | ✅ | 0.86s |
| 30 | screenshot | name='05-dpad-focus' | ✅ | 2.16s |
| 31 | assert_foreground |  | ✅ | 0.06s |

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

**006-final.png**

<img src="screenshots/006-final.png" width="270">
