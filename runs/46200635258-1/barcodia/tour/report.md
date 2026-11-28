# UI test — barcodia (scenario)

**Result:** ❌ FAILED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 485.5s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 3.32s |
| 2 | wait_for | text='סורקים כל ברקוד' | ❌ — element not found within 20s: text='סורקים כל ברקוד' | 21.06s |
| 3 | screenshot | name='01-onboarding' | ✅ | 2.51s |
| 4 | tap | text='הבא' | ❌ — element not found within 10s: text='הבא' | 10.32s |
| 5 | tap | text='הבא' | ❌ — element not found within 10s: text='הבא' | 10.02s |
| 6 | tap | text='הבא' | ❌ — element not found within 10s: text='הבא' | 12.66s |
| 7 | wait_for | text='אופליין ופרטי לגמרי' | ❌ — element not found within 5s: text='אופליין ופרטי לגמרי' | 7.34s |
| 8 | screenshot | name='02-onboarding-last' | ✅ | 2.27s |
| 9 | tap | text='מתחילים' | ❌ — element not found within 10s: text='מתחילים' | 12.65s |
| 10 | wait | seconds=3 | ✅ | 3.03s |
| 11 | tap | text='אישור גישה למצלמה' | ⚠️ — element not found within 10s: text='אישור גישה למצלמה' | 12.65s |
| 12 | tap | text='Allow' | ⚠️ — element not found within 10s: text='Allow' | 10.0s |
| 13 | tap | text='אישור' | ⚠️ — element not found within 10s: text='אישור' | 12.63s |
| 14 | tap | text='While using' | ⚠️ — element not found within 10s: text='While using' | 10.03s |
| 15 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 10.11s |
| 16 | wait | seconds=2 | ✅ | 2.03s |
| 17 | screenshot | name='03-scan' | ✅ | 2.33s |
| 18 | tap | text='יצירה' | ❌ — element not found within 10s: text='יצירה' | 10.01s |
| 19 | wait_for | text='מה תרצו לקודד' | ❌ — element not found within 8s: text='מה תרצו לקודד' | 9.97s |
| 20 | screenshot | name='04-create' | ✅ | 2.31s |
| 21 | tap | text='טקסט' | ❌ — element not found within 10s: text='טקסט' | 12.67s |
| 22 | type | class='android.widget.EditText' | ❌ — element not found within 10s: class='android.widget.EditText' | 10.0s |
| 23 | wait | seconds=1 | ✅ | 1.04s |
| 24 | screenshot | name='05-create-typed' | ✅ | 2.27s |
| 25 | scroll_to | text='עיצוב והתאמה' | ⚠️ — not found after scrolling: text='עיצוב והתאמה' | 27.14s |
| 26 | tap | text='עיצוב והתאמה' | ⚠️ — element not found within 10s: text='עיצוב והתאמה' | 12.63s |
| 27 | wait | seconds=1 | ✅ | 1.03s |
| 28 | screenshot | name='06-design' | ✅ | 2.28s |
| 29 | swipe | direction='down' | ✅ | 1.21s |
| 30 | swipe | direction='down' | ✅ | 1.2s |
| 31 | tap | text='הברקוד הנפוץ' | ⚠️ — element not found within 10s: text='הברקוד הנפוץ' | 12.68s |
| 32 | wait | seconds=1 | ✅ | 1.03s |
| 33 | screenshot | name='07-type-picker' | ✅ | 2.29s |
| 34 | tap | text='אצטק' | ⚠️ — element not found within 10s: text='אצטק' | 12.68s |
| 35 | wait | seconds=1 | ✅ | 1.03s |
| 36 | screenshot | name='08-aztec' | ✅ | 2.3s |
| 37 | swipe | direction='down' | ✅ | 1.2s |
| 38 | swipe | direction='down' | ✅ | 1.21s |
| 39 | tap | text='רשת Wi' | ⚠️ — element not found within 10s: text='רשת Wi' | 10.01s |
| 40 | wait | seconds=1 | ✅ | 1.04s |
| 41 | screenshot | name='09-wifi-template' | ✅ | 2.28s |
| 42 | tap | text='עוד 6 סוגים' | ⚠️ — element not found within 10s: text='עוד 6 סוגים' | 12.65s |
| 43 | wait | seconds=1 | ✅ | 1.04s |
| 44 | screenshot | name='09b-more-types' | ✅ | 2.31s |
| 45 | tap | text='טקסט' | ⚠️ — element not found within 10s: text='טקסט' | 10.47s |
| 46 | tap | text='שיתוף' | ⚠️ — element not found within 10s: text='שיתוף' | 10.03s |
| 47 | wait | seconds=2 | ✅ | 2.04s |
| 48 | screenshot | name='10-share-sheet' | ✅ | 2.35s |
| 49 | back |  | ✅ | 0.88s |
| 50 | tap | text='היסטוריה' | ❌ — element not found within 10s: text='היסטוריה' | 10.0s |
| 51 | wait | seconds=1 | ✅ | 1.03s |
| 52 | screenshot | name='11-history' | ✅ | 2.3s |
| 53 | tap | text='Hello Barcodia' | ⚠️ — element not found within 10s: text='Hello Barcodia' | 10.03s |
| 54 | wait | seconds=2 | ✅ | 2.04s |
| 55 | screenshot | name='12-result' | ✅ | 2.48s |
| 56 | back |  | ✅ | 0.85s |
| 57 | tap | text='מדריך' | ❌ — element not found within 10s: text='מדריך' | 10.03s |
| 58 | wait | seconds=1 | ✅ | 1.04s |
| 59 | screenshot | name='13-guide' | ✅ | 2.27s |
| 60 | scroll_to | text='קוד QR' | ⚠️ — not found after scrolling: text='קוד QR' | 27.28s |
| 61 | screenshot | name='14-guide-types' | ✅ | 2.27s |
| 62 | tap | text='קוד QR' | ⚠️ — element not found within 10s: text='קוד QR' | 12.68s |
| 63 | wait | seconds=2 | ✅ | 2.04s |
| 64 | screenshot | name='15-type-info' | ✅ | 2.28s |
| 65 | back |  | ✅ | 0.85s |
| 66 | tap | text='סריקה' | ❌ — element not found within 10s: text='סריקה' | 12.67s |
| 67 | tap | desc='הגדרות' | ⚠️ — element not found within 10s: desc='הגדרות' | 12.61s |
| 68 | wait | seconds=1 | ✅ | 1.04s |
| 69 | screenshot | name='16-settings' | ✅ | 2.32s |
| 70 | back |  | ✅ | 0.86s |
| 71 | screenshot | name='17-settings-quick-access' | ✅ | 2.26s |
| 72 | assert_foreground |  | ❌ — foreground app is com.google.android.apps.nexuslauncher, expected com.londkirs.barcodia | 0.04s |

