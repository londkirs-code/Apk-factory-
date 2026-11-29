package com.londkirs.barcodia.ui.create

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CurrencyBitcoin
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Image
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.launch
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Event
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Numbers
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.londkirs.barcodia.core.BarcodeGenerator
import com.londkirs.barcodia.core.BarcodeValidator
import com.londkirs.barcodia.core.ContentBuilder
import com.londkirs.barcodia.core.ContentTemplate
import com.londkirs.barcodia.core.EcLevel
import com.londkirs.barcodia.core.FieldKind
import com.londkirs.barcodia.core.FieldSpec
import com.londkirs.barcodia.core.Prepared
import com.londkirs.barcodia.model.BarcodeCategory
import com.londkirs.barcodia.model.BarcodeType
import com.londkirs.barcodia.model.HistoryItem
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Overlay
import com.londkirs.barcodia.ui.components.AppTopBar
import com.londkirs.barcodia.ui.components.BarcodeCard
import com.londkirs.barcodia.ui.components.IconBadge
import com.londkirs.barcodia.ui.components.Rendered
import com.londkirs.barcodia.ui.components.SectionTitle
import com.londkirs.barcodia.ui.components.ShareSheet
import com.londkirs.barcodia.ui.components.rememberBarcodeBitmap
import com.londkirs.barcodia.ui.components.typeIcon
import java.text.DateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

fun templateIcon(t: ContentTemplate): ImageVector = when (t) {
    ContentTemplate.TEXT -> Icons.Filled.TextFields
    ContentTemplate.URL -> Icons.Filled.Link
    ContentTemplate.WIFI -> Icons.Filled.Wifi
    ContentTemplate.CONTACT -> Icons.Filled.Person
    ContentTemplate.EMAIL -> Icons.Filled.Email
    ContentTemplate.SMS -> Icons.Filled.Sms
    ContentTemplate.PHONE -> Icons.Filled.Phone
    ContentTemplate.GEO -> Icons.Filled.Place
    ContentTemplate.EVENT -> Icons.Filled.Event
    ContentTemplate.WHATSAPP -> Icons.AutoMirrored.Filled.Chat
    ContentTemplate.NUMBER -> Icons.Filled.Numbers
    ContentTemplate.SOCIAL -> Icons.Filled.Groups
    ContentTemplate.APP -> Icons.Filled.Apps
    ContentTemplate.CRYPTO -> Icons.Filled.CurrencyBitcoin
    ContentTemplate.BANK -> Icons.Filled.AccountBalance
    ContentTemplate.IMAGE -> Icons.Filled.Image
}

