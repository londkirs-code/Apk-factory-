# UI test — mishnat-pickup (scenario)

**Result:** ✅ PASSED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 139.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.26s |
| 2 | push | src='fixtures/ui-test-list.txt', dest='/sdcard/Download/ui-test-list.txt' | ✅ | 3.25s |
| 3 | launch |  | ✅ | 8.35s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 2.07s |
| 5 | screenshot | name='login' | ✅ | 2.3s |
| 6 | assert_text | text='משנת אוסף' | ✅ | 2.01s |
| 7 | assert_text | text='רשימות שמורות' | ✅ | 2.0s |
| 8 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 7.26s |
| 9 | tap | text='ייבוא רשימה מקובץ' | ✅ | 3.25s |
| 10 | wait | seconds=3 | ✅ | 3.03s |
| 11 | screenshot | name='file-picker' | ✅ | 2.26s |
| 12 | tap | file shown directly (Recent) | ✅ | 3.28s |
| 13 | tap | otherwise open the picker drawer | ⚠️ — element not found within 3s (also searched by scrolling): desc='Show roots' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמור | 5.31s |
| 14 | tap | text='Downloads' | ⚠️ — element not found within 4s (also searched by scrolling): text='Downloads' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמור  | 5.47s |
| 15 | tap | text='ui-test-list' | ⚠️ — element not found within 8s (also searched by scrolling): text='ui-test-list' / on screen: סגירה; נמצאו 1 רשימות; רשימה מקובץ טקסט · רשימה מקובץ טקסט · 3 ; 💾 שמ | 8.76s |
| 16 | wait_for | text='נמצאו 1 רשימות' | ✅ | 2.94s |
| 17 | screenshot | name='import-summary' | ✅ | 4.28s |
| 18 | tap | text='ייבא רשימות' | ✅ | 4.63s |
| 19 | wait_for | text='נאספו 0 מתוך 6' | ✅ | 3.61s |
| 20 | assert_text | TXT quantity shown as 2, not 2.0 | ✅ | 2.9s |
| 21 | assert_not_visible | text='2.0' | ✅ | 3.41s |
| 22 | screenshot | name='list-imported' | ✅ | 3.85s |
| 23 | tap | text='לחם' | ✅ | 3.71s |
| 24 | assert_text | text='נאספו 1 מתוך 6' | ✅ | 2.82s |
| 25 | screenshot | name='one-collected' | ✅ | 3.99s |
| 26 | tap | text='חלב' | ✅ | 4.3s |
| 27 | assert_text | text='נאספו 3 מתוך 6' | ✅ | 2.71s |
| 28 | tap | text='מלפפון' | ✅ | 3.52s |
| 29 | screenshot | celebration animation lasts ~1.5s; uiautomator cannot read the screen while it animates, s | ✅ | 4.74s |
| 30 | screenshot | name='celebration' | ✅ | 3.83s |
| 31 | wait | seconds=5 | ✅ | 5.18s |
| 32 | assert_text | text='נאספו 6 מתוך 6' | ✅ | 2.9s |
| 33 | screenshot | name='all-collected' | ✅ | 3.93s |
| 34 | tap | tap again returns it to pending | ✅ | 4.06s |
| 35 | assert_text | text='נאספו 5 מתוך 6' | ✅ | 3.2s |
| 36 | screenshot | name='one-returned' | ✅ | 3.78s |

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
