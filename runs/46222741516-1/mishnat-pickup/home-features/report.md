# UI test — mishnat-pickup (scenario)

**Result:** ❌ FAILED  
**Package:** `org.mishnatyosef.pickup`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 503.0s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.44s |
| 2 | push | src='fixtures/ui-test-features.txt', dest='/sdcard/Download/ui-test-features.txt' | ✅ | 17.28s |
| 3 | launch |  | ✅ | 13.23s |
| 4 | wait_for | text='כניסה לחשבון' | ✅ | 2.48s |
| 5 | scroll_to | text='ייבוא רשימה מקובץ' | ✅ | 8.05s |
| 6 | tap | text='ייבוא רשימה מקובץ' | ✅ | 3.71s |
| 7 | tap | text='ui-test-features' | ✅ | 5.43s |
| 8 | wait_for | text='נמצאו 1 רשימות' | ✅ | 4.71s |
| 9 | tap | text='ייבא רשימות' | ✅ | 5.48s |
| 10 | wait_for | 1+2+3+4+1.5 units | ✅ | 5.05s |
| 11 | screenshot | name='imported-5-items' | ✅ | 6.36s |
| 12 | assert_text | decimal quantity kept | ✅ | 12.17s |
| 13 | section | search | ✅ | 0s |
| 14 | tap | text='חיפוש פריט' | ✅ | 24.63s |
| 15 | type | value='Pasta', hide_keyboard=True | ✅ | 5.36s |
| 16 | wait | seconds=1 | ✅ | 2.43s |
| 17 | screenshot | name='search-pasta' | ✅ | 10.74s |
| 18 | assert_text | text='Pasta' | ✅ | 4.4s |
| 19 | assert_not_visible | search filters other items | ✅ | 5.24s |
| 20 | type | class='EditText' | ✅ | 15.87s |
| 21 | wait | seconds=1 | ✅ | 2.06s |
| 22 | assert_text | cleared search shows all items | ✅ | 5.88s |
| 23 | section | partial collection | ✅ | 0s |
| 24 | long_press | text='Pasta' | ✅ | 6.01s |
| 25 | wait_for | text='איסוף כמות חלקית' | ✅ | 4.23s |
| 26 | screenshot | name='partial-dialog' | ✅ | 5.47s |
| 27 | tap | confirm the default (1 unit); the slider direction differs between versions | ✅ | 5.52s |
| 28 | wait | seconds=1 | ✅ | 1.49s |
| 29 | scroll_to | the partial card sits in the collected section, below the fold | ✅ | 19.37s |
| 30 | screenshot | name='partial-collected' | ✅ | 5.88s |
| 31 | scroll_to | text='נאספו 1 מתוך' | ✅ | 4.08s |
| 32 | section | reset | ✅ | 0s |
| 33 | tap | desc='איפוס ליקוט' | ✅ | 5.39s |
| 34 | wait_for | text='להחזיר את כל המוצרים' | ✅ | 4.93s |
| 35 | screenshot | name='reset-confirm' | ✅ | 4.75s |
| 36 | tap | text='איפוס' | ❌ — element not found within 10s (also searched by scrolling): text='איפוס' / on screen: סגירה; איפוס האיסוף; להחזיר את כל המוצרים לרשימת הממתינים?; ♻️  איפוס | 11.4s |
| 37 | wait_for | text='נאספו 0 מתוך 11.5' | ⏭️ — not run: step 36 failed | 0s |
| 38 | section | view modes and rotation | ✅ | 0s |
| 39 | tap | desc='רשימה לפי חשבון' | ❌ — element not found within 10s (also searched by scrolling): desc='רשימה לפי חשבון' / on screen: סגירה; איפוס האיסוף; להחזיר את כל המוצרים לרשימת הממתינים?; ♻️  א | 10.12s |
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
| 54 | tap | desc='הגדרות' | ❌ — element not found within 10s (also searched by scrolling): desc='הגדרות' / on screen: סגירה; איפוס האיסוף; להחזיר את כל המוצרים לרשימת הממתינים?; ♻️  איפוס | 13.57s |
| 55 | wait_for | text='תצוגה וצליל' | ⏭️ — not run: step 54 failed | 0s |
| 56 | screenshot | name='settings-top' | ⏭️ — not run: step 54 failed | 0s |
| 57 | swipe | direction='up' | ⏭️ — not run: step 54 failed | 0s |
| 58 | screenshot | name='settings-middle' | ⏭️ — not run: step 54 failed | 0s |
| 59 | swipe | direction='up' | ⏭️ — not run: step 54 failed | 0s |
| 60 | swipe | direction='up' | ⏭️ — not run: step 54 failed | 0s |
| 61 | screenshot | name='settings-bottom' | ⏭️ — not run: step 54 failed | 0s |
| 62 | scroll_to | text='רשימות שמורות' | ⏭️ — not run: step 54 failed | 0s |
| 63 | tap | text='רשימות שמורות' | ⏭️ — not run: step 54 failed | 0s |
| 64 | wait | seconds=2 | ⏭️ — not run: step 54 failed | 0s |
| 65 | screenshot | name='saved-lists' | ⏭️ — not run: step 54 failed | 0s |
| 66 | back |  | ⏭️ — not run: step 54 failed | 0s |
| 67 | wait | seconds=1 | ⏭️ — not run: step 54 failed | 0s |
| 68 | back |  | ⏭️ — not run: step 54 failed | 0s |
| 69 | wait | seconds=1 | ⏭️ — not run: step 54 failed | 0s |
| 70 | launch | restart=False | ⏭️ — not run: step 54 failed | 0s |
| 71 | section | explore from the list screen | ✅ | 0s |
| 72 | screenshot | name='before-explore' | ✅ | 4.87s |
| 73 | explore-tap | סגירה | ✅ | 2.07s |
| 74 | explore-tap | הגדרות | ✅ | 1.94s |
| 75 | explore-tap | סגירת ההגדרות | ✅ | 2.05s |
| 76 | explore-tap | הגדרות | ✅ | 2.25s |
| 77 | explore-tap | ✨
מה חדש / מה חדש בגרסה 2.24 | ✅ | 1.87s |
| 78 | explore-tap | סגירה | ✅ | 2.19s |
| 79 | explore-tap | ⌨️
מדריך המקשים | ✅ | 1.8s |
| 80 | explore-tap | ✕ | ✅ | 1.71s |
| 81 | explore-tap | 🎨
תצוגה וצליל | ✅ | 1.78s |
| 82 | explore-tap | חזרה | ✅ | 1.8s |
| 83 | explore-tap | 👤
הוספת חשבון | ✅ | 1.41s |
| 84 | explore-tap | name@example.com | ✅ | 1.28s |
| 85 | explore-tap | name@example.com | ✅ | 1.31s |
| 86 | explore-tap | הקלידו את הסיסמה | ✅ | 1.3s |
| 87 | explore-tap | הקלידו את הסיסמה | ✅ | 1.32s |
| 88 | explore-tap | 🔐  התחברות | ✅ | 1.29s |
| 89 | explore-tap | name@example.com | ✅ | 1.28s |
| 90 | explore-tap | הקלידו את הסיסמה | ✅ | 1.28s |
| 91 | explore-tap | 🔐  התחברות | ✅ | 1.28s |
| 92 | explore-tap | 📋  הצגת הרשימה השמורה | ✅ | 1.8s |
| 93 | explore-tap | רשימה מקובץ טקסט  🔄 / בחירת רשימה | ✅ | 2.12s |
| 94 | explore-tap | סגירה | ✅ | 2.0s |
| 95 | explore-tap | לחם, כמות 1 | ✅ | 1.89s |
| 96 | explore-tap | הגדרות | ✅ | 1.72s |
| 97 | explore-tap | 👤
רשימה מקובץ טקסט
מיובאת / רשימה מקובץ טקסט, מיובאת | ✅ | 2.06s |
| 98 | explore-tap | סגירה | ✅ | 1.98s |
| 99 | explore-tap | 📚
רשימות שמורות | ✅ | 1.97s |
| 100 | explore-tap | חזרה | ✅ | 1.76s |
| 101 | explore-tap | 🔄
סנכרון עם האתר | ✅ | 1.89s |
| 102 | explore-tap | הגדרות | ✅ | 1.89s |
| 103 | explore-tap | ☁️
כתובת שרת הענן | ✅ | 2.06s |
| 73 | explore | auto-explore from the list screen | ✅ | 213.76s |
| 74 | assert_foreground |  | ✅ | 0.81s |

