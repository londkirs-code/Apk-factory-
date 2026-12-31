package com.bluetoothmanager.companion.bluetooth

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothServerSocket
import android.bluetooth.BluetoothSocket
import android.os.Build
import com.bluetoothmanager.companion.model.RemoteControlMessage
import com.bluetoothmanager.companion.model.RemoteInputEvent
import com.bluetoothmanager.companion.model.RemoteMessageType
import com.bluetoothmanager.companion.model.RemotePermission
import com.bluetoothmanager.companion.model.RemoteProtocol
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.DataInputStream
import java.io.InputStream
import java.io.OutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.UUID

enum class SessionRole { NONE, HOST, VIEWER }

/**
 * Bidirectional Bluetooth RFCOMM session manager compatible with Windows RemoteSessionService.cs.
 * Framing: [1 byte type][4 bytes LE Int32 length][payload bytes]
 */
class RemoteSessionManager(
    private val adapter: BluetoothAdapter?
) {
    private val uuid: UUID = UUID.fromString(RemoteProtocol.SERVICE_UUID)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val writeMutex = Mutex()

    private var serverSocket: BluetoothServerSocket? = null
    private var acceptJob: Job? = null

    private var activeSocket: BluetoothSocket? = null
    private var activeInput: InputStream? = null
    private var activeOutput: OutputStream? = null
    private var receiveJob: Job? = null

    @Volatile var role: SessionRole = SessionRole.NONE
        private set

    @Volatile var activePermissions: Int = RemotePermission.NONE
        private set

    @Volatile var peerName: String = ""
        private set

    val hasActiveSession: Boolean
        get() = activeSocket != null

    // Callbacks (always invoked from background thread; switch to main thread in UI)
    var onSessionRequested: (suspend (senderName: String, senderAddress: String, requested: Int) -> Int)? = null
    var onPermissionEscalationRequested: (suspend (peerName: String, requested: Int) -> Boolean)? = null
    var onSessionStarted: (() -> Unit)? = null
    var onPermissionsChanged: ((Int) -> Unit)? = null
    var onSessionEnded: ((String) -> Unit)? = null
    var onFrameReceived: ((ByteArray) -> Unit)? = null
    var onInputReceived: ((RemoteInputEvent) -> Unit)? = null
    var onError: ((String) -> Unit)? = null

    @SuppressLint("MissingPermission")
    fun getPairedDevices(): List<BluetoothDevice> {
        return adapter?.bondedDevices?.toList().orEmpty()
    }

    @SuppressLint("MissingPermission")
    fun startListening() {
        if (acceptJob != null || adapter == null) return
        try {
            serverSocket = adapter.listenUsingRfcommWithServiceRecord("BluetoothManagerRemote", uuid)
            acceptJob = scope.launch {
                while (isActive) {
                    try {
                        val socket = serverSocket?.accept() ?: break
                        launch { handleIncomingSocket(socket) }
                    } catch (e: Exception) {
                        if (isActive) onError?.invoke(e.message ?: "שגיאה בקבלת חיבור")
                        break
                    }
                }
            }
        } catch (e: Exception) {
            onError?.invoke(e.message ?: "לא ניתן להאזין לבלוטוס")
        }
    }

    fun stopListening() {
        acceptJob?.cancel()
        acceptJob = null
        try { serverSocket?.close() } catch (_: Exception) {}
        serverSocket = null
    }

    @SuppressLint("MissingPermission")
    suspend fun requestSession(device: BluetoothDevice, requestedPermissions: Int): Boolean {
        stopSession("סשן חדש התחיל")
        return try {
            val socket = device.createRfcommSocketToServiceRecord(uuid)
            socket.connect()

            activeSocket = socket
            activeInput = socket.inputStream
            activeOutput = socket.outputStream
            role = SessionRole.VIEWER
            peerName = device.name ?: device.address

            sendPacket(
                RemoteMessageType.SESSION_REQUEST,
                RemoteControlMessage(
                    permissions = requestedPermissions,
                    deviceName = Build.MODEL
                ).toJsonBytes()
            )

            val response = readPacket(activeInput!!)
            if (response == null || response.first != RemoteMessageType.SESSION_RESPONSE) {
                stopSession("המחשב לא ענה כראוי")
                return false
            }

            val msg = RemoteControlMessage.fromJsonBytes(response.second)
            if (!msg.approved || msg.permissions == RemotePermission.NONE) {
                stopSession(msg.reason ?: "הבקשה נדחתה")
                return false
            }

            activePermissions = msg.permissions
            onSessionStarted?.invoke()
            onPermissionsChanged?.invoke(activePermissions)
            startReceiveLoop(activeInput!!)
            true
        } catch (e: Exception) {
            onError?.invoke(e.message ?: "שגיאת חיבור")
            stopSession("שגיאת חיבור: ${e.message}")
            false
        }
    }

    suspend fun requestAdditionalPermissions(requested: Int) {
        if (!hasActiveSession) return
        sendPacket(
            RemoteMessageType.PERMISSION_REQUEST,
            RemoteControlMessage(permissions = requested, deviceName = Build.MODEL).toJsonBytes()
        )
    }

    suspend fun updatePermissions(newPermissions: Int) {
        if (!hasActiveSession) return
        activePermissions = newPermissions
        onPermissionsChanged?.invoke(activePermissions)
        sendPacket(
            RemoteMessageType.PERMISSION_UPDATE,
            RemoteControlMessage(permissions = newPermissions, approved = true).toJsonBytes()
        )
        if (newPermissions == RemotePermission.NONE) {
            stopSession("כל ההרשאות כובו")
        }
    }

    suspend fun sendInputEvent(event: RemoteInputEvent) {
        if (!hasActiveSession || !RemotePermission.hasControl(activePermissions)) return
        sendPacket(RemoteMessageType.INPUT_EVENT, event.toJsonBytes())
    }

    suspend fun sendScreenFrame(jpegBytes: ByteArray) {
        if (!hasActiveSession || !RemotePermission.hasView(activePermissions)) return
        sendPacket(RemoteMessageType.SCREEN_FRAME, jpegBytes)
    }

    fun stopSession(reason: String = "השיתוף נעצר") {
        val socket = activeSocket ?: return
        val output = activeOutput

        activeSocket = null
        activeInput = null
        activeOutput = null
        role = SessionRole.NONE
        activePermissions = RemotePermission.NONE
        receiveJob?.cancel()
        receiveJob = null

        scope.launch {
            try {
                if (output != null) {
                    writePacketRaw(
                        output,
                        RemoteMessageType.SESSION_STOP,
                        RemoteControlMessage(reason = reason).toJsonBytes()
                    )
                }
            } catch (_: Exception) {
            } finally {
                try { socket.close() } catch (_: Exception) {}
            }
        }

        onSessionEnded?.invoke(reason)
    }

    @SuppressLint("MissingPermission")
    private suspend fun handleIncomingSocket(socket: BluetoothSocket) {
        try {
            val remoteDevice = socket.remoteDevice
            val isPaired = getPairedDevices().any { it.address.equals(remoteDevice.address, ignoreCase = true) }
            if (!isPaired || hasActiveSession) {
                socket.close()
                return
            }

            val input = socket.inputStream
            val output = socket.outputStream
            val first = readPacket(input) ?: run { socket.close(); return }
            if (first.first != RemoteMessageType.SESSION_REQUEST) {
                socket.close()
                return
            }

            val req = RemoteControlMessage.fromJsonBytes(first.second)
            val senderName = remoteDevice.name ?: req.deviceName ?: remoteDevice.address
            val approved = onSessionRequested?.invoke(senderName, remoteDevice.address, req.permissions)
                ?: RemotePermission.NONE

            if (approved == RemotePermission.NONE) {
                writePacketRaw(
                    output,
                    RemoteMessageType.SESSION_RESPONSE,
                    RemoteControlMessage(approved = false, permissions = RemotePermission.NONE, reason = "הבקשה נדחתה").toJsonBytes()
                )
                socket.close()
                return
            }

            activeSocket = socket
            activeInput = input
            activeOutput = output
            role = SessionRole.HOST
            peerName = senderName
            activePermissions = approved

            writePacketRaw(
                output,
                RemoteMessageType.SESSION_RESPONSE,
                RemoteControlMessage(approved = true, permissions = approved).toJsonBytes()
            )

            onSessionStarted?.invoke()
            onPermissionsChanged?.invoke(activePermissions)
            startReceiveLoop(input)
        } catch (e: Exception) {
            onError?.invoke(e.message ?: "שגיאה בקבלת בקשה")
            try { socket.close() } catch (_: Exception) {}
        }
    }

    private fun startReceiveLoop(input: InputStream) {
        receiveJob = scope.launch {
            try {
                while (isActive) {
                    val packet = readPacket(input) ?: run {
                        stopSession("החיבור נסגר")
                        return@launch
                    }

                    when (packet.first) {
                        RemoteMessageType.SESSION_STOP -> {
                            val msg = RemoteControlMessage.fromJsonBytes(packet.second)
                            stopSession(msg.reason ?: "הצד השני עצר את השיתוף")
                            return@launch
                        }

                        RemoteMessageType.PERMISSION_REQUEST -> {
                            val req = RemoteControlMessage.fromJsonBytes(packet.second)
                            val ok = onPermissionEscalationRequested?.invoke(peerName, req.permissions) ?: false
                            if (ok) {
                                updatePermissions(activePermissions or req.permissions)
                            } else {
                                sendPacket(
                                    RemoteMessageType.PERMISSION_UPDATE,
                                    RemoteControlMessage(
                                        permissions = activePermissions,
                                        approved = false,
                                        reason = "הבקשה להוספת הרשאה נדחתה"
                                    ).toJsonBytes()
                                )
                            }
                        }

                        RemoteMessageType.PERMISSION_UPDATE -> {
                            val msg = RemoteControlMessage.fromJsonBytes(packet.second)
                            activePermissions = msg.permissions
                            onPermissionsChanged?.invoke(activePermissions)
                            if (activePermissions == RemotePermission.NONE) {
                                stopSession("כל ההרשאות כובו")
                                return@launch
                            }
                        }

                        RemoteMessageType.INPUT_EVENT -> {
                            if (RemotePermission.hasControl(activePermissions)) {
                                onInputReceived?.invoke(RemoteInputEvent.fromJsonBytes(packet.second))
                            }
                        }

                        RemoteMessageType.SCREEN_FRAME -> {
                            if (RemotePermission.hasView(activePermissions)) {
                                onFrameReceived?.invoke(packet.second)
                            }
                        }

                        else -> Unit
                    }
                }
            } catch (e: Exception) {
                if (isActive) {
                    stopSession("החיבור נקטע: ${e.message}")
                }
            }
        }
    }

    private suspend fun sendPacket(type: RemoteMessageType, payload: ByteArray) {
        val output = activeOutput ?: return
        writeMutex.withLock {
            writePacketRaw(output, type, payload)
        }
    }

    private fun writePacketRaw(output: OutputStream, type: RemoteMessageType, payload: ByteArray) {
        val header = ByteBuffer.allocate(5).order(ByteOrder.LITTLE_ENDIAN)
        header.put(type.code)
        header.putInt(payload.size)
        output.write(header.array())
        if (payload.isNotEmpty()) {
            output.write(payload)
        }
        output.flush()
    }

    private fun readPacket(input: InputStream): Pair<RemoteMessageType, ByteArray>? {
        val dataIn = DataInputStream(input)
        val header = ByteArray(5)
        try {
            dataIn.readFully(header)
        } catch (_: Exception) {
            return null
        }

        val buf = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN)
        val type = RemoteMessageType.fromCode(buf.get()) ?: return null
        val length = buf.int
        if (length < 0 || length > RemoteProtocol.MAX_PACKET_SIZE) return null

        val payload = ByteArray(length)
        if (length > 0) {
            try {
                dataIn.readFully(payload)
            } catch (_: Exception) {
                return null
            }
        }
        return type to payload
    }

    fun release() {
        stopSession("האפליקציה נסגרה")
        stopListening()
        scope.cancel()
    }
}
