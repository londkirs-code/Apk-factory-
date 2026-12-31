package com.bluetoothmanager.companion

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.bluetoothmanager.companion.bluetooth.RemoteSessionManager
import com.bluetoothmanager.companion.bluetooth.SessionRole
import com.bluetoothmanager.companion.model.RemoteInputEvent
import com.bluetoothmanager.companion.model.RemoteInputKind
import com.bluetoothmanager.companion.model.RemotePermission
import com.bluetoothmanager.companion.service.RemoteControlAccessibilityService
import com.bluetoothmanager.companion.service.ScreenCaptureService
import com.bluetoothmanager.companion.ui.CompanionTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream

class MainActivity : ComponentActivity() {

    private lateinit var sessionManager: RemoteSessionManager
    private val prefs by lazy { getSharedPreferences("bt_companion_prefs", Context.MODE_PRIVATE) }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        refreshPairedDevices()
        sessionManager.startListening()
    }

    private var awaitingProjectionConsent = false
    private var pendingScreenshotBytes: ByteArray? = null

    private val storagePermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val pending = pendingScreenshotBytes
        pendingScreenshotBytes = null
        if (granted && pending != null) {
            writeScreenshotLegacy(pending)
        } else if (!granted) {
            Toast.makeText(this, "נדרשת הרשאת אחסון לשמירת צילום המסך", Toast.LENGTH_SHORT).show()
        }
    }

    // Launches Android's mandatory system consent dialog when the PC requests View on the phone
    private val mediaProjectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        awaitingProjectionConsent = false
        if (result.resultCode == Activity.RESULT_OK && result.data != null) {
            // Consent can return after the PC has revoked View or the session has ended.
            // Never start capture unless View is still active for the current host session.
            if (sessionManager.role != SessionRole.HOST ||
                !RemotePermission.hasView(sessionManager.activePermissions)
            ) {
                appendLog("Projection consent returned after View permission/session ended; ignored")
                return@registerForActivityResult
            }
            val svcIntent = Intent(this, ScreenCaptureService::class.java).apply {
                action = ScreenCaptureService.ACTION_START
                putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, result.resultCode)
                putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, result.data)
            }
            ContextCompat.startForegroundService(this, svcIntent)
        } else {
            // User cancelled Android screen share prompt -> revoke View permission (keep Control if active)
            lifecycleScope.launch {
                sessionManager.updatePermissions(
                    sessionManager.activePermissions and RemotePermission.VIEW.inv()
                )
            }
        }
    }

    private val pairedDevices = mutableStateOf<List<BluetoothDevice>>(emptyList())
    private val favoriteAddresses = mutableStateOf<Set<String>>(emptySet())
    private val lastUsedMap = mutableStateOf<Map<String, Long>>(emptyMap())
    private val statusText = mutableStateOf("מוכן לחיבור בלוטוס")
    private val activePermissions = mutableStateOf(RemotePermission.NONE)
    private val activePeerName = mutableStateOf("")
    private val inSession = mutableStateOf(false)
    private val currentFrameBytes = mutableStateOf<ByteArray?>(null)
    private val pendingApproval = mutableStateOf<PendingApproval?>(null)
    private val debugLogs = mutableStateListOf<String>()

    private fun appendLog(line: String) {
        runOnUiThread {
            val time = java.text.SimpleDateFormat("HH:mm:ss", java.util.Locale.US).format(java.util.Date())
            debugLogs.add("[$time] $line")
            if (debugLogs.size > 60) {
                debugLogs.removeAt(0)
            }
        }
    }

    private data class PendingApproval(
        val title: String,
        val message: String,
        val result: CompletableDeferred<Boolean>
    )

    private val requestChannelId = "bt_incoming_request_channel"
    private val requestNotificationId = 2001

    private fun ensureRequestNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                requestChannelId,
                "בקשות חיבור בלוטוס",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "מתריע כשמחשב מבקש לצפות במסך או לשלוט במכשיר"
            }
            getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    private fun showIncomingRequestNotification(title: String, message: String) {
        ensureRequestNotificationChannel()
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pending = PendingIntent.getActivity(
            this,
            0,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, requestChannelId)
            .setSmallIcon(android.R.drawable.stat_sys_data_bluetooth)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_CALL)
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()

        try {
            getSystemService(NotificationManager::class.java)?.notify(requestNotificationId, notification)
        } catch (e: Exception) {
            appendLog("NOTIFICATION ERROR: ${e.message}")
        }
    }

    private fun cancelIncomingRequestNotification() {
        try {
            getSystemService(NotificationManager::class.java)?.cancel(requestNotificationId)
        } catch (_: Exception) {}
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        loadDevicePrefs()
        ensureRequestNotificationChannel()

        val btManager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        sessionManager = RemoteSessionManager(btManager.adapter)

        sessionManager.onSessionRequested = { sender, _, requested ->
            val deferred = CompletableDeferred<Boolean>()
            val msg = "המחשב \"$sender\" מבקש: ${RemotePermission.formatHebrew(requested)}. לאשר?"
            runOnUiThread {
                showIncomingRequestNotification("בקשת חיבור בבלוטוס", msg)
                pendingApproval.value = PendingApproval(
                    title = "בקשת שיתוף מסך / שליטה",
                    message = msg,
                    result = deferred
                )
            }
            val approved = deferred.await()
            runOnUiThread { cancelIncomingRequestNotification() }
            if (approved) requested else RemotePermission.NONE
        }

        sessionManager.onPermissionEscalationRequested = { peer, requested ->
            val deferred = CompletableDeferred<Boolean>()
            val msg = "המחשב \"$peer\" מבקש להוסיף: ${RemotePermission.formatHebrew(requested)}. לאשר?"
            runOnUiThread {
                showIncomingRequestNotification("בקשה להוספת הרשאה", msg)
                pendingApproval.value = PendingApproval(
                    title = "בקשה להוספת הרשאה",
                    message = msg,
                    result = deferred
                )
            }
            val approved = deferred.await()
            runOnUiThread { cancelIncomingRequestNotification() }
            approved
        }

        sessionManager.onSessionStarted = {
            runOnUiThread {
                inSession.value = true
                activePeerName.value = sessionManager.peerName
                statusText.value = "מחובר אל ${sessionManager.peerName}"
            }
        }

        sessionManager.onPermissionsChanged = { perms ->
            runOnUiThread {
                activePermissions.value = perms
                statusText.value = "מצב: ${RemotePermission.formatHebrew(perms)}"

                // If phone is HOST and PC wants to VIEW the phone screen, request MediaProjection
                // ONLY if capture isn't already running or awaiting consent (avoids re-prompting).
                if (sessionManager.role == SessionRole.HOST) {
                    if (RemotePermission.hasView(perms)) {
                        if (!ScreenCaptureService.isRunning && !awaitingProjectionConsent) {
                            requestScreenCaptureConsent()
                        }
                    } else {
                        stopScreenCaptureService()
                    }
                }
            }
        }

        sessionManager.onSessionEnded = { reason ->
            runOnUiThread {
                inSession.value = false
                activePermissions.value = RemotePermission.NONE
                currentFrameBytes.value = null
                statusText.value = reason
                stopScreenCaptureService()
            }
        }

        sessionManager.onFrameReceived = { jpeg ->
            currentFrameBytes.value = jpeg
        }

        sessionManager.onInputReceived = { evt ->
            val svc = RemoteControlAccessibilityService.instance
            if (svc == null) {
                appendLog("CONTROL ERROR: AccessibilityService is NOT enabled")
                runOnUiThread {
                    statusText.value = "שגיאת שליטה: יש להפעיל הרשאת נגישות באנדרואיד"
                }
            } else {
                svc.applyInput(evt)
            }
        }

        RemoteControlAccessibilityService.onLog = { line -> appendLog("ACC: $line") }
        RemoteControlAccessibilityService.onError = { err ->
            appendLog("ACC ERROR: $err")
            runOnUiThread { statusText.value = err }
        }

        ScreenCaptureService.onLog = { line -> appendLog("CAP: $line") }
        ScreenCaptureService.onError = { err ->
            appendLog("CAP ERROR: $err")
            runOnUiThread { statusText.value = err }
        }
        ScreenCaptureService.onFrameCaptured = { jpeg ->
            lifecycleScope.launch { sessionManager.sendScreenFrame(jpeg) }
        }
        ScreenCaptureService.onStopRequested = {
            appendLog("User pressed Stop on ScreenCapture notification")
            sessionManager.stopSession("נעצר מהתראת אנדרואיד")
        }
        ScreenCaptureService.onProjectionStopped = {
            appendLog("Android stopped MediaProjection; revoking View while preserving Control")
            lifecycleScope.launch {
                if (sessionManager.role == SessionRole.HOST &&
                    RemotePermission.hasView(sessionManager.activePermissions)
                ) {
                    sessionManager.updatePermissions(
                        sessionManager.activePermissions and RemotePermission.VIEW.inv()
                    )
                }
            }
        }

        sessionManager.onLog = { line -> appendLog(line) }
        sessionManager.onError = { err ->
            appendLog("ERROR: $err")
            runOnUiThread { statusText.value = "שגיאה: $err" }
        }

        requestRequiredPermissions()

        setContent {
            CompanionTheme {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MainScreen()
                }
            }
        }
    }

    private fun requestScreenCaptureConsent() {
        awaitingProjectionConsent = true
        val mpm = getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        mediaProjectionLauncher.launch(mpm.createScreenCaptureIntent())
    }

    private fun stopScreenCaptureService() {
        awaitingProjectionConsent = false
        if (!ScreenCaptureService.isRunning) return
        val intent = Intent(this, ScreenCaptureService::class.java).apply {
            action = ScreenCaptureService.ACTION_STOP_INTERNAL
        }
        try { startService(intent) } catch (_: Exception) {}
    }

    private fun loadDevicePrefs() {
        favoriteAddresses.value = prefs.getStringSet("favorites", emptySet()).orEmpty().toSet()
        val rawLast = prefs.getStringSet("last_used", emptySet()).orEmpty()
        val parsed = mutableMapOf<String, Long>()
        for (entry in rawLast) {
            val parts = entry.split("|")
            if (parts.size == 2) {
                parts[1].toLongOrNull()?.let { parsed[parts[0]] = it }
            }
        }
        lastUsedMap.value = parsed
    }

    private fun toggleFavorite(address: String) {
        val next = favoriteAddresses.value.toMutableSet()
        if (!next.add(address)) next.remove(address)
        favoriteAddresses.value = next
        prefs.edit().putStringSet("favorites", next).apply()
        refreshPairedDevices()
    }

    private fun markDeviceUsed(address: String) {
        val next = lastUsedMap.value.toMutableMap()
        next[address] = System.currentTimeMillis()
        lastUsedMap.value = next
        val encoded = next.entries.map { "${it.key}|${it.value}" }.toSet()
        prefs.edit().putStringSet("last_used", encoded).apply()
        refreshPairedDevices()
    }

    @SuppressLint("MissingPermission")
    private fun refreshPairedDevices() {
        val favs = favoriteAddresses.value
        val used = lastUsedMap.value
        val list = sessionManager.getPairedDevices()
        pairedDevices.value = list.sortedWith(
            compareByDescending<BluetoothDevice> { favs.contains(it.address) }
                .thenByDescending { used[it.address] ?: 0L }
                .thenBy { it.name ?: it.address }
        )
    }

    private fun saveScreenshot(jpegBytes: ByteArray) {
        val fileName = "BT_PC_${System.currentTimeMillis()}.jpg"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/BluetoothManager")
                }
                val uri = contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    contentResolver.openOutputStream(uri)?.use { it.write(jpegBytes) }
                }
            } else {
                // Android 7-9 (API 24-28): check WRITE_EXTERNAL_STORAGE runtime permission
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    != PackageManager.PERMISSION_GRANTED
                ) {
                    pendingScreenshotBytes = jpegBytes
                    storagePermissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    return
                }
                writeScreenshotLegacy(jpegBytes)
                return
            }
            Toast.makeText(this, "צילום המסך נשמר בגלריה", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "שגיאה בשמירת צילום המסך: ${e.message}", Toast.LENGTH_SHORT).show()
            appendLog("SCREENSHOT ERROR: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun writeScreenshotLegacy(jpegBytes: ByteArray) {
        val fileName = "BT_PC_${System.currentTimeMillis()}.jpg"
        try {
            val dir = File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "BluetoothManager")
            dir.mkdirs()
            FileOutputStream(File(dir, fileName)).use { it.write(jpegBytes) }
            Toast.makeText(this, "צילום המסך נשמר בגלריה", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "שגיאה בשמירת צילום המסך: ${e.message}", Toast.LENGTH_SHORT).show()
            appendLog("SCREENSHOT ERROR: ${e.javaClass.simpleName}: ${e.message}")
        }
    }

    private fun requestRequiredPermissions() {
        val perms = buildList {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                add(Manifest.permission.BLUETOOTH_CONNECT)
                add(Manifest.permission.BLUETOOTH_SCAN)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (perms.isNotEmpty()) {
            permissionLauncher.launch(perms.toTypedArray())
        } else {
            refreshPairedDevices()
            sessionManager.startListening()
        }
    }

    @SuppressLint("MissingPermission")
    @Composable
    private fun MainScreen() {
        val devices by pairedDevices
        val favs by favoriteAddresses
        val status by statusText
        val isActive by inSession
        val perms by activePermissions
        val frame by currentFrameBytes
        val approval by pendingApproval

        approval?.let { req ->
            AlertDialog(
                onDismissRequest = {
                    req.result.complete(false)
                    pendingApproval.value = null
                },
                title = { Text(req.title) },
                text = { Text(req.message) },
                confirmButton = {
                    Button(onClick = {
                        req.result.complete(true)
                        pendingApproval.value = null
                    }) { Text("אשר") }
                },
                dismissButton = {
                    TextButton(onClick = {
                        req.result.complete(false)
                        pendingApproval.value = null
                    }) { Text("דחה") }
                }
            )
        }

        Surface(modifier = Modifier.fillMaxSize()) {
            if (isActive) {
                ActiveSessionScreen(
                    peerName = activePeerName.value,
                    permissions = perms,
                    frameBytes = frame
                )
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("מנהל בלוטוס - נלווה", style = MaterialTheme.typography.headlineSmall)
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.28f)),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                    ) {
                        Text(
                            status,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                refreshPairedDevices()
                                sessionManager.startListening()
                            }
                        ) { Text("רענן") }
                        FilledTonalButton(
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                            }
                        ) { Text("הרשאת נגישות") }
                        FilledTonalButton(
                            shape = RoundedCornerShape(14.dp),
                            onClick = {
                                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                val text = debugLogs.joinToString("\n").ifEmpty { "(אין עדיין רשומות)" }
                                cm.setPrimaryClip(ClipData.newPlainText("bt_debug_log", text))
                                Toast.makeText(this@MainActivity, "הלוג הועתק ללוח", Toast.LENGTH_SHORT).show()
                            }
                        ) { Text("העתק לוג") }
                    }

                    Text("מחשבים משויכים (מועדפים ושימוש אחרון למעלה):", style = MaterialTheme.typography.titleMedium)

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(devices, key = { it.address }) { device ->
                            val isFav = favs.contains(device.address)
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(
                                    1.dp,
                                    if (isFav) Color(0xFFF59E0B).copy(alpha = 0.55f)
                                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                ),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = device.name ?: device.address,
                                                style = MaterialTheme.typography.titleMedium
                                            )
                                            Text(
                                                text = device.address,
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { toggleFavorite(device.address) }) {
                                            Icon(
                                                imageVector = if (isFav) Icons.Filled.Star else Icons.Outlined.StarBorder,
                                                contentDescription = "מועדף",
                                                tint = if (isFav) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }

                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = {
                                                markDeviceUsed(device.address)
                                                lifecycleScope.launch {
                                                    val ok = sessionManager.requestSession(device, RemotePermission.VIEW)
                                                    if (!ok) {
                                                        Toast.makeText(this@MainActivity, "בקשת הצפייה נכשלה — ראה לוג חיבור", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        ) { Text("צפייה") }

                                        FilledTonalButton(
                                            shape = RoundedCornerShape(14.dp),
                                            onClick = {
                                                markDeviceUsed(device.address)
                                                lifecycleScope.launch {
                                                    val ok = sessionManager.requestSession(device, RemotePermission.CONTROL)
                                                    if (!ok) {
                                                        Toast.makeText(this@MainActivity, "בקשת השליטה נכשלה — ראה לוג חיבור", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        ) { Text("שליטה") }

                                        OutlinedButton(
                                            shape = RoundedCornerShape(14.dp),
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                                            onClick = {
                                                markDeviceUsed(device.address)
                                                lifecycleScope.launch {
                                                    val ok = sessionManager.requestSession(device, RemotePermission.VIEW_AND_CONTROL)
                                                    if (!ok) {
                                                        Toast.makeText(this@MainActivity, "החיבור נכשל — ראה לוג חיבור", Toast.LENGTH_LONG).show()
                                                    }
                                                }
                                            }
                                        ) { Text("שניהם") }
                                    }
                                }
                            }
                        }
                    }

                    // Compact live diagnostic log panel
                    if (debugLogs.isNotEmpty()) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(8.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(8.dp)) {
                                Text("לוג חיבור (אחרון):", style = MaterialTheme.typography.labelSmall)
                                debugLogs.takeLast(5).forEach { entry ->
                                    Text(entry, style = MaterialTheme.typography.bodySmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ActiveSessionScreen(
        peerName: String,
        permissions: Int,
        frameBytes: ByteArray?
    ) {
        var scale by remember { mutableStateOf(1f) }
        var offset by remember { mutableStateOf(Offset.Zero) }
        var viewSize by remember { mutableStateOf(IntSize.Zero) }
        var showKeyboardBar by remember { mutableStateOf(false) }
        var textToSend by remember { mutableStateOf("") }
        var lastMoveMs by remember { mutableStateOf(0L) }
        var lastDragPosition by remember { mutableStateOf(Offset.Zero) }

        fun normalizedPosition(pos: Offset): Offset {
            if (viewSize.width <= 0 || viewSize.height <= 0) return Offset.Zero
            val nx = ((pos.x - offset.x - viewSize.width / 2f) / scale + viewSize.width / 2f) / viewSize.width
            val ny = ((pos.y - offset.y - viewSize.height / 2f) / scale + viewSize.height / 2f) / viewSize.height
            return Offset(nx.coerceIn(0f, 1f), ny.coerceIn(0f, 1f))
        }

        fun sendKeyTap(vk: Int) {
            lifecycleScope.launch {
                sessionManager.sendInputEvent(RemoteInputEvent(RemoteInputKind.KEY_DOWN, virtualKey = vk))
                sessionManager.sendInputEvent(RemoteInputEvent(RemoteInputKind.KEY_UP, virtualKey = vk))
            }
        }

        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0B0F19))) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1F2937))
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(peerName, color = Color.White, style = MaterialTheme.typography.titleSmall)
                    Text(
                        RemotePermission.formatHebrew(permissions),
                        color = Color(0xFFCBD5E1),
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (frameBytes != null) {
                        IconButton(onClick = { saveScreenshot(frameBytes) }) {
                            Icon(Icons.Filled.CameraAlt, contentDescription = "צילום מסך", tint = Color.White)
                        }
                    }
                    if (RemotePermission.hasControl(permissions)) {
                        IconButton(onClick = { showKeyboardBar = !showKeyboardBar }) {
                            Icon(Icons.Filled.Keyboard, contentDescription = "מקלדת", tint = Color.White)
                        }
                    }
                    if (!RemotePermission.hasControl(permissions)) {
                        Button(onClick = {
                            lifecycleScope.launch {
                                sessionManager.requestAdditionalPermissions(RemotePermission.CONTROL)
                            }
                        }) { Text("בקש שליטה") }
                    } else {
                        TextButton(onClick = {
                            lifecycleScope.launch {
                                sessionManager.updatePermissions(permissions and RemotePermission.CONTROL.inv())
                            }
                        }) { Text("כבה שליטה", color = Color.White) }
                    }

                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        onClick = { sessionManager.stopSession("נעצר מהטלפון") }
                    ) { Text("עצור") }
                }
            }

            // Live remote screen with Pinch-to-Zoom, Pan & smooth mouse control
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .onSizeChanged { viewSize = it }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val newScale = (scale * zoom).coerceIn(1f, 4f)
                            scale = newScale
                            offset = if (newScale > 1f) offset + pan else Offset.Zero
                        }
                    }
                    .pointerInput(permissions, scale, offset, viewSize) {
                        detectTapGestures(
                            onTap = { pos ->
                                if (RemotePermission.hasControl(permissions) && viewSize.width > 0 && viewSize.height > 0) {
                                    val nx = ((pos.x - offset.x - viewSize.width / 2f) / scale + viewSize.width / 2f) / viewSize.width
                                    val ny = ((pos.y - offset.y - viewSize.height / 2f) / scale + viewSize.height / 2f) / viewSize.height
                                    lifecycleScope.launch {
                                        sessionManager.sendInputEvent(
                                            RemoteInputEvent(RemoteInputKind.MOUSE_DOWN, nx.coerceIn(0f, 1f).toDouble(), ny.coerceIn(0f, 1f).toDouble(), 0)
                                        )
                                        sessionManager.sendInputEvent(
                                            RemoteInputEvent(RemoteInputKind.MOUSE_UP, nx.coerceIn(0f, 1f).toDouble(), ny.coerceIn(0f, 1f).toDouble(), 0)
                                        )
                                    }
                                }
                            },
                            onLongPress = { pos ->
                                if (RemotePermission.hasControl(permissions) && viewSize.width > 0 && viewSize.height > 0) {
                                    val nx = ((pos.x - offset.x - viewSize.width / 2f) / scale + viewSize.width / 2f) / viewSize.width
                                    val ny = ((pos.y - offset.y - viewSize.height / 2f) / scale + viewSize.height / 2f) / viewSize.height
                                    lifecycleScope.launch {
                                        sessionManager.sendInputEvent(
                                            RemoteInputEvent(RemoteInputKind.MOUSE_DOWN, nx.coerceIn(0f, 1f).toDouble(), ny.coerceIn(0f, 1f).toDouble(), 1)
                                        )
                                        sessionManager.sendInputEvent(
                                            RemoteInputEvent(RemoteInputKind.MOUSE_UP, nx.coerceIn(0f, 1f).toDouble(), ny.coerceIn(0f, 1f).toDouble(), 1)
                                        )
                                    }
                                }
                            }
                        )
                    }
                    .pointerInput(permissions, scale, offset, viewSize) {
                        detectDragGestures(
                            onDragStart = { position ->
                                if (RemotePermission.hasControl(permissions) && viewSize.width > 0 && viewSize.height > 0) {
                                    val point = normalizedPosition(position)
                                    lastDragPosition = point
                                    lifecycleScope.launch {
                                        sessionManager.sendInputEvent(
                                            RemoteInputEvent(RemoteInputKind.MOUSE_DOWN, point.x.toDouble(), point.y.toDouble(), 0)
                                        )
                                    }
                                }
                            },
                            onDrag = { change, _ ->
                                if (!RemotePermission.hasControl(permissions) || viewSize.width <= 0 || viewSize.height <= 0) {
                                    return@detectDragGestures
                                }
                                val now = System.currentTimeMillis()
                                if (now - lastMoveMs >= 35) {
                                    lastMoveMs = now
                                    change.consume()
                                    val point = normalizedPosition(change.position)
                                    lastDragPosition = point
                                    lifecycleScope.launch {
                                        sessionManager.sendInputEvent(
                                            RemoteInputEvent(RemoteInputKind.MOUSE_MOVE, point.x.toDouble(), point.y.toDouble(), 0)
                                        )
                                    }
                                }
                            },
                            onDragEnd = {
                                if (RemotePermission.hasControl(permissions)) {
                                    val point = lastDragPosition
                                    lifecycleScope.launch {
                                        sessionManager.sendInputEvent(
                                            RemoteInputEvent(RemoteInputKind.MOUSE_UP, point.x.toDouble(), point.y.toDouble(), 0)
                                        )
                                    }
                                }
                            },
                            onDragCancel = {
                                if (RemotePermission.hasControl(permissions)) {
                                    val point = lastDragPosition
                                    lifecycleScope.launch {
                                        sessionManager.sendInputEvent(
                                            RemoteInputEvent(RemoteInputKind.MOUSE_UP, point.x.toDouble(), point.y.toDouble(), 0)
                                        )
                                    }
                                }
                            }
                        )
                    },
                contentAlignment = Alignment.Center
            ) {
                if (frameBytes != null && RemotePermission.hasView(permissions)) {
                    val bmp = remember(frameBytes) {
                        BitmapFactory.decodeByteArray(frameBytes, 0, frameBytes.size)?.asImageBitmap()
                    }
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = "מסך מרוחק",
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer(
                                    scaleX = scale,
                                    scaleY = scale,
                                    translationX = offset.x,
                                    translationY = offset.y
                                ),
                            contentScale = ContentScale.Fit
                        )
                    }
                } else {
                    Text(
                        text = if (RemotePermission.hasView(permissions)) "ממתין לתמונת מסך..." else "מצב שליטה בלבד",
                        color = Color(0xFF94A3B8)
                    )
                }
            }

            // Compact keyboard & special keys bar
            if (showKeyboardBar && RemotePermission.hasControl(permissions)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1F2937))
                        .padding(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedTextField(
                            value = textToSend,
                            onValueChange = { textToSend = it },
                            placeholder = { Text("הקלד טקסט לשליחה...") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(onClick = {
                            val toType = textToSend
                            textToSend = ""
                            if (toType.isNotEmpty()) {
                                lifecycleScope.launch {
                                    sessionManager.sendInputEvent(
                                        RemoteInputEvent(RemoteInputKind.TEXT_INPUT, text = toType)
                                    )
                                }
                            }
                        }) { Text("שלח") }
                    }

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        OutlinedButton(onClick = { sendKeyTap(0x0D) }) { Text("Enter", color = Color.White) }
                        OutlinedButton(onClick = { sendKeyTap(0x08) }) { Text("⌫", color = Color.White) }
                        OutlinedButton(onClick = { sendKeyTap(0x1B) }) { Text("Esc", color = Color.White) }
                        OutlinedButton(onClick = { sendKeyTap(0x09) }) { Text("Tab", color = Color.White) }
                        OutlinedButton(onClick = { sendKeyTap(0x20) }) { Text("Space", color = Color.White) }
                        OutlinedButton(onClick = { sendKeyTap(0x26) }) { Text("↑", color = Color.White) }
                        OutlinedButton(onClick = { sendKeyTap(0x28) }) { Text("↓", color = Color.White) }
                        OutlinedButton(onClick = { sendKeyTap(0x25) }) { Text("←", color = Color.White) }
                        OutlinedButton(onClick = { sendKeyTap(0x27) }) { Text("→", color = Color.White) }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        val hasBtConnect = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        if (hasBtConnect && !sessionManager.hasActiveSession) {
            refreshPairedDevices()
            sessionManager.startListening()
        }
    }

    override fun onDestroy() {
        stopScreenCaptureService()
        sessionManager.release()
        super.onDestroy()
    }
}
