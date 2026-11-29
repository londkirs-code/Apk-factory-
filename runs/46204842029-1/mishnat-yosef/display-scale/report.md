# UI test — mishnat-yosef (scenario)

**Result:** ✅ PASSED  
**Package:** `org.mishnatyosef.mobile`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 78.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.22s |
| 2 | shell | cmd='pm grant org.mishnatyosef.mobile android.permission.POST_NOTIFICATIONS', ignore_error | ✅ | 0.18s |
| 3 | shell | cmd='appops set org.mishnatyosef.mobile SCHEDULE_EXACT_ALARM allow', ignore_errors=True | ✅ | 0.21s |
| 4 | launch |  | ✅ | 5.68s |
| 5 | wait_for | text='ברוכים הבאים' | ✅ | 1.95s |
| 6 | tap | desc='פתיחת הגדרות ופעולות' | ✅ | 2.96s |
| 7 | wait_for | text='פעולות מהירות' | ✅ | 1.95s |
| 8 | swipe | desc='גודל התצוגה' | ✅ | 3.48s |
| 9 | wait | seconds=3 | ✅ | 3.02s |
| 10 | screenshot | name='scale-left-end' | ✅ | 2.09s |
| 11 | assert_foreground |  | ✅ | 0.04s |
| 12 | wait_for | dialog reopens after the scale change | ✅ | 1.94s |
| 13 | swipe | desc='גודל התצוגה' | ✅ | 3.45s |
| 14 | wait | seconds=3 | ✅ | 3.02s |
| 15 | screenshot | name='scale-right-end' | ✅ | 2.12s |
| 16 | assert_foreground |  | ✅ | 0.03s |
| 17 | back |  | ✅ | 0.83s |
| 18 | screenshot | name='login-at-changed-scale' | ✅ | 2.13s |
| 19 | rotate | to='landscape' | ✅ | 1.55s |
| 20 | wait | seconds=2 | ✅ | 2.02s |
| 21 | screenshot | name='landscape-changed-scale' | ✅ | 2.1s |
| 22 | rotate | to='portrait' | ✅ | 1.55s |
| 23 | wait | seconds=2 | ✅ | 2.02s |
| 24 | tap | desc='פתיחת הגדרות ופעולות' | ✅ | 2.97s |
| 25 | wait_for | text='פעולות מהירות' | ✅ | 1.94s |
| 26 | rotate | to='landscape' | ✅ | 1.57s |
| 27 | wait | seconds=2 | ✅ | 2.02s |
| 28 | wait_for | dialog is reopened after rotation | ✅ | 1.94s |
| 29 | screenshot | name='dialog-landscape' | ✅ | 2.12s |
| 30 | rotate | to='portrait' | ✅ | 1.55s |
| 31 | wait | seconds=2 | ✅ | 2.02s |
| 32 | wait_for | still open after rotating back | ✅ | 1.94s |
| 33 | wait_for | text='פעולות מהירות' | ✅ | 1.94s |
| 34 | tap | text='איפוס תצוגה' | ✅ | 2.95s |
| 35 | wait | seconds=3 | ✅ | 3.03s |
| 36 | screenshot | name='after-reset' | ✅ | 2.11s |
| 37 | assert_text | text='100%' | ✅ | 1.94s |
| 38 | assert_foreground |  | ✅ | 0.03s |

## Screenshots

**001-scale-left-end.png**

<img src="screenshots/001-scale-left-end.png" width="270">

**002-scale-right-end.png**

<img src="screenshots/002-scale-right-end.png" width="270">

**003-login-at-changed-scale.png**

<img src="screenshots/003-login-at-changed-scale.png" width="270">

**004-landscape-changed-scale.png**

<img src="screenshots/004-landscape-changed-scale.png" width="270">

**005-dialog-landscape.png**

<img src="screenshots/005-dialog-landscape.png" width="270">

**006-after-reset.png**

<img src="screenshots/006-after-reset.png" width="270">

**007-final.png**

<img src="screenshots/007-final.png" width="270">
