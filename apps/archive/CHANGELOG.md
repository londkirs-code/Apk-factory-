# ארכיון שיחות
## 1.0 · 2026-12-15
גרסה ראשונה לקריאת ארכיון SMS וספר טלפונים מקומיים, Android 7 ומעלה.

- app/src/main/java/il/co/londkirs/archive/ReaderCore.java — xml, vcf, key מפענחים רשומות, מספרים ישראליים ומזהי שולח טקסטואליים. יש לשמור על הפרדה בין מספרים שונים בעלי שם משותף.
- app/src/main/java/il/co/londkirs/archive/Vault.java — load ו־rebuild מחליפים רק את סוג הגיבוי שנבחר בעסקה אחת ומעדכנים שמות. query מחפש בשיחות ובהודעות.
- app/src/main/java/il/co/londkirs/archive/Home.java — show, select ו־export מציגים רשימות, שיחה, חיפוש, העתקה ושיתוף.
- app/src/main/AndroidManifest.xml וכן app/src/main/res/xml/paths.xml — שיתוף קובץ זמני בהרשאת קריאה. יש לשמור על פעולה ללא הרשאות רשת, SMS ואנשי קשר.
- tests/CheckReader.java — בדיקות JVM על דוגמאות מלאכותיות של XML ו־VCF, קידוד, מספרים, שולחים וקלט פגום. בדיקת מכשיר טרם בוצעה. הבנייה והחתימה נבדקות ב־Actions.
- תיקון בנייה 15.12.2026 — הוסרו שורות ריקות מסוף build.gradle ו־settings.gradle בעקבות בדיקת המאגר. בדיקות הכותרת של גיבוי Pro ושאילתות SQLite עם 100,000 הודעות מלאכותיות עברו.
- תיקון קומפילציה 15.12.2026 — הפונקציה copy ב־app/src/main/java/il/co/londkirs/archive/Home.java משתמשת במפורש ב־android.content.ClipboardManager כדי למנוע התנגשות עם המחלקה הישנה.

## 1.1 · 2026-12-15
- app/src/main/AndroidManifest.xml ו־app/src/main/java/il/co/londkirs/archive/Home.java — פתיחה דרך VIEW ושיתוף SEND של XML או VCF, כולל onNewIntent. זיהוי לפי תוכן, אישור החלפה, מד התקדמות, ביטול ופירוט תקלות ללא תוכן ההודעות.
- app/src/main/java/il/co/londkirs/archive/SmsXml.java ו־ReaderCore.java באותה תיקייה — קריאה במנות, דילוג על נתוני מדיה, פענוח ישויות ומטמון מוגבל של מזהים. שומרים על הפרדת שולחים ועל חסימת DTD.
- app/src/main/java/il/co/londkirs/archive/Vault.java — חיווי שלב התאמת שמות ושמירת העסקה האטומית.
- app/build.gradle — גרסה 1.1. בדיקות tests/CheckReader.java ו־tests/LargeBackup.java עברו ב־JVM עם ‎-Xmx16m, כולל XML בגודל 48,354,625 בתים עם 100,000 הודעות ונתוני MMS ו־VCF בגודל 10,800,000 בתים עם 100,000 כרטיסים. הבדיקות נוגעות לקורא בלבד. פתיחה ממנהל קבצים וקובץ המשתמש טרם נבדקו במכשיר.

## 1.2 · 2026-12-15
- app/src/main/java/il/co/londkirs/archive/Home.java — loadFile מפריד העתקה ממקור חיצוני, פענוח מקומי ויצירת שיחות. selfTest מייצר 10,000 הודעות מלאכותיות, קורא אותן דרך FileProvider ומשתמש במסד בזיכרון בלבד.
- באותה תיקייה ImportSource.java — ניסיון חוזר מהתחלה עם מתאר קובץ ומנות קטנות, בדיקת גודל מדווח, מחיקת העותק הזמני בסיום ושמירה על קובץ המקור. Trace.java — דוח שלבים וקודי מערכת ללא נתיבים, שמות קבצים או תוכן אישי. Vault.java — ספירת רשומות מדויקת ותמיכה במסד נפרד לבדיקה.
- app/build.gradle — גרסה 1.2. בדיקות JVM עם 16MB עברו ב־tests/ProviderTest.java כולל קריאות מקוטעות, EIO זמני ומתמשך, קובץ קצר, ביטול, כשלי פתיחה וכתיבה וסינון פרטים. tests/CheckReader.java ו־tests/LargeBackup.java עברו. בדיקת כרטיס הזיכרון והמכשיר בפועל טרם בוצעה.

## 1.3 · 2026-12-15
- app/src/main/java/il/co/londkirs/archive/Home.java ו־Vault.java באותה תיקייה — פתיחה ישירה לקריאה בלבד ומסד בזיכרון, ללא העתקת הקובץ או שמירה של הודעות ואנשי קשר. מחיקת מסד קודם רק בבחירה מפורשת.
- Backups.java — בחירת תיקייה עם הרשאת קריאה מתמשכת, חיפוש ומיון שבעה אופנים. נשמרים רק URI התיקייה והמיון.
- ImportSource.java ו־Trace.java — קריאה רציפה ומצב התאוששות אופציונלי ל־SMS שלמים אם הקריאה נעצרת. אין לחבר רשומות דרך אזור שלא נקרא.
- SharePipe.java ו־app/src/main/AndroidManifest.xml — שיתוף שיחה מהזיכרון דרך צינור קריאה עם הרשאה מוגבלת. app/build.gradle — גרסה 1.3.
- בדיקות JVM ב־tests/ProviderTest.java עם שגיאת EIO מדומה במיקום 495616, דילוג על 512 בתים והצגת 29991 מתוך 30000 הודעות שלמות. נבדקו גם מקור ללא דילוג, ביטול, קלט קצר, CheckReader ו־LargeBackup. טרם נבדקו מכשיר Android וכרטיס המשתמש.

## 1.4 · 2026-12-15
- app/src/main/AndroidManifest.xml ו־app/src/main/java/il/co/londkirs/archive/Home.java — הרשאה אופציונלית לקריאת שמות אנשי הקשר, רענון ידני, מסנני שולח וחיפוש מדויק.
- Vault.java באותה תיקייה — matchDevice משייך בזיכרון בלבד שם חד־משמעי מהטלפון למספר קיים, בעדיפות על VCF ושם ה־XML. אין שינוי של רשומות במכשיר או איחוד בין מספרים שונים.
- Search.java — סינון לפי כתובת השולח גם בתוצאות חיפוש, התאמת מספר מנורמל מלא, מזהה שולח מלא, מילה או ביטוי בגבולות מילים. app/build.gradle גרסה 1.4.
- tests/SearchTest.java ו־tests/search_sql.py — 216 הרצות שאילתות SQLite ובדיקות סינון, שמות, מילות חיפוש ומספרים. CheckReader, ProviderTest ו־LargeBackup עברו. ההרשאה וקריאת אנשי קשר במכשיר טרם נבדקו בפועל.
