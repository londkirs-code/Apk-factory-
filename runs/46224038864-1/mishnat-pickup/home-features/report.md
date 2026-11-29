# UI test — mishnat-pickup (scenario)

**Result:** ❌ FAILED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 613.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 1.44s |
| 2 | push | src='fixtures/ui-test-features.txt', dest='/sdcard/Download/ui-test-features.txt' | ✅ | 38.64s |
| 3 | launch |  | ✅ | 11.17s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 2.52s |
| 5 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 11.33s |
| 6 | tap | text='ייבוא רשימה מקובץ' | ✅ | 3.81s |
| 7 | tap | text='ui-test-features' | ✅ | 8.55s |
| 8 | wait_for | text='נמצאו 1 רשימות' | ✅ | 5.45s |
| 9 | tap | text='ייבא רשימות' | ✅ | 5.6s |
| 10 | wait_for | 1+2+3+4+1.5 units | ✅ | 4.43s |
| 11 | screenshot | name='imported-5-items' | ✅ | 7.55s |
| 12 | assert_text | decimal quantity kept | ✅ | 15.55s |
| 13 | section | search | ✅ | 0s |
| 14 | tap | text='חיפוש פריט' | ✅ | 30.33s |
| 15 | type | value='Pasta', hide_keyboard=True | ✅ | 5.47s |
| 16 | wait | seconds=1 | ✅ | 3.18s |
| 17 | screenshot | name='search-pasta' | ✅ | 6.93s |
| 18 | assert_text | text='Pasta' | ✅ | 4.55s |
| 19 | assert_not_visible | search filters other items | ✅ | 5.7s |
| 20 | type | class='EditText' | ✅ | 15.66s |
| 21 | wait | seconds=1 | ✅ | 1.93s |
| 22 | assert_text | cleared search shows all items | ✅ | 5.07s |
| 23 | section | partial collection | ✅ | 0s |
| 24 | long_press | text='Pasta' | ✅ | 6.0s |
| 25 | wait_for | text='איסוף כמות חלקית' | ✅ | 4.78s |
| 26 | screenshot | name='partial-dialog' | ✅ | 6.67s |
| 27 | tap | confirm the default (1 unit); the slider direction differs between versions | ✅ | 7.15s |
| 28 | wait | seconds=1 | ✅ | 1.68s |
| 29 | scroll_to | the partial card sits in the collected section, below the fold | ✅ | 20.31s |
| 30 | screenshot | name='partial-collected' | ✅ | 6.18s |
| 31 | scroll_to | text='נאספו 1 מתוך' | ✅ | 5.16s |
| 32 | section | reset | ✅ | 0s |
| 33 | tap | desc='איפוס ליקוט' | ✅ | 6.41s |
| 34 | wait_for | text='להחזיר את כל המוצרים' | ✅ | 4.89s |
| 35 | screenshot | name='reset-confirm' | ✅ | 6.84s |
| 36 | tap | text='איפוס' | ✅ | 7.43s |
| 37 | wait_for | text='נאספו 0 מתוך 11.5' | ✅ | 4.79s |
| 38 | section | view modes and rotation | ✅ | 0s |
| 39 | tap | desc='רשימה לפי חשבון' | ❌ — element not found within 10s (also searched by scrolling): desc='רשימה לפי חשבון' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידו | 23.51s |
| 40 | wait | seconds=1.5 | ⏭️ — not run: step 39 failed | 0s |
| 41 | screenshot | name='view-by-account' | ⏭️ — not run: step 39 failed | 0s |
| 42 | tap | desc='רשימה מאוחדת' | ⏭️ — not run: step 39 failed | 0s |
| 43 | wait | seconds=1.5 | ⏭️ — not run: step 39 failed | 0s |
| 44 | screenshot | name='view-combined' | ⏭️ — not run: step 39 failed | 0s |
| 45 | tap | text='גבינה' | ⏭️ — not run: step 39 failed | 0s |
| 46 | assert_text | text='נאספו 1.5 מתוך 11.5' | ⏭️ — not run: step 39 failed | 0s |
| 47 | rotate | to='landscape' | ⏭️ — not run: step 39 failed | 0s |
| 48 | wait | seconds=1.5 | ⏭️ — not run: step 39 failed | 0s |
| 49 | assert_text | progress survives rotation | ⏭️ — not run: step 39 failed | 0s |
| 50 | screenshot | name='landscape' | ⏭️ — not run: step 39 failed | 0s |
| 51 | rotate | to='portrait' | ⏭️ — not run: step 39 failed | 0s |
| 52 | wait | seconds=1.5 | ⏭️ — not run: step 39 failed | 0s |
| 53 | section | settings and saved lists | ✅ | 0s |
| 54 | tap | desc='הגדרות' | ✅ | 5.21s |
| 55 | wait_for | text='תצוגה וצליל' | ✅ | 3.84s |
| 56 | screenshot | name='settings-top' | ✅ | 4.45s |
| 57 | swipe | direction='up' | ✅ | 2.01s |
| 58 | screenshot | name='settings-middle' | ✅ | 4.36s |
| 59 | swipe | direction='up' | ✅ | 1.88s |
| 60 | swipe | direction='up' | ✅ | 1.96s |
| 61 | screenshot | name='settings-bottom' | ✅ | 4.4s |
| 62 | scroll_to | text='רשימות שמורות' | ✅ | 3.41s |
| 63 | tap | text='רשימות שמורות' | ✅ | 4.6s |
| 64 | wait | seconds=2 | ✅ | 2.63s |
| 65 | screenshot | name='saved-lists' | ✅ | 5.07s |
| 66 | back |  | ✅ | 2.0s |
| 67 | wait | seconds=1 | ✅ | 1.46s |
| 68 | back |  | ✅ | 1.69s |
| 69 | wait | seconds=1 | ✅ | 1.77s |
| 70 | launch | restart=False | ✅ | 7.11s |
| 71 | section | explore from the list screen | ✅ | 0s |
| 72 | screenshot | name='before-explore' | ✅ | 4.82s |
| 73 | explore-tap | הגדרות | ✅ | 2.39s |
| 74 | explore-tap | סגירת ההגדרות | ✅ | 2.19s |
| 75 | explore-tap | הגדרות | ✅ | 2.91s |
| 76 | explore-tap | ✨
מה חדש / מה חדש בגרסה 2.24 | ✅ | 2.82s |
| 77 | explore-tap | סגירה | ✅ | 2.07s |
| 78 | explore-tap | ⌨️
מדריך המקשים | ✅ | 2.45s |
| 79 | explore-tap | ✕ | ✅ | 2.35s |
| 80 | explore-tap | 🎨
תצוגה וצליל | ✅ | 2.23s |
| 81 | explore-tap | חזרה | ✅ | 1.94s |
| 82 | explore-tap | 👤
הוספת חשבון | ✅ | 1.41s |
| 83 | explore-tap | name@example.com | ✅ | 1.3s |
| 84 | explore-tap | name@example.com | ✅ | 1.3s |
| 85 | explore-tap | הקלידו את הסיסמה | ✅ | 1.31s |
| 86 | explore-tap | הקלידו את הסיסמה | ✅ | 1.31s |
| 87 | explore-tap | 🔐  התחברות | ✅ | 1.3s |
| 88 | explore-tap | name@example.com | ✅ | 1.3s |
| 89 | explore-tap | הקלידו את הסיסמה | ✅ | 1.31s |
| 90 | explore-tap | 🔐  התחברות | ✅ | 1.31s |
| 91 | explore-tap | 📋  הצגת הרשימה השמורה | ✅ | 2.09s |
| 92 | explore-tap | רשימה מקובץ טקסט  🔄 / בחירת רשימה | ✅ | 2.6s |
| 93 | explore-tap | סגירה | ✅ | 2.6s |
| 94 | explore-tap | חיפוש פריט ברשימה… / חיפוש פריט ברשימה (מקש 3) | ✅ | 2.58s |
| 95 | explore-tap | הגדרות | ✅ | 2.31s |
| 96 | explore-tap | 👤
רשימה מקובץ טקסט
מיובאת / רשימה מקובץ טקסט, מיובאת | ✅ | 2.51s |
| 97 | explore-tap | סגירה | ✅ | 2.44s |
| 98 | explore-tap | 📚
רשימות שמורות | ✅ | 2.2s |
| 99 | explore-tap | חזרה | ✅ | 2.08s |
| 100 | explore-tap | 🔄
סנכרון עם האתר | ✅ | 2.06s |
| 101 | explore-tap | רשימה מקובץ טקסט  🔄 / בחירת רשימה | ✅ | 2.23s |
| 102 | explore-tap | שיתוף / שיתוף | ✅ | 2.09s |
| 103 | explore-tap | סגירה | ✅ | 2.2s |
| 73 | explore | auto-explore from the list screen | ✅ | 224.24s |
| 74 | assert_foreground |  | ✅ | 0.61s |

