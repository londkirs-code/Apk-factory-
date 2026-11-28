# בדיקת ממשק (UI) אוטומטית — אמולטור, ניווט, לחיצות וצילומי מסך

יכולת **אופציונלית** שמשותפת לכל המאגר. אפשר להשתמש בה לכל אפליקציה תחת `apps/`, וגם ל־APK חיצוני (NotifAI, נץ החמה או כל קישור HTTPS). היא מפעילה אמולטור Android בתוך GitHub Actions, מתקינה את ה־APK, מנווטת באפליקציה (לחיצות, הקלדה, גלילה, חזרה), מצלמת מסכים, מזהה קריסות ו־ANR ומפרסמת דוח עם צילומי מסך.

**היא לא רצה בבנייה רגילה.** בניית APK נשארת מהירה כמו שהייתה. הבדיקה רצה רק כשמבקשים אותה במפורש, או אחרי בנייה אם הפעלתם אותה ידנית (ראו בהמשך). ריצה טיפוסית לוקחת 4–8 דקות: כ־2–4 דקות לאתחול האמולטור (בפעם הראשונה לכל רמת API, ומהר יותר אחר כך בזכות snapshot שנשמר ב־cache), ועוד הזמן של התרחיש עצמו.

## רכיבים
| קובץ | תפקיד |
|---|---|
| `.github/workflows/ui-test-apk.yml` | Workflow: אמולטור, התקנה, הרצה ופרסום |
| `tools/ui-testing/ui_driver.py` | הדרייבר. Python טהור מעל `adb`, ועובד גם מול טלפון אמיתי |
| `tools/ui-testing/run-ci.sh` | בחירת APK ותרחישים לכל אפליקציה וסיכום |
| `tools/ui-testing/publish-results.sh` | פרסום התוצאות לענף `ui-test-results` |
| `tools/ui-testing/scenarios/example-smoke.json` | תבנית לתרחיש |
| `ui-tests/<app>/*.json` (מומלץ) או `apps/<app>/ui-tests/*.json` | תרחישים לכל אפליקציה. עדיף `ui-tests/`, כי שינוי תחת `apps/` מפעיל בנייה מחדש של ה־APK ב־main |

## שלוש דרכים להפעלה
1. **Actions → UI test APK on emulator → Run workflow**
   - `app`: מזהה אפליקציה, למשל `monopoly` או `NotifAI`. אפשר כמה מזהים מופרדים ברווח.
   - `mode`:
     - `auto`: מריץ תרחישים אם יש, ואם אין מריץ סריקה אוטומטית.
     - `scenario`: מריץ תרחישים בלבד.
     - `explore`: מריץ סריקה אוטומטית בלבד.
     - `both`: מריץ את שניהם.
   - `scenario`: נתיב לתרחיש מסוים (לא חובה).
   - `explore_actions`: מספר הלחיצות המקסימלי בסריקה.
   - `apk_url`: לבדוק APK מקישור HTTPS במקום הקובץ שב־`downloads/`.
   - `api_level`: ברירת המחדל היא 33.
   - `locale`: למשל `he-IL` לבדיקה בעברית.
   - `build_from_source`: בונה APK (debug) מהקוד של הענף שנבחר, במקום להשתמש בקובץ שב־`downloads/`. כך אפשר לבדוק תיקון לפני מיזוג. הבנייה לא משתמשת במפתח החתימה ולא חושפת אותו.
