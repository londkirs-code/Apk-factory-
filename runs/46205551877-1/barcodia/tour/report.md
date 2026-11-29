# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 252.4s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 4.4s |
| 2 | wait | seconds=3 | ✅ | 3.03s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 10.33s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.13s |
| 5 | wait_for | text='סורקים כל ברקוד' | ✅ | 2.05s |
| 6 | screenshot | name='01-onboarding' | ✅ | 2.31s |
| 7 | tap | text='הבא' | ✅ | 3.09s |
| 8 | tap | text='הבא' | ✅ | 3.06s |
| 9 | tap | text='הבא' | ✅ | 3.07s |
| 10 | wait_for | text='אופליין ופרטי לגמרי' | ✅ | 2.05s |
| 11 | screenshot | name='02-onboarding-last' | ✅ | 2.25s |
| 12 | tap | text='מתחילים' | ✅ | 3.06s |
| 13 | wait | seconds=3 | ✅ | 3.03s |
| 14 | tap | text='אישור גישה למצלמה' | ⚠️ — element not found within 10s: text='אישור גישה למצלמה' | 10.35s |
| 15 | tap | text='Allow' | ✅ | 3.09s |
| 16 | tap | text='אישור' | ⚠️ — element not found within 10s: text='אישור' | 10.64s |
| 17 | tap | text='While using' | ✅ | 3.1s |
| 18 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 10.52s |
| 19 | wait | seconds=2 | ✅ | 2.03s |
| 20 | screenshot | name='03-scan' | ✅ | 2.35s |
| 21 | tap | text='יצירה' | ✅ | 3.08s |
| 22 | wait_for | text='מה תרצו לקודד' | ✅ | 2.09s |
| 23 | screenshot | name='04-create' | ✅ | 2.3s |
| 24 | tap | text='טקסט' | ✅ | 3.09s |
| 25 | type | class='android.widget.EditText' | ✅ | 7.66s |
| 26 | wait | seconds=1 | ✅ | 1.03s |
| 27 | screenshot | name='05-create-typed' | ✅ | 2.35s |
| 28 | scroll_to | text='עיצוב והתאמה' | ✅ | 5.39s |
| 29 | tap | text='עיצוב והתאמה' | ✅ | 3.08s |
| 30 | wait | seconds=1 | ✅ | 1.04s |
| 31 | screenshot | name='06-design' | ✅ | 2.35s |
| 32 | swipe | direction='down' | ✅ | 1.3s |
| 33 | swipe | direction='down' | ✅ | 1.3s |
| 34 | tap | text='הברקוד הנפוץ' | ✅ | 3.13s |
| 35 | wait | seconds=1 | ✅ | 1.03s |
| 36 | screenshot | name='07-type-picker' | ✅ | 2.42s |
| 37 | tap | text='אצטק' | ✅ | 3.11s |
| 38 | wait | seconds=1 | ✅ | 1.04s |
| 39 | screenshot | name='08-aztec' | ✅ | 2.35s |
| 40 | swipe | direction='down' | ✅ | 1.25s |
| 41 | swipe | direction='down' | ✅ | 1.33s |
| 42 | tap | text='רשת Wi' | ✅ | 3.15s |
| 43 | wait | seconds=1 | ✅ | 1.03s |
| 44 | screenshot | name='09-wifi-template' | ✅ | 2.34s |
| 45 | tap | text='עוד 6 סוגים' | ✅ | 3.09s |
| 46 | wait | seconds=1 | ✅ | 1.04s |
| 47 | screenshot | name='09b-more-types' | ✅ | 2.36s |
| 48 | tap | text='טקסט' | ⚠️ — element not found within 10s: text='טקסט' | 10.34s |
| 49 | tap | text='שיתוף' | ✅ | 3.14s |
| 50 | wait | seconds=2 | ✅ | 2.03s |
| 51 | screenshot | name='10-share-sheet' | ✅ | 2.38s |
| 52 | back |  | ✅ | 0.96s |
| 53 | tap | text='היסטוריה' | ✅ | 3.1s |
| 54 | wait | seconds=1 | ✅ | 1.04s |
| 55 | screenshot | name='11-history' | ✅ | 2.29s |
| 56 | tap | text='Hello Barcodia' | ⚠️ — element not found within 10s: text='Hello Barcodia' | 10.17s |
| 57 | wait | seconds=2 | ✅ | 2.04s |
| 58 | screenshot | name='12-result' | ✅ | 2.29s |
| 59 | back |  | ✅ | 0.86s |
| 60 | tap | text='מדריך' | ✅ | 3.08s |
| 61 | wait | seconds=1 | ✅ | 1.03s |
| 62 | screenshot | name='13-guide' | ✅ | 2.43s |
| 63 | scroll_to | text='קוד QR' | ✅ | 11.86s |
| 64 | screenshot | name='14-guide-types' | ✅ | 2.33s |
| 65 | tap | text='קוד QR' | ✅ | 3.1s |
| 66 | wait | seconds=2 | ✅ | 2.04s |
| 67 | screenshot | name='15-type-info' | ✅ | 2.28s |
| 68 | back |  | ✅ | 0.86s |
| 69 | tap | text='סריקה' | ✅ | 3.09s |
| 70 | tap | desc='הגדרות' | ⚠️ — element not found within 10s: desc='הגדרות' | 10.1s |
| 71 | wait | seconds=1 | ✅ | 1.04s |
| 72 | screenshot | name='16-settings' | ✅ | 2.27s |
| 73 | back |  | ✅ | 0.86s |
| 74 | screenshot | name='17-settings-quick-access' | ✅ | 2.32s |
| 75 | assert_foreground |  | ✅ | 0.08s |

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

**019-final.png**

<img src="screenshots/019-final.png" width="270">
