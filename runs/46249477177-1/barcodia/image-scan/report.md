# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 139.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 7.55s |
| 2 | wait | seconds=3 | ✅ | 3.41s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 10.02s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.9s |
| 5 | tap | text='דילוג' | ✅ | 3.61s |
| 6 | wait | seconds=2 | ✅ | 2.2s |
| 7 | tap | text='While using the app' | ✅ | 4.16s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 12.31s |
| 9 | wait | seconds=3 | ✅ | 3.29s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 27.71s |
| 11 | wait | seconds=2 | ✅ | 2.29s |
| 12 | screenshot | name='01-scanner' | ✅ | 3.34s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.25s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.08s |
| 15 | tap | text='מתמונה' | ✅ | 4.32s |
| 16 | wait | seconds=4 | ✅ | 4.14s |
| 17 | screenshot | name='02-picker' | ✅ | 2.81s |
| 18 | dump |  | ✅ | 2.34s |
| 19 | tap | desc='Photo taken' | ✅ | 3.54s |
| 20 | wait_for | text='Hello image scan' | ✅ | 3.02s |
| 21 | screenshot | name='03-result' | ✅ | 2.87s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-03-result.png**

<img src="screenshots/003-03-result.png" width="270">
