# UI test — chullin (scenario)

**Result:** ❌ FAILED  
**Package:** `com.londkirs.chullin`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 90.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 8.53s |
| 2 | wait_for | text='חולין' | ✅ | 2.64s |
| 3 | assert_text | text='הכל שוחטין' | ✅ | 2.77s |
| 4 | scroll_to | text='הבא' | ✅ | 13.98s |
| 5 | assert_text | text='הבא' | ✅ | 2.35s |
| 6 | screenshot | name='study-start' | ✅ | 3.3s |
| 7 | scroll_to | text="מתני' הכל שוחטין" | ✅ | 3.27s |
| 8 | tap | text="מתני' הכל שוחטין" | ✅ | 3.58s |
| 9 | wait | seconds=1 | ✅ | 1.14s |
| 10 | assert_text | text='נלמדו 1 מתוך 6' | ✅ | 3.15s |
| 11 | tap | text="מתני' הכל שוחטין" | ✅ | 4.06s |
| 12 | wait | seconds=1 | ✅ | 1.18s |
| 13 | assert_text | text='נלמדו 0 מתוך 6' | ✅ | 2.78s |
| 14 | swipe | direction='down' | ✅ | 1.42s |
| 15 | swipe | direction='down' | ✅ | 1.39s |
| 16 | swipe | direction='down' | ✅ | 1.58s |
| 17 | wait | seconds=2 | ✅ | 2.17s |
| 18 | tap | text='⚙' | ✅ | 3.34s |
| 19 | wait_for | text='ערכת נושא' | ❌ — element not found within 10s (also searched by scrolling): text='ערכת נושא' / on screen: חולין; חולין • עמוד יומי; ⚙; דף ב ע"א; פרק א' - הכל שוחטין; תאריך עברי: | 21.87s |
| 20 | tap | text='כהה' | ⏭️ — not run: step 19 failed | 0s |
| 21 | wait | seconds=2 | ⏭️ — not run: step 19 failed | 0s |
| 22 | screenshot | name='dark-theme' | ⏭️ — not run: step 19 failed | 0s |

## Screenshots

**001-study-start.png**

<img src="screenshots/001-study-start.png" width="270">

**002-step19-wait_for-FAILED.png**

<img src="screenshots/002-step19-wait_for-FAILED.png" width="270">
