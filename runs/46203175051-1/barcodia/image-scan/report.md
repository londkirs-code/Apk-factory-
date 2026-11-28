# UI test — barcodia (scenario)

**Result:** ❌ FAILED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 146.1s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.2s |
| 2 | wait | seconds=3 | ✅ | 3.14s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 11.58s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.23s |
| 5 | tap | text='דילוג' | ✅ | 3.44s |
| 6 | wait | seconds=2 | ✅ | 2.09s |
| 7 | tap | text='While using the app' | ✅ | 3.47s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 10.93s |
| 9 | wait | seconds=3 | ✅ | 3.04s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 3.64s |
| 11 | wait | seconds=2 | ✅ | 2.04s |
| 12 | screenshot | name='01-scanner' | ✅ | 2.21s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 12.55s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.1s |
| 15 | tap | text='מתמונה' | ✅ | 3.16s |
| 16 | wait | seconds=4 | ✅ | 4.12s |
| 17 | screenshot | name='02-picker' | ✅ | 2.98s |
| 18 | dump |  | ✅ | 1.96s |
| 19 | tap | desc='Photo taken' | ⚠️ — element not found within 10s: desc='Photo taken' | 12.54s |
| 20 | wait_for | text='Hello image scan' | ❌ — element not found within 30s: text='Hello image scan' | 30.97s |
| 21 | screenshot | name='03-result' | ✅ | 2.47s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-step20-wait_for-FAILED.png**

<img src="screenshots/003-step20-wait_for-FAILED.png" width="270">

**004-03-result.png**

<img src="screenshots/004-03-result.png" width="270">
