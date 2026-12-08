# UI test — coin-pocket (scenario)

**Result:** ❌ FAILED  
**Package:** `il.co.londkirs.coinpocket`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 29.6s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.79s |
| 2 | shell | cmd='cmd uimode night no' | ✅ | 0.72s |
| 3 | shell | cmd='pm grant il.co.londkirs.coinpocket android.permission.POST_NOTIFICATIONS' | ✅ | 0.62s |
| 4 | launch |  | ✅ | 8.0s |
| 5 | tap | text='יציאה מההדרכה' | ✅ | 3.56s |
| 6 | tap | desc='הגדרות' | ✅ | 4.74s |
| 7 | assert_text | text='איסוף אוטומטי · כבוי' | ❌ — element not found within 5s (also searched by scrolling): text='איסוף אוטומטי · כבוי' / on screen: הגדרות; איסוף אוטומטי · דלוק; עריכת שעת האיסוף 10:15; שעת האי | 5.36s |
| 8 | assert_text | text='איסוף בפתיחת האפליקציה · דלוק' | ⏭️ — not run: step 7 failed | 0s |
| 9 | screenshot | name='settings-day' | ⏭️ — not run: step 7 failed | 0s |
| 10 | tap | text='איסוף בפתיחת האפליקציה · דלוק' | ⏭️ — not run: step 7 failed | 0s |
| 11 | assert_text | text='איסוף בפתיחת האפליקציה · כבוי' | ⏭️ — not run: step 7 failed | 0s |
| 12 | tap | text='איסוף בפתיחת האפליקציה · כבוי' | ⏭️ — not run: step 7 failed | 0s |
| 13 | tap | text='נראות, מערכת ועזרה' | ⏭️ — not run: step 7 failed | 0s |
| 14 | tap | text='מצב לילה · כבוי' | ⏭️ — not run: step 7 failed | 0s |
| 15 | assert_text | text='מצב לילה · דלוק' | ⏭️ — not run: step 7 failed | 0s |
| 16 | tap | text='נראות, מערכת ועזרה' | ⏭️ — not run: step 7 failed | 0s |
| 17 | assert_text | text='איסוף אוטומטי · כבוי' | ⏭️ — not run: step 7 failed | 0s |
| 18 | assert_text | text='איסוף בפתיחת האפליקציה · דלוק' | ⏭️ — not run: step 7 failed | 0s |
| 19 | screenshot | name='settings-night' | ⏭️ — not run: step 7 failed | 0s |

## Screenshots

**001-step7-assert_text-FAILED.png**

<img src="screenshots/001-step7-assert_text-FAILED.png" width="270">
