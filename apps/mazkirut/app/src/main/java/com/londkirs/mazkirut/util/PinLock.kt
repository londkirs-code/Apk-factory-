package com.londkirs.mazkirut.util

import java.security.MessageDigest
import java.security.SecureRandom

/** The app-lock code is never stored, only a salted SHA-256 of it. Pure Kotlin, unit-tested. */
object PinLock {
    fun validFormat(pin: String) = pin.length in 4..8 && pin.all { it.isDigit() }

    fun newSalt(): String = ByteArray(16).also { SecureRandom().nextBytes(it) }.joinToString("") { "%02x".format(it) }

    fun hash(pin: String, salt: String): String =
        MessageDigest.getInstance("SHA-256").digest((salt + ":" + pin).toByteArray()).joinToString("") { "%02x".format(it) }

    fun matches(pin: String, salt: String, hash: String) = hash(pin, salt) == hash

    /** After 5 wrong codes, wait 30 seconds (and longer each time). */
    fun waitSeconds(failures: Int): Int = if (failures < 5) 0 else 30 * (failures - 4)
}
