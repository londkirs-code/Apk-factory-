# UI test — barcodia (scenario)

**Result:** ❌ FAILED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 154.3s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.15s |
| 2 | wait | seconds=3 | ✅ | 3.25s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 12.57s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.81s |
| 5 | tap | text='דילוג' | ✅ | 4.71s |
| 6 | wait | seconds=3 | ✅ | 3.13s |
| 7 | push | src='fixtures/qr-photo.jpg' | ✅ | 17.13s |
| 8 | wait | seconds=2 | ✅ | 2.14s |
| 9 | screenshot | name='01-scanner' | ✅ | 2.83s |
| 10 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 10.87s |
| 11 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.42s |
| 12 | tap | text='מתמונה' | ❌ — element not found within 10s: text='מתמונה' | 10.37s |
| 13 | wait | seconds=4 | ✅ | 4.05s |
| 14 | screenshot | name='02-picker' | ✅ | 2.2s |
| 15 | dump |  | ✅ | 2.0s |
| 16 | tap | desc='Photo taken' | ⚠️ — element not found within 10s: desc='Photo taken' | 12.56s |
| 17 | wait_for | text='Hello image scan' | ❌ — element not found within 30s: text='Hello image scan' | 31.15s |
| 18 | screenshot | name='03-result' | ✅ | 2.23s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-step12-tap-FAILED.png**

<img src="screenshots/002-step12-tap-FAILED.png" width="270">

**003-02-picker.png**

<img src="screenshots/003-02-picker.png" width="270">

**004-step17-wait_for-FAILED.png**

<img src="screenshots/004-step17-wait_for-FAILED.png" width="270">

**005-03-result.png**

<img src="screenshots/005-03-result.png" width="270">
