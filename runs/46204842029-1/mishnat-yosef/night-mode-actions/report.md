# UI test — mishnat-yosef (scenario)

**Result:** ✅ PASSED  
**Package:** `org.mishnatyosef.mobile`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 54.1s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.19s |
| 2 | shell | cmd='pm grant org.mishnatyosef.mobile android.permission.POST_NOTIFICATIONS', ignore_error | ✅ | 0.17s |
| 3 | shell | cmd='appops set org.mishnatyosef.mobile SCHEDULE_EXACT_ALARM allow', ignore_errors=True | ✅ | 0.13s |
| 4 | launch |  | ✅ | 4.96s |
| 5 | wait_for | text='ברוכים הבאים' | ✅ | 1.94s |
| 6 | tap | desc='פתיחת הגדרות ופעולות' | ✅ | 2.94s |
| 7 | wait_for | text='פעולות מהירות' | ✅ | 1.94s |
| 8 | screenshot | name='day-dialog' | ✅ | 2.1s |
| 9 | tap | text='מצב לילה' | ✅ | 2.94s |
| 10 | wait | seconds=1.5 | ✅ | 1.52s |
| 11 | assert_text | button label flipped | ✅ | 1.98s |
| 12 | assert_text | dialog still open | ✅ | 1.96s |
| 13 | screenshot | name='night-dialog' | ✅ | 2.09s |
| 14 | tap | desc='סגירת חלון הפעולות' | ✅ | 2.95s |
| 15 | assert_not_visible | text='פעולות מהירות' | ✅ | 2.43s |
| 16 | screenshot | name='night-login-screen' | ✅ | 2.08s |
| 17 | tap | desc='פתיחת הגדרות ופעולות' | ✅ | 2.95s |
| 18 | wait_for | text='פעולות מהירות' | ✅ | 1.95s |
| 19 | screenshot | name='night-dialog-reopened' | ✅ | 2.09s |
| 20 | tap | text='מצב יום' | ✅ | 2.97s |
| 21 | wait | seconds=1.5 | ✅ | 1.52s |
| 22 | assert_text | text='מצב לילה' | ✅ | 1.93s |
| 23 | screenshot | name='back-to-day-dialog' | ✅ | 2.1s |
| 24 | tap | desc='סגירת חלון הפעולות' | ✅ | 2.95s |
| 25 | assert_foreground |  | ✅ | 0.03s |

## Screenshots

**001-day-dialog.png**

<img src="screenshots/001-day-dialog.png" width="270">

**002-night-dialog.png**

<img src="screenshots/002-night-dialog.png" width="270">

**003-night-login-screen.png**

<img src="screenshots/003-night-login-screen.png" width="270">

**004-night-dialog-reopened.png**

<img src="screenshots/004-night-dialog-reopened.png" width="270">

**005-back-to-day-dialog.png**

<img src="screenshots/005-back-to-day-dialog.png" width="270">

**006-final.png**

<img src="screenshots/006-final.png" width="270">
