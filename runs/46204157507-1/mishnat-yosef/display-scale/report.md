# UI test — mishnat-yosef (scenario)

**Result:** ✅ PASSED  
**Package:** `org.mishnatyosef.mobile`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 102.6s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.31s |
| 2 | shell | cmd='pm grant org.mishnatyosef.mobile android.permission.POST_NOTIFICATIONS', ignore_error | ✅ | 0.12s |
| 3 | shell | cmd='appops set org.mishnatyosef.mobile SCHEDULE_EXACT_ALARM allow', ignore_errors=True | ✅ | 0.14s |
| 4 | launch |  | ✅ | 7.38s |
| 5 | wait_for | text='ברוכים הבאים' | ✅ | 2.44s |
| 6 | tap | desc='פתיחת הגדרות ופעולות' | ✅ | 3.56s |
| 7 | wait_for | text='פעולות מהירות' | ✅ | 2.9s |
| 8 | swipe | desc='גודל התצוגה' | ✅ | 4.03s |
| 9 | wait | seconds=3 | ✅ | 3.19s |
| 10 | screenshot | name='scale-left-end' | ✅ | 3.61s |
| 11 | assert_foreground |  | ✅ | 0.27s |
| 12 | wait_for | dialog reopens after the scale change | ✅ | 2.62s |
| 13 | swipe | desc='גודל התצוגה' | ✅ | 4.44s |
| 14 | wait | seconds=3 | ✅ | 3.13s |
| 15 | screenshot | name='scale-right-end' | ✅ | 4.07s |
| 16 | assert_foreground |  | ✅ | 0.36s |
| 17 | back |  | ✅ | 0.94s |
| 18 | screenshot | name='login-at-changed-scale' | ✅ | 2.83s |
| 19 | rotate | to='landscape' | ✅ | 2.07s |
| 20 | wait | seconds=2 | ✅ | 2.07s |
| 21 | screenshot | name='landscape-changed-scale' | ✅ | 3.13s |
| 22 | rotate | to='portrait' | ✅ | 2.02s |
| 23 | wait | seconds=2 | ✅ | 2.19s |
| 24 | tap | desc='פתיחת הגדרות ופעולות' | ✅ | 4.25s |
| 25 | wait_for | text='פעולות מהירות' | ✅ | 2.81s |
| 26 | rotate | to='landscape' | ✅ | 2.11s |
| 27 | wait | seconds=2 | ✅ | 2.31s |
| 28 | wait_for | dialog is reopened after rotation | ✅ | 3.1s |
| 29 | screenshot | name='dialog-landscape' | ✅ | 3.2s |
| 30 | rotate | to='portrait' | ✅ | 2.07s |
| 31 | wait | seconds=2 | ✅ | 2.11s |
| 32 | wait_for | still open after rotating back | ✅ | 2.49s |
| 33 | wait_for | text='פעולות מהירות' | ✅ | 2.48s |
| 34 | tap | text='איפוס תצוגה' | ✅ | 3.37s |
| 35 | wait | seconds=3 | ✅ | 3.13s |
| 36 | screenshot | name='after-reset' | ✅ | 3.12s |
| 37 | assert_text | text='100%' | ✅ | 2.48s |
| 38 | assert_foreground |  | ✅ | 0.72s |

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