## Notes

- explore: 14 distinct screens, 31 elements tapped, 0 relaunches, 223s
- auto-dismissed disclaimer shown on every launch (2.24+) ×1

## Screenshots

**001-imported-5-items.png**

<img src="screenshots/001-imported-5-items.png" width="270">

**002-search-pasta.png**

<img src="screenshots/002-search-pasta.png" width="270">

**003-partial-dialog.png**

<img src="screenshots/003-partial-dialog.png" width="270">

**004-partial-collected.png**

<img src="screenshots/004-partial-collected.png" width="270">

**005-reset-confirm.png**

<img src="screenshots/005-reset-confirm.png" width="270">

**006-step39-tap-FAILED.png**

<img src="screenshots/006-step39-tap-FAILED.png" width="270">

**007-settings-top.png**

<img src="screenshots/007-settings-top.png" width="270">

**008-settings-middle.png**

<img src="screenshots/008-settings-middle.png" width="270">

**009-settings-bottom.png**

<img src="screenshots/009-settings-bottom.png" width="270">

**010-saved-lists.png**

<img src="screenshots/010-saved-lists.png" width="270">

**011-before-explore.png**

<img src="screenshots/011-before-explore.png" width="270">

**012-screen-1.png**

<img src="screenshots/012-screen-1.png" width="270">

**013-screen-2.png**

<img src="screenshots/013-screen-2.png" width="270">

**014-screen-3.png**

<img src="screenshots/014-screen-3.png" width="270">

**015-screen-4.png**

<img src="screenshots/015-screen-4.png" width="270">

**016-screen-5.png**

<img src="screenshots/016-screen-5.png" width="270">

**017-screen-6.png**

<img src="screenshots/017-screen-6.png" width="270">

**018-screen-7.png**

<img src="screenshots/018-screen-7.png" width="270">

**019-screen-8.png**

<img src="screenshots/019-screen-8.png" width="270">

**020-screen-9.png**

<img src="screenshots/020-screen-9.png" width="270">

**021-screen-10.png**

<img src="screenshots/021-screen-10.png" width="270">

**022-screen-11.png**

<img src="screenshots/022-screen-11.png" width="270">

**023-screen-12.png**

<img src="screenshots/023-screen-12.png" width="270">

**024-screen-13.png**

<img src="screenshots/024-screen-13.png" width="270">

**025-screen-14.png**

<img src="screenshots/025-screen-14.png" width="270">

**026-final.png**

<img src="screenshots/026-final.png" width="270">
