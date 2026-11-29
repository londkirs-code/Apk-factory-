package com.londkirs.barcodia.ui.scan

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.BurstMode
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.FlashOff
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.NoPhotography
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.londkirs.barcodia.core.Feedback
import com.londkirs.barcodia.core.ScanEngine
import com.londkirs.barcodia.core.ShareHelper
import com.londkirs.barcodia.data.AppSettings
import com.londkirs.barcodia.model.BarcodeCategory
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Overlay
import com.londkirs.barcodia.ui.theme.ScanAccent
import kotlinx.coroutines.delay

@Composable
fun ScanScreen(vm: AppViewModel, settings: AppSettings, paused: Boolean) {
    val context = LocalContext.current
    val activity = context as? Activity
    var granted by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    var askedOnce by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        granted = it
        askedOnce = true
    }
    val pickImage = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) vm.scanImage(uri)
    }
    // Re-check permission when returning from system settings.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, e ->
            if (e == Lifecycle.Event.ON_RESUME) {
                granted = ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }
    val openGallery = { pickImage.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }

    // Open straight into the camera: ask for permission automatically the first time the scanner is visible.
    LaunchedEffect(paused, granted) {
        if (!granted && !paused && !vm.cameraAutoAsked) {
            vm.cameraAutoAsked = true
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }
    LaunchedEffect(vm.requestGallery, paused) {
        if (vm.requestGallery && !paused) {
            vm.requestGallery = false
            openGallery()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        if (granted) {
            LiveScanner(vm, settings, paused, openGallery)
        } else {
            val permanentlyDenied = askedOnce && activity != null &&
                !ActivityCompat.shouldShowRequestPermissionRationale(activity, Manifest.permission.CAMERA)
            PermissionPanel(
                permanentlyDenied = permanentlyDenied,
                onRequest = {
                    if (permanentlyDenied) {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null)),
                        )
                    } else permissionLauncher.launch(Manifest.permission.CAMERA)
                },
                onGallery = openGallery,
                onHelp = { vm.tab = com.londkirs.barcodia.ui.Tab.GUIDE },
            )
        }
    }
}

@Composable
private fun PermissionPanel(permanentlyDenied: Boolean, onRequest: () -> Unit, onGallery: () -> Unit, onHelp: () -> Unit) {
    Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().padding(28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                Modifier.size(112.dp).background(MaterialTheme.colorScheme.primaryContainer, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    if (permanentlyDenied) Icons.Filled.NoPhotography else Icons.Filled.CameraAlt, null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.size(56.dp),
                )
            }
            Spacer(Modifier.height(24.dp))
            Text("כדי לסרוק צריך גישה למצלמה", style = MaterialTheme.typography.headlineSmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(12.dp))
            Text(
                if (permanentlyDenied)
                    "הגישה למצלמה נחסמה. אפשר לאשר אותה בהגדרות האפליקציה › הרשאות › מצלמה."
                else
                    "התמונה מעובדת רק במכשיר שלכם. האפליקציה לא מחוברת לאינטרנט, ושום דבר לא נשלח החוצה.",
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.widthIn(max = 420.dp),
            )
            Spacer(Modifier.height(28.dp))
            Button(onClick = onRequest, modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).height(56.dp)) {
                Text(if (permanentlyDenied) "פתיחת הגדרות ההרשאות" else "אישור גישה למצלמה")
            }
            Spacer(Modifier.height(12.dp))
            OutlinedButton(onClick = onGallery, modifier = Modifier.fillMaxWidth().widthIn(max = 360.dp).height(56.dp)) {
                Icon(Icons.Filled.PhotoLibrary, null)
                Spacer(Modifier.size(8.dp))
                Text("סריקה מתמונה בגלריה")
            }
            Spacer(Modifier.height(8.dp))
            androidx.compose.material3.TextButton(onClick = onHelp) { Text("איך זה עובד?") }
        }
    }
}

