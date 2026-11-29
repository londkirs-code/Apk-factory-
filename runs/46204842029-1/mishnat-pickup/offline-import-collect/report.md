# UI test — mishnat-pickup (scenario)

**Result:** ✅ PASSED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 129.2s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.47s |
| 2 | push | src='fixtures/ui-test-list.txt', dest='/sdcard/Download/ui-test-list.txt' | ✅ | 2.81s |
| 3 | launch |  | ✅ | 7.89s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 1.95s |
| 5 | screenshot | name='login' | ✅ | 2.15s |
| 6 | assert_text | text='משנת אוסף' | ✅ | 1.95s |
| 7 | assert_text | text='רשימות שמורות' | ✅ | 1.96s |
| 8 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 7.01s |
| 9 | tap | text='ייבוא רשימה מקובץ' | ✅ | 2.96s |
| 10 | wait | seconds=3 | ✅ | 3.02s |
| 11 | screenshot | name='file-picker' | ✅ | 2.1s |
| 12 | tap | file shown directly (Recent) | ✅ | 3.0s |
| 13 | tap | otherwise open the picker drawer | ⚠️ — element not found within 3s (also searched by scrolling): desc='Show roots' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמור | 4.94s |
| 14 | tap | text='Downloads' | ⚠️ — element not found within 4s (also searched by scrolling): text='Downloads' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמור  | 4.96s |
| 15 | tap | text='ui-test-list' | ⚠️ — element not found within 8s (also searched by scrolling): text='ui-test-list' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמ | 11.45s |
| 16 | wait_for | text='נמצאו 1 רשימות' | ✅ | 2.67s |
| 17 | screenshot | name='import-summary' | ✅ | 3.47s |
| 18 | tap | text='ייבא רשימות' | ✅ | 3.66s |
| 19 | wait_for | text='נאספו 0 מתוך 6' | ✅ | 3.25s |
| 20 | assert_text | TXT quantity shown as 2, not 2.0 | ✅ | 2.4s |
| 21 | assert_not_visible | text='2.0' | ✅ | 3.11s |
| 22 | screenshot | name='list-imported' | ✅ | 3.09s |
| 23 | tap | text='לחם' | ✅ | 3.65s |
| 24 | assert_text | text='נאספו 1 מתוך 6' | ✅ | 2.58s |
| 25 | screenshot | name='one-collected' | ✅ | 3.43s |
| 26 | tap | text='חלב' | ✅ | 3.59s |
| 27 | assert_text | text='נאספו 3 מתוך 6' | ✅ | 2.44s |
| 28 | tap | text='מלפפון' | ✅ | 3.55s |
| 29 | screenshot | celebration animation lasts ~1.5s; uiautomator cannot read the screen while it animates, s | ✅ | 3.31s |
| 30 | screenshot | name='celebration' | ✅ | 3.31s |
| 31 | wait | seconds=5 | ✅ | 5.11s |
| 32 | assert_text | text='נאספו 6 מתוך 6' | ✅ | 2.64s |
| 33 | screenshot | name='all-collected' | ✅ | 3.19s |
| 34 | tap | tap again returns it to pending | ✅ | 3.66s |
| 35 | assert_text | text='נאספו 5 מתוך 6' | ✅ | 2.66s |
| 36 | screenshot | name='one-returned' | ✅ | 3.34s |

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
