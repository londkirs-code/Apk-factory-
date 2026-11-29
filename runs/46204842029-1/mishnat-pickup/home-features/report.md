# UI test — mishnat-pickup (scenario)

**Result:** ❌ FAILED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 421.2s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.28s |
| 2 | push | src='fixtures/ui-test-features.txt', dest='/sdcard/Download/ui-test-features.txt' | ✅ | 20.51s |
| 3 | launch |  | ✅ | 14.95s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 2.47s |
| 5 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 8.29s |
| 6 | tap | text='ייבוא רשימה מקובץ' | ✅ | 3.37s |
| 7 | tap | text='ui-test-features' | ✅ | 6.23s |
| 8 | wait_for | text='נמצאו 1 רשימות' | ✅ | 3.29s |
| 9 | tap | text='ייבא רשימות' | ✅ | 4.73s |
| 10 | wait_for | 1+2+3+4+1.5 units | ✅ | 4.21s |
| 11 | screenshot | name='imported-5-items' | ✅ | 4.28s |
| 12 | assert_text | decimal quantity kept | ✅ | 13.26s |
| 13 | section | search | ✅ | 0s |
| 14 | tap | text='חיפוש פריט' | ✅ | 20.81s |
| 15 | type | value='Pasta', hide_keyboard=True | ✅ | 3.03s |
| 16 | wait | seconds=1 | ✅ | 1.78s |
| 17 | screenshot | name='search-pasta' | ✅ | 5.7s |
| 18 | assert_text | text='Pasta' | ✅ | 3.81s |
| 19 | assert_not_visible | search filters other items | ✅ | 3.77s |
| 20 | type | class='EditText' | ✅ | 5.89s |
| 21 | wait | seconds=1 | ✅ | 1.41s |
| 22 | assert_text | cleared search shows all items | ❌ — element not found within 5s (also searched by scrolling): text='מלפפון' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידות; 0%; Pas | 6.45s |
| 23 | section | partial collection | ✅ | 0s |
| 24 | long_press | text='Pasta' | ✅ | 4.62s |
| 25 | wait_for | text='איסוף כמות חלקית' | ❌ — element not found within 5s (also searched by scrolling): text='איסוף כמות חלקית' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידו | 8.07s |
| 26 | screenshot | name='partial-dialog' | ⏭️ — not run: step 25 failed | 0s |
| 27 | swipe | RTL slider: try to pick more units | ⏭️ — not run: step 25 failed | 0s |
| 28 | screenshot | name='partial-dialog-moved' | ⏭️ — not run: step 25 failed | 0s |
| 29 | tap | text='אישור הכמות' | ⏭️ — not run: step 25 failed | 0s |
| 30 | wait | seconds=1 | ⏭️ — not run: step 25 failed | 0s |
| 31 | scroll_to | the partial card sits in the collected section, below the fold | ⏭️ — not run: step 25 failed | 0s |
| 32 | screenshot | name='partial-collected' | ⏭️ — not run: step 25 failed | 0s |
| 33 | scroll_to | text='נאספו 1 מתוך' | ⏭️ — not run: step 25 failed | 0s |
| 34 | section | reset | ✅ | 0s |
| 35 | tap | desc='איפוס ליקוט' | ✅ | 3.79s |
| 36 | wait_for | text='להחזיר את כל המוצרים' | ❌ — element not found within 5s (also searched by scrolling): text='להחזיר את כל המוצרים' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 י | 8.1s |
| 37 | screenshot | name='reset-confirm' | ⏭️ — not run: step 36 failed | 0s |
| 38 | tap | text='איפוס' | ⏭️ — not run: step 36 failed | 0s |
| 39 | wait_for | text='נאספו 0 מתוך 11.5' | ⏭️ — not run: step 36 failed | 0s |
| 40 | section | view modes and rotation | ✅ | 0s |
| 41 | tap | desc='רשימה לפי חשבון' | ❌ — element not found within 10s (also searched by scrolling): desc='רשימה לפי חשבון' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידו | 10.9s |
| 42 | wait | seconds=1.5 | ⏭️ — not run: step 41 failed | 0s |
| 43 | screenshot | name='view-by-account' | ⏭️ — not run: step 41 failed | 0s |
| 44 | tap | desc='רשימה מאוחדת' | ⏭️ — not run: step 41 failed | 0s |
| 45 | wait | seconds=1.5 | ⏭️ — not run: step 41 failed | 0s |
| 46 | screenshot | name='view-combined' | ⏭️ — not run: step 41 failed | 0s |
| 47 | tap | text='גבינה' | ⏭️ — not run: step 41 failed | 0s |
| 48 | assert_text | text='נאספו 1.5 מתוך 11.5' | ⏭️ — not run: step 41 failed | 0s |
| 49 | rotate | to='landscape' | ⏭️ — not run: step 41 failed | 0s |
| 50 | wait | seconds=1.5 | ⏭️ — not run: step 41 failed | 0s |
| 51 | assert_text | progress survives rotation | ⏭️ — not run: step 41 failed | 0s |
| 52 | screenshot | name='landscape' | ⏭️ — not run: step 41 failed | 0s |
| 53 | rotate | to='portrait' | ⏭️ — not run: step 41 failed | 0s |
| 54 | wait | seconds=1.5 | ⏭️ — not run: step 41 failed | 0s |
| 55 | section | settings and saved lists | ✅ | 0s |
| 56 | tap | desc='הגדרות' | ✅ | 3.78s |
| 57 | wait_for | text='תצוגה וצליל' | ✅ | 2.66s |
| 58 | screenshot | name='settings-top' | ✅ | 3.31s |
| 59 | swipe | direction='up' | ✅ | 1.99s |
| 60 | screenshot | name='settings-middle' | ✅ | 3.62s |
| 61 | swipe | direction='up' | ✅ | 1.57s |
| 62 | swipe | direction='up' | ✅ | 1.53s |
| 63 | screenshot | name='settings-bottom' | ✅ | 3.22s |
| 64 | scroll_to | text='רשימות שמורות' | ✅ | 2.79s |
| 65 | tap | text='רשימות שמורות' | ❌ — element not found within 10s (also searched by scrolling): text='רשימות שמורות' / on screen: סגירת ההגדרות; הגדרות; 🎨 תצוגה וצליל; ⌨️ מדריך המקשים; ✨ מה חדש; חש | 16.13s |
| 66 | wait | seconds=2 | ⏭️ — not run: step 65 failed | 0s |
| 67 | screenshot | name='saved-lists' | ⏭️ — not run: step 65 failed | 0s |
| 68 | back |  | ⏭️ — not run: step 65 failed | 0s |
| 69 | wait | seconds=1 | ⏭️ — not run: step 65 failed | 0s |
| 70 | back |  | ⏭️ — not run: step 65 failed | 0s |
| 71 | wait | seconds=1 | ⏭️ — not run: step 65 failed | 0s |
| 72 | launch | restart=False | ⏭️ — not run: step 65 failed | 0s |
| 73 | section | explore from the list screen | ✅ | 0s |
| 74 | screenshot | name='before-explore' | ✅ | 3.1s |
| 75 | explore-tap | סגירת ההגדרות | ✅ | 1.5s |
| 76 | explore-tap | הגדרות | ✅ | 1.54s |
| 77 | explore-tap | ✨
מה חדש / מה חדש בגרסה 2.24 | ✅ | 1.85s |
| 78 | explore-tap | סגירה | ✅ | 1.8s |
| 79 | explore-tap | ⌨️
מדריך המקשים | ✅ | 1.65s |
| 80 | explore-tap | ✕ | ✅ | 1.5s |
| 81 | explore-tap | 🎨
תצוגה וצליל | ✅ | 1.6s |
| 82 | explore-tap | חזרה | ✅ | 1.47s |
| 83 | explore-tap | 👤
הוספת חשבון | ✅ | 1.34s |
| 84 | explore-tap | name@example.com | ✅ | 1.26s |
| 85 | explore-tap | name@example.com | ✅ | 1.26s |
| 86 | explore-tap | הקלידו את הסיסמה | ✅ | 1.28s |
| 87 | explore-tap | הקלידו את הסיסמה | ✅ | 1.26s |
| 88 | explore-tap | 🔐  התחברות | ✅ | 1.26s |
| 89 | explore-tap | name@example.com | ✅ | 1.28s |
| 90 | explore-tap | הקלידו את הסיסמה | ✅ | 1.27s |
| 91 | explore-tap | 🔐  התחברות | ✅ | 1.26s |
| 92 | explore-tap | 📋  הצגת הרשימה השמורה | ✅ | 1.52s |
| 93 | explore-tap | רשימה מקובץ טקסט  🔄 / בחירת רשימה | ✅ | 1.8s |
| 94 | explore-tap | סגירה | ✅ | 1.58s |
| 95 | explore-tap | Pasta / חיפוש פריט ברשימה (מקש 3) | ✅ | 1.88s |
| 96 | explore-tap | Pasta, כמות 4 | ✅ | 1.76s |
| 97 | explore-tap | הגדרות | ✅ | 1.66s |
| 98 | explore-tap | 👤
רשימה מקובץ טקסט
מיובאת / רשימה מקובץ טקסט, מיובאת | ✅ | 1.76s |
| 99 | explore-tap | סגירה | ✅ | 1.85s |
| 100 | explore-tap | 📚
רשימות שמורות | ✅ | 2.09s |
| 101 | explore-tap | חזרה | ✅ | 1.59s |
| 102 | explore-tap | 🔄
סנכרון עם האתר | ✅ | 1.74s |
| 103 | explore-tap | הגדרות | ✅ | 1.73s |
| 104 | explore-tap | ☁️
כתובת שרת הענן | ✅ | 1.59s |
| 105 | explore-tap | סגירה | ✅ | 1.77s |
| 75 | explore | auto-explore from the list screen | ✅ | 181.5s |
| 76 | assert_foreground |  | ✅ | 0.55s |

