package com.bluetoothmanager.companion

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Intent
import android.graphics.BitmapFactory
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.lifecycleScope
import com.bluetoothmanager.companion.bluetooth.RemoteSessionManager
import com.bluetoothmanager.companion.model.RemoteInputEvent
import com.bluetoothmanager.companion.model.RemoteInputKind
import com.bluetoothmanager.companion.model.RemotePermission
import com.bluetoothmanager.companion.service.RemoteControlAccessibilityService
import com.bluetoothmanager.companion.service.ScreenCaptureService
import com.bluetoothmanager.companion.ui.CompanionTheme
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private lateinit var sessionManager: RemoteSessionManager

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        pairedDevices.value = sessionManager.getPairedDevices()
        sessionManager.startListening()
    }

    private val pairedDevices = mutableStateOf<List<BluetoothDevice>>(emptyList())
    private val statusText = mutableStateOf("מוכן לחיבור בלוטוס")
    private val activePermissions = mutableStateOf(RemotePermission.NONE)
    private val activePeerName = mutableStateOf("")
    private val inSession = mutableStateOf(false)
    private val currentFrameBytes = mutableStateOf<ByteArray?>(null)
    private val pendingApproval = mutableStateOf<PendingApproval?>(null)

    private data class PendingApproval(
        val title: String,
        val message: String,
        val result: CompletableDeferred<Boolean>
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val btManager = getSystemService(BLUETOOTH_SERVICE) as BluetoothManager
        sessionManager = RemoteSessionManager(btManager.adapter)

        sessionManager.onSessionRequested = { sender, _, requested ->
            val deferred = CompletableDeferred<Boolean>()
            runOnUiThread {
                pendingApproval.value = PendingApproval(
                    title = "בקשת שיתוף מסך / שליטה",
                    message = "המחשב \"$sender\" מבקש: ${RemotePermission.formatHebrew(requested)}. לאשר?",
                    result = deferred
                )
            }
            if (deferred.await()) requested else RemotePermission.NONE
        }

        sessionManager.onPermissionEscalationRequested = { peer, requested ->
            val deferred = CompletableDeferred<Boolean>()
            runOnUiThread {
                pendingApproval.value = PendingApproval(
                    title = "בקשה להוספת הרשאה",
                    message = "המחשב \"$peer\" מבקש להוסיף: ${RemotePermission.formatHebrew(requested)}. לאשר?",
                    result = deferred
                )
            }
            deferred.await()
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
            }
        }

        sessionManager.onSessionEnded = { reason ->
            runOnUiThread {
                inSession.value = false
                activePermissions.value = RemotePermission.NONE
                currentFrameBytes.value = null
                statusText.value = reason
            }
        }

        sessionManager.onFrameReceived = { jpeg ->
            currentFrameBytes.value = jpeg
        }

        sessionManager.onInputReceived = { evt ->
            RemoteControlAccessibilityService.instance?.applyInput(evt)
        }

        ScreenCaptureService.onFrameCaptured = { jpeg ->
            lifecycleScope.launch { sessionManager.sendScreenFrame(jpeg) }
        }
        ScreenCaptureService.onStopRequested = {
            sessionManager.stopSession("נעצר מהתראת אנדרואיד")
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
            pairedDevices.value = sessionManager.getPairedDevices()
            sessionManager.startListening()
        }
    }

    @SuppressLint("MissingPermission")
    @Composable
    private fun MainScreen() {
        val devices by pairedDevices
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
                    Text(status, style = MaterialTheme.typography.bodyMedium)

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            pairedDevices.value = sessionManager.getPairedDevices()
                        }) { Text("רענן התקנים") }

                        OutlinedButton(onClick = {
                            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
                        }) { Text("הרשאת נגישות") }
                    }

                    Text("בחר מחשב משויך:", style = MaterialTheme.typography.titleMedium)

                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(devices) { device ->
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = device.name ?: device.address,
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        text = device.address,
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Button(onClick = {
                                            lifecycleScope.launch {
                                                sessionManager.requestSession(device, RemotePermission.VIEW)
                                            }
                                        }) { Text("צפייה") }

                                        OutlinedButton(onClick = {
                                            lifecycleScope.launch {
                                                sessionManager.requestSession(device, RemotePermission.CONTROL)
                                            }
                                        }) { Text("שליטה") }

                                        OutlinedButton(onClick = {
                                            lifecycleScope.launch {
                                                sessionManager.requestSession(device, RemotePermission.VIEW_AND_CONTROL)
                                            }
                                        }) { Text("שניהם") }
                                    }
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
        Column(modifier = Modifier.fillMaxSize().background(Color(0xFF0B0F19))) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1F2937))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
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

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (!RemotePermission.hasControl(permissions)) {
                        Button(onClick = {
                            lifecycleScope.launch {
                                sessionManager.requestAdditionalPermissions(RemotePermission.CONTROL)
                            }
                        }) { Text("בקש שליטה") }
                    } else {
                        OutlinedButton(onClick = {
                            lifecycleScope.launch {
                                sessionManager.updatePermissions(permissions and RemotePermission.CONTROL.inv())
                            }
                        }) { Text("כבה שליטה", color = Color.White) }
                    }

                    Button(
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                        onClick = { sessionManager.stopSession("נעצר מהטלפון") }
                    ) { Text("עצור הכל") }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(permissions) {
                        detectTapGestures { offset ->
                            if (RemotePermission.hasControl(permissions) && size.width > 0 && size.height > 0) {
                                val nx = (offset.x / size.width).toDouble().coerceIn(0.0, 1.0)
                                val ny = (offset.y / size.height).toDouble().coerceIn(0.0, 1.0)
                                lifecycleScope.launch {
                                    sessionManager.sendInputEvent(
                                        RemoteInputEvent(RemoteInputKind.MOUSE_DOWN, nx, ny, 0)
                                    )
                                    sessionManager.sendInputEvent(
                                        RemoteInputEvent(RemoteInputKind.MOUSE_UP, nx, ny, 0)
                                    )
                                }
                            }
                        }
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
                            modifier = Modifier.fillMaxSize(),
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
        }
    }

    override fun onDestroy() {
        sessionManager.release()
        super.onDestroy()
    }
}