private val ColorPresets = listOf(
    Color(0xFF000000) to "שחור",
    Color(0xFF1F2937) to "אפור כהה",
    Color(0xFF0A3FA8) to "כחול",
    Color(0xFF0B6E4F) to "ירוק",
    Color(0xFF7A1FA2) to "סגול",
    Color(0xFFB42318) to "אדום",
    Color(0xFF8A4B00) to "חום",
)
private val BgPresets = listOf(
    Color(0xFFFFFFFF) to "לבן",
    Color(0xFFFFF8E7) to "שמנת",
    Color(0xFFEAF2FF) to "תכלת",
    Color(0xFFE8F8F0) to "מנטה",
    Color(0xFFFDEDEF) to "ורוד",
    Color(0xFFF1F1F1) to "אפור בהיר",
)

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun CreateScreen(vm: AppViewModel) {
    val state = vm.creator
    val built = remember(state.template, state.values) { ContentBuilder.build(state.template, state.values) }
    val prepared: Prepared = remember(built, state.type) {
        if (built.content == null) Prepared(null, built.error) else BarcodeValidator.prepare(state.type, built.content)
    }
    val rendered = rememberBarcodeBitmap(state.type, prepared.content, state.style, 900)
    var showTypes by remember { mutableStateOf(false) }
    var showShare by remember { mutableStateOf(false) }
    var designOpen by rememberSaveable { mutableStateOf(false) }
    var savedFor by remember { mutableStateOf<String?>(null) }
    val ready = prepared.content != null && rendered is Rendered.Ok

    fun save(): HistoryItem? {
        val c = prepared.content ?: return null
        val item = vm.saveCreated(c)
        savedFor = c
        return item
    }

    // Keypad shortcuts: 6 = share, 7 = full screen.
    androidx.compose.runtime.LaunchedEffect(vm.requestCreateShare) {
        if (vm.requestCreateShare) {
            vm.requestCreateShare = false
            if (ready) { save(); showShare = true } else vm.toast("יש להזין תוכן לפני השיתוף")
        }
    }
    androidx.compose.runtime.LaunchedEffect(vm.requestCreateFullscreen) {
        if (vm.requestCreateFullscreen) {
            vm.requestCreateFullscreen = false
            if (ready) save()?.let { vm.push(Overlay.Display(it)) } else vm.toast("יש להזין תוכן לפני ההצגה")
        }
    }

    Scaffold(
        topBar = {
            AppTopBar(
                title = "יצירת ברקוד",
                actions = {
                    IconButton(onClick = { vm.resetCreator(); savedFor = null }) {
                        Icon(Icons.Filled.Refresh, contentDescription = "התחלה מחדש")
                    }
                    IconButton(onClick = { vm.push(Overlay.TypeInfo(state.type)) }) {
                        Icon(Icons.AutoMirrored.Filled.HelpOutline, contentDescription = "הסבר על ${state.type.hebName}")
                    }
                },
            )
        },
        bottomBar = {
            Surface(tonalElevation = 3.dp, shadowElevation = 8.dp) {
                Row(
                    Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Button(
                        onClick = { save(); showShare = true },
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
                        enabled = ready,
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) {
                        Icon(Icons.Filled.Share, null); Spacer(Modifier.size(8.dp)); Text("שיתוף", maxLines = 1)
                    }
                    OutlinedButton(
                        onClick = { save()?.let { vm.push(Overlay.Display(it)) } },
                        enabled = ready,
                        modifier = Modifier.weight(1f).height(54.dp),
                    ) {
                        Text("מסך מלא", maxLines = 1)
                    }
                    val isSaved = savedFor != null && savedFor == prepared.content
                    FilledTonalButton(
                        onClick = { if (save() != null) vm.toast("נשמר בהיסטוריה") },
                        enabled = ready && !isSaved,
                        modifier = Modifier.height(54.dp).semantics { contentDescription = if (isSaved) "נשמר" else "שמירה בהיסטוריה" },
                    ) {
                        Icon(if (isSaved) Icons.Filled.Check else Icons.Filled.Bookmark, null)
                    }
                }
            }
        },
    ) { pad ->
        Column(
            Modifier.fillMaxSize().padding(pad).imePadding().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp),
        ) {
            SectionTitle("1. מה תרצו לקודד?")
            // All content types visible at once (no hidden sideways scrolling).
            var showMore by rememberSaveable { mutableStateOf(!state.template.common) }
            FlowRow(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (if (showMore || !state.template.common) ContentTemplate.entries else ContentTemplate.commonOnes).forEach { t ->
                    FilterChip(
                        selected = state.template == t,
                        onClick = { vm.setTemplate(t) },
                        label = { Text(t.label) },
                        leadingIcon = { Icon(templateIcon(t), null, Modifier.size(18.dp)) },
                    )
                }
                if (!(showMore || !state.template.common)) {
                    androidx.compose.material3.AssistChip(
                        onClick = { showMore = true },
                        label = { Text("עוד ${ContentTemplate.moreOnes.size} סוגים…") },
                        leadingIcon = { Icon(Icons.Filled.ExpandMore, null, Modifier.size(18.dp)) },
                    )
                }
            }
            Text(
                state.template.description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )

            Spacer(Modifier.height(10.dp))
            SectionTitle("2. סוג הברקוד")
            Card(
                onClick = { showTypes = true },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
                modifier = Modifier.fillMaxWidth().semantics { contentDescription = "סוג הברקוד: ${state.type.hebName}. הקישו כדי להחליף" },
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(typeIcon(state.type))
                    Spacer(Modifier.size(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(state.type.hebName, style = MaterialTheme.typography.titleMedium)
                        Text(state.type.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Icon(Icons.Filled.SwapVert, contentDescription = null)
                }
            }

            Spacer(Modifier.height(10.dp))
            SectionTitle("3. התוכן")
            if (state.type.category == BarcodeCategory.LINEAR && state.type.inputHint.isNotEmpty()) {
                HintBox(state.type.inputHint)
                Spacer(Modifier.height(8.dp))
            }
            state.template.fields.forEach { f ->
                FieldInput(f, state.values[f.key].orEmpty(), state.values) { vm.setValue(f.key, it) }
                Spacer(Modifier.height(10.dp))
            }

            // Validation feedback
            // Don't nag before the user has typed anything: the preview already explains what to do.
            val untouched = state.template.fields.filter { it.required }.all { state.values[it.key].isNullOrBlank() }
            val msg = if (untouched) null else prepared.error ?: (rendered as? Rendered.Failed)?.message?.takeIf { it.isNotEmpty() }
            AnimatedVisibility(visible = msg != null || prepared.note != null) {
                StatusBox(error = msg, note = prepared.note)
            }

            Spacer(Modifier.height(8.dp))
            SectionTitle("תצוגה מקדימה")
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                BarcodeCard(
                    rendered,
                    description = "תצוגה מקדימה של ${state.type.hebName}",
                    onClick = if (ready) ({ save()?.let { vm.push(Overlay.Display(it)) } }) else null,
                )
            }
            if (ready) {
                Text(
                    "${state.type.hebName} · ${prepared.content!!.toByteArray().size} בתים",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                )
            }

            Spacer(Modifier.height(14.dp))
            DesignSection(vm, designOpen) { designOpen = !designOpen }
            Spacer(Modifier.height(24.dp))
        }
    }

    if (showTypes) {
        TypePickerSheet(
            current = state.type,
            template = state.template,
            onPick = { vm.setType(it); showTypes = false },
            onInfo = { showTypes = false; vm.push(Overlay.TypeInfo(it)) },
            onDismiss = { showTypes = false },
        )
    }
    if (showShare && prepared.content != null) {
        ShareSheet(
            type = state.type,
            content = prepared.content,
            style = state.style,
            title = state.style.caption.ifBlank { state.template.label },
            onDismiss = { showShare = false },
            onFullscreen = {
                showShare = false
                save()?.let { vm.push(Overlay.Display(it)) }
            },
        )
    }
}

