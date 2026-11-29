# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 118.5s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 6.24s |
| 2 | wait | seconds=3 | ✅ | 3.36s |
| 3 | tap | text='Close app' | ✅ | 4.4s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.94s |
| 5 | tap | text='דילוג' | ✅ | 4.0s |
| 6 | wait | seconds=2 | ✅ | 2.09s |
| 7 | tap | text='While using the app' | ✅ | 4.02s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 12.02s |
| 9 | wait | seconds=3 | ✅ | 3.12s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 13.51s |
| 11 | wait | seconds=2 | ✅ | 2.44s |
| 12 | screenshot | name='01-scanner' | ✅ | 3.52s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.39s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.85s |
| 15 | tap | text='מתמונה' | ✅ | 3.88s |
| 16 | wait | seconds=4 | ✅ | 4.94s |
| 17 | screenshot | name='02-picker' | ✅ | 3.55s |
| 18 | dump |  | ✅ | 2.07s |
| 19 | tap | desc='Photo taken' | ✅ | 3.26s |
| 20 | wait_for | text='Hello image scan' | ✅ | 2.33s |
| 21 | screenshot | name='03-result' | ✅ | 2.6s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-03-result.png**

<img src="screenshots/003-03-result.png" width="270">
