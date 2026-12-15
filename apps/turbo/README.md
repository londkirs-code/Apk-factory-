# טורבו לאנדרואיד

זוהי תיקיית המקור הקבועה של טורבו במאגר APK Factory. כל עדכון מתחיל מהגרסה האחרונה של `apps/turbo` בענף main.

[הורדת הגרסה האחרונה שנבנתה בהצלחה](https://github.com/londkirs-code/Apk-factory-/raw/refs/heads/main/downloads/turbo/app.apk) · [יומן שינויים](CHANGELOG.md) · [היסטוריית בניות](https://github.com/londkirs-code/Apk-factory-/actions/workflows/build-apk.yml)

## איפה עורכים

| נושא | קובץ |
| --- | --- |
| מסכים, עיצוב, ניווט, מדריך והרשאות | [Home.java](app/src/main/java/il/co/londkirs/turbo/Home.java) |
| איורי ההיכרות, לפי סדר משמאל לימין | [intro.webp](app/src/main/res/drawable-nodpi/intro.webp) |
| מנוע הבוסט, מצב הזיכרון והרשאות | [Core.java](app/src/main/java/il/co/londkirs/turbo/Core.java) |
| סריקה, כפילויות, הגנות וסל | [Fileset.java](app/src/main/java/il/co/londkirs/turbo/Fileset.java) |
| ניטור וכללים | [Monitor.java](app/src/main/java/il/co/londkirs/turbo/Monitor.java) |
| הרשאות ורכיבי מערכת | [AndroidManifest.xml](app/src/main/AndroidManifest.xml) |
| גרסה ותלויות | [app/build.gradle](app/build.gradle) |
| בדיקות | [InterfaceTest.java](app/src/test/java/il/co/londkirs/turbo/InterfaceTest.java) · [FileTest.java](app/src/test/java/il/co/londkirs/turbo/FileTest.java) |

## עדכון

1. עורכים בתיקייה זו, מעדכנים את versionName ואת CHANGELOG.md ושומרים יחד. שומרים על מזהה החבילה il.co.londkirs.turbo ועל מפתח החתימה הקיים.
2. דחיפה ל־main מפעילה את בניית APK Factory. התהליך מעלה את versionCode, מריץ בדיקות, בונה ובודק את התאמת החתימה לפני פרסום.
3. בודקים שהקומיט ב־[פרטי ההורדה](../../downloads/turbo/README.md) תואם לשינוי. מתקינים מעל הגרסה הקודמת. הסרה עלולה למחוק את הסל הפרטי.
4. לבדיקה חוזרת של מסכי ההיכרות במכשיר קיים נכנסים להגדרות ובוחרים במדריך הפעלה. מומלץ לבדוק גם סירוב להרשאות, מצב כהה, חיפוש בזמן טעינה, בחירת קבצים ושחזור קובץ בדיקה מהסל.

## גרסה 2.0

מנוע הבוסט נמצא ב־Engine.java, הגנת פעילות ב־Guard.java, דגימות ומדדים ב־Journal.java, קידוד ותמונות ב־MediaTools.java ואימות גיבויים ועדכונים ב־SettingsIO.java. כל המחלקות בתיקייה [turbo](app/src/main/java/il/co/londkirs/turbo). בדיקת גרסה ידנית קוראת את downloads/turbo מהמאגר הציבורי. שיתוף דוח וגיבוי מבוצעים ביוזמת המשתמש.
