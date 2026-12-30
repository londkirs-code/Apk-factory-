# הפעלת כניסה וסנכרון ב-Firebase

פרויקט: `mazkirut-ac8f2`. עושים את זה פעם אחת, בערך 10 דקות.

## 1. טביעת האצבע של מפתח החתימה
Firebase Console ← ⚙️ Project settings ← General ← האפליקציה `com.londkirs.mazkirut` ← **Add fingerprint**. מוסיפים את שתיהן:

- SHA-1: `4B:40:86:6E:A0:51:3B:A2:D5:59:E0:74:8B:65:2F:5E:6A:69:4B:BF`
- SHA-256: `5C:53:56:16:2C:02:40:E5:C8:B3:3C:53:D2:49:DE:DE:C3:3C:25:AE:F1:7B:DE:EE:01:1C:2C:3F:83:6E:E8:71`

(זה המפתח הקבוע של APK Factory שחותם את כל הגרסאות.)

## 2. כניסה עם Google
Build ← **Authentication** ← Get started ← Sign-in method ← **Google** ← Enable ← בוחרים מייל תמיכה ← Save.

## 3. מסד הנתונים
Build ← **Firestore Database** ← Create database ← מיקום `me-west1` (תל אביב; אי אפשר לשנות אחר כך) ← Production mode.
אחר כך בלשונית **Rules** מדביקים את התוכן של `firestore.rules` מהתיקייה הזו ← Publish.

## 4. קובץ ההגדרות החדש
אחרי שלבים 1 ו-2, מורידים שוב את `google-services.json` (Project settings ← האפליקציה ← הורדה)
ומחליפים את `apps/mazkirut/app/google-services.json`. בקובץ החדש יופיע `oauth_client`, ובלעדיו האפליקציה כותבת "הכניסה עוד לא הוגדרה".

אחרי הבנייה הבאה: הגדרות ← חשבון וסנכרון ← כניסה עם Google.
