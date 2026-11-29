package com.londkirs.barcodia.ui.guide

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.IconBadge
import com.londkirs.barcodia.ui.components.SectionTitle

@Composable
fun AboutScreen(vm: AppViewModel) {
    val context = LocalContext.current
    val version = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: ""
    Scaffold(topBar = { AppTopBar("פרטיות ואודות", onBack = { vm.pop() }) }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 18.dp).navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(Modifier.height(12.dp))
            IconBadge(Icons.Filled.QrCode2, size = 88)
            Spacer(Modifier.height(12.dp))
            Text("ברקוד אופליין", style = MaterialTheme.typography.headlineSmall)
            Text("גרסה $version", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(16.dp))
            Block(
                "מה חדש",
                "חדש בעדכון הזה: תמיכה מלאה בטלפון מקשים — קיצורים על מקשי הספרות ועל מקשי הפעולה (0 מציג את כולם), והדגשה ברורה של הכפתור שעליו עומדים. \n\nקודם לכן: סוגי תוכן נוספים (רשת חברתית, אפליקציה בחנות, תשלום בקריפטו, העברה בנקאית SEPA ותמונה זעירה), מסודרים מהנפוצים לפחות נפוצים; המצלמה נכבית כשנכנסים להגדרות. \n\nקודם לכן: שם חדש — \"ברקוד אופליין\" — וסמל חדש; זיהוי מדויק הרבה יותר (רק בתוך המסגרת, רק סוגים נפוצים כברירת מחדל, ואימות כפול לברקודים קוויים); " +
                    "בחירת מסך הפתיחה; פעולה אוטומטית אחרי סריקה לכל סוג תוכן; שמירת צילום של כל ברקוד שנסרק; תבנית וואטסאפ, " +
                    "וכל סוגי התוכן מוצגים יחד במסך היצירה. הכול נשלט מההגדרות.\n\nקודם לכן: פתיחה ישירה למצלמה, וידג'טים וכפתור במרכז ההתראות.\n\nבגרסה הראשונה: סריקה חיה ומתמונה של 20 סוגי ברקוד, יצירה של 13 סוגים עם תבניות (קישור, Wi‑Fi, איש קשר, " +
                    "אימייל, SMS, טלפון, מיקום, אירוע ומספר מוצר), עיצוב צבעים וכיתוב, שיתוף כתמונה, טקסט, PDF ו־SVG, " +
                    "היסטוריה עם חיפוש ומועדפים, סריקה רציפה, ומדריך מלא בעברית.",
            )
            Block(
                "פרטיות",
                "\"ברקוד אופליין\" בנויה לעבוד בלי אינטרנט. באפליקציה אין הרשאת אינטרנט, אין פרסומות, אין מעקב ואין חשבון משתמש. " +
                    "התמונות מהמצלמה מעובדות בזיכרון ולא נשמרות. ההיסטוריה וההגדרות נשמרות רק בזיכרון הפרטי של האפליקציה במכשיר, " +
                    "ונמחקות כשמסירים את האפליקציה.",
            )
            Block(
                "הרשאות",
                "מצלמה — לסריקה חיה בלבד.\nרטט — לאישור קצר כשברקוד מזוהה.\n" +
                    "אחסון (רק באנדרואיד 9 ומטה) — לשמירת תמונת ברקוד בגלריה.\n" +
                    "בחירת תמונה מהגלריה נעשית דרך בורר התמונות של המערכת, בלי גישה לכל התמונות.",
            )
            Block(
                "איך זה עובד",
                "הזיהוי מתבצע במכשיר באמצעות zxing-cpp, מנוע קוד פתוח מהיר, והיצירה באמצעות ZXing. " +
                    "שניהם כלולים בתוך האפליקציה ופועלים בלי חיבור לרשת.",
            )
            Block(
                "רישיונות קוד פתוח",
                "ZXing — Apache License 2.0\nzxing-cpp — Apache License 2.0\nAndroidX, Jetpack Compose ו־CameraX — Apache License 2.0",
            )
            Text(
                "נבנה ב־APK Factory",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(vertical = 20.dp),
            )
        }
    }
}

@Composable
private fun Block(title: String, text: String) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp),
    ) {
        Column(Modifier.padding(14.dp)) {
            SectionTitle(title)
            Text(text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
