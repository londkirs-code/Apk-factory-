# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 206.0s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.8s |
| 2 | wait_for | text='סורקים כל ברקוד' | ✅ | 3.68s |
| 3 | screenshot | name='01-onboarding' | ✅ | 4.41s |
| 4 | tap | text='הבא' | ✅ | 4.31s |
| 5 | tap | text='הבא' | ✅ | 3.76s |
| 6 | tap | text='הבא' | ✅ | 3.97s |
| 7 | wait_for | text='אופליין ופרטי לגמרי' | ✅ | 2.83s |
| 8 | screenshot | name='02-onboarding-last' | ✅ | 3.17s |
| 9 | tap | text='מתחילים' | ✅ | 3.68s |
| 10 | wait | seconds=3 | ✅ | 3.1s |
| 11 | screenshot | name='03-scan' | ✅ | 3.72s |
| 12 | tap | text='יצירה' | ✅ | 3.92s |
| 13 | wait_for | text='מה תרצו לקודד' | ✅ | 2.5s |
| 14 | screenshot | name='04-create' | ✅ | 2.85s |
| 15 | type | class='android.widget.EditText' | ✅ | 8.1s |
| 16 | wait | seconds=1 | ✅ | 1.24s |
| 17 | screenshot | name='05-create-typed' | ✅ | 4.14s |
| 18 | scroll_to | text='עיצוב והתאמה' | ✅ | 6.35s |
| 19 | tap | text='עיצוב והתאמה' | ✅ | 3.57s |
| 20 | wait | seconds=1 | ✅ | 1.23s |
| 21 | screenshot | name='06-design' | ✅ | 3.02s |
| 22 | tap | desc='סוג הברקוד' | ⚠️ — element not found within 10s: desc='סוג הברקוד' | 11.03s |
| 23 | wait | seconds=1 | ✅ | 1.13s |
| 24 | screenshot | name='07-type-picker' | ✅ | 2.86s |
| 25 | tap | text='אצטק' | ⚠️ — element not found within 10s: text='אצטק' | 11.02s |
| 26 | wait | seconds=1 | ✅ | 1.1s |
| 27 | screenshot | name='08-aztec' | ✅ | 3.04s |
| 28 | tap | text='רשת Wi' | ⚠️ — element not found within 10s: text='רשת Wi' | 10.72s |
| 29 | wait | seconds=1 | ✅ | 1.17s |
| 30 | screenshot | name='09-wifi-template' | ✅ | 2.76s |
| 31 | tap | text='טקסט' | ⚠️ — element not found within 10s: text='טקסט' | 10.56s |
| 32 | tap | text='שיתוף ושמירה' | ✅ | 3.13s |
| 33 | wait | seconds=2 | ✅ | 2.08s |
| 34 | screenshot | name='10-share-sheet' | ✅ | 2.37s |
| 35 | back |  | ✅ | 0.9s |
| 36 | tap | text='היסטוריה' | ✅ | 3.1s |
| 37 | wait | seconds=1 | ✅ | 1.07s |
| 38 | screenshot | name='11-history' | ✅ | 2.33s |
| 39 | tap | text='Hello Barcodia' | ✅ | 3.09s |
| 40 | wait | seconds=2 | ✅ | 2.09s |
| 41 | screenshot | name='12-result' | ✅ | 2.32s |
| 42 | back |  | ✅ | 0.88s |
| 43 | tap | text='מדריך' | ✅ | 3.13s |
| 44 | wait | seconds=1 | ✅ | 1.07s |
| 45 | screenshot | name='13-guide' | ✅ | 2.44s |
| 46 | scroll_to | text='קוד QR' | ✅ | 8.55s |
| 47 | screenshot | name='14-guide-types' | ✅ | 2.37s |
| 48 | tap | text='קוד QR' | ✅ | 3.08s |
| 49 | wait | seconds=2 | ✅ | 2.06s |
| 50 | screenshot | name='15-type-info' | ✅ | 2.32s |
| 51 | back |  | ✅ | 0.88s |
| 52 | tap | text='סריקה' | ✅ | 3.1s |
| 53 | tap | desc='הגדרות' | ⚠️ — element not found within 10s: desc='הגדרות' | 10.13s |
| 54 | wait | seconds=1 | ✅ | 1.06s |
| 55 | screenshot | name='16-settings' | ✅ | 2.41s |
| 56 | back |  | ✅ | 0.9s |
| 57 | assert_foreground |  | ✅ | 0.11s |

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

**017-final.png**

<img src="screenshots/017-final.png" width="270">
