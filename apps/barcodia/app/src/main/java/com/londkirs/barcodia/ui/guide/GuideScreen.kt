package com.londkirs.barcodia.ui.guide

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.model.BarcodeCategory
import com.londkirs.barcodia.model.BarcodeType
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Overlay
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.IconBadge
import com.londkirs.barcodia.ui.components.SectionTitle
import com.londkirs.barcodia.ui.components.typeIcon

private data class Step(val icon: ImageVector, val title: String, val text: String)

private val steps = listOf(
    Step(Icons.Filled.QrCodeScanner, "סריקה", "פתחו את לשונית \"סריקה\" וכוונו את המצלמה לברקוד. אין צורך ללחוץ — הזיהוי אוטומטי, ותקבלו רטט קצר כשהקוד נקרא."),
    Step(Icons.Filled.Bolt, "סריקה מכל מקום", "\"ברקוד אופליין\" נפתחת ישר למצלמה. אפשר גם לסרוק מהווידג'ט במסך הבית, מכפתור \"סריקת ברקוד\" במרכז ההתראות, או בלחיצה ארוכה על סמל האפליקציה. מוסיפים אותם בהגדרות › גישה מהירה."),
    Step(Icons.Filled.PhotoLibrary, "סריקה מתמונה", "יש לכם צילום מסך או תמונה עם ברקוד? הקישו \"מתמונה\" ובחרו אותה. אפשר גם לשתף תמונה מכל אפליקציה אחרת אל \"ברקוד אופליין\"."),
    Step(Icons.Filled.BurstMode, "סריקה רציפה", "צריכים לסרוק הרבה פריטים? הפעילו \"רציפה\". כל ברקוד חדש נאסף לרשימה, ובסוף אפשר להעתיק, לשתף או לייצא את כולם."),
    Step(Icons.Filled.AddCircle, "יצירה", "בלשונית \"יצירה\" בוחרים מה לקודד (קישור, Wi‑Fi, איש קשר ועוד), בוחרים סוג ברקוד וממלאים את הפרטים. התצוגה המקדימה מתעדכנת מיד."),
    Step(Icons.Filled.Share, "שיתוף וייצוא", "שתפו כתמונה, כטקסט, כקובץ PDF או כקובץ וקטורי SVG להדפסה חדה. אפשר גם לשמור בגלריה, להעתיק ללוח, להדפיס או להציג במסך מלא."),
    Step(Icons.Filled.History, "היסטוריה", "כל מה שסרקתם ויצרתם נשמר במכשיר. אפשר לחפש, לסמן כמועדף, להוסיף הערה ולייצא לקובץ CSV שנפתח באקסל."),
)

private val tips = listOf(
    Icons.Filled.Lightbulb to "תאורה טובה עושה את רוב העבודה. בחושך, הדליקו את הפנס.",
    Icons.Filled.CenterFocusStrong to "החזיקו את הטלפון יציב, במרחק של 10–30 ס״מ. הקישו על המסך כדי למקד.",
    Icons.Filled.FlashOn to "השתקפות על אריזה מבריקה? הטו מעט את הטלפון כדי להיפטר מהבוהק.",
    Icons.Filled.QrCodeScanner to "ברקוד קטן או רחוק? הגדילו עם הזום או בצביטה, או הקישו פעמיים על המסך.",
)