## Notes

- explore: 15 distinct screens, 31 elements tapped, 0 relaunches, 213s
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

**006-step36-tap-FAILED.png**

<img src="screenshots/006-step36-tap-FAILED.png" width="270">

**007-step39-tap-FAILED.png**

<img src="screenshots/007-step39-tap-FAILED.png" width="270">

**008-step54-tap-FAILED.png**

<img src="screenshots/008-step54-tap-FAILED.png" width="270">

**009-before-explore.png**

<img src="screenshots/009-before-explore.png" width="270">

**010-screen-1.png**

<img src="screenshots/010-screen-1.png" width="270">

**011-screen-2.png**

<img src="screenshots/011-screen-2.png" width="270">

**012-screen-3.png**

<img src="screenshots/012-screen-3.png" width="270">

**013-screen-4.png**

<img src="screenshots/013-screen-4.png" width="270">

**014-screen-5.png**

<img src="screenshots/014-screen-5.png" width="270">

**015-screen-6.png**

<img src="screenshots/015-screen-6.png" width="270">

**016-screen-7.png**

<img src="screenshots/016-screen-7.png" width="270">

**017-screen-8.png**

<img src="screenshots/017-screen-8.png" width="270">

**018-screen-9.png**

<img src="screenshots/018-screen-9.png" width="270">

**019-screen-10.png**

<img src="screenshots/019-screen-10.png" width="270">

**020-screen-11.png**

<img src="screenshots/020-screen-11.png" width="270">

**021-screen-12.png**

<img src="screenshots/021-screen-12.png" width="270">

**022-screen-13.png**

<img src="screenshots/022-screen-13.png" width="270">

**023-screen-14.png**

<img src="screenshots/023-screen-14.png" width="270">

**024-screen-15.png**

<img src="screenshots/024-screen-15.png" width="270">

**025-final.png**

<img src="screenshots/025-final.png" width="270">
