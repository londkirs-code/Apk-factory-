# UI test — mishnat-pickup (scenario)

**Result:** ✅ PASSED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 159.6s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.37s |
| 2 | push | src='fixtures/ui-test-list.txt', dest='/sdcard/Download/ui-test-list.txt' | ✅ | 4.09s |
| 3 | launch |  | ✅ | 9.08s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 2.11s |
| 5 | screenshot | name='login' | ✅ | 2.49s |
| 6 | assert_text | text='משנת אוסף' | ✅ | 2.09s |
| 7 | assert_text | text='רשימות שמורות' | ✅ | 2.1s |
| 8 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 7.86s |
| 9 | tap | text='ייבוא רשימה מקובץ' | ✅ | 3.13s |
| 10 | wait | seconds=3 | ✅ | 3.04s |
| 11 | screenshot | name='file-picker' | ✅ | 2.39s |
| 12 | tap | file shown directly (Recent) | ✅ | 3.14s |
| 13 | tap | otherwise open the picker drawer | ⚠️ — element not found within 3s (also searched by scrolling): desc='Show roots' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמור | 6.47s |
| 14 | tap | text='Downloads' | ⚠️ — element not found within 4s (also searched by scrolling): text='Downloads' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמור  | 6.48s |
| 15 | tap | text='ui-test-list' | ⚠️ — element not found within 8s (also searched by scrolling): text='ui-test-list' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמ | 10.55s |
| 16 | wait_for | text='נמצאו 1 רשימות' | ✅ | 3.43s |
| 17 | screenshot | name='import-summary' | ✅ | 5.32s |
| 18 | tap | text='ייבא רשימות' | ✅ | 4.78s |
| 19 | wait_for | text='נאספו 0 מתוך 6' | ✅ | 3.68s |
| 20 | assert_text | TXT quantity shown as 2, not 2.0 | ✅ | 5.54s |
| 21 | assert_not_visible | text='2.0' | ✅ | 4.68s |
| 22 | screenshot | name='list-imported' | ✅ | 4.73s |
| 23 | tap | text='לחם' | ✅ | 4.32s |
| 24 | assert_text | text='נאספו 1 מתוך 6' | ✅ | 3.06s |
| 25 | screenshot | name='one-collected' | ✅ | 4.57s |
| 26 | tap | text='חלב' | ✅ | 5.01s |
| 27 | assert_text | text='נאספו 3 מתוך 6' | ✅ | 2.96s |
| 28 | tap | text='מלפפון' | ✅ | 3.68s |
| 29 | screenshot | celebration animation lasts ~1.5s; uiautomator cannot read the screen while it animates, s | ✅ | 4.65s |
| 30 | screenshot | name='celebration' | ✅ | 5.33s |
| 31 | wait | seconds=5 | ✅ | 5.4s |
| 32 | assert_text | text='נאספו 6 מתוך 6' | ✅ | 3.0s |
| 33 | screenshot | name='all-collected' | ✅ | 5.0s |
| 34 | tap | tap again returns it to pending | ✅ | 4.54s |
| 35 | assert_text | text='נאספו 5 מתוך 6' | ✅ | 3.35s |
| 36 | screenshot | name='one-returned' | ✅ | 4.54s |

## Notes

- auto-dismissed disclaimer shown on every launch (2.24+) ×1

## Screenshots

**001-login.png**

<img src="screenshots/001-login.png" width="270">

**002-file-picker.png**

<img src="screenshots/002-file-picker.png" width="270">

**003-import-summary.png**

<img src="screenshots/003-import-summary.png" width="270">

**004-list-imported.png**

<img src="screenshots/004-list-imported.png" width="270">

**005-one-collected.png**

<img src="screenshots/005-one-collected.png" width="270">

**006-celebration.png**

<img src="screenshots/006-celebration.png" width="270">

**007-celebration.png**

<img src="screenshots/007-celebration.png" width="270">

**008-all-collected.png**

<img src="screenshots/008-all-collected.png" width="270">

**009-one-returned.png**

<img src="screenshots/009-one-returned.png" width="270">