@Composable
private fun LiveScanner(vm: AppViewModel, settings: AppSettings, paused: Boolean, openGallery: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val feedback = remember { Feedback(context) }
    DisposableEffect(Unit) { onDispose { feedback.release() } }

    val engine = remember(settings.enabledFormats, settings.tryHarder) { ScanEngine(settings.enabledFormats, settings.tryHarder) }
    val controls = remember { CameraControls() }
    // Held in the ViewModel so keypad shortcuts (6 torch, 8 camera, * / # zoom) can drive them.
    var torch by vm::torch
    var zoom by vm::zoom
    var front by vm::frontCamera
    // Kept in the ViewModel so the same code is not re-read the moment the camera restarts.
    var lastText by vm::lastScanText
    var lastTime by vm::lastScanTime
    // The camera is fully released while settings or a result are open; when it comes back,
    // a code that is still in view counts as "already seen" until it leaves the frame.
    LaunchedEffect(paused) { if (!paused) lastTime = System.currentTimeMillis() }
    var pendingText by remember { mutableStateOf("") }
    var pendingTime by remember { mutableLongStateOf(0L) }
    var flash by remember { mutableStateOf(false) }
    var announce by remember { mutableStateOf("") }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }

    // Keep the screen awake while the scanner is open, if enabled.
    DisposableEffect(settings.keepScreenOn) {
        val window = (context as? Activity)?.window
        if (settings.keepScreenOn) window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        onDispose { window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
    }
    LaunchedEffect(flash) { if (flash) { delay(350); flash = false } }
    LaunchedEffect(focusPoint) { if (focusPoint != null) { delay(900); focusPoint = null } }

    Box(Modifier.fillMaxSize()) {
        if (!paused) CameraPreview(
            engine = engine,
            active = !paused,
            torch = torch,
            zoom = zoom,
            frontCamera = front,
            controls = controls,
            onZoomChange = { zoom = it },
            onFocusTap = { x, y -> focusPoint = Offset(x, y) },
            frameOnly = settings.frameOnly,
            capturePhoto = settings.saveScanPhoto && settings.saveHistory,
            onHits = { hits, photo ->
                val now = System.currentTimeMillis()
                // Prefer 2D codes (strong error correction) over linear ones in the same frame.
                val hit = hits.firstOrNull { it.type.category != BarcodeCategory.LINEAR } ?: hits.first()
                // Debounce identical codes so the same barcode is not handled repeatedly.
                val window = if (vm.continuous) 2500L else 1500L
                if (hit.text == lastText && now - lastTime < window) {
                    lastTime = now
                    return@CameraPreview
                }
                if (!vm.continuous && vm.overlays.isNotEmpty()) return@CameraPreview
                // Linear barcodes must be read identically twice in a row before they count.
                if (settings.confirmLinear && hit.type.category == BarcodeCategory.LINEAR) {
                    if (pendingText != hit.text || now - pendingTime > 1200L) {
                        pendingText = hit.text; pendingTime = now
                        return@CameraPreview
                    }
                }
                pendingText = ""
                lastText = hit.text; lastTime = now
                feedback.onDetected(settings.vibrate, settings.beep)
                if (settings.autoCopy) ShareHelper.copyText(context, hit.text)
                flash = true
                announce = "נסרק ${hit.type.hebName}"
                view.announceForAccessibility(announce + ": " + hit.text.take(80))
                if (vm.continuous) hits.forEach { vm.onLiveScan(it, photo) } else vm.onLiveScan(hit, photo)
            },
            modifier = Modifier.fillMaxSize(),
        )

        ViewfinderOverlay(flash = flash, focusPoint = focusPoint, continuous = vm.continuous)

        // Top bar: help + settings + mode
        Row(
            Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.45f)) {
                Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CameraAlt, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text(
                        if (vm.continuous) "סריקה רציפה" else "סריקה",
                        color = Color.White, style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            RoundButton(Icons.AutoMirrored.Filled.HelpOutline, "עזרה בסריקה") { vm.tab = com.londkirs.barcodia.ui.Tab.GUIDE }
            Spacer(Modifier.size(8.dp))
            RoundButton(Icons.Filled.Settings, "הגדרות") { vm.push(Overlay.Settings) }
        }

        Column(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            val hint = when {
                controls.error != null -> controls.error!!
                vm.busy -> "מחפש ברקוד בתמונה…"
                vm.continuous -> "סריקה רציפה: כל ברקוד חדש נאסף לרשימה"
                settings.frameOnly -> "מקמו את הברקוד בתוך המסגרת — הסריקה אוטומטית"
                else -> "כוונו את המצלמה לברקוד — הסריקה אוטומטית"
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = Color.Black.copy(alpha = 0.55f),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            ) {
                Text(
                    hint, color = Color.White, textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                )
            }
            if (com.londkirs.barcodia.ui.keys.Keypad.isKeypadDevice(androidx.compose.ui.platform.LocalConfiguration.current)) {
                Spacer(Modifier.height(8.dp))
                Surface(shape = RoundedCornerShape(50), color = Color.Black.copy(alpha = 0.55f)) {
                    Text(
                        "6 פנס · 7 רציפה · 5 מתמונה · * # זום · 0 כל המקשים",
                        color = Color.White, style = MaterialTheme.typography.labelMedium,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
            Spacer(Modifier.height(14.dp))

            // Zoom
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 36.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { zoom = (zoom - 0.1f).coerceAtLeast(0f) }) {
                    Icon(Icons.Filled.ZoomOut, "הקטנת זום", tint = Color.White)
                }
                Slider(
                    value = zoom,
                    onValueChange = { zoom = it },
                    modifier = Modifier.weight(1f).semantics { stateDescription = "זום ${(zoom * 100).toInt()} אחוז" },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f),
                    ),
                )
                IconButton(onClick = { zoom = (zoom + 0.1f).coerceAtMost(1f) }) {
                    Icon(Icons.Filled.ZoomIn, "הגדלת זום", tint = Color.White)
                }
            }
            Spacer(Modifier.height(6.dp))

            val big = settings.largeControls
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                LabeledRoundButton(Icons.Filled.PhotoLibrary, "מתמונה", big) { openGallery() }
                LabeledRoundButton(
                    if (torch) Icons.Filled.FlashOn else Icons.Filled.FlashOff,
                    if (torch) "פנס דולק" else "פנס",
                    big,
                    enabled = controls.hasFlash,
                    selected = torch,
                ) { torch = !torch }
                Box {
                    BadgedBox(badge = { if (vm.batch.isNotEmpty()) Badge { Text(vm.batch.size.toString()) } }) {
                        LabeledRoundButton(
                            Icons.Filled.BurstMode,
                            if (vm.continuous) "רציפה: פועל" else "רציפה",
                            big,
                            selected = vm.continuous,
                        ) {
                            vm.continuous = !vm.continuous
                            ShareHelper.toast(context, if (vm.continuous) "סריקה רציפה הופעלה" else "סריקה רציפה כובתה")
                        }
                    }
                }
                LabeledRoundButton(Icons.Filled.Cameraswitch, "החלפת מצלמה", big) { front = !front; torch = false }
            }
            AnimatedVisibility(visible = vm.continuous && vm.batch.isNotEmpty(), enter = fadeIn(), exit = fadeOut()) {
                FilledTonalButton(onClick = { vm.push(Overlay.Batch) }, modifier = Modifier.padding(top = 12.dp)) {
                    Text("הצגת ${vm.batch.size} הברקודים שנאספו")
                }
            }
        }
    }
}

