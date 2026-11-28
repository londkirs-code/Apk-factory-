# UI test — barcodia (scenario)

**Result:** ❌ FAILED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 492.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 6.0s |
| 2 | wait_for | text='סורקים כל ברקוד' | ❌ — element not found within 20s: text='סורקים כל ברקוד' | 20.31s |
| 3 | screenshot | name='01-onboarding' | ✅ | 3.12s |
| 4 | tap | text='הבא' | ❌ — element not found within 10s: text='הבא' | 12.12s |
| 5 | tap | text='הבא' | ❌ — element not found within 10s: text='הבא' | 11.73s |
| 6 | tap | text='הבא' | ❌ — element not found within 10s: text='הבא' | 12.11s |
| 7 | wait_for | text='אופליין ופרטי לגמרי' | ❌ — element not found within 5s: text='אופליין ופרטי לגמרי' | 5.04s |
| 8 | screenshot | name='02-onboarding-last' | ✅ | 2.74s |
| 9 | tap | text='מתחילים' | ❌ — element not found within 10s: text='מתחילים' | 11.1s |
| 10 | wait | seconds=3 | ✅ | 3.42s |
| 11 | tap | text='אישור גישה למצלמה' | ⚠️ — element not found within 10s: text='אישור גישה למצלמה' | 11.02s |
| 12 | tap | text='Allow' | ⚠️ — element not found within 10s: text='Allow' | 10.39s |
| 13 | tap | text='אישור' | ⚠️ — element not found within 10s: text='אישור' | 10.03s |
| 14 | tap | text='While using' | ⚠️ — element not found within 10s: text='While using' | 12.68s |
| 15 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 10.09s |
| 16 | wait | seconds=2 | ✅ | 2.06s |
| 17 | screenshot | name='03-scan' | ✅ | 2.35s |
| 18 | tap | text='יצירה' | ❌ — element not found within 10s: text='יצירה' | 10.01s |
| 19 | wait_for | text='מה תרצו לקודד' | ❌ — element not found within 8s: text='מה תרצו לקודד' | 10.25s |
| 20 | screenshot | name='04-create' | ✅ | 2.32s |
| 21 | tap | text='טקסט' | ❌ — element not found within 10s: text='טקסט' | 10.0s |
| 22 | type | class='android.widget.EditText' | ❌ — element not found within 10s: class='android.widget.EditText' | 10.09s |
| 23 | wait | seconds=1 | ✅ | 1.07s |
| 24 | screenshot | name='05-create-typed' | ✅ | 2.32s |
| 25 | scroll_to | text='עיצוב והתאמה' | ⚠️ — not found after scrolling: text='עיצוב והתאמה' | 27.32s |
| 26 | tap | text='עיצוב והתאמה' | ⚠️ — element not found within 10s: text='עיצוב והתאמה' | 10.03s |
| 27 | wait | seconds=1 | ✅ | 1.07s |
| 28 | screenshot | name='06-design' | ✅ | 2.3s |
| 29 | swipe | direction='down' | ✅ | 1.24s |
| 30 | swipe | direction='down' | ✅ | 1.24s |
| 31 | tap | text='הברקוד הנפוץ' | ⚠️ — element not found within 10s: text='הברקוד הנפוץ' | 10.03s |
| 32 | wait | seconds=1 | ✅ | 1.08s |
| 33 | screenshot | name='07-type-picker' | ✅ | 2.32s |
| 34 | tap | text='אצטק' | ⚠️ — element not found within 10s: text='אצטק' | 10.08s |
| 35 | wait | seconds=1 | ✅ | 1.1s |
| 36 | screenshot | name='08-aztec' | ✅ | 2.32s |
| 37 | swipe | direction='down' | ✅ | 1.24s |
| 38 | swipe | direction='down' | ✅ | 1.23s |
| 39 | tap | text='רשת Wi' | ⚠️ — element not found within 10s: text='רשת Wi' | 12.67s |
| 40 | wait | seconds=1 | ✅ | 1.07s |
| 41 | screenshot | name='09-wifi-template' | ✅ | 2.37s |
| 42 | tap | text='עוד 6 סוגים' | ⚠️ — element not found within 10s: text='עוד 6 סוגים' | 12.67s |
| 43 | wait | seconds=1 | ✅ | 1.07s |
| 44 | screenshot | name='09b-more-types' | ✅ | 2.3s |
| 45 | tap | text='טקסט' | ⚠️ — element not found within 10s: text='טקסט' | 12.67s |
| 46 | tap | text='שיתוף' | ⚠️ — element not found within 10s: text='שיתוף' | 12.66s |
| 47 | wait | seconds=2 | ✅ | 2.07s |
| 48 | screenshot | name='10-share-sheet' | ✅ | 2.3s |
| 49 | back |  | ✅ | 0.89s |
| 50 | tap | text='היסטוריה' | ❌ — element not found within 10s: text='היסטוריה' | 12.64s |
| 51 | wait | seconds=1 | ✅ | 1.06s |
| 52 | screenshot | name='11-history' | ✅ | 2.32s |
| 53 | tap | text='Hello Barcodia' | ⚠️ — element not found within 10s: text='Hello Barcodia' | 12.66s |
| 54 | wait | seconds=2 | ✅ | 2.08s |
| 55 | screenshot | name='12-result' | ✅ | 2.29s |
| 56 | back |  | ✅ | 0.89s |
| 57 | tap | text='מדריך' | ❌ — element not found within 10s: text='מדריך' | 10.01s |
| 58 | wait | seconds=1 | ✅ | 1.13s |
| 59 | screenshot | name='13-guide' | ✅ | 2.48s |
| 60 | scroll_to | text='קוד QR' | ⚠️ — not found after scrolling: text='קוד QR' | 27.11s |
| 61 | screenshot | name='14-guide-types' | ✅ | 2.3s |
| 62 | tap | text='קוד QR' | ⚠️ — element not found within 10s: text='קוד QR' | 12.7s |
| 63 | wait | seconds=2 | ✅ | 2.07s |
| 64 | screenshot | name='15-type-info' | ✅ | 2.33s |
| 65 | back |  | ✅ | 0.88s |
| 66 | tap | text='סריקה' | ❌ — element not found within 10s: text='סריקה' | 10.01s |
| 67 | tap | desc='הגדרות' | ⚠️ — element not found within 10s: desc='הגדרות' | 12.67s |
| 68 | wait | seconds=1 | ✅ | 1.09s |
| 69 | screenshot | name='16-settings' | ✅ | 2.29s |
| 70 | back |  | ✅ | 0.88s |
| 71 | screenshot | name='17-settings-quick-access' | ✅ | 2.37s |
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
