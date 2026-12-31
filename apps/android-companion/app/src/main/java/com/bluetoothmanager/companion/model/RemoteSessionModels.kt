package com.bluetoothmanager.companion.model

import org.json.JSONObject

object RemoteProtocol {
    const val SERVICE_UUID = "8c7f3a10-5b2e-4f9d-9e6a-1b4c2d8f0a51"
    const val MAX_PACKET_SIZE = 8 * 1024 * 1024
}

/**
 * Bitmask matching C# RemotePermission enum byte-for-byte.
 */
object RemotePermission {
    const val NONE = 0
    const val VIEW = 1
    const val CONTROL = 2
    const val VIEW_AND_CONTROL = VIEW or CONTROL

    fun hasView(flags: Int): Boolean = (flags and VIEW) != 0
    fun hasControl(flags: Int): Boolean = (flags and CONTROL) != 0

    fun formatHebrew(flags: Int): String = when {
        hasView(flags) && hasControl(flags) -> "צפייה + שליטה"
        hasView(flags) -> "צפייה במסך"
        hasControl(flags) -> "שליטה בלבד"
        else -> "ללא הרשאות"
    }
}

enum class RemoteMessageType(val code: Byte) {
    SESSION_REQUEST(1),
    SESSION_RESPONSE(2),
    PERMISSION_REQUEST(3),
    PERMISSION_UPDATE(4),
    SESSION_STOP(5),
    INPUT_EVENT(6),
    SCREEN_FRAME(7);

    companion object {
        fun fromCode(code: Byte): RemoteMessageType? = entries.firstOrNull { it.code == code }
    }
}

enum class RemoteInputKind(val jsonValue: Int) {
    MOUSE_MOVE(0),
    MOUSE_DOWN(1),
    MOUSE_UP(2),
    MOUSE_WHEEL(3),
    KEY_DOWN(4),
    KEY_UP(5),
    TEXT_INPUT(6);

    companion object {
        fun fromJsonValue(value: Int): RemoteInputKind =
            entries.firstOrNull { it.jsonValue == value } ?: MOUSE_MOVE
    }
}

data class RemoteControlMessage(
    val permissions: Int = RemotePermission.NONE,
    val approved: Boolean = false,
    val reason: String? = null,
    val deviceName: String? = null
) {
    fun toJsonBytes(): ByteArray {
        val obj = JSONObject()
        obj.put("Permissions", permissions)
        obj.put("Approved", approved)
        if (reason != null) obj.put("Reason", reason)
        if (deviceName != null) obj.put("DeviceName", deviceName)
        return obj.toString().toByteArray(Charsets.UTF_8)
    }

    companion object {
        fun fromJsonBytes(bytes: ByteArray): RemoteControlMessage {
            val obj = JSONObject(String(bytes, Charsets.UTF_8))
            return RemoteControlMessage(
                permissions = obj.optInt("Permissions", RemotePermission.NONE),
                approved = obj.optBoolean("Approved", false),
                reason = if (obj.isNull("Reason")) null else obj.optString("Reason"),
                deviceName = if (obj.isNull("DeviceName")) null else obj.optString("DeviceName")
            )
        }
    }
}

data class RemoteInputEvent(
    val kind: RemoteInputKind,
    val x: Double = 0.0,
    val y: Double = 0.0,
    val buttonOrDelta: Int = 0,
    val virtualKey: Int = 0,
    val text: String? = null
) {
    fun toJsonBytes(): ByteArray {
        val obj = JSONObject()
        obj.put("Kind", kind.jsonValue)
        obj.put("X", x)
        obj.put("Y", y)
        obj.put("ButtonOrDelta", buttonOrDelta)
        obj.put("VirtualKey", virtualKey)
        if (text != null) obj.put("Text", text)
        return obj.toString().toByteArray(Charsets.UTF_8)
    }

    companion object {
        fun fromJsonBytes(bytes: ByteArray): RemoteInputEvent {
            val obj = JSONObject(String(bytes, Charsets.UTF_8))
            return RemoteInputEvent(
                kind = RemoteInputKind.fromJsonValue(obj.optInt("Kind", 0)),
                x = obj.optDouble("X", 0.0),
                y = obj.optDouble("Y", 0.0),
                buttonOrDelta = obj.optInt("ButtonOrDelta", 0),
                virtualKey = obj.optInt("VirtualKey", 0),
                text = if (obj.isNull("Text")) null else obj.optString("Text")
            )
        }
    }
}