2. **תגובה ב־[issue #1](https://github.com/londkirs-code/Apk-factory-/issues/1)** (רק בעל המאגר):
   ```
   /ui-test monopoly
   /ui-test mishnat-yosef explore 50
   /ui-test hagaha apps/hagaha/ui-tests/login.json
   ```
   ה־workflow מגיב ב־issue עם קישור לריצה, ובסיום עם קישור לדוח.
3. **Push לענף פיתוח** (לא `main`) שמשנה תרחיש תחת `ui-tests/<app>/`: נבדקת מיד אותה אפליקציה (התרחישים וסריקה קצרה). אם קוד האפליקציה בענף שונה מ־`main`, נבנה APK מהענף ונבדק.
   - **שינוי בקוד בלבד לא מפעיל בדיקה.** בעבר כל push של קוד הפעיל בדיקה, ותרחישים שנכתבו לממשק ישן נכשלו בכל commit של כל סשן. כדי לבדוק שינוי קוד: Actions → Run workflow, בוחרים את הענף ומסמנים `build_from_source`.
   - push חדש לאותו ענף מבטל בדיקה ישנה שעדיין רצה.

שימוש מתוך workflow אחר: `uses: ./.github/workflows/ui-test-apk.yml` עם `app` ו־`apk_artifact`.

## איפה רואים את התוצאות
- **ענף `ui-test-results`**: `runs/<run-id>-<attempt>/summary.md`, ולכל אפליקציה ותרחיש `report.md`. GitHub מציג את ה־report עם צילומי המסך בתוך הדף. הקובץ `latest/<app>.md` מצביע תמיד על הריצה האחרונה. הענף שומר רק את 40 הריצות האחרונות, והוא נפרד מ־`main`, כך שלא מתווספות תמונות להיסטוריה של הקוד.
- **Job summary** של הריצה: טבלה עם קישורים.
- **Artifact** `ui-test-results-*`: עותק מלא שכולל `logcat.txt`, dump של הממשק (`ui/*.xml`) ו־`index.html` (גלריה).

## כתיבת תרחיש
קובץ JSON עם רשימת `steps`. לכל צעד יש `action`, ואפשר לאתר רכיב באחת מהדרכים הבאות:
- `text`: התאמה חלקית ללא תלות ברישיות.
- `id`: למשל `settings` או `pkg:id/settings`.
- `desc`: התאמה ל־content-desc.
- `any`: התאמה לטקסט, ל־desc או ל־id.
- `regex`
- `class`

אפשר להוסיף `exact: true` להתאמה מדויקת, ו־`index` כשיש כמה התאמות.

```json
{
  "name": "smoke",
  "grant_permissions": true,
  "steps": [
    {"action": "launch", "clear_data": true},
    {"action": "wait_for", "text": "ברוכים הבאים", "timeout": 15},
    {"action": "screenshot", "name": "home"},
    {"action": "tap", "any": "הגדרות"},
    {"action": "assert_text", "text": "גודל גופן"},
    {"action": "tap", "x": 0.5, "y": 0.9},
    {"action": "type", "id": "search", "value": "hello", "enter": true},
    {"action": "back"},
    {"action": "assert_not_visible", "text": "שגיאה"},
    {"action": "explore", "max_actions": 15}
  ]
}
```

| פעולה | פרמטרים |
|---|---|
| `launch` | `clear_data`, `restart` (ברירת מחדל true), `wait_for` |
| `tap` / `long_press` / `double_tap` | בורר רכיב או `x`,`y` (פיקסלים, או שבר בין 0 ל־1 כמו `0.5`), `settle` |
| `type` | `value`, בורר שדה (לא חובה), `clear`, `enter`, `hide_keyboard` |
| `wait_for` / `wait_gone` | בורר רכיב, `timeout` |
| `assert_text` / `assert_visible` / `assert_not_visible` / `assert_foreground` | בורר רכיב |
| `swipe` | `direction` (up/down/left/right) או `x1,y1,x2,y2` |
| `scroll_to` | בורר רכיב, `direction`, `max_swipes` |
| `back`, `home`, `key` | `key`: BACK/HOME/ENTER/TAB/DEL או keycode |
| `screenshot` | `name` |
| `wait` | `seconds` |
| `rotate` | `to`: portrait/landscape |
| `open_url` | `url` (deep link) |
| `push` | `src` (קובץ בדיקה, נתיב יחסי לקובץ התרחיש), `dest` (ברירת מחדל: `/sdcard/Download/`). אחרי ההעתקה הקובץ נסרק כדי שיופיע בבורר הקבצים |
| `stop`, `clear_data`, `grant`, `dump`, `shell` | פעולות עזר |
| `explore` | `max_actions`: סריקה אוטומטית מהמסך הנוכחי |

אפשרויות לכל צעד:
- `"optional": true`: אם הצעד נכשל, הוא מסומן אזהרה ולא כישלון.
- `"screenshot": true`: מצלם מסך אחרי הצעד.
- `"scroll": false`: מחפש את הרכיב רק במסך הנוכחי, בלי גלילה אוטומטית.

אפשרויות ברמת התרחיש:
- `dismiss`: רשימת רכיבים שנלחצים אוטומטית בכל פעם שהם מופיעים, למשל חלון תנאים, "מה חדש" או onboarding. דוגמה: `"dismiss": [{"text": "הבנתי ומסכים", "exact": true}]`. חלונות הרשאה של Android וחלון "האפליקציה לא מגיבה" נסגרים אוטומטית תמיד.
- `auto_scroll` (ברירת מחדל true): כשרכיב לא נמצא במסך, הדרייבר גולל את הרשימה הראשית למטה ולמעלה כדי למצוא אותו, כמו `scrollTo` ב־Espresso. לכן אין צורך בצעדי `scroll_to` או `swipe` לפני `tap`, `type`, `assert_text` ו־`wait_for`. `assert_not_visible` ו־`wait_gone` בודקים רק את המסך הנוכחי.
- `screenshot_every_step`
- `stop_on_failure` (ברירת מחדל true)
- `avoid`: ביטוי רגולרי לרכיבים שהסריקה האוטומטית לא תלחץ עליהם.

### כישלון אחד, לא עשרות
- כשצעד נכשל, שאר הצעדים באותו קטע לא רצים. הם מסומנים ⏭️ ("לא הורץ") ולא נספרים כשגיאות.
- `{"action": "section", "name": "..."}` פותח קטע חדש, ובו הבדיקות רצות שוב.
- צעדים שלפני הקטע הראשון הם **הכנה**: אם ההכנה נכשלת, שום קטע לא רץ. קטע עם `"critical": true` מתנהג כך גם.
- הודעת השגיאה מציגה את הטקסטים שהיו על המסך באותו רגע, למשל `on screen: לפני שמתחילים; הבנתי ומסכים`. כך רואים מיד מה חסם את הבדיקה.
- לכל תרחיש שנכשל מופיעה ב־GitHub הערה (annotation) אחת עם הצעד הראשון שנכשל.

כל צעד שנכשל מצולם אוטומטית.

## יציבות: מה המערכת עושה כדי שבדיקה לא תיכשל בלי סיבה
- **חלונות מערכת של האמולטור:** אמולטור איטי מציג לפעמים "Pixel Launcher isn't responding" מעל האפליקציה. חלונות כאלה מוסתרים מראש, ואם אחד בכל זאת מופיע, הוא נסגר אוטומטית בלחיצה על Wait. קריסות ו־ANR של האפליקציה עצמה עדיין מזוהים מה־logcat.
- **קריאת המסך (uiautomator):** קריאה שנתקעת, למשל בזמן שה־Activity נבנית מחדש אחרי החלפת ערכת נושא, מוגבלת בזמן. לפני כל ניסיון חוזר נסגרים תהליכי uiautomator ישנים שחוסמים קריאות חדשות.
- **גלילה בלי "החלקה":** הגלילה האוטומטית מסתיימת כשהאצבע נחה במקום, כך שהרשימה לא ממשיכה לרוץ ומדלגת על הרכיב.

## הסריקה האוטומטית (explore)
הסריקה מפעילה את האפליקציה ולוחצת על כל רכיב לחיץ שעוד לא נלחץ במסך הנוכחי, לפי הסדר: קודם רכיבים עם טקסט, ומלמעלה למטה. כל מסך חדש מצולם. אם האפליקציה יוצאת לאפליקציה אחרת, הסריקה לוחצת Back או מפעילה אותה מחדש. היא נעצרת מיד אם יש קריסה.

כברירת מחדל הסריקה **לא לוחצת** על כפתורים שהטקסט שלהם כולל מילים כמו מחק, הסר, התנתק, שלח, תשלום, רכישה, איפוס, delete, send, pay, logout ודומיהן. זה נועד למנוע פעולות אמיתיות מול שרתים. אפשר לשנות את הרשימה עם `avoid`.

## הרצה מקומית מול טלפון אמיתי
כשיש מחשב עם `adb` וטלפון מחובר (או אמולטור מקומי):
```bash
python3 tools/ui-testing/ui_driver.py --apk downloads/monopoly/app.apk --scenario apps/monopoly/ui-tests/smoke.json --out /tmp/ui
python3 tools/ui-testing/ui_driver.py --package com.londkirs.monopoly --explore 40 --out /tmp/ui   # בלי התקנה
```

## מגבלות ידועות
- **הקלדת עברית:** `adb input text` תומך רק ב־ASCII. לטקסט בעברית צריך להתקין במכשיר את המקלדת ADBKeyBoard (`com.android.adbkeyboard`). הדרייבר משתמש בה אוטומטית כשהיא מותקנת, ואחרת הצעד נכשל עם הסבר ברור. לחיצה על כפתורים וזיהוי טקסט בעברית עובדים בלי מגבלה.
- **WebView ו־Canvas:** משחקים או מסכים שמצוירים ב־Canvas לא חושפים רכיבים ל־uiautomator. במסכים כאלה משתמשים בלחיצה לפי קואורדינטות ובצילומי מסך.
- **התחברות:** כניסה עם Google, קוד SMS או שירותי Play לא זמינה באמולטור. כדי להיכנס צריך חשבון בדיקה או מצב demo באפליקציה.
- **בדיקה באמולטור אינה בדיקה במכשיר פיזי.** בדיווח צריך לכתוב "נבדק באמולטור API xx". אסור לכתוב "נבדק במכשיר".
- המאגר ציבורי, ולכן גם צילומי המסך ציבוריים. אין לבדוק כאן מסכים עם מידע אישי או סודי.
