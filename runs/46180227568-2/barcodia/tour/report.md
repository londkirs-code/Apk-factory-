# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 240.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.08s |
| 2 | wait_for | text='סורקים כל ברקוד' | ✅ | 4.33s |
| 3 | screenshot | name='01-onboarding' | ✅ | 3.69s |
| 4 | tap | text='הבא' | ✅ | 3.5s |
| 5 | tap | text='הבא' | ✅ | 3.74s |
| 6 | tap | text='הבא' | ✅ | 3.62s |
| 7 | wait_for | text='אופליין ופרטי לגמרי' | ✅ | 2.63s |
| 8 | screenshot | name='02-onboarding-last' | ✅ | 2.96s |
| 9 | tap | text='מתחילים' | ✅ | 3.71s |
| 10 | wait | seconds=3 | ✅ | 3.06s |
| 11 | tap | text='אישור גישה למצלמה' | ⚠️ — element not found within 10s: text='אישור גישה למצלמה' | 11.71s |
| 12 | tap | text='Allow' | ✅ | 3.28s |
| 13 | tap | text='אישור' | ⚠️ — element not found within 10s: text='אישור' | 10.59s |
| 14 | tap | text='While using' | ✅ | 3.32s |
| 15 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 10.95s |
| 16 | wait | seconds=2 | ✅ | 2.06s |
| 17 | screenshot | name='03-scan' | ✅ | 2.4s |
| 18 | tap | text='יצירה' | ✅ | 3.08s |
| 19 | wait_for | text='מה תרצו לקודד' | ✅ | 2.12s |
| 20 | screenshot | name='04-create' | ✅ | 2.53s |
| 21 | tap | text='טקסט' | ✅ | 3.3s |
| 22 | type | class='android.widget.EditText' | ✅ | 6.54s |
| 23 | wait | seconds=1 | ✅ | 1.17s |
| 24 | screenshot | name='05-create-typed' | ✅ | 3.0s |
| 25 | scroll_to | text='עיצוב והתאמה' | ✅ | 5.24s |
| 26 | tap | text='עיצוב והתאמה' | ✅ | 3.05s |
| 27 | wait | seconds=1 | ✅ | 1.08s |
| 28 | screenshot | name='06-design' | ✅ | 2.36s |
| 29 | swipe | direction='down' | ✅ | 1.24s |
| 30 | swipe | direction='down' | ✅ | 1.26s |
| 31 | tap | text='הברקוד הנפוץ' | ✅ | 3.11s |
| 32 | wait | seconds=1 | ✅ | 1.07s |
| 33 | screenshot | name='07-type-picker' | ✅ | 2.39s |
| 34 | tap | text='אצטק' | ✅ | 3.09s |
| 35 | wait | seconds=1 | ✅ | 1.06s |
| 36 | screenshot | name='08-aztec' | ✅ | 2.36s |
| 37 | swipe | direction='down' | ✅ | 1.27s |
| 38 | swipe | direction='down' | ✅ | 1.28s |
| 39 | tap | text='רשת Wi' | ✅ | 3.11s |
| 40 | wait | seconds=1 | ✅ | 1.09s |
| 41 | screenshot | name='09-wifi-template' | ✅ | 2.43s |
| 42 | tap | text='עוד 6 סוגים' | ✅ | 3.13s |
| 43 | wait | seconds=1 | ✅ | 1.06s |
| 44 | screenshot | name='09b-more-types' | ✅ | 2.42s |
| 45 | tap | text='טקסט' | ⚠️ — element not found within 10s: text='טקסט' | 10.1s |
| 46 | tap | text='שיתוף' | ✅ | 3.11s |
| 47 | wait | seconds=2 | ✅ | 2.08s |
| 48 | screenshot | name='10-share-sheet' | ✅ | 2.37s |
| 49 | back |  | ✅ | 0.89s |
| 50 | tap | text='היסטוריה' | ✅ | 3.11s |
| 51 | wait | seconds=1 | ✅ | 1.06s |
| 52 | screenshot | name='11-history' | ✅ | 2.3s |
| 53 | tap | text='Hello Barcodia' | ⚠️ — element not found within 10s: text='Hello Barcodia' | 12.68s |
| 54 | wait | seconds=2 | ✅ | 2.06s |
| 55 | screenshot | name='12-result' | ✅ | 2.33s |
| 56 | back |  | ✅ | 0.88s |
| 57 | tap | text='מדריך' | ✅ | 3.05s |
| 58 | wait | seconds=1 | ✅ | 1.06s |
| 59 | screenshot | name='13-guide' | ✅ | 2.43s |
| 60 | scroll_to | text='קוד QR' | ✅ | 8.46s |
| 61 | screenshot | name='14-guide-types' | ✅ | 2.37s |
| 62 | tap | text='קוד QR' | ✅ | 3.1s |
| 63 | wait | seconds=2 | ✅ | 2.06s |
| 64 | screenshot | name='15-type-info' | ✅ | 2.34s |
| 65 | back |  | ✅ | 0.88s |
| 66 | tap | text='סריקה' | ✅ | 3.05s |
| 67 | tap | desc='הגדרות' | ⚠️ — element not found within 10s: desc='הגדרות' | 12.64s |
| 68 | wait | seconds=1 | ✅ | 1.06s |
| 69 | screenshot | name='16-settings' | ✅ | 2.31s |
| 70 | back |  | ✅ | 0.88s |
| 71 | screenshot | name='17-settings-quick-access' | ✅ | 2.34s |
| 72 | assert_foreground |  | ✅ | 0.09s |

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
