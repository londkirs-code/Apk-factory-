package com.londkirs.barcodia.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.TextSnippet
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DirectionsCar
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.QrCode2
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.EventAvailable
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.londkirs.barcodia.core.BarcodeGenerator
import com.londkirs.barcodia.core.BarcodeStyle
import com.londkirs.barcodia.core.ContentAction
import com.londkirs.barcodia.core.ContentKind
import com.londkirs.barcodia.core.ShareHelper
import com.londkirs.barcodia.model.BarcodeCategory
import com.londkirs.barcodia.model.BarcodeType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

fun typeIcon(type: BarcodeType): ImageVector =
    if (type.category == BarcodeCategory.LINEAR) Icons.Filled.ViewWeek else Icons.Filled.QrCode2

fun kindIcon(kind: ContentKind): ImageVector = when (kind) {
    ContentKind.URL -> Icons.Filled.Link
    ContentKind.WIFI -> Icons.Filled.Wifi
    ContentKind.CONTACT -> Icons.Filled.Person
    ContentKind.EMAIL -> Icons.Filled.Email
    ContentKind.SMS -> Icons.Filled.Sms
    ContentKind.PHONE -> Icons.Filled.Phone
    ContentKind.GEO -> Icons.Filled.Place
    ContentKind.EVENT -> Icons.Filled.Event
    ContentKind.PRODUCT -> Icons.Filled.ShoppingCart
    ContentKind.ISBN -> Icons.Filled.AutoStories
    ContentKind.VIN -> Icons.Filled.DirectionsCar
    ContentKind.NUMBER -> Icons.Filled.Numbers
    ContentKind.TEXT -> Icons.Filled.TextFields
    ContentKind.CRYPTO -> Icons.Filled.CurrencyBitcoin
    ContentKind.PAYMENT -> Icons.Filled.AccountBalance
    ContentKind.IMAGE -> Icons.Filled.Image
}

fun actionIcon(a: ContentAction): ImageVector = when (a) {
    is ContentAction.OpenUrl -> Icons.AutoMirrored.Filled.OpenInNew
    is ContentAction.Dial -> Icons.Filled.Phone
    is ContentAction.Sms -> Icons.Filled.Sms
    is ContentAction.Email -> Icons.Filled.Email
    is ContentAction.AddContact -> Icons.Filled.PersonAdd
    is ContentAction.Wifi -> Icons.Filled.Wifi
    is ContentAction.CopyPassword -> Icons.Filled.Key
    is ContentAction.CopyValue -> Icons.Filled.ContentCopy
    is ContentAction.AddEvent -> Icons.Filled.EventAvailable
    is ContentAction.OpenMap -> Icons.Filled.Map
    is ContentAction.WebSearch -> Icons.Filled.Search
}

/** Loads the stored camera photo of a scanned item (null when there is none). */
@Composable
fun rememberScanPhoto(id: Long, version: Int, maxSide: Int = 1400): Bitmap? {
    val context = LocalContext.current
    val state by produceState<Bitmap?>(null, id, version, maxSide) {
        value = withContext(Dispatchers.IO) { com.londkirs.barcodia.core.PhotoStore.load(context, id, maxSide) }
    }
    return state
}

sealed class Rendered {
    data object Loading : Rendered()
    data class Ok(val bitmap: Bitmap) : Rendered()
    data class Failed(val message: String) : Rendered()
}

@Composable
fun rememberBarcodeBitmap(type: BarcodeType, content: String?, style: BarcodeStyle, width: Int = 1024): Rendered {
    val state by produceState<Rendered>(Rendered.Loading, type, content, style, width) {
        value = if (content.isNullOrEmpty()) Rendered.Failed("") else withContext(Dispatchers.Default) {
            try {
                Rendered.Ok(BarcodeGenerator.render(type, content, style, width))
            } catch (e: Exception) {
                Rendered.Failed(e.message ?: "שגיאה ביצירת הברקוד")
            }
        }
    }
    return state
}

/** Displays a barcode bitmap with crisp (nearest-neighbour) scaling inside a white rounded card. */
@Composable
fun BarcodeCard(rendered: Rendered, description: String, modifier: Modifier = Modifier, maxWidth: Int = 340, onClick: (() -> Unit)? = null) {
    Surface(
        modifier = modifier.widthIn(max = maxWidth.dp),
        shape = RoundedCornerShape(24.dp),
        color = Color.White,
        shadowElevation = 2.dp,
        tonalElevation = 0.dp,
    ) {
        Box(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 120.dp)
                .then(if (onClick != null) Modifier.clickable(onClickLabel = "הצגה במסך מלא") { onClick() } else Modifier)
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            when (rendered) {
                is Rendered.Loading -> CircularProgressIndicator(Modifier.size(32.dp))
                is Rendered.Ok -> Image(
                    bitmap = rendered.bitmap.asImageBitmap(),
                    contentDescription = description,
                    modifier = Modifier.fillMaxWidth(),
                    contentScale = ContentScale.FillWidth,
                    filterQuality = FilterQuality.None,
                )
                is Rendered.Failed -> Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(12.dp)) {
                    Icon(Icons.Filled.ErrorOutline, contentDescription = null, tint = Color(0xFFBA1A1A), modifier = Modifier.size(36.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        rendered.message.ifEmpty { "הזינו תוכן כדי לראות תצוגה מקדימה" },
                        color = Color(0xFF444A56), textAlign = TextAlign.Center,
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(title: String, onBack: (() -> Unit)? = null, actions: @Composable () -> Unit = {}) {
    TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.semantics { heading() }) },
        navigationIcon = {
            if (onBack != null) IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "חזרה")
            }
        },
        actions = { actions() },
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    )
}

