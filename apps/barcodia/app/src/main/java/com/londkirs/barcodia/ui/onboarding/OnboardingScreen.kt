package com.londkirs.barcodia.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.ui.AppViewModel
import kotlinx.coroutines.launch

private data class Page(val icon: ImageVector, val title: String, val text: String)

private val pages = listOf(
    Page(Icons.Filled.QrCodeScanner, "סורקים כל ברקוד", "QR, ברקודים של מוצרים, PDF417, Data Matrix ועוד — 20 סוגים. מכוונים את המצלמה והזיהוי מתבצע מעצמו. אפשר לסרוק גם מתמונה."),
    Page(Icons.Filled.QrCode2, "יוצרים בקלות", "קישור, רשת Wi‑Fi, איש קשר, אירוע, מיקום או מספר מוצר — ממלאים כמה שדות ומקבלים ברקוד מוכן, בצבעים ובסגנון שבחרתם."),
    Page(Icons.Filled.Share, "משתפים איך שרוצים", "כתמונה, כטקסט, כ־PDF או כקובץ וקטורי להדפסה. שומרים בגלריה, מדפיסים או מציגים במסך מלא לסריקה."),
    Page(Icons.Filled.WifiOff, "אופליין ופרטי לגמרי", "לאפליקציה אין בכלל הרשאת אינטרנט. כל מה שסורקים ויוצרים נשאר רק אצלכם במכשיר."),
)

@Composable
fun OnboardingScreen(vm: AppViewModel) {
    val pager = rememberPagerState { pages.size }
    val scope = rememberCoroutineScope()
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = { vm.finishOnboarding() }) { Text("דילוג") }
            }
            HorizontalPager(state = pager, modifier = Modifier.weight(1f)) { i ->
                val p = pages[i]
                Column(
                    Modifier.fillMaxSize().padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Box(
                        Modifier.size(160.dp).background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(48.dp)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(p.icon, null, tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(84.dp))
                    }
                    Spacer(Modifier.height(36.dp))
                    Text(p.title, style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
                    Spacer(Modifier.height(14.dp))
                    Text(
                        p.text,
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.widthIn(max = 420.dp),
                    )
                }
            }
            Row(
                Modifier.fillMaxWidth().padding(vertical = 12.dp).semantics { contentDescription = "עמוד ${pager.currentPage + 1} מתוך ${pages.size}" },
                horizontalArrangement = Arrangement.Center,
            ) {
                repeat(pages.size) { i ->
                    val selected = pager.currentPage == i
                    val w by animateDpAsState(if (selected) 28.dp else 10.dp, label = "dot")
                    val c by animateColorAsState(
                        if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant, label = "dotc",
                    )
                    Box(Modifier.padding(4.dp).height(10.dp).width(w).background(c, CircleShape))
                }
            }
            val last = pager.currentPage == pages.lastIndex
            Button(
                onClick = { if (last) vm.finishOnboarding() else scope.launch { pager.animateScrollToPage(pager.currentPage + 1) } },
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp).height(56.dp),
            ) { Text(if (last) "מתחילים" else "הבא", style = MaterialTheme.typography.titleMedium) }
        }
    }
}
