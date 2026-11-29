# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 124.0s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 6.28s |
| 2 | wait | seconds=3 | ✅ | 3.2s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 12.41s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 12.45s |
| 5 | tap | text='דילוג' | ✅ | 3.47s |
| 6 | wait | seconds=2 | ✅ | 2.49s |
| 7 | tap | text='While using the app' | ✅ | 4.47s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 11.5s |
| 9 | wait | seconds=3 | ✅ | 3.38s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 16.6s |
| 11 | wait | seconds=2 | ✅ | 2.06s |
| 12 | screenshot | name='01-scanner' | ✅ | 3.46s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 10.1s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.06s |
| 15 | tap | text='מתמונה' | ✅ | 3.42s |
| 16 | wait | seconds=4 | ✅ | 4.06s |
| 17 | screenshot | name='02-picker' | ✅ | 2.65s |
| 18 | dump |  | ✅ | 2.35s |
| 19 | tap | desc='Photo taken' | ✅ | 3.6s |
| 20 | wait_for | text='Hello image scan' | ✅ | 2.15s |
| 21 | screenshot | name='03-result' | ✅ | 2.25s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-03-result.png**

<img src="screenshots/003-03-result.png" width="270">
