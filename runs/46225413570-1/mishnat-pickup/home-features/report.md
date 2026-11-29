# UI test — mishnat-pickup (scenario)

**Result:** ✅ PASSED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 770.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.83s |
| 2 | push | src='fixtures/ui-test-features.txt', dest='/sdcard/Download/ui-test-features.txt' | ✅ | 42.11s |
| 3 | launch |  | ✅ | 11.96s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 2.3s |
| 5 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 9.52s |
| 6 | tap | text='ייבוא רשימה מקובץ' | ✅ | 3.83s |
| 7 | tap | text='ui-test-features' | ✅ | 10.55s |
| 8 | wait_for | text='נמצאו 1 רשימות' | ✅ | 7.9s |
| 9 | tap | text='ייבא רשימות' | ✅ | 6.38s |
| 10 | wait_for | 1+2+3+4+1.5 units | ✅ | 6.11s |
| 11 | screenshot | name='imported-5-items' | ✅ | 8.8s |
| 12 | assert_text | decimal quantity kept | ✅ | 19.27s |
| 13 | section | search | ✅ | 0s |
| 14 | tap | text='חיפוש פריט' | ✅ | 32.29s |
| 15 | type | value='Pasta', hide_keyboard=True | ✅ | 8.56s |
| 16 | wait | seconds=1 | ✅ | 3.92s |
| 17 | screenshot | name='search-pasta' | ✅ | 7.9s |
| 18 | assert_text | text='Pasta' | ✅ | 4.29s |
| 19 | assert_not_visible | search filters other items | ✅ | 5.15s |
| 20 | type | class='EditText' | ✅ | 18.56s |
| 21 | wait | seconds=1 | ✅ | 2.79s |
| 22 | assert_text | cleared search shows all items | ✅ | 4.46s |
| 23 | section | partial collection | ✅ | 0s |
| 24 | long_press | text='Pasta' | ✅ | 6.82s |
| 25 | wait_for | text='איסוף כמות חלקית' | ✅ | 6.41s |
| 26 | screenshot | name='partial-dialog' | ✅ | 7.55s |
| 27 | tap | confirm the default (1 unit); the slider direction differs between versions | ✅ | 8.1s |
| 28 | wait | seconds=1 | ✅ | 2.53s |
| 29 | scroll_to | the partial card sits in the collected section, below the fold | ✅ | 26.26s |
| 30 | screenshot | name='partial-collected' | ✅ | 9.25s |
| 31 | scroll_to | text='נאספו 1 מתוך' | ✅ | 5.9s |
| 32 | section | reset | ✅ | 0s |
| 33 | tap | desc='איפוס ליקוט' | ✅ | 8.01s |
| 34 | wait_for | text='להחזיר את כל המוצרים' | ✅ | 5.95s |
| 35 | screenshot | name='reset-confirm' | ✅ | 8.22s |
| 36 | tap | text='איפוס' | ✅ | 6.81s |
| 37 | wait_for | text='נאספו 0 מתוך 11.5' | ✅ | 6.14s |
| 38 | section | view modes and rotation | ✅ | 0s |
| 39 | tap | view-mode buttons are hidden by design when only one list is loaded (2.24+) | ⚠️ — element not found within 3s: desc='רשימה לפי חשבון' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידות; 0%; מלפפון, כמות 3; מלפפון; | 4.05s |
| 40 | wait | seconds=1.5 | ✅ | 2.37s |
| 41 | screenshot | name='view-by-account' | ✅ | 6.36s |
| 42 | tap | view-mode buttons are hidden by design when only one list is loaded (2.24+) | ⚠️ — element not found within 3s: desc='רשימה מאוחדת' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידות; 0%; מלפפון, כמות 3; מלפפון; רש | 6.0s |
| 43 | wait | seconds=1.5 | ✅ | 2.64s |
| 44 | screenshot | name='view-combined' | ✅ | 6.19s |
| 45 | tap | text='גבינה' | ✅ | 6.87s |
| 46 | assert_text | text='נאספו 1.5 מתוך 11.5' | ✅ | 5.06s |
| 47 | rotate | to='landscape' | ✅ | 3.64s |
| 48 | wait | seconds=1.5 | ✅ | 2.57s |
| 49 | assert_text | progress survives rotation | ✅ | 5.78s |
| 50 | screenshot | name='landscape' | ✅ | 7.43s |
| 51 | rotate | to='portrait' | ✅ | 4.07s |
| 52 | wait | seconds=1.5 | ✅ | 2.93s |
| 53 | section | settings and saved lists | ✅ | 0s |
| 54 | tap | desc='הגדרות' | ✅ | 6.66s |
| 55 | wait_for | text='תצוגה וצליל' | ✅ | 5.11s |
| 56 | screenshot | name='settings-top' | ✅ | 5.57s |
| 57 | swipe | direction='up' | ✅ | 2.23s |
| 58 | screenshot | name='settings-middle' | ✅ | 6.07s |
| 59 | swipe | direction='up' | ✅ | 2.9s |
| 60 | swipe | direction='up' | ✅ | 3.48s |
| 61 | screenshot | name='settings-bottom' | ✅ | 6.24s |
| 62 | scroll_to | text='רשימות שמורות' | ✅ | 4.88s |
| 63 | tap | text='רשימות שמורות' | ✅ | 6.3s |
| 64 | wait | seconds=2 | ✅ | 3.44s |
| 65 | screenshot | name='saved-lists' | ✅ | 8.31s |
| 66 | back |  | ✅ | 3.35s |
| 67 | wait | seconds=1 | ✅ | 3.46s |
| 68 | back |  | ✅ | 5.26s |
| 69 | wait | seconds=1 | ✅ | 3.42s |
| 70 | launch | restart=False | ✅ | 12.53s |
| 71 | section | explore from the list screen | ✅ | 0s |
| 72 | screenshot | name='before-explore' | ✅ | 6.18s |
| 73 | explore-tap | הגדרות | ✅ | 2.84s |
| 74 | explore-tap | סגירת ההגדרות | ✅ | 3.72s |
| 75 | explore-tap | הגדרות | ✅ | 3.87s |
| 76 | explore-tap | ✨
מה חדש / מה חדש בגרסה 2.24 | ✅ | 4.19s |
| 77 | explore-tap | סגירה | ✅ | 3.65s |
| 78 | explore-tap | ⌨️
מדריך המקשים | ✅ | 2.92s |
| 79 | explore-tap | ✕ | ✅ | 3.25s |
| 80 | explore-tap | 🎨
תצוגה וצליל | ✅ | 2.67s |
| 81 | explore-tap | חזרה | ✅ | 2.83s |
| 82 | explore-tap | 👤
הוספת חשבון | ✅ | 1.55s |
| 83 | explore-tap | name@example.com | ✅ | 1.43s |
| 84 | explore-tap | name@example.com | ✅ | 1.45s |
| 85 | explore-tap | הקלידו את הסיסמה | ✅ | 1.41s |
| 86 | explore-tap | הקלידו את הסיסמה | ✅ | 1.41s |
| 87 | explore-tap | 🔐  התחברות | ✅ | 1.4s |
| 88 | explore-tap | name@example.com | ✅ | 1.41s |
| 89 | explore-tap | הקלידו את הסיסמה | ✅ | 1.42s |
| 90 | explore-tap | 🔐  התחברות | ✅ | 1.4s |
| 91 | explore-tap | 📋  הצגת הרשימה השמורה | ✅ | 2.54s |
| 92 | explore-tap | רשימה מקובץ טקסט  🔄 / בחירת רשימה | ✅ | 3.28s |
| 93 | explore-tap | סגירה | ✅ | 3.37s |
| 94 | explore-tap | חיפוש פריט ברשימה… / חיפוש פריט ברשימה (מקש 3) | ✅ | 3.08s |
| 95 | explore-tap | הגדרות | ✅ | 3.05s |
| 96 | explore-tap | 👤
רשימה מקובץ טקסט
מיובאת / רשימה מקובץ טקסט, מיובאת | ✅ | 3.27s |
| 97 | explore-tap | סגירה | ✅ | 3.18s |
| 98 | explore-tap | 📚
רשימות שמורות | ✅ | 2.92s |
| 99 | explore-tap | חזרה | ✅ | 2.79s |
| 100 | explore-tap | 🔄
סנכרון עם האתר | ✅ | 3.11s |
| 101 | explore-tap | רשימה מקובץ טקסט  🔄 / בחירת רשימה | ✅ | 2.92s |
| 102 | explore-tap | שיתוף / שיתוף | ✅ | 3.31s |
| 103 | explore-tap | סגירה | ✅ | 3.34s |
| 73 | explore | auto-explore from the list screen | ✅ | 273.11s |
| 74 | assert_foreground |  | ✅ | 1.74s |

