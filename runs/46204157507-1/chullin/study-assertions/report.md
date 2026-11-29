# UI test — chullin (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.chullin`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 144.6s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.28s |
| 2 | wait_for | text='חולין' | ✅ | 2.09s |
| 3 | assert_text | text='הכל שוחטין' | ✅ | 2.06s |
| 4 | scroll_to | text='הבא' | ✅ | 10.45s |
| 5 | assert_text | text='הבא' | ✅ | 2.02s |
| 6 | screenshot | name='study-start' | ✅ | 2.32s |
| 7 | swipe | direction='down' | ✅ | 1.28s |
| 8 | swipe | direction='down' | ✅ | 1.24s |
| 9 | swipe | direction='down' | ✅ | 1.21s |
| 10 | wait | seconds=1 | ✅ | 1.03s |
| 11 | tap | text='גמרא' | ✅ | 3.04s |
| 12 | swipe | direction='down' | ✅ | 1.27s |
| 13 | swipe | direction='down' | ✅ | 1.31s |
| 14 | swipe | direction='down' | ✅ | 1.28s |
| 15 | wait | seconds=1 | ✅ | 1.03s |
| 16 | assert_text | text='✓ גמרא' | ✅ | 2.02s |
| 17 | swipe | direction='down' | ✅ | 1.23s |
| 18 | swipe | direction='down' | ✅ | 1.27s |
| 19 | swipe | direction='down' | ✅ | 1.27s |
| 20 | wait | seconds=1 | ✅ | 1.02s |
| 21 | tap | text='✓ גמרא' | ✅ | 3.04s |
| 22 | assert_not_visible | text='✓ גמרא' | ✅ | 2.51s |
| 23 | scroll_to | text='הבא' | ✅ | 10.45s |
| 24 | tap | text='הבא ←' | ✅ | 3.09s |
| 25 | wait | seconds=1 | ✅ | 1.03s |
| 26 | screenshot | name='after-next' | ✅ | 2.27s |
| 27 | scroll_to | text='הבא' | ✅ | 10.62s |
| 28 | tap | text='→ קודם' | ✅ | 3.13s |
| 29 | wait | seconds=1 | ✅ | 1.03s |
| 30 | tap | text='סקירה' | ✅ | 3.03s |
| 31 | scroll_to | text='סקירה כללית' | ✅ | 10.69s |
| 32 | assert_text | text='סקירה כללית' | ✅ | 2.08s |
| 33 | assert_text | text='גמורים: 0' | ✅ | 2.06s |
| 34 | screenshot | name='overview' | ✅ | 2.31s |
| 35 | tap | text='פרקים' | ✅ | 3.1s |
| 36 | scroll_to | text='הכל שוחטין' | ✅ | 2.01s |
| 37 | assert_text | text='הכל שוחטין' | ✅ | 2.03s |
| 38 | tap | text='הכל שוחטין' | ✅ | 3.02s |
| 39 | assert_text | text='אותו ואת בנו' | ✅ | 30.19s |
| 40 | screenshot | name='perakim' | ✅ | 2.31s |

## Screenshots

**001-study-start.png**

<img src="screenshots/001-study-start.png" width="270">

**002-after-next.png**

<img src="screenshots/002-after-next.png" width="270">

**003-overview.png**

<img src="screenshots/003-overview.png" width="270">

**004-perakim.png**

<img src="screenshots/004-perakim.png" width="270">
