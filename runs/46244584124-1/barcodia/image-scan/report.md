# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 111.4s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.01s |
| 2 | wait | seconds=3 | ✅ | 3.05s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.69s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.65s |
| 5 | tap | text='דילוג' | ✅ | 3.63s |
| 6 | wait | seconds=2 | ✅ | 2.12s |
| 7 | tap | text='While using the app' | ✅ | 3.9s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 11.02s |
| 9 | wait | seconds=3 | ✅ | 3.06s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 8.77s |
| 11 | wait | seconds=2 | ✅ | 2.05s |
| 12 | screenshot | name='01-scanner' | ✅ | 2.35s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 12.65s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.17s |
| 15 | tap | text='מתמונה' | ✅ | 3.35s |
| 16 | wait | seconds=4 | ✅ | 4.05s |
| 17 | screenshot | name='02-picker' | ✅ | 2.23s |
| 18 | dump |  | ✅ | 1.97s |
| 19 | tap | desc='Photo taken' | ✅ | 3.37s |
| 20 | wait_for | text='Hello image scan' | ✅ | 2.04s |
| 21 | screenshot | name='03-result' | ✅ | 2.17s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-03-result.png**

<img src="screenshots/003-03-result.png" width="270">
