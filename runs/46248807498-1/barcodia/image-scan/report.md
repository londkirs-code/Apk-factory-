# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 117.9s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 8.17s |
| 2 | wait | seconds=3 | ✅ | 3.11s |
| 3 | tap | text='Close app' | ✅ | 4.31s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 12.88s |
| 5 | tap | text='דילוג' | ✅ | 3.69s |
| 6 | wait | seconds=2 | ✅ | 2.38s |
| 7 | tap | text='While using the app' | ✅ | 4.96s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 10.04s |
| 9 | wait | seconds=3 | ✅ | 3.21s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 14.73s |
| 11 | wait | seconds=2 | ✅ | 2.12s |
| 12 | screenshot | name='01-scanner' | ✅ | 3.4s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.08s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.19s |
| 15 | tap | text='מתמונה' | ✅ | 3.9s |
| 16 | wait | seconds=4 | ✅ | 4.06s |
| 17 | screenshot | name='02-picker' | ✅ | 3.11s |
| 18 | dump |  | ✅ | 2.11s |
| 19 | tap | desc='Photo taken' | ✅ | 3.19s |
| 20 | wait_for | text='Hello image scan' | ✅ | 2.11s |
| 21 | screenshot | name='03-result' | ✅ | 2.27s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-03-result.png**

<img src="screenshots/003-03-result.png" width="270">
