# UI test — chullin (scenario)

**Result:** ✅ PASSED  
**Package:** `com.londkirs.chullin`  
**Device:** sdk_gphone64_x86_64 · Android 13 (API 33) · 1080x2400  
**Duration:** 166.9s

## Steps

| # | Action | Detail | Result | Time |
|---|---|---|---|---|
| 1 | launch | clear_data=True | ✅ | 7.81s |
| 2 | wait_for | text='חולין' | ✅ | 2.31s |
| 3 | assert_text | text='הכל שוחטין' | ✅ | 2.76s |
| 4 | assert_text | text='הבא' | ✅ | 12.61s |
| 5 | screenshot | name='study-start' | ✅ | 3.38s |
| 6 | tap | text='גמרא' | ✅ | 13.96s |
| 7 | assert_text | text='✓ גמרא' | ✅ | 2.38s |
| 8 | tap | text='✓ גמרא' | ✅ | 3.58s |
| 9 | assert_not_visible | text='✓ גמרא' | ✅ | 3.12s |
| 10 | tap | text='הבא ←' | ✅ | 13.17s |
| 11 | wait | seconds=1 | ✅ | 1.18s |
| 12 | screenshot | name='after-next' | ✅ | 2.76s |
| 13 | tap | text='→ קודם' | ✅ | 12.76s |
| 14 | wait | seconds=1 | ✅ | 1.23s |
| 15 | tap | text='סקירה' | ✅ | 3.97s |
| 16 | assert_text | text='סקירה כללית' | ✅ | 34.21s |
| 17 | assert_text | text='גמורים: 0' | ✅ | 2.06s |
| 18 | screenshot | name='overview' | ✅ | 2.31s |
| 19 | tap | text='פרקים' | ✅ | 3.15s |
| 20 | assert_text | text='הכל שוחטין' | ✅ | 2.03s |
| 21 | tap | text='הכל שוחטין' | ✅ | 3.05s |
| 22 | assert_text | text='אותו ואת בנו' | ✅ | 29.39s |
| 23 | screenshot | name='perakim' | ✅ | 2.28s |

## Screenshots

**001-study-start.png**

<img src="screenshots/001-study-start.png" width="270">

**002-after-next.png**

<img src="screenshots/002-after-next.png" width="270">

**003-overview.png**

<img src="screenshots/003-overview.png" width="270">

**004-perakim.png**

<img src="screenshots/004-perakim.png" width="270">