## Notes

- explore: 14 distinct screens, 31 elements tapped, 0 relaunches, 181s
- auto-dismissed 'isn't responding' system dialog (Wait) ×1
- auto-dismissed disclaimer shown on every launch (2.24+) ×1

## Screenshots

**001-imported-5-items.png**

<img src="screenshots/001-imported-5-items.png" width="270">

**002-search-pasta.png**

<img src="screenshots/002-search-pasta.png" width="270">

**003-step22-assert_text-FAILED.png**

<img src="screenshots/003-step22-assert_text-FAILED.png" width="270">

**004-step25-wait_for-FAILED.png**

<img src="screenshots/004-step25-wait_for-FAILED.png" width="270">

**005-step36-wait_for-FAILED.png**

<img src="screenshots/005-step36-wait_for-FAILED.png" width="270">

**006-step41-tap-FAILED.png**

<img src="screenshots/006-step41-tap-FAILED.png" width="270">

**007-settings-top.png**

<img src="screenshots/007-settings-top.png" width="270">

**008-settings-middle.png**

<img src="screenshots/008-settings-middle.png" width="270">

**009-settings-bottom.png**

<img src="screenshots/009-settings-bottom.png" width="270">

**010-step65-tap-FAILED.png**

<img src="screenshots/010-step65-tap-FAILED.png" width="270">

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
