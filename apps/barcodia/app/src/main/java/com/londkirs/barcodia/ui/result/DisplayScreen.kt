package com.londkirs.barcodia.ui.result

import android.app.Activity
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.core.BarcodeStyle
import com.londkirs.barcodia.core.ContentParser
import com.londkirs.barcodia.model.BarcodeType
import com.londkirs.barcodia.model.HistoryItem
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.components.BarcodeCard
import com.londkirs.barcodia.ui.components.rememberBarcodeBitmap

/** Full-screen, max-brightness presentation — for letting another device scan the code from this screen. */
@Composable
fun DisplayScreen(vm: AppViewModel, item: HistoryItem) {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = (context as? Activity)?.window
        val old = window?.attributes?.screenBrightness ?: WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window?.let { w ->
            w.attributes = w.attributes.apply { screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_FULL }
            w.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
        onDispose {
            window?.let { w ->
                w.attributes = w.attributes.apply { screenBrightness = old }
                w.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            }
        }
    }
    val type = if (item.type.canCreate) item.type else BarcodeType.QR_CODE
    val style = if (vm.creator.type == type && item.source == com.londkirs.barcodia.model.ItemSource.CREATED) vm.creator.style else BarcodeStyle()
    val rendered = rememberBarcodeBitmap(type, item.text, style, 1200)
    val headline = ContentParser.parse(item.text, item.type).headline
    Box(Modifier.fillMaxSize().background(Color.White)) {
        Column(
            Modifier.fillMaxSize().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            BarcodeCard(rendered, "ברקוד להצגה", modifier = Modifier.fillMaxWidth(), maxWidth = 520)
            Spacer(Modifier.height(20.dp))
            Text(
                item.note.ifBlank { headline },
                color = Color(0xFF171B22),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.widthIn(max = 520.dp),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "הבהירות הוגברה כדי שיהיה קל לסרוק מהמסך",
                color = Color(0xFF5A606C),
                style = MaterialTheme.typography.bodySmall,
            )
        }
        IconButton(
            onClick = { vm.pop() },
            modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp),
        ) { Icon(Icons.Filled.Close, contentDescription = "סגירה", tint = Color(0xFF171B22)) }
    }
}
