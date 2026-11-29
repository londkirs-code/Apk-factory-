# UI test — barcodia (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.barcodia`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 122.2s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.67s |
| 2 | wait | seconds=3 | ✅ | 3.06s |
| 3 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 12.16s |
| 4 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 11.6s |
| 5 | tap | text='דילוג' | ✅ | 3.58s |
| 6 | wait | seconds=2 | ✅ | 2.28s |
| 7 | tap | text='While using the app' | ✅ | 4.25s |
| 8 | tap | text='בזמן השימוש' | ⚠️ — element not found within 10s: text='בזמן השימוש' | 12.15s |
| 9 | wait | seconds=3 | ✅ | 3.18s |
| 10 | push | src='fixtures/qr-photo.jpg' | ✅ | 17.62s |
| 11 | wait | seconds=2 | ✅ | 2.06s |
| 12 | screenshot | name='01-scanner' | ✅ | 2.76s |
| 13 | tap | text='Close app' | ⚠️ — element not found within 10s: text='Close app' | 10.21s |
| 14 | tap | text='Wait' | ⚠️ — element not found within 10s: text='Wait' | 10.43s |
| 15 | tap | text='מתמונה' | ✅ | 3.76s |
| 16 | wait | seconds=4 | ✅ | 4.06s |
| 17 | screenshot | name='02-picker' | ✅ | 2.53s |
| 18 | dump |  | ✅ | 2.06s |
| 19 | tap | desc='Photo taken' | ✅ | 3.15s |
| 20 | wait_for | text='Hello image scan' | ✅ | 2.06s |
| 21 | screenshot | name='03-result' | ✅ | 2.44s |

## Screenshots

**001-01-scanner.png**

<img src="screenshots/001-01-scanner.png" width="270">

**002-02-picker.png**

<img src="screenshots/002-02-picker.png" width="270">

**003-03-result.png**

<img src="screenshots/003-03-result.png" width="270">