private val faq = listOf(
    "האם האפליקציה צריכה אינטרנט?" to "לא. \"ברקוד אופליין\" עובדת אופליין לחלוטין, ואין לה בכלל הרשאת אינטרנט. הסריקה, היצירה וההיסטוריה מתבצעות במכשיר בלבד. רק פעולות שתבחרו בהן, כמו פתיחת קישור בדפדפן, עוברות לאפליקציה אחרת.",
    "יש לי טלפון מקשים — איך משתמשים?" to "האפליקציה עובדת מלא בלי מסך מגע. החיצים עוברים בין הכפתורים, ומקש האישור לוחץ. קיצורים: 1 סריקה, 2 יצירה, 3 היסטוריה, 4 מדריך, 5 סריקה מתמונה, 9 הגדרות, 0 רשימת כל המקשים. בסורק: 6 פנס, 7 רציפה, 8 החלפת מצלמה, * ו־# זום. במסך תוצאה: 1 פעולה, 2 העתקה, 3 שיתוף, 4 מועדף, 5 מסך מלא. המקש הימני העליון חוזר, והשמאלי העליון פותח את רשימת המקשים.",
    "אילו סוגי תוכן אפשר לשים בברקוד?" to "הנפוצים: קישור, טקסט, רשת Wi‑Fi, איש קשר, וואטסאפ, טלפון, SMS, אימייל, מיקום ואירוע ביומן. ועוד: פרופיל ברשת חברתית, אפליקציה בחנות, מספר מוצר, תשלום בקריפטו, העברה בנקאית אירופית (SEPA) ותמונה זעירה. כולם נמצאים בלשונית יצירה, הנפוצים ראשונים.",
    "אפשר לשים תמונה בברקוד?" to "רק תמונה זעירה. ברקוד QR מחזיק לכל היותר כ־3KB, ולכן התמונה מוקטנת לכ־50×50 פיקסלים ומוטמעת בתוכו, בלי אינטרנט. ‏\"ברקוד אופליין\" מציג אותה בסריקה, אבל סורקים אחרים עשויים להציג רק טקסט. לתמונה באיכות מלאה, שימו בברקוד קישור לתמונה.",
    "מה ההבדל בין ברקוד קווי לדו־ממדי?" to "ברקוד קווי (כמו זה שעל מוצרים בסופר) מחזיק בעיקר מספרים, ובדרך כלל עד כמה עשרות תווים. ברקוד דו־ממדי (כמו QR) מחזיק אלפי תווים, כולל עברית, ונקרא מכל כיוון.",
    "איזה ברקוד כדאי ליצור?" to "לרוב השימושים — QR. למוצר שיימכר בחנות — EAN‑13 (את המספר מקבלים מ־GS1). למשלוחים ולמלאי — קוד 128. לכרטיס כניסה שיוצג במסך — QR או Aztec.",
    "מה זו ספרת ביקורת?" to "בברקודי מוצר (EAN ו־UPC) הספרה האחרונה מחושבת מהספרות האחרות, כדי לזהות טעויות קריאה. האפליקציה מחשבת אותה בשבילכם אוטומטית ומתריעה אם הזנתם ספרה שגויה.",
    "מה זה \"תיקון שגיאות\"?" to "ב־QR, ב־Aztec וב־PDF417 נשמר מידע עודף, כך שגם אם חלק מהקוד פגום הוא עדיין נקרא. רמה גבוהה יותר עמידה יותר, אבל הקוד צפוף יותר.",
    "האפליקציה זיהתה משהו שאינו ברקוד — מה עושים?" to "כברירת מחדל האפליקציה מזהה רק את הסוגים הנפוצים, רק בתוך המסגרת, וברקוד קווי נקלט רק אחרי שנקרא זהה פעמיים. אם הפעלתם סוגים נוספים או \"סריקה מעמיקה\", כבו אותם בהגדרות › סריקה. הכפתור \"נפוצים (מומלץ)\" מחזיר את ברירת המחדל.",
    "למה הברקוד שלי לא נסרק?" to "מקמו את הברקוד בתוך המסגרת. בדקו שיש ניגודיות טובה (כהה על בהיר) ושהשוליים סביב הקוד לא נחתכו. אם זה סוג נדיר (למשל ITF, ‏Codabar או DataBar), הפעילו אותו בהגדרות › סוגי ברקוד לזיהוי.",
    "איך שומרים ומעבירים את ההיסטוריה?" to "בלשונית ההיסטוריה › תפריט › ייצוא לקובץ CSV. הקובץ נפתח באקסל, ב־Google Sheets או בכל גיליון אלקטרוני.",
)

