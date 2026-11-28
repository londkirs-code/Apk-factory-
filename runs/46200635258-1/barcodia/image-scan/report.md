# UI test — barcodia (scenario)

**Result:** ❌ FAILED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 124.9s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.32s |
| 2 | tap | text='דילוג' | ⚠️ — element not found within 10s: text='דילוג' | 10.01s |
| 3 | wait | seconds=3 | ✅ | 3.19s |
| 4 | push | src='fixtures/qr-photo.jpg' | ✅ | 23.67s |
| 5 | wait | seconds=2 | ✅ | 2.23s |
| 6 | screenshot | name='01-scanner' | ✅ | 4.16s |
| 7 | tap | text='מתמונה' | ❌ — element not found within 10s: text='מתמונה' | 12.22s |
| 8 | wait | seconds=4 | ✅ | 4.16s |
| 9 | screenshot | name='02-picker' | ✅ | 3.42s |
| 10 | dump |  | ✅ | 3.13s |
| 11 | tap | desc='Photo taken' | ⚠️ — element not found within 10s: desc='Photo taken' | 11.5s |
| 12 | wait_for | text='Hello image scan' | ❌ — element not found within 30s: text='Hello image scan' | 32.55s |
| 13 | screenshot | name='03-result' | ✅ | 2.32s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-step7-tap-FAILED.png**

<img src="screenshots/002-step7-tap-FAILED.png" width="270">

**003-02-picker.png**

<img src="screenshots/003-02-picker.png" width="270">

**004-step12-wait_for-FAILED.png**

<img src="screenshots/004-step12-wait_for-FAILED.png" width="270">

**005-03-result.png**

<img src="screenshots/005-03-result.png" width="270">
