# UI test — mishnat-pickup (scenario)

**Result:** ❌ FAILED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 589.7s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.24s |
| 2 | push | src='fixtures/ui-test-features.txt', dest='/sdcard/Download/ui-test-features.txt' | ✅ | 34.3s |
| 3 | launch |  | ✅ | 10.65s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 2.34s |
| 5 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 10.61s |
| 6 | tap | text='ייבוא רשימה מקובץ' | ✅ | 4.23s |
| 7 | tap | text='ui-test-features' | ✅ | 6.79s |
| 8 | wait_for | text='נמצאו 1 רשימות' | ✅ | 5.6s |
| 9 | tap | text='ייבא רשימות' | ✅ | 5.8s |
| 10 | wait_for | 1+2+3+4+1.5 units | ✅ | 4.39s |
| 11 | screenshot | name='imported-5-items' | ✅ | 6.89s |
| 12 | assert_text | decimal quantity kept | ✅ | 15.53s |
| 13 | section | search | ✅ | 0s |
| 14 | tap | text='חיפוש פריט' | ✅ | 28.74s |
| 15 | type | value='Pasta', hide_keyboard=True | ✅ | 5.4s |
| 16 | wait | seconds=1 | ✅ | 2.03s |
| 17 | screenshot | name='search-pasta' | ✅ | 8.07s |
| 18 | assert_text | text='Pasta' | ✅ | 4.95s |
| 19 | assert_not_visible | search filters other items | ✅ | 4.9s |
| 20 | type | class='EditText' | ✅ | 17.09s |
| 21 | wait | seconds=1 | ✅ | 2.73s |
| 22 | assert_text | cleared search shows all items | ✅ | 4.27s |
| 23 | section | partial collection | ✅ | 0s |
| 24 | long_press | text='Pasta' | ✅ | 6.99s |
| 25 | wait_for | text='איסוף כמות חלקית' | ✅ | 5.61s |
| 26 | screenshot | name='partial-dialog' | ✅ | 7.05s |
| 27 | swipe | RTL slider: try to pick more units | ✅ | 6.18s |
| 28 | screenshot | name='partial-dialog-moved' | ✅ | 6.32s |
| 29 | tap | text='אישור הכמות' | ✅ | 7.43s |
| 30 | wait | seconds=1 | ✅ | 1.78s |
| 31 | scroll_to | the partial card sits in the collected section, below the fold | ❌ — not found after scrolling: text='נאספו חלקית' / on screen: הגדרות; איפוס ליקוט; רשימה מקובץ טקסט  🔄; נאספו 4 מתוך 11.5 יחידות; 35%; חיפוש פריט ברשימה…; הייבוא ה | 30.83s |
| 32 | screenshot | name='partial-collected' | ⏭️ — not run: step 31 failed | 0s |
| 33 | scroll_to | text='נאספו 1 מתוך' | ⏭️ — not run: step 31 failed | 0s |
| 34 | section | reset | ✅ | 0s |
| 35 | tap | desc='איפוס ליקוט' | ✅ | 6.37s |
| 36 | wait_for | text='להחזיר את כל המוצרים' | ✅ | 6.04s |
| 37 | screenshot | name='reset-confirm' | ✅ | 7.84s |
| 38 | tap | text='איפוס' | ❌ — element not found within 10s (also searched by scrolling): text='איפוס' / on screen: סגירה; איפוס האיסוף; להחזיר את כל המוצרים לרשימת הממתינים?; ♻️  איפוס | 13.96s |
| 39 | wait_for | text='נאספו 0 מתוך 11.5' | ⏭️ — not run: step 38 failed | 0s |
| 40 | section | view modes and rotation | ✅ | 0s |
| 41 | tap | desc='רשימה לפי חשבון' | ❌ — element not found within 10s (also searched by scrolling): desc='רשימה לפי חשבון' / on screen: סגירה; איפוס האיסוף; להחזיר את כל המוצרים לרשימת הממתינים?; ♻️  א | 14.2s |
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
| 56 | tap | desc='הגדרות' | ❌ — element not found within 10s (also searched by scrolling): desc='הגדרות' / on screen: סגירה; איפוס האיסוף; להחזיר את כל המוצרים לרשימת הממתינים?; ♻️  איפוס | 14.57s |
| 57 | wait_for | text='תצוגה וצליל' | ⏭️ — not run: step 56 failed | 0s |
| 58 | screenshot | name='settings-top' | ⏭️ — not run: step 56 failed | 0s |
| 59 | swipe | direction='up' | ⏭️ — not run: step 56 failed | 0s |
| 60 | screenshot | name='settings-middle' | ⏭️ — not run: step 56 failed | 0s |
| 61 | swipe | direction='up' | ⏭️ — not run: step 56 failed | 0s |
| 62 | swipe | direction='up' | ⏭️ — not run: step 56 failed | 0s |
| 63 | screenshot | name='settings-bottom' | ⏭️ — not run: step 56 failed | 0s |
| 64 | scroll_to | text='רשימות שמורות' | ⏭️ — not run: step 56 failed | 0s |
| 65 | tap | text='רשימות שמורות' | ⏭️ — not run: step 56 failed | 0s |
| 66 | wait | seconds=2 | ⏭️ — not run: step 56 failed | 0s |
| 67 | screenshot | name='saved-lists' | ⏭️ — not run: step 56 failed | 0s |
| 68 | back |  | ⏭️ — not run: step 56 failed | 0s |
| 69 | wait | seconds=1 | ⏭️ — not run: step 56 failed | 0s |
| 70 | back |  | ⏭️ — not run: step 56 failed | 0s |
| 71 | wait | seconds=1 | ⏭️ — not run: step 56 failed | 0s |
| 72 | launch | restart=False | ⏭️ — not run: step 56 failed | 0s |
| 73 | section | explore from the list screen | ✅ | 0s |
| 74 | screenshot | name='before-explore' | ✅ | 6.24s |
| 75 | explore-tap | סגירה | ✅ | 2.51s |
| 76 | explore-tap | הגדרות | ✅ | 2.11s |
| 77 | explore-tap | סגירת ההגדרות | ✅ | 2.07s |
| 78 | explore-tap | הגדרות | ✅ | 2.14s |
| 79 | explore-tap | ✨
מה חדש / מה חדש בגרסה 2.24 | ✅ | 2.63s |
| 80 | explore-tap | סגירה | ✅ | 2.41s |
| 81 | explore-tap | ⌨️
מדריך המקשים | ✅ | 1.97s |
| 82 | explore-tap | ✕ | ✅ | 2.26s |
| 83 | explore-tap | 🎨
תצוגה וצליל | ✅ | 2.4s |
| 84 | explore-tap | חזרה | ✅ | 2.13s |
| 85 | explore-tap | 👤
הוספת חשבון | ✅ | 1.47s |
| 86 | explore-tap | name@example.com | ✅ | 1.34s |
| 87 | explore-tap | name@example.com | ✅ | 1.34s |
| 88 | explore-tap | הקלידו את הסיסמה | ✅ | 1.35s |
| 89 | explore-tap | הקלידו את הסיסמה | ✅ | 1.46s |
| 90 | explore-tap | 🔐  התחברות | ✅ | 1.35s |
| 91 | explore-tap | name@example.com | ✅ | 1.35s |
| 92 | explore-tap | הקלידו את הסיסמה | ✅ | 1.36s |
| 93 | explore-tap | 🔐  התחברות | ✅ | 1.36s |
| 94 | explore-tap | 📋  הצגת הרשימה השמורה | ✅ | 1.9s |
| 95 | explore-tap | רשימה מקובץ טקסט  🔄 / בחירת רשימה | ✅ | 2.37s |
| 96 | explore-tap | סגירה | ✅ | 2.68s |
| 97 | explore-tap | חיפוש פריט ברשימה… / חיפוש פריט ברשימה (מקש 3) | ✅ | 2.14s |
| 98 | explore-tap | הגדרות | ✅ | 2.52s |
| 99 | explore-tap | 👤
רשימה מקובץ טקסט
מיובאת / רשימה מקובץ טקסט, מיובאת | ✅ | 2.42s |
| 100 | explore-tap | סגירה | ✅ | 2.42s |
| 101 | explore-tap | 📚
רשימות שמורות | ✅ | 2.16s |
| 102 | explore-tap | חזרה | ✅ | 2.36s |
| 103 | explore-tap | 🔄
סנכרון עם האתר | ✅ | 2.18s |
| 104 | explore-tap | הגדרות | ✅ | 2.52s |
| 105 | explore-tap | ☁️
כתובת שרת הענן | ✅ | 3.02s |
| 75 | explore | auto-explore from the list screen | ✅ | 232.02s |
| 76 | assert_foreground |  | ✅ | 1.17s |