## Screenshots

**001-step2-wait_for-FAILED.png**

<img src="screenshots/001-step2-wait_for-FAILED.png" width="270">

**002-01-onboarding.png**

<img src="screenshots/002-01-onboarding.png" width="270">

**003-step4-tap-FAILED.png**

<img src="screenshots/003-step4-tap-FAILED.png" width="270">

**004-step5-tap-FAILED.png**

<img src="screenshots/004-step5-tap-FAILED.png" width="270">

**005-step6-tap-FAILED.png**

<img src="screenshots/005-step6-tap-FAILED.png" width="270">

**006-step7-wait_for-FAILED.png**

<img src="screenshots/006-step7-wait_for-FAILED.png" width="270">

**007-02-onboarding-last.png**

<img src="screenshots/007-02-onboarding-last.png" width="270">

**008-step9-tap-FAILED.png**

<img src="screenshots/008-step9-tap-FAILED.png" width="270">

**009-03-scan.png**

<img src="screenshots/009-03-scan.png" width="270">

**010-step18-tap-FAILED.png**

<img src="screenshots/010-step18-tap-FAILED.png" width="270">

**011-step19-wait_for-FAILED.png**

<img src="screenshots/011-step19-wait_for-FAILED.png" width="270">

**012-04-create.png**

<img src="screenshots/012-04-create.png" width="270">

**013-step21-tap-FAILED.png**

<img src="screenshots/013-step21-tap-FAILED.png" width="270">

**014-step22-type-FAILED.png**

<img src="screenshots/014-step22-type-FAILED.png" width="270">

**015-05-create-typed.png**

<img src="screenshots/015-05-create-typed.png" width="270">

**016-06-design.png**

<img src="screenshots/016-06-design.png" width="270">

**017-07-type-picker.png**

<img src="screenshots/017-07-type-picker.png" width="270">

**018-08-aztec.png**

<img src="screenshots/018-08-aztec.png" width="270">

**019-09-wifi-template.png**

<img src="screenshots/019-09-wifi-template.png" width="270">

**020-09b-more-types.png**

<img src="screenshots/020-09b-more-types.png" width="270">

**021-10-share-sheet.png**

<img src="screenshots/021-10-share-sheet.png" width="270">

**022-step50-tap-FAILED.png**

<img src="screenshots/022-step50-tap-FAILED.png" width="270">

**023-11-history.png**

<img src="screenshots/023-11-history.png" width="270">

**024-12-result.png**

<img src="screenshots/024-12-result.png" width="270">

**025-step57-tap-FAILED.png**

<img src="screenshots/025-step57-tap-FAILED.png" width="270">

**026-13-guide.png**

<img src="screenshots/026-13-guide.png" width="270">

**027-14-guide-types.png**

<img src="screenshots/027-14-guide-types.png" width="270">

**028-15-type-info.png**

<img src="screenshots/028-15-type-info.png" width="270">

**029-step66-tap-FAILED.png**

<img src="screenshots/029-step66-tap-FAILED.png" width="270">

**030-16-settings.png**

<img src="screenshots/030-16-settings.png" width="270">

**031-17-settings-quick-access.png**

<img src="screenshots/031-17-settings-quick-access.png" width="270">

**032-step72-assert_foreground-FAILED.png**

<img src="screenshots/032-step72-assert_foreground-FAILED.png" width="270">

**033-final.png**

<img src="screenshots/033-final.png" width="270">
