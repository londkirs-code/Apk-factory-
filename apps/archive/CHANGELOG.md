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
