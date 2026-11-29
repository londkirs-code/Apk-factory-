# UI test — barcodia (scenario)

**Result:** ❌ FAILED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 244.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 3.68s |
| 2 | wait | seconds=3 | ✅ | 3.03s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 10.13s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.06s |
| 5 | wait_for | text='סורקים כל ברקוד' | ✅ | 2.01s |
| 6 | screenshot | name='01-onboarding' | ✅ | 2.26s |
| 7 | tap | text='הבא' | ✅ | 3.04s |
| 8 | tap | text='הבא' | ✅ | 3.07s |
| 9 | tap | text='הבא' | ✅ | 3.04s |
| 10 | wait_for | text='אופליין ופרטי לגמרי' | ✅ | 2.02s |
| 11 | screenshot | name='02-onboarding-last' | ✅ | 2.24s |
| 12 | tap | text='מתחילים' | ✅ | 3.03s |
| 13 | wait | seconds=3 | ✅ | 3.03s |
| 14 | tap | text='אישור גישה למצלמה' | ⚠️ — element not found within 10s: text='אישור גישה למצלמה' | 12.67s |
| 15 | tap | text='Allow' | ✅ | 3.01s |
| 16 | tap | text='אישור' | ⚠️ — element not found within 10s: text='אישור' | 12.65s |
| 17 | tap | text='While using' | ✅ | 3.06s |
| 18 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 10.15s |
| 19 | wait | seconds=2 | ✅ | 2.03s |
| 20 | screenshot | name='03-scan' | ✅ | 2.26s |
| 21 | tap | text='יצירה' | ✅ | 3.04s |
| 22 | wait_for | text='מה תרצו לקודד' | ✅ | 2.03s |
| 23 | screenshot | name='04-create' | ✅ | 2.26s |
| 24 | tap | text='טקסט' | ✅ | 3.04s |
| 25 | type | class='android.widget.EditText' | ✅ | 7.82s |
| 26 | wait | seconds=1 | ✅ | 1.03s |
| 27 | screenshot | name='05-create-typed' | ✅ | 2.34s |
| 28 | scroll_to | text='עיצוב והתאמה' | ✅ | 5.34s |
| 29 | tap | text='עיצוב והתאמה' | ✅ | 3.05s |
| 30 | wait | seconds=1 | ✅ | 1.03s |
| 31 | screenshot | name='06-design' | ✅ | 2.3s |
| 32 | swipe | direction='down' | ✅ | 1.24s |
| 33 | swipe | direction='down' | ✅ | 1.29s |
| 34 | tap | text='הברקוד הנפוץ' | ✅ | 3.13s |
| 35 | wait | seconds=1 | ✅ | 1.03s |
| 36 | screenshot | name='07-type-picker' | ✅ | 2.36s |
| 37 | tap | text='אצטק' | ✅ | 3.06s |
| 38 | wait | seconds=1 | ✅ | 1.03s |
| 39 | screenshot | name='08-aztec' | ✅ | 2.28s |
| 40 | swipe | direction='down' | ✅ | 1.22s |
| 41 | swipe | direction='down' | ✅ | 1.24s |
| 42 | tap | text='רשת Wi' | ✅ | 3.04s |
| 43 | wait | seconds=1 | ✅ | 1.03s |
| 44 | screenshot | name='09-wifi-template' | ✅ | 2.31s |
| 45 | tap | text='עוד 6 סוגים' | ✅ | 3.01s |
| 46 | wait | seconds=1 | ✅ | 1.03s |
| 47 | screenshot | name='09b-more-types' | ✅ | 2.33s |
| 48 | tap | text='טקסט' | ⚠️ — element not found within 10s: text='טקסט' | 10.09s |
| 49 | tap | text='שיתוף' | ✅ | 3.16s |
| 50 | wait | seconds=2 | ✅ | 2.05s |
| 51 | screenshot | name='10-share-sheet' | ✅ | 2.53s |
| 52 | back |  | ✅ | 0.88s |
| 53 | tap | text='היסטוריה' | ✅ | 3.11s |
| 54 | wait | seconds=1 | ✅ | 1.04s |
| 55 | screenshot | name='11-history' | ✅ | 2.27s |
| 56 | tap | text='Hello Barcodia' | ⚠️ — element not found within 10s: text='Hello Barcodia' | 10.03s |
| 57 | wait | seconds=2 | ✅ | 2.03s |
| 58 | screenshot | name='12-result' | ✅ | 2.26s |
| 59 | back |  | ✅ | 0.85s |
| 60 | tap | text='מדריך' | ✅ | 3.05s |
| 61 | wait | seconds=1 | ✅ | 1.03s |
| 62 | screenshot | name='13-guide' | ✅ | 2.37s |
| 63 | scroll_to | text='קוד QR' | ✅ | 8.42s |
| 64 | screenshot | name='14-guide-types' | ✅ | 2.28s |
| 65 | tap | text='קוד QR' | ✅ | 3.06s |
| 66 | wait | seconds=2 | ✅ | 2.03s |
| 67 | screenshot | name='15-type-info' | ✅ | 2.31s |
| 68 | back |  | ✅ | 0.85s |
| 69 | tap | text='סריקה' | ✅ | 3.02s |
| 70 | tap | desc='הגדרות' | ✅ | 3.08s |
| 71 | wait | seconds=1 | ✅ | 1.04s |
| 72 | screenshot | name='16-settings' | ✅ | 2.31s |
| 73 | back |  | ✅ | 0.85s |
| 74 | screenshot | name='17-settings-quick-access' | ✅ | 2.25s |
| 75 | assert_foreground |  | ❌ — foreground app is com.google.android.apps.nexuslauncher, expected com.londkirs.barcodia | 0.04s |

## Screenshots

**001-01-onboarding.png**

<img src="screenshots/001-01-onboarding.png" width="270">

**002-02-onboarding-last.png**

<img src="screenshots/002-02-onboarding-last.png" width="270">

**003-03-scan.png**

<img src="screenshots/003-03-scan.png" width="270">

**004-04-create.png**

<img src="screenshots/004-04-create.png" width="270">

**005-05-create-typed.png**

<img src="screenshots/005-05-create-typed.png" width="270">

**006-06-design.png**

<img src="screenshots/006-06-design.png" width="270">

**007-07-type-picker.png**

<img src="screenshots/007-07-type-picker.png" width="270">

**008-08-aztec.png**

<img src="screenshots/008-08-aztec.png" width="270">

**009-09-wifi-template.png**

<img src="screenshots/009-09-wifi-template.png" width="270">

**010-09b-more-types.png**

<img src="screenshots/010-09b-more-types.png" width="270">

**011-10-share-sheet.png**

<img src="screenshots/011-10-share-sheet.png" width="270">

**012-11-history.png**

<img src="screenshots/012-11-history.png" width="270">

**013-12-result.png**

<img src="screenshots/013-12-result.png" width="270">

**014-13-guide.png**

<img src="screenshots/014-13-guide.png" width="270">

**015-14-guide-types.png**

<img src="screenshots/015-14-guide-types.png" width="270">

**016-15-type-info.png**

<img src="screenshots/016-15-type-info.png" width="270">

**017-16-settings.png**

<img src="screenshots/017-16-settings.png" width="270">

**018-17-settings-quick-access.png**

<img src="screenshots/018-17-settings-quick-access.png" width="270">

**019-step75-assert_foreground-FAILED.png**

<img src="screenshots/019-step75-assert_foreground-FAILED.png" width="270">

**020-final.png**

<img src="screenshots/020-final.png" width="270">