@Composable
fun GuideScreen(vm: AppViewModel) {
    Scaffold(topBar = { AppTopBar("מדריך והסברים") }) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            // Hero
            Box(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp))
                    .background(Brush.linearGradient(listOf(Color(0xFF1F6FEB), Color(0xFF0A3FA8))))
                    .padding(20.dp),
            ) {
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.WifiOff, null, tint = Color.White)
                        Spacer(Modifier.size(8.dp))
                        Text("100% אופליין · 100% פרטי", color = Color.White, style = MaterialTheme.typography.labelLarge)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("ברוכים הבאים ל\"ברקוד אופליין\"", color = Color.White, style = MaterialTheme.typography.headlineSmall)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "סורקים, יוצרים ומשתפים כל סוג של ברקוד — בלי אינטרנט, בלי פרסומות ובלי לשלוח מידע לאף אחד.",
                        color = Color.White.copy(alpha = 0.92f),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                    Spacer(Modifier.height(12.dp))
                    OutlinedButton(
                        onClick = { vm.push(Overlay.Onboarding) },
                        colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                        border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.7f)),
                    ) {
                        Icon(Icons.Filled.Slideshow, null); Spacer(Modifier.size(8.dp)); Text("הצגת ההדרכה מחדש")
                    }
                }
            }

            Spacer(Modifier.height(12.dp))
            SectionTitle("איך משתמשים")
            steps.forEachIndexed { i, s ->
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                        IconBadge(s.icon)
                        Spacer(Modifier.size(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("${i + 1}. ${s.title}", style = MaterialTheme.typography.titleMedium)
                            Text(s.text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            SectionTitle("טיפים לסריקה מוצלחת")
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                Column(Modifier.padding(14.dp)) {
                    tips.forEach { (icon, text) ->
                        Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(icon, null, tint = MaterialTheme.colorScheme.onTertiaryContainer)
                            Spacer(Modifier.size(12.dp))
                            Text(text, color = MaterialTheme.colorScheme.onTertiaryContainer, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
            SectionTitle("כל סוגי הברקודים (${BarcodeType.entries.size})")
            Text(
                "האפליקציה קוראת את כל ${BarcodeType.entries.size} הסוגים ויוצרת ${BarcodeType.creatable.size} מהם. הקישו על סוג כדי לקרוא עליו ולראות דוגמה.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            BarcodeCategory.entries.forEach { cat ->
                Spacer(Modifier.height(10.dp))
                Text(cat.label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(cat.explain, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    val list = BarcodeType.entries.filter { it.category == cat }
                    list.forEachIndexed { i, t ->
                        Row(
                            Modifier.fillMaxWidth().clickable(onClickLabel = "פרטים על ${t.hebName}") { vm.push(Overlay.TypeInfo(t)) }
                                .padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            IconBadge(typeIcon(t), size = 38)
                            Spacer(Modifier.size(12.dp))
                            Column(Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(t.hebName, style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.size(8.dp))
                                    Text(
                                        if (t.canCreate) "סריקה ויצירה" else "סריקה",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (t.canCreate) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                                Text(t.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                        }
                        if (i < list.lastIndex) HorizontalDivider(Modifier.padding(horizontal = 14.dp), color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionTitle("שאלות נפוצות")
            faq.forEach { (q, a) -> FaqItem(q, a) }

            Spacer(Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth().clickable { vm.push(Overlay.About) },
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Filled.Shield)
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("פרטיות ואודות", style = MaterialTheme.typography.titleMedium)
                        Text("גרסה, רישיונות ומה האפליקציה עושה עם המידע", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null)
                }
            }
            Spacer(Modifier.height(28.dp))
        }
    }
}

@Composable
private fun FaqItem(q: String, a: String) {
    var open by rememberSaveable(q) { mutableStateOf(false) }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp).animateContentSize(),
    ) {
        Column(
            Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "סגירת התשובה" else "הצגת התשובה") { open = !open }.padding(14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(q, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f).semantics { heading() })
                Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
            }
            if (open) {
                Spacer(Modifier.height(6.dp))
                Text(a, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
