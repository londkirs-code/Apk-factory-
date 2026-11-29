package com.londkirs.mazkirut.speech

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipInputStream

/**
 * The offline Hebrew speech model. It is not inside the APK: it is downloaded from inside the app
 * (about 72MB, once) or loaded from a zip file already on the phone.
 */
object SpeechModel {
    const val CREDIT = "מודל הדיבור: ivrit.ai (zipformer2-66m-streaming-he), ברישיון CC BY 4.0. מנוע: sherpa-onnx (Apache 2.0)"
    const val SIZE_MB = 72
    private const val BASE = "https://huggingface.co/ivrit-ai/zipformer2-66m-streaming-he/resolve/main/sherpa-onnx/"
    const val ENCODER = "encoder.int8.onnx"
    const val DECODER = "decoder.int8.onnx"
    const val JOINER = "joiner.int8.onnx"
    const val TOKENS = "tokens.txt"
    private val FILES = listOf(ENCODER, DECODER, JOINER, TOKENS)
    private const val READY = "ready"
    private const val MIN_ENCODER_BYTES = 20_000_000L

    sealed interface State {
        data object Idle : State
        data class Downloading(val progress: Float) : State
        data class Failed(val message: String) : State
        data object Done : State
    }

    private val _state = MutableStateFlow<State>(State.Idle)
    val state: StateFlow<State> = _state.asStateFlow()
    private var job: Job? = null

    fun dir(context: Context) = File(context.filesDir, "speech/he-zipformer2-66m")
    fun file(context: Context, name: String) = File(dir(context), name)

    fun installed(context: Context): Boolean =
        File(dir(context), READY).exists() && FILES.all { file(context, it).length() > 0 }

    fun sizeOnDiskMb(context: Context): Int = (FILES.sumOf { file(context, it).length() } / 1_000_000).toInt()

    fun onWifi(context: Context): Boolean {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return false
        val caps = cm.getNetworkCapabilities(cm.activeNetwork) ?: return false
        return caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) || caps.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)
    }

    fun delete(context: Context) {
        LocalTranscriber.unload()
        dir(context).deleteRecursively()
        _state.value = State.Idle
    }

    fun cancel() {
        job?.cancel()
        _state.value = State.Idle
    }

    /** Downloads the four files into a temporary folder, then swaps it in only when all arrived. */
    fun download(context: Context, scope: CoroutineScope) {
        if (job?.isActive == true) return
        val app = context.applicationContext
        job = scope.launch(Dispatchers.IO) {
            val tmp = File(dir(app).parentFile, "he-zipformer2-66m.part")
            tmp.deleteRecursively(); tmp.mkdirs()
            _state.value = State.Downloading(0f)
            try {
                var total = 0L
                for (name in FILES) {
                    val conn = (URL(BASE + name).openConnection() as HttpURLConnection).apply {
                        connectTimeout = 20_000; readTimeout = 60_000; instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode !in 200..299) error("השרת ענה ${conn.responseCode}")
                        conn.inputStream.use { ins ->
                            File(tmp, name).outputStream().use { out ->
                                val buf = ByteArray(1 shl 16)
                                while (true) {
                                    val n = ins.read(buf)
                                    if (n < 0) break
                                    out.write(buf, 0, n)
                                    total += n
                                    _state.value = State.Downloading((total / (SIZE_MB * 1_000_000f)).coerceIn(0f, 0.99f))
                                }
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
                install(app, tmp)
            } catch (e: kotlinx.coroutines.CancellationException) {
                tmp.deleteRecursively()
                throw e
            } catch (e: Throwable) {
                tmp.deleteRecursively()
                _state.value = State.Failed(e.message ?: "ההורדה נכשלה. אפשר לנסות שוב, או לטעון קובץ")
            }
        }
    }

    /** Loads the model from a zip on the phone (the four files, in any folder inside the zip). */
    fun importZip(context: Context, uri: Uri) {
        val app = context.applicationContext
        val tmp = File(dir(app).parentFile, "he-zipformer2-66m.import")
        tmp.deleteRecursively(); tmp.mkdirs()
        try {
            val stream: InputStream = app.contentResolver.openInputStream(uri) ?: error("לא הצלחתי לפתוח את הקובץ")
            ZipInputStream(stream.buffered()).use { zip ->
                while (true) {
                    val entry = zip.nextEntry ?: break
                    val name = entry.name.substringAfterLast('/')
                    if (!entry.isDirectory && name in FILES) File(tmp, name).outputStream().use { zip.copyTo(it) }
                }
            }
            install(app, tmp)
        } catch (e: Throwable) {
            tmp.deleteRecursively()
            _state.value = State.Failed(e.message ?: "הקובץ לא נטען")
        }
    }

    private fun install(context: Context, tmp: File) {
        val missing = FILES.filter { File(tmp, it).length() == 0L }
        if (missing.isNotEmpty()) error("חסרים בקובץ: " + missing.joinToString(", "))
        if (File(tmp, ENCODER).length() < MIN_ENCODER_BYTES) error("הקובץ קטן מדי, כנראה זה לא המודל המלא")
        LocalTranscriber.unload()
        val dir = dir(context)
        dir.deleteRecursively()
        dir.parentFile?.mkdirs()
        if (!tmp.renameTo(dir)) error("לא הצלחתי לשמור את המודל")
        File(dir, READY).writeText(System.currentTimeMillis().toString())
        _state.value = State.Done
    }
}
