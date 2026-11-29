# UI test — chullin (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.chullin`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 140.2s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 4.63s |
| 2 | wait_for | text='חולין' | ✅ | 1.95s |
| 3 | assert_text | text='הכל שוחטין' | ✅ | 1.97s |
| 4 | scroll_to | text='הבא' | ✅ | 10.04s |
| 5 | assert_text | text='הבא' | ✅ | 1.95s |
| 6 | screenshot | name='study-start' | ✅ | 2.09s |
| 7 | swipe | direction='down' | ✅ | 1.24s |
| 8 | swipe | direction='down' | ✅ | 1.2s |
| 9 | swipe | direction='down' | ✅ | 1.21s |
| 10 | wait | seconds=1 | ✅ | 1.02s |
| 11 | tap | text='גמרא' | ✅ | 2.97s |
| 12 | swipe | direction='down' | ✅ | 1.21s |
| 13 | swipe | direction='down' | ✅ | 1.23s |
| 14 | swipe | direction='down' | ✅ | 1.24s |
| 15 | wait | seconds=1 | ✅ | 1.02s |
| 16 | assert_text | text='✓ גמרא' | ✅ | 1.95s |
| 17 | swipe | direction='down' | ✅ | 1.21s |
| 18 | swipe | direction='down' | ✅ | 1.28s |
| 19 | swipe | direction='down' | ✅ | 1.23s |
| 20 | wait | seconds=1 | ✅ | 1.02s |
| 21 | tap | text='✓ גמרא' | ✅ | 2.97s |
| 22 | assert_not_visible | text='✓ גמרא' | ✅ | 2.45s |
| 23 | scroll_to | text='הבא' | ✅ | 9.87s |
| 24 | tap | text='הבא ←' | ✅ | 2.97s |
| 25 | wait | seconds=1 | ✅ | 1.02s |
| 26 | screenshot | name='after-next' | ✅ | 2.1s |
| 27 | scroll_to | text='הבא' | ✅ | 10.08s |
| 28 | tap | text='→ קודם' | ✅ | 3.05s |
| 29 | wait | seconds=1 | ✅ | 1.02s |
| 30 | tap | text='סקירה' | ✅ | 2.96s |
| 31 | scroll_to | text='סקירה כללית' | ✅ | 10.08s |
| 32 | assert_text | text='סקירה כללית' | ✅ | 1.96s |
| 33 | assert_text | text='גמורים: 0' | ✅ | 1.97s |
| 34 | screenshot | name='overview' | ✅ | 2.12s |
| 35 | tap | text='פרקים' | ✅ | 3.0s |
| 36 | scroll_to | text='הכל שוחטין' | ✅ | 1.94s |
| 37 | assert_text | text='הכל שוחטין' | ✅ | 1.94s |
| 38 | tap | text='הכל שוחטין' | ✅ | 2.96s |
| 39 | assert_text | text='אותו ואת בנו' | ✅ | 31.23s |
| 40 | screenshot | name='perakim' | ✅ | 2.11s |

## Screenshots

**001-study-start.png**

<img src="screenshots/001-study-start.png" width="270">

**002-after-next.png**

<img src="screenshots/002-after-next.png" width="270">

**003-overview.png**

<img src="screenshots/003-overview.png" width="270">

**004-perakim.png**

<img src="screenshots/004-perakim.png" width="270">
