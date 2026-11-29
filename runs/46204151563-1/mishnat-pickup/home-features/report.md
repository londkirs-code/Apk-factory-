# UI test — mishnat-pickup (scenario)

**Result:** ❌ FAILED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 555.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.25s |
| 2 | push | src='fixtures/ui-test-features.txt', dest='/sdcard/Download/ui-test-features.txt' | ✅ | 40.34s |
| 3 | launch |  | ✅ | 11.0s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 2.81s |
| 5 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 9.12s |
| 6 | tap | text='ייבוא רשימה מקובץ' | ✅ | 3.56s |
| 7 | tap | text='ui-test-features' | ✅ | 8.28s |
| 8 | wait_for | text='נמצאו 1 רשימות' | ✅ | 4.58s |
| 9 | tap | text='ייבא רשימות' | ✅ | 5.64s |
| 10 | wait_for | 1+2+3+4+1.5 units | ✅ | 4.22s |
| 11 | screenshot | name='imported-5-items' | ✅ | 6.9s |
| 12 | assert_text | decimal quantity kept | ✅ | 15.19s |
| 13 | section | search | ✅ | 0s |
| 14 | tap | text='חיפוש פריט' | ✅ | 27.9s |
| 15 | type | value='Pasta', hide_keyboard=True | ✅ | 5.69s |
| 16 | wait | seconds=1 | ✅ | 3.3s |
| 17 | screenshot | name='search-pasta' | ✅ | 7.93s |
| 18 | assert_text | text='Pasta' | ✅ | 5.92s |
| 19 | assert_not_visible | search filters other items | ✅ | 4.47s |
| 20 | type | class='EditText' | ✅ | 9.32s |
| 21 | wait | seconds=1 | ✅ | 2.45s |
| 22 | assert_text | cleared search shows all items | ❌ — element not found within 5s (also searched by scrolling): text='מלפפון' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידות; 0%; Pas | 7.41s |
| 23 | section | partial collection | ✅ | 0s |
| 24 | long_press | text='Pasta' | ✅ | 6.78s |
| 25 | wait_for | text='איסוף כמות חלקית' | ❌ — element not found within 5s (also searched by scrolling): text='איסוף כמות חלקית' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידו | 7.19s |
| 26 | screenshot | name='partial-dialog' | ⏭️ — not run: step 25 failed | 0s |
| 27 | swipe | RTL slider: try to pick more units | ⏭️ — not run: step 25 failed | 0s |
| 28 | screenshot | name='partial-dialog-moved' | ⏭️ — not run: step 25 failed | 0s |
| 29 | tap | text='אישור הכמות' | ⏭️ — not run: step 25 failed | 0s |
| 30 | wait | seconds=1 | ⏭️ — not run: step 25 failed | 0s |
| 31 | scroll_to | the partial card sits in the collected section, below the fold | ⏭️ — not run: step 25 failed | 0s |
| 32 | screenshot | name='partial-collected' | ⏭️ — not run: step 25 failed | 0s |
| 33 | scroll_to | text='נאספו 1 מתוך' | ⏭️ — not run: step 25 failed | 0s |
| 34 | section | reset | ✅ | 0s |
| 35 | tap | desc='איפוס ליקוט' | ✅ | 4.65s |
| 36 | wait_for | text='להחזיר את כל המוצרים' | ❌ — element not found within 5s (also searched by scrolling): text='להחזיר את כל המוצרים' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 י | 6.63s |
| 37 | screenshot | name='reset-confirm' | ⏭️ — not run: step 36 failed | 0s |
| 38 | tap | text='איפוס' | ⏭️ — not run: step 36 failed | 0s |
| 39 | wait_for | text='נאספו 0 מתוך 11.5' | ⏭️ — not run: step 36 failed | 0s |
| 40 | section | view modes and rotation | ✅ | 0s |
| 41 | tap | desc='רשימה לפי חשבון' | ❌ — element not found within 10s (also searched by scrolling): desc='רשימה לפי חשבון' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 0 מתוך 11.5 יחידו | 10.06s |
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
| 56 | tap | desc='הגדרות' | ✅ | 4.94s |
| 57 | wait_for | text='תצוגה וצליל' | ✅ | 4.28s |
| 58 | screenshot | name='settings-top' | ✅ | 6.73s |
| 59 | swipe | direction='up' | ✅ | 2.32s |
| 60 | screenshot | name='settings-middle' | ✅ | 6.75s |
| 61 | swipe | direction='up' | ✅ | 2.68s |
| 62 | swipe | direction='up' | ✅ | 2.49s |
| 63 | screenshot | name='settings-bottom' | ✅ | 6.98s |
| 64 | scroll_to | text='רשימות שמורות' | ✅ | 4.62s |
| 65 | tap | text='רשימות שמורות' | ❌ — element not found within 10s (also searched by scrolling): text='רשימות שמורות' / on screen: סגירת ההגדרות; הגדרות; 🎨 תצוגה וצליל; ⌨️ מדריך המקשים; ✨ מה חדש; חש | 21.9s |
| 66 | wait | seconds=2 | ⏭️ — not run: step 65 failed | 0s |
| 67 | screenshot | name='saved-lists' | ⏭️ — not run: step 65 failed | 0s |
| 68 | back |  | ⏭️ — not run: step 65 failed | 0s |
| 69 | wait | seconds=1 | ⏭️ — not run: step 65 failed | 0s |
| 70 | back |  | ⏭️ — not run: step 65 failed | 0s |
| 71 | wait | seconds=1 | ⏭️ — not run: step 65 failed | 0s |
| 72 | launch | restart=False | ⏭️ — not run: step 65 failed | 0s |
| 73 | section | explore from the list screen | ✅ | 0s |
| 74 | screenshot | name='before-explore' | ✅ | 4.79s |
| 75 | explore-tap | סגירת ההגדרות | ✅ | 2.25s |
| 76 | explore-tap | הגדרות | ✅ | 1.94s |
| 77 | explore-tap | ✨
מה חדש / מה חדש בגרסה 2.24 | ✅ | 2.66s |
| 78 | explore-tap | סגירה | ✅ | 2.31s |
| 79 | explore-tap | ⌨️
מדריך המקשים | ✅ | 2.15s |
| 80 | explore-tap | ✕ | ✅ | 2.19s |
| 81 | explore-tap | 🎨
תצוגה וצליל | ✅ | 2.06s |
| 82 | explore-tap | חזרה | ✅ | 2.17s |
| 83 | explore-tap | 👤
הוספת חשבון | ✅ | 1.43s |
| 84 | explore-tap | name@example.com | ✅ | 1.31s |
| 85 | explore-tap | name@example.com | ✅ | 1.31s |
| 86 | explore-tap | הקלידו את הסיסמה | ✅ | 1.31s |
| 87 | explore-tap | 🔐  התחברות | ✅ | 1.44s |
| 88 | explore-tap | name@example.com | ✅ | 1.31s |
| 89 | explore-tap | הקלידו את הסיסמה | ✅ | 1.31s |
| 90 | explore-tap | name@example.com | ✅ | 1.31s |
| 91 | explore-tap | הקלידו את הסיסמה | ✅ | 1.31s |
| 92 | explore-tap | 🔐  התחברות | ✅ | 1.34s |
| 93 | explore-tap | 📋  הצגת הרשימה השמורה | ✅ | 1.83s |
| 94 | explore-tap | רשימה מקובץ טקסט  🔄 / בחירת רשימה | ✅ | 2.56s |
| 95 | explore-tap | סגירה | ✅ | 2.43s |
| 96 | explore-tap | Pasta / חיפוש פריט ברשימה (מקש 3) | ✅ | 1.99s |
| 97 | explore-tap | Pasta, כמות 4 | ✅ | 2.23s |
| 98 | explore-tap | הגדרות | ✅ | 1.97s |
| 99 | explore-tap | 👤
רשימה מקובץ טקסט
מיובאת / רשימה מקובץ טקסט, מיובאת | ✅ | 2.27s |
| 100 | explore-tap | סגירה | ✅ | 2.48s |
| 101 | explore-tap | 📚
רשימות שמורות | ✅ | 2.4s |
| 102 | explore-tap | חזרה | ✅ | 2.23s |
| 103 | explore-tap | 🔄
סנכרון עם האתר | ✅ | 1.92s |
| 104 | explore-tap | הגדרות | ✅ | 2.23s |
| 105 | explore-tap | ☁️
כתובת שרת הענן | ✅ | 2.38s |
| 106 | explore-tap | סגירה | ✅ | 2.44s |
| 75 | explore | auto-explore from the list screen | ✅ | 231.32s |
| 76 | assert_foreground |  | ✅ | 0.96s |

## Notes

- explore: 15 distinct screens, 32 elements tapped, 0 relaunches, 230s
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

**026-screen-15.png**

<img src="screenshots/026-screen-15.png" width="270">

**027-final.png**

<img src="screenshots/027-final.png" width="270">
