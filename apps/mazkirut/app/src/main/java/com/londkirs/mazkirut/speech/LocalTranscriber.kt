package com.londkirs.mazkirut.speech

import android.content.Context
import com.k2fsa.sherpa.onnx.EndpointConfig
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineRecognizer
import com.k2fsa.sherpa.onnx.OnlineRecognizerConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig

/** Streaming Hebrew speech-to-text on the phone. One recognizer is kept loaded while in use. */
class LocalTranscriber private constructor(private val recognizer: OnlineRecognizer) {

    inner class Session(private val stream: OnlineStream) {
        private val sentences = mutableListOf<String>()
        private var partial = ""
        private var ended = false

        val text: String get() = (sentences + partial).filter { it.isNotBlank() }.joinToString(" ").trim()

        private fun decodeReady() {
            while (recognizer.isReady(stream)) recognizer.decode(stream)
            partial = recognizer.getResult(stream).text.trim()
            if (recognizer.isEndpoint(stream)) {
                if (partial.isNotBlank()) sentences += partial
                partial = ""
                recognizer.reset(stream)
            }
        }

        fun accept(samples: FloatArray): String {
            stream.acceptWaveform(samples, SAMPLE_RATE)
            decodeReady()
            return text
        }

        fun finish(): String {
            if (ended) return text
            stream.acceptWaveform(FloatArray(SAMPLE_RATE * 3 / 2), SAMPLE_RATE) // a little silence flushes the last word
            stream.inputFinished()
            decodeReady()
            if (partial.isNotBlank()) sentences += partial
            partial = ""
            end()
            return text
        }

        fun cancel() = end()

        private fun end() {
            if (ended) return
            ended = true
            stream.release()
        }
    }

    fun newSession() = Session(recognizer.createStream())

    companion object {
        const val SAMPLE_RATE = 16_000

        @Volatile private var shared: LocalTranscriber? = null

        /** Whether this phone can run the engine at all (64-bit ARM). */
        val supported: Boolean by lazy {
            runCatching { System.loadLibrary("sherpa-onnx-jni"); true }.getOrDefault(false)
        }

        /** Loads the model (a second or two the first time). Null if not installed or not supported. */
        @Synchronized
        fun get(context: Context): LocalTranscriber? {
            shared?.let { return it }
            if (!supported || !SpeechModel.installed(context)) return null
            fun path(name: String) = SpeechModel.file(context, name).absolutePath
            return runCatching {
                val config = OnlineRecognizerConfig(
                    featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
                    modelConfig = OnlineModelConfig(
                        transducer = OnlineTransducerModelConfig(
                            encoder = path(SpeechModel.ENCODER),
                            decoder = path(SpeechModel.DECODER),
                            joiner = path(SpeechModel.JOINER),
                        ),
                        tokens = path(SpeechModel.TOKENS),
                        numThreads = 2,
                        modelType = "zipformer2",
                    ),
                    endpointConfig = EndpointConfig(),
                    enableEndpoint = true,
                    decodingMethod = "greedy_search",
                )
                LocalTranscriber(OnlineRecognizer(null, config)).also { shared = it }
            }.getOrNull()
        }

        @Synchronized
        fun unload() {
            shared?.recognizer?.release()
            shared = null
        }
    }
}
