# UI test — chullin (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.chullin`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 145.5s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 5.08s |
| 2 | wait_for | text='חולין' | ✅ | 2.05s |
| 3 | assert_text | text='הכל שוחטין' | ✅ | 2.04s |
| 4 | scroll_to | text='הבא' | ✅ | 10.65s |
| 5 | assert_text | text='הבא' | ✅ | 2.04s |
| 6 | screenshot | name='study-start' | ✅ | 2.26s |
| 7 | swipe | direction='down' | ✅ | 1.36s |
| 8 | swipe | direction='down' | ✅ | 1.33s |
| 9 | swipe | direction='down' | ✅ | 1.31s |
| 10 | wait | seconds=1 | ✅ | 1.03s |
| 11 | tap | text='גמרא' | ✅ | 3.07s |
| 12 | swipe | direction='down' | ✅ | 1.28s |
| 13 | swipe | direction='down' | ✅ | 1.29s |
| 14 | swipe | direction='down' | ✅ | 1.33s |
| 15 | wait | seconds=1 | ✅ | 1.03s |
| 16 | assert_text | text='✓ גמרא' | ✅ | 2.03s |
| 17 | swipe | direction='down' | ✅ | 1.24s |
| 18 | swipe | direction='down' | ✅ | 1.25s |
| 19 | swipe | direction='down' | ✅ | 1.24s |
| 20 | wait | seconds=1 | ✅ | 1.03s |
| 21 | tap | text='✓ גמרא' | ✅ | 3.05s |
| 22 | assert_not_visible | text='✓ גמרא' | ✅ | 2.53s |
| 23 | scroll_to | text='הבא' | ✅ | 10.68s |
| 24 | tap | text='הבא ←' | ✅ | 3.07s |
| 25 | wait | seconds=1 | ✅ | 1.03s |
| 26 | screenshot | name='after-next' | ✅ | 2.3s |
| 27 | scroll_to | text='הבא' | ✅ | 10.74s |
| 28 | tap | text='→ קודם' | ✅ | 3.17s |
| 29 | wait | seconds=1 | ✅ | 1.03s |
| 30 | tap | text='סקירה' | ✅ | 3.1s |
| 31 | scroll_to | text='סקירה כללית' | ✅ | 10.66s |
| 32 | assert_text | text='סקירה כללית' | ✅ | 2.08s |
| 33 | assert_text | text='גמורים: 0' | ✅ | 2.07s |
| 34 | screenshot | name='overview' | ✅ | 2.31s |
| 35 | tap | text='פרקים' | ✅ | 3.09s |
| 36 | scroll_to | text='הכל שוחטין' | ✅ | 2.04s |
| 37 | assert_text | text='הכל שוחטין' | ✅ | 2.05s |
| 38 | tap | text='הכל שוחטין' | ✅ | 3.06s |
| 39 | assert_text | text='אותו ואת בנו' | ✅ | 30.66s |
| 40 | screenshot | name='perakim' | ✅ | 2.3s |

## Screenshots

**001-study-start.png**

<img src="screenshots/001-study-start.png" width="270">

**002-after-next.png**

<img src="screenshots/002-after-next.png" width="270">

**003-overview.png**

<img src="screenshots/003-overview.png" width="270">

**004-perakim.png**

<img src="screenshots/004-perakim.png" width="270">
