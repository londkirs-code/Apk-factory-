# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 124.9s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.65s |
| 2 | wait | seconds=3 | ✅ | 3.79s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 10.85s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 12.04s |
| 5 | tap | text='דילוג' | ✅ | 3.94s |
| 6 | wait | seconds=2 | ✅ | 2.06s |
| 7 | tap | text='While using the app' | ✅ | 3.23s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 12.82s |
| 9 | wait | seconds=3 | ✅ | 3.1s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 13.43s |
| 11 | wait | seconds=2 | ✅ | 2.48s |
| 12 | screenshot | name='01-scanner' | ✅ | 3.92s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.13s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.74s |
| 15 | tap | text='מתמונה' | ✅ | 4.19s |
| 16 | wait | seconds=4 | ✅ | 4.31s |
| 17 | screenshot | name='02-picker' | ✅ | 4.14s |
| 18 | dump |  | ✅ | 2.62s |
| 19 | tap | desc='Photo taken' | ✅ | 3.19s |
| 20 | wait_for | text='Hello image scan' | ✅ | 2.76s |
| 21 | screenshot | name='03-result' | ✅ | 2.51s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-03-result.png**

<img src="screenshots/003-03-result.png" width="270">