@Composable
private fun RoundButton(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    IconButton(
        onClick = onClick,
        colors = IconButtonDefaults.iconButtonColors(containerColor = Color.Black.copy(alpha = 0.45f), contentColor = Color.White),
    ) { Icon(icon, contentDescription = label) }
}

@Composable
private fun LabeledRoundButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    big: Boolean,
    enabled: Boolean = true,
    selected: Boolean = false,
    onClick: () -> Unit,
) {
    val size = if (big) 68.dp else 56.dp
    // The whole control (circle + label) is one large touch target.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .clip(RoundedCornerShape(18.dp))
            .clickable(enabled = enabled, role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .semantics(mergeDescendants = true) { stateDescription = if (selected) "פעיל" else "כבוי" }
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Box(
            Modifier.size(size).clip(CircleShape).background(
                when {
                    !enabled -> Color.Black.copy(alpha = 0.3f)
                    selected -> Color.White
                    else -> Color.Black.copy(alpha = 0.5f)
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                icon, contentDescription = null,
                tint = when {
                    !enabled -> Color.White.copy(alpha = 0.35f)
                    selected -> Color.Black
                    else -> Color.White
                },
                modifier = Modifier.size(if (big) 32.dp else 26.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun ViewfinderOverlay(flash: Boolean, focusPoint: Offset?, continuous: Boolean) {
    val transition = rememberInfiniteTransition(label = "scanline")
    val progress by transition.animateFloat(
        initialValue = 0f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Reverse),
        label = "line",
    )
    Box(Modifier.fillMaxSize()) {
        Canvas(
            Modifier.fillMaxSize().graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
        ) {
            val side = minOf(size.width * 0.74f, size.height * 0.46f)
            val left = (size.width - side) / 2f
            val top = (size.height - side) / 2f
            val frame = Rect(left, top, left + side, top + side)
            val radius = 28.dp.toPx()
            // Dim everything outside the frame.
            drawRect(Color.Black.copy(alpha = 0.42f))
            drawRoundRect(
                color = Color.Transparent,
                topLeft = frame.topLeft,
                size = Size(side, side),
                cornerRadius = CornerRadius(radius),
                blendMode = BlendMode.Clear,
            )
            val accent = if (flash) ScanAccent else Color.White
            val stroke = 5.dp.toPx()
            val len = side * 0.16f
            val path = Path().apply {
                // four rounded corners
                moveTo(frame.left, frame.top + len); lineTo(frame.left, frame.top + radius)
                quadraticBezierTo(frame.left, frame.top, frame.left + radius, frame.top); lineTo(frame.left + len, frame.top)
                moveTo(frame.right - len, frame.top); lineTo(frame.right - radius, frame.top)
                quadraticBezierTo(frame.right, frame.top, frame.right, frame.top + radius); lineTo(frame.right, frame.top + len)
                moveTo(frame.right, frame.bottom - len); lineTo(frame.right, frame.bottom - radius)
                quadraticBezierTo(frame.right, frame.bottom, frame.right - radius, frame.bottom); lineTo(frame.right - len, frame.bottom)
                moveTo(frame.left + len, frame.bottom); lineTo(frame.left + radius, frame.bottom)
                quadraticBezierTo(frame.left, frame.bottom, frame.left, frame.bottom - radius); lineTo(frame.left, frame.bottom - len)
            }
            drawPath(path, accent, style = Stroke(width = stroke, cap = StrokeCap.Round))
            if (flash) {
                drawRoundRect(ScanAccent.copy(alpha = 0.25f), frame.topLeft, Size(side, side), CornerRadius(radius))
            } else {
                val y = frame.top + side * (0.08f + 0.84f * progress)
                drawRect(
                    brush = Brush.horizontalGradient(
                        listOf(Color.Transparent, ScanAccent.copy(alpha = 0.9f), Color.Transparent),
                        startX = frame.left, endX = frame.right,
                    ),
                    topLeft = Offset(frame.left + side * 0.06f, y - 1.5.dp.toPx()),
                    size = Size(side * 0.88f, 3.dp.toPx()),
                )
            }
            focusPoint?.let { p ->
                drawCircle(Color.White, radius = 34.dp.toPx(), center = p, style = Stroke(width = 2.dp.toPx()))
            }
            if (continuous) {
                drawRoundRect(
                    Color.White.copy(alpha = 0.18f), Offset(frame.left, frame.top),
                    Size(side, side), CornerRadius(radius), style = Stroke(width = 1.dp.toPx()),
                )
            }
        }
    }
}