@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = modifier.padding(top = 8.dp, bottom = 6.dp).semantics { heading() },
    )
}

@Composable
fun IconBadge(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onPrimaryContainer, bg: Color = MaterialTheme.colorScheme.primaryContainer, size: Int = 44) {
    Box(
        Modifier.size(size.dp).clip(CircleShape).background(bg),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size((size * 0.55).dp)) }
}

@Composable
fun ConfirmDialog(title: String, text: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Text(text) },
        confirmButton = { TextButton(onClick = { onConfirm(); onDismiss() }) { Text(confirm) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("ביטול") } },
    )
}

@Composable
fun InfoDialog(title: String, text: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = { Column(Modifier.verticalScroll(rememberScrollState())) { Text(text, style = MaterialTheme.typography.bodyMedium) } },
        confirmButton = { TextButton(onClick = onDismiss) { Text("הבנתי") } },
    )
}

private data class ShareOption(val label: String, val icon: ImageVector, val run: () -> Unit)

/**
 * Bottom sheet with every way to share / export a barcode:
 * image, text, PDF, SVG, gallery, clipboard (image + text), print and full-screen display.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ShareSheet(
    type: BarcodeType,
    content: String,
    style: BarcodeStyle,
    title: String,
    onDismiss: () -> Unit,
    onFullscreen: (() -> Unit)?,
    onShared: () -> Unit = {},
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val rendered = rememberBarcodeBitmap(type, content, style, 1200)
    val bitmap = (rendered as? Rendered.Ok)?.bitmap
    val base = title.ifBlank { type.title }

    fun save(bmp: Bitmap) {
        val ok = ShareHelper.saveToGallery(context, bmp, base)
        ShareHelper.toast(context, if (ok) "נשמר בגלריה (תמונות › Barcode Offline)" else "השמירה נכשלה")
        if (ok) onShared()
    }

    val storagePermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted && bitmap != null) save(bitmap) else if (!granted) ShareHelper.toast(context, "נדרשת הרשאת אחסון כדי לשמור בגלריה")
    }

    val options = remember(bitmap, content) {
        buildList {
            if (bitmap != null) {
                add(ShareOption("שיתוף תמונה", Icons.Filled.Image) { ShareHelper.shareImage(context, bitmap, base); onShared() })
            }
            add(ShareOption("שיתוף טקסט", Icons.AutoMirrored.Filled.TextSnippet) { ShareHelper.shareText(context, content); onShared() })
            if (bitmap != null) {
                add(ShareOption("שמירה בגלריה", Icons.Filled.Download) {
                    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                    ) storagePermission.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE) else save(bitmap)
                })
                add(ShareOption("קובץ PDF", Icons.Filled.PictureAsPdf) {
                    ShareHelper.sharePdf(context, bitmap, base, title.ifBlank { type.hebName }, content); onShared()
                })
                add(ShareOption("קובץ וקטורי SVG", Icons.Filled.Code) {
                    runCatching { ShareHelper.shareSvg(context, BarcodeGenerator.toSvg(type, content, style), base); onShared() }
                })
                add(ShareOption("העתקת תמונה", Icons.Filled.ContentCopy) { ShareHelper.copyImage(context, bitmap, base) })
                add(ShareOption("הדפסה", Icons.Filled.Print) { ShareHelper.print(context, bitmap, base) })
            }
            add(ShareOption("העתקת טקסט", Icons.Filled.ContentCopy) { ShareHelper.copyText(context, content) })
            if (onFullscreen != null) add(ShareOption("מסך מלא", Icons.Filled.Fullscreen) { onFullscreen() })
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).navigationBarsPadding()) {
            Text("שיתוף וייצוא", style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
            Text(
                "בחרו איך לשלוח או לשמור את הברקוד. הכול נוצר במכשיר, בלי אינטרנט.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp, bottom = 16.dp),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                maxItemsInEachRow = 4,
                modifier = Modifier.fillMaxWidth(),
            ) {
                options.forEach { opt ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { opt.run() }
                            .padding(vertical = 10.dp)
                            .semantics(mergeDescendants = true) { contentDescription = opt.label },
                    ) {
                        IconBadge(opt.icon, size = 52)
                        Spacer(Modifier.size(6.dp))
                        Text(opt.label, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center, maxLines = 2)
                    }
                }
                // Fill the last row so items keep equal widths.
                repeat((4 - options.size % 4) % 4) { Spacer(Modifier.weight(1f)) }
            }
            Spacer(Modifier.size(20.dp))
        }
    }
}

@Composable
fun KeyValueRow(label: String, value: String, modifier: Modifier = Modifier) {
    Row(modifier.fillMaxWidth().padding(vertical = 6.dp).semantics(mergeDescendants = true) {}, verticalAlignment = Alignment.Top) {
        Text(
            label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(110.dp),
        )
        Text(value, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
    }
}
