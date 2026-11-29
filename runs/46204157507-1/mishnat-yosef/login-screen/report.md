# UI test — mishnat-yosef (scenario)

**Result:** ✅ PASSED  
**Package:** `org.mishnatyosef.mobile`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 63.5s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | clear_data |  | ✅ | 0.26s |
| 2 | shell | cmd='pm grant org.mishnatyosef.mobile android.permission.POST_NOTIFICATIONS', ignore_error | ✅ | 0.19s |
| 3 | shell | cmd='appops set org.mishnatyosef.mobile SCHEDULE_EXACT_ALARM allow', ignore_errors=True | ✅ | 0.15s |
| 4 | launch |  | ✅ | 6.34s |
| 5 | wait_for | text='ברוכים הבאים' | ✅ | 2.28s |
| 6 | back | close an update/notice dialog if one opened over the login screen | ✅ | 0.98s |
| 7 | assert_foreground |  | ⚠️ — foreground app is com.google.android.apps.nexuslauncher, expected org.mishnatyosef.mobile | 0.12s |
| 8 | launch | restart=False | ✅ | 5.42s |
| 9 | screenshot | name='login' | ✅ | 2.52s |
| 10 | assert_text | text='התחברות לחשבון' | ✅ | 2.36s |
| 11 | assert_text | text='התחברו עם החשבון שלכם' | ✅ | 2.26s |
| 12 | assert_visible | email + password fields | ✅ | 2.08s |
| 13 | tap | submit the empty form | ✅ | 3.13s |
| 14 | assert_text | text='יש למלא אימייל וסיסמה' | ✅ | 2.36s |
| 15 | screenshot | name='empty-form-validation' | ✅ | 2.82s |
| 16 | type | class='EditText' | ✅ | 5.8s |
| 17 | assert_text | text='ui-test@example.com' | ✅ | 2.08s |
| 18 | screenshot | name='email-typed' | ✅ | 2.82s |
| 19 | rotate | to='landscape' | ✅ | 1.59s |
| 20 | assert_text | text='ברוכים הבאים' | ✅ | 2.06s |
| 21 | assert_text | typed email survives rotation | ✅ | 2.02s |
| 22 | assert_text | validation message survives rotation | ✅ | 2.26s |
| 23 | screenshot | name='landscape' | ✅ | 2.43s |
| 24 | rotate | to='portrait' | ✅ | 1.6s |
| 25 | assert_foreground |  | ✅ | 0.07s |
| 26 | assert_text | still there after rotating back | ✅ | 2.04s |
| 27 | screenshot | name='back-to-portrait' | ✅ | 2.28s |

## Screenshots

**001-login.png**

<img src="screenshots/001-login.png" width="270">

**002-empty-form-validation.png**

<img src="screenshots/002-empty-form-validation.png" width="270">

**003-email-typed.png**

<img src="screenshots/003-email-typed.png" width="270">

**004-landscape.png**

<img src="screenshots/004-landscape.png" width="270">

**005-back-to-portrait.png**

<img src="screenshots/005-back-to-portrait.png" width="270">
