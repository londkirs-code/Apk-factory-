# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 250.6s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.3s |
| 2 | wait_for | text='סורקים כל ברקוד' | ✅ | 3.53s |
| 3 | screenshot | name='01-onboarding' | ✅ | 3.07s |
| 4 | tap | text='הבא' | ✅ | 3.4s |
| 5 | tap | text='הבא' | ✅ | 3.7s |
| 6 | tap | text='הבא' | ✅ | 3.48s |
| 7 | wait_for | text='אופליין ופרטי לגמרי' | ✅ | 3.24s |
| 8 | screenshot | name='02-onboarding-last' | ✅ | 3.24s |
| 9 | tap | text='מתחילים' | ✅ | 3.98s |
| 10 | wait | seconds=3 | ✅ | 3.26s |
| 11 | tap | text='אישור גישה למצלמה' | ⚠️ — element not found within 10s: text='אישור גישה למצלמה' | 12.44s |
| 12 | tap | text='Allow' | ✅ | 3.44s |
| 13 | tap | text='אישור' | ⚠️ — element not found within 10s: text='אישור' | 10.53s |
| 14 | tap | text='While using' | ✅ | 3.44s |
| 15 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 11.12s |
| 16 | wait | seconds=2 | ✅ | 2.18s |
| 17 | screenshot | name='03-scan' | ✅ | 2.55s |
| 18 | tap | text='יצירה' | ✅ | 3.7s |
| 19 | wait_for | text='מה תרצו לקודד' | ✅ | 2.63s |
| 20 | screenshot | name='04-create' | ✅ | 2.47s |
| 21 | type | class='android.widget.EditText' | ✅ | 6.5s |
| 22 | wait | seconds=1 | ✅ | 1.05s |
| 23 | screenshot | name='05-create-typed' | ✅ | 2.33s |
| 24 | scroll_to | text='עיצוב והתאמה' | ✅ | 5.25s |
| 25 | tap | text='עיצוב והתאמה' | ✅ | 3.03s |
| 26 | wait | seconds=1 | ✅ | 1.06s |
| 27 | screenshot | name='06-design' | ✅ | 2.31s |
| 28 | swipe | direction='down' | ✅ | 1.63s |
| 29 | swipe | direction='down' | ✅ | 1.31s |
| 30 | tap | text='הברקוד הנפוץ' | ✅ | 3.4s |
| 31 | wait | seconds=1 | ✅ | 1.06s |
| 32 | screenshot | name='07-type-picker' | ✅ | 2.44s |
| 33 | tap | text='אצטק' | ✅ | 3.05s |
| 34 | wait | seconds=1 | ✅ | 1.14s |
| 35 | screenshot | name='08-aztec' | ✅ | 2.3s |
| 36 | swipe | direction='down' | ✅ | 1.29s |
| 37 | swipe | direction='down' | ✅ | 1.27s |
| 38 | tap | text='רשת Wi' | ✅ | 3.11s |
| 39 | wait | seconds=1 | ✅ | 1.09s |
| 40 | screenshot | name='09-wifi-template' | ✅ | 2.27s |
| 41 | tap | text='טקסט' | ⚠️ — element not found within 10s: text='טקסט' | 10.41s |
| 42 | tap | text='שיתוף' | ✅ | 3.08s |
| 43 | wait | seconds=2 | ✅ | 2.06s |
| 44 | screenshot | name='10-share-sheet' | ✅ | 2.29s |
| 45 | back |  | ✅ | 0.89s |
| 46 | tap | text='היסטוריה' | ✅ | 3.05s |
| 47 | wait | seconds=1 | ✅ | 1.06s |
| 48 | screenshot | name='11-history' | ✅ | 2.27s |
| 49 | tap | text='Hello Barcodia' | ⚠️ — element not found within 10s: text='Hello Barcodia' | 12.59s |
| 50 | wait | seconds=2 | ✅ | 2.05s |
| 51 | screenshot | name='12-result' | ✅ | 2.24s |
| 52 | back |  | ✅ | 0.87s |
| 53 | tap | text='מדריך' | ✅ | 3.08s |
| 54 | wait | seconds=1 | ✅ | 1.06s |
| 55 | screenshot | name='13-guide' | ✅ | 2.34s |
| 56 | scroll_to | text='קוד QR' | ⚠️ — not found after scrolling: text='קוד QR' | 27.58s |
| 57 | screenshot | name='14-guide-types' | ✅ | 2.23s |
| 58 | tap | text='קוד QR' | ⚠️ — element not found within 10s: text='קוד QR' | 12.59s |
| 59 | wait | seconds=2 | ✅ | 2.05s |
| 60 | screenshot | name='15-type-info' | ✅ | 2.25s |
| 61 | back |  | ✅ | 0.87s |
| 62 | tap | text='סריקה' | ✅ | 3.03s |
| 63 | tap | desc='הגדרות' | ✅ | 3.06s |
| 64 | wait | seconds=1 | ✅ | 1.05s |
| 65 | screenshot | name='16-settings' | ✅ | 2.26s |
| 66 | back |  | ✅ | 0.88s |
| 67 | screenshot | name='17-settings-quick-access' | ✅ | 2.23s |
| 68 | assert_foreground |  | ✅ | 0.09s |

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

**010-10-share-sheet.png**

<img src="screenshots/010-10-share-sheet.png" width="270">

**011-11-history.png**

<img src="screenshots/011-11-history.png" width="270">

**012-12-result.png**

<img src="screenshots/012-12-result.png" width="270">

**013-13-guide.png**

<img src="screenshots/013-13-guide.png" width="270">

**014-14-guide-types.png**

<img src="screenshots/014-14-guide-types.png" width="270">

**015-15-type-info.png**

<img src="screenshots/015-15-type-info.png" width="270">

**016-16-settings.png**

<img src="screenshots/016-16-settings.png" width="270">

**017-17-settings-quick-access.png**

<img src="screenshots/017-17-settings-quick-access.png" width="270">

**018-final.png**

<img src="screenshots/018-final.png" width="270">