@Composable
private fun HintBox(text: String) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.Info, null, tint = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.size(20.dp))
        Spacer(Modifier.size(10.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
    }
}

@Composable
private fun StatusBox(error: String?, note: String?) {
    val isError = error != null
    val bg = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer
    val fg = if (isError) MaterialTheme.colorScheme.onErrorContainer else MaterialTheme.colorScheme.onTertiaryContainer
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).clip(RoundedCornerShape(14.dp)).background(bg).padding(12.dp)
            .semantics(mergeDescendants = true) { },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(if (isError) Icons.Filled.ErrorOutline else Icons.Filled.CheckCircle, null, tint = fg)
        Spacer(Modifier.size(10.dp))
        Text(error ?: note.orEmpty(), color = fg, style = MaterialTheme.typography.bodyMedium)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FieldInput(f: FieldSpec, value: String, all: Map<String, String>, onChange: (String) -> Unit) {
    when (f.kind) {
        FieldKind.SWITCH -> Row(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Switch) { onChange((value != "true").toString()) }
                .padding(vertical = 6.dp, horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(f.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            Switch(checked = value == "true", onCheckedChange = null)
        }
        FieldKind.CHOICE -> Column {
            Text(f.label, style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(bottom = 4.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                f.options.forEach { (key, label) ->
                    FilterChip(selected = value == key, onClick = { onChange(key) }, label = { Text(label) })
                }
            }
        }
        FieldKind.DATETIME -> DateTimeField(f, value, onChange)
        FieldKind.IMAGE -> ImageField(value, onChange)
        FieldKind.PASSWORD -> {
            if (all["enc"] == "nopass") return
            var visible by remember { mutableStateOf(false) }
            OutlinedTextField(
                value = value, onValueChange = onChange,
                label = { Text(f.label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                trailingIcon = {
                    IconButton(onClick = { visible = !visible }) {
                        Icon(
                            if (visible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                            contentDescription = if (visible) "הסתרת הסיסמה" else "הצגת הסיסמה",
                        )
                    }
                },
            )
        }
        else -> {
            val kb = when (f.kind) {
                FieldKind.URL -> KeyboardOptions(keyboardType = KeyboardType.Uri)
                FieldKind.EMAIL -> KeyboardOptions(keyboardType = KeyboardType.Email)
                FieldKind.PHONE -> KeyboardOptions(keyboardType = KeyboardType.Phone)
                FieldKind.NUMBER -> KeyboardOptions(keyboardType = KeyboardType.Number)
                FieldKind.DECIMAL -> KeyboardOptions(keyboardType = KeyboardType.Decimal)
                else -> KeyboardOptions(capitalization = KeyboardCapitalization.Sentences)
            }
            OutlinedTextField(
                value = value,
                onValueChange = onChange,
                label = { Text(if (f.required) "${f.label} *" else f.label) },
                placeholder = if (f.hint.isNotEmpty()) ({ Text(f.hint) }) else null,
                singleLine = f.kind != FieldKind.MULTILINE,
                minLines = if (f.kind == FieldKind.MULTILINE) 3 else 1,
                maxLines = if (f.kind == FieldKind.MULTILINE) 8 else 1,
                keyboardOptions = kb,
                modifier = Modifier.fillMaxWidth(),
                supportingText = if (f.kind == FieldKind.MULTILINE && value.isNotEmpty()) ({ Text("${value.length} תווים") }) else null,
            )
        }
    }
}

/** Picks a photo and shrinks it until it fits inside a barcode as a data URI. */
@Composable
private fun ImageField(value: String, onChange: (String) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var working by remember { mutableStateOf(false) }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val picker = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            working = true
            scope.launch {
                val result = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                    com.londkirs.barcodia.core.ScanEngine.loadBitmap(context, uri, 512)?.let { com.londkirs.barcodia.core.ImageEmbed.toDataUri(it) }
                }
                working = false
                if (result != null) onChange(result) else com.londkirs.barcodia.core.ShareHelper.toast(context, "לא הצלחנו לפתוח את התמונה")
            }
        }
    }
    val preview = remember(value) {
        com.londkirs.barcodia.core.ContentParser.embeddedImage(value)?.let { android.graphics.BitmapFactory.decodeByteArray(it, 0, it.size) }
    }
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            if (preview != null) {
                androidx.compose.foundation.Image(
                    preview.asImageBitmap(), "התמונה שתוטמע",
                    modifier = Modifier.size(72.dp).clip(RoundedCornerShape(12.dp)),
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                )
                Spacer(Modifier.size(12.dp))
            }
            Column(Modifier.weight(1f)) {
                Text(if (preview == null) "לא נבחרה תמונה" else "התמונה מוכנה · ${value.length} תווים", style = MaterialTheme.typography.bodyLarge)
                Text(
                    "התמונה תוקטן מאוד (בערך 50×50) כדי להיכנס לברקוד. אפליקציית \"ברקוד אופליין\" מציגה אותה בסריקה; " +
                        "אפליקציות אחרות עשויות להציג רק טקסט. לתמונה באיכות מלאה — שתפו קישור לתמונה.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        FilledTonalButton(
            onClick = {
                picker.launch(androidx.activity.result.PickVisualMediaRequest(androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia.ImageOnly))
            },
            enabled = !working,
            modifier = Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp).fillMaxWidth(),
        ) { Text(if (working) "מעבד…" else if (preview == null) "בחירת תמונה" else "החלפת תמונה") }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DateTimeField(f: FieldSpec, value: String, onChange: (String) -> Unit) {
    val ms = value.toLongOrNull()
    var pickDate by remember { mutableStateOf(false) }
    var pickTime by remember { mutableStateOf<Long?>(null) }
    val label = ms?.let { DateFormat.getDateTimeInstance(DateFormat.FULL, DateFormat.SHORT, Locale("iw")).format(Date(it)) } ?: "לא נבחר"
    Card(
        onClick = { pickDate = true },
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().semantics { contentDescription = "${f.label}: $label. הקישו כדי לשנות" },
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Schedule, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text(if (f.required) "${f.label} *" else f.label, style = MaterialTheme.typography.labelLarge)
                Text(label, style = MaterialTheme.typography.bodyLarge)
            }
            if (!f.required && ms != null) TextButton(onClick = { onChange("") }) { Text("ניקוי") }
        }
    }
    if (pickDate) {
        val cal = Calendar.getInstance().apply { timeInMillis = ms ?: System.currentTimeMillis() }
        // DatePicker works in UTC midnight values.
        val utc = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            clear(); set(cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH))
        }
        val dateState = rememberDatePickerState(initialSelectedDateMillis = utc.timeInMillis)
        DatePickerDialog(
            onDismissRequest = { pickDate = false },
            confirmButton = {
                TextButton(onClick = { pickDate = false; pickTime = dateState.selectedDateMillis ?: utc.timeInMillis }) { Text("המשך לשעה") }
            },
            dismissButton = { TextButton(onClick = { pickDate = false }) { Text("ביטול") } },
        ) { DatePicker(state = dateState) }
    }
    pickTime?.let { dayUtc ->
        val cal = Calendar.getInstance().apply { timeInMillis = ms ?: System.currentTimeMillis() }
        val timeState = rememberTimePickerState(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), is24Hour = true)
        AlertDialog(
            onDismissRequest = { pickTime = null },
            title = { Text("בחירת שעה") },
            text = { Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) { TimePicker(state = timeState) } },
            confirmButton = {
                TextButton(onClick = {
                    val u = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply { timeInMillis = dayUtc }
                    val local = Calendar.getInstance().apply {
                        clear()
                        set(u.get(Calendar.YEAR), u.get(Calendar.MONTH), u.get(Calendar.DAY_OF_MONTH), timeState.hour, timeState.minute)
                    }
                    onChange(local.timeInMillis.toString())
                    pickTime = null
                }) { Text("אישור") }
            },
            dismissButton = { TextButton(onClick = { pickTime = null }) { Text("ביטול") } },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TypePickerSheet(
    current: BarcodeType,
    template: ContentTemplate,
    onPick: (BarcodeType) -> Unit,
    onInfo: (BarcodeType) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = sheet) {
        LazyColumn(Modifier.fillMaxWidth().navigationBarsPadding(), contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 24.dp)) {
            item {
                Column(Modifier.padding(horizontal = 20.dp)) {
                    Text("בחירת סוג ברקוד", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "לא בטוחים? QR מתאים כמעט לכל דבר. למוצרים בחנות — EAN‑13. למשלוחים ומלאי — קוד 128.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp, bottom = 8.dp),
                    )
                }
            }
            BarcodeCategory.entries.forEach { cat ->
                val list = BarcodeType.creatable.filter { it.category == cat }
                if (list.isEmpty()) return@forEach
                item(key = "h_${cat.name}") {
                    Text(
                        cat.label, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp),
                    )
                }
                items(list, key = { it.name }) { t ->
                    val selected = t == current
                    val incompatible = template.matrixOnly && t.category == BarcodeCategory.LINEAR
                    Row(
                        Modifier.fillMaxWidth()
                            .clickable { onPick(t) }
                            .semantics { this.selected = selected; role = Role.RadioButton }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(
                            typeIcon(t),
                            bg = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                            tint = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Spacer(Modifier.size(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(t.hebName, style = MaterialTheme.typography.titleMedium, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium)
                            Text(t.summary, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (incompatible) {
                                Text(
                                    "ברקוד קווי לא מתאים ל\"${template.label}\" — יעבור לתבנית מספר",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.tertiary,
                                )
                            }
                        }
                        IconButton(onClick = { onInfo(t) }) { Icon(Icons.Filled.Info, contentDescription = "הסבר על ${t.hebName}") }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DesignSection(vm: AppViewModel, open: Boolean, onToggle: () -> Unit) {
    val state = vm.creator
    val style = state.style
    val type = state.type
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        modifier = Modifier.fillMaxWidth().animateContentSize(),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(onClickLabel = if (open) "סגירת אפשרויות העיצוב" else "פתיחת אפשרויות העיצוב") { onToggle() }
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Filled.Palette, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.size(12.dp))
            Column(Modifier.weight(1f)) {
                Text("עיצוב והתאמה", style = MaterialTheme.typography.titleMedium)
                Text("צבעים, שוליים, רמת תיקון שגיאות וכיתוב", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(if (open) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, null)
        }
        if (open) {
            Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp)) {
                HorizontalDivider(Modifier.padding(bottom = 12.dp))
                Text("צבע הברקוד", style = MaterialTheme.typography.labelLarge)
                ColorRow(ColorPresets, style.foreground) { vm.setStyle(style.copy(foreground = it)) }
                Spacer(Modifier.height(10.dp))
                Text("צבע הרקע", style = MaterialTheme.typography.labelLarge)
                ColorRow(BgPresets, style.background) { vm.setStyle(style.copy(background = it)) }
                val ratio = BarcodeGenerator.contrastRatio(style.foreground, style.background)
                if (ratio < 4.5) {
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Warning, null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.size(6.dp))
                        Text(
                            "ניגודיות נמוכה — ייתכן שסורקים יתקשו לקרוא. מומלץ ברקוד כהה על רקע בהיר.",
                            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                TextButton(onClick = { vm.setStyle(style.copy(foreground = Color.Black.toArgb(), background = Color.White.toArgb())) }) {
                    Text("איפוס לשחור על לבן")
                }

                if (type == BarcodeType.QR_CODE || type == BarcodeType.AZTEC || type == BarcodeType.PDF_417) {
                    Spacer(Modifier.height(8.dp))
                    Text("רמת תיקון שגיאות", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        EcLevel.entries.forEach { ec ->
                            FilterChip(
                                selected = style.ecLevel == ec,
                                onClick = { vm.setStyle(style.copy(ecLevel = ec)) },
                                label = { Text(ec.label) },
                                leadingIcon = if (style.ecLevel == ec) ({ Icon(Icons.Filled.Check, null, Modifier.size(FilterChipDefaults.IconSize)) }) else null,
                            )
                        }
                    }
                    Text(style.ecLevel.explain, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Spacer(Modifier.height(12.dp))
                Text("שוליים (אזור שקט): ${style.margin}", style = MaterialTheme.typography.labelLarge)
                Slider(
                    value = style.margin.toFloat(),
                    onValueChange = { vm.setStyle(style.copy(margin = it.toInt())) },
                    valueRange = 0f..10f, steps = 9,
                    modifier = Modifier.semantics { contentDescription = "שוליים ${style.margin}" },
                )
                Text(
                    "שוליים ריקים סביב הקוד עוזרים לסורק לזהות אותו. מומלץ לא לרדת מ־2.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (type.category != BarcodeCategory.LINEAR && type != BarcodeType.PDF_417) {
                    Spacer(Modifier.height(8.dp))
                    SwitchRow("נקודות עגולות", "מראה רך ומודרני. נתמך ברוב הסורקים", style.roundedModules) {
                        vm.setStyle(style.copy(roundedModules = it))
                    }
                }
                if (type.category == BarcodeCategory.LINEAR) {
                    Spacer(Modifier.height(8.dp))
                    SwitchRow("הצגת המספר מתחת לפסים", "כך אפשר להקליד את הקוד ידנית אם הסריקה נכשלת", style.showText) {
                        vm.setStyle(style.copy(showText = it))
                    }
                }
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(
                    value = style.caption,
                    onValueChange = { vm.setStyle(style.copy(caption = it.take(60))) },
                    label = { Text("כיתוב מתחת לברקוד (רשות)") },
                    placeholder = { Text("למשל: סרקו לתפריט") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Switch) { onChange(!checked) }.padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.size(8.dp))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun ColorRow(presets: List<Pair<Color, String>>, selected: Int, onPick: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        presets.forEach { (c, name) ->
            val isSel = c.toArgb() == selected
            Box(
                Modifier.size(44.dp).clip(CircleShape).background(c)
                    .border(
                        if (isSel) BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
                        else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        CircleShape,
                    )
                    .clickable(role = Role.RadioButton) { onPick(c.toArgb()) }
                    .semantics { contentDescription = name; this.selected = isSel },
                contentAlignment = Alignment.Center,
            ) {
                if (isSel) Icon(
                    Icons.Filled.Check, null,
                    tint = if (c.red * 0.299f + c.green * 0.587f + c.blue * 0.114f < 0.5f) Color.White else Color.Black,
                )
            }
        }
    }
}