## Notes

- explore: 15 distinct screens, 31 elements tapped, 0 relaunches, 231s
- auto-dismissed disclaimer shown on every launch (2.24+) ×1

## Screenshots

**001-imported-5-items.png**

<img src="screenshots/001-imported-5-items.png" width="270">

**002-search-pasta.png**

<img src="screenshots/002-search-pasta.png" width="270">

**003-partial-dialog.png**

<img src="screenshots/003-partial-dialog.png" width="270">

**004-partial-dialog-moved.png**

<img src="screenshots/004-partial-dialog-moved.png" width="270">

**005-step31-scroll_to-FAILED.png**

<img src="screenshots/005-step31-scroll_to-FAILED.png" width="270">

**006-reset-confirm.png**

<img src="screenshots/006-reset-confirm.png" width="270">

**007-step38-tap-FAILED.png**

<img src="screenshots/007-step38-tap-FAILED.png" width="270">

**008-step41-tap-FAILED.png**

<img src="screenshots/008-step41-tap-FAILED.png" width="270">

**009-step56-tap-FAILED.png**

<img src="screenshots/009-step56-tap-FAILED.png" width="270">

**010-before-explore.png**

<img src="screenshots/010-before-explore.png" width="270">

**011-screen-1.png**

<img src="screenshots/011-screen-1.png" width="270">

**012-screen-2.png**

<img src="screenshots/012-screen-2.png" width="270">

**013-screen-3.png**

<img src="screenshots/013-screen-3.png" width="270">

**014-screen-4.png**

<img src="screenshots/014-screen-4.png" width="270">

**015-screen-5.png**

<img src="screenshots/015-screen-5.png" width="270">

**016-screen-6.png**

<img src="screenshots/016-screen-6.png" width="270">

**017-screen-7.png**

<img src="screenshots/017-screen-7.png" width="270">

**018-screen-8.png**

<img src="screenshots/018-screen-8.png" width="270">

**019-screen-9.png**

<img src="screenshots/019-screen-9.png" width="270">

**020-screen-10.png**

<img src="screenshots/020-screen-10.png" width="270">

**021-screen-11.png**

<img src="screenshots/021-screen-11.png" width="270">

**022-screen-12.png**

<img src="screenshots/022-screen-12.png" width="270">

**023-screen-13.png**

<img src="screenshots/023-screen-13.png" width="270">

**024-screen-14.png**

<img src="screenshots/024-screen-14.png" width="270">

**025-screen-15.png**

<img src="screenshots/025-screen-15.png" width="270">

**026-final.png**

<img src="screenshots/026-final.png" width="270">
