# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 118.2s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 4.49s |
| 2 | wait | seconds=3 | ✅ | 3.09s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.67s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.54s |
| 5 | tap | text='דילוג' | ✅ | 3.6s |
| 6 | wait | seconds=2 | ✅ | 2.06s |
| 7 | tap | text='While using the app' | ✅ | 3.66s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 11.46s |
| 9 | wait | seconds=3 | ✅ | 3.17s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 15.19s |
| 11 | wait | seconds=2 | ✅ | 2.24s |
| 12 | screenshot | name='01-scanner' | ✅ | 3.21s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.04s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.77s |
| 15 | tap | text='מתמונה' | ✅ | 3.74s |
| 16 | wait | seconds=4 | ✅ | 4.07s |
| 17 | screenshot | name='02-picker' | ✅ | 2.35s |
| 18 | dump |  | ✅ | 2.04s |
| 19 | tap | desc='Photo taken' | ✅ | 3.09s |
| 20 | wait_for | text='Hello image scan' | ✅ | 2.04s |
| 21 | screenshot | name='03-result' | ✅ | 2.38s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-03-result.png**

<img src="screenshots/003-03-result.png" width="270">