## Notes

- explore: 14 distinct screens, 31 elements tapped, 0 relaunches, 272s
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

**006-view-by-account.png**

<img src="screenshots/006-view-by-account.png" width="270">

**007-view-combined.png**

<img src="screenshots/007-view-combined.png" width="270">

**008-landscape.png**

<img src="screenshots/008-landscape.png" width="270">

**009-settings-top.png**

<img src="screenshots/009-settings-top.png" width="270">

**010-settings-middle.png**

<img src="screenshots/010-settings-middle.png" width="270">

**011-settings-bottom.png**

<img src="screenshots/011-settings-bottom.png" width="270">

**012-saved-lists.png**

<img src="screenshots/012-saved-lists.png" width="270">

**013-before-explore.png**

<img src="screenshots/013-before-explore.png" width="270">

**014-screen-1.png**

<img src="screenshots/014-screen-1.png" width="270">

**015-screen-2.png**

<img src="screenshots/015-screen-2.png" width="270">

**016-screen-3.png**

<img src="screenshots/016-screen-3.png" width="270">

**017-screen-4.png**

<img src="screenshots/017-screen-4.png" width="270">

**018-screen-5.png**

<img src="screenshots/018-screen-5.png" width="270">

**019-screen-6.png**

<img src="screenshots/019-screen-6.png" width="270">

**020-screen-7.png**

<img src="screenshots/020-screen-7.png" width="270">

**021-screen-8.png**

<img src="screenshots/021-screen-8.png" width="270">

**022-screen-9.png**

<img src="screenshots/022-screen-9.png" width="270">

**023-screen-10.png**

<img src="screenshots/023-screen-10.png" width="270">

**024-screen-11.png**

<img src="screenshots/024-screen-11.png" width="270">

**025-screen-12.png**

<img src="screenshots/025-screen-12.png" width="270">

**026-screen-13.png**

<img src="screenshots/026-screen-13.png" width="270">

**027-screen-14.png**

<img src="screenshots/027-screen-14.png" width="270">

**028-final.png**

<img src="screenshots/028-final.png" width="270">
