#include <jni.h>
#include "ReadBarcode.h"
#include <vector>

// Return the format bit followed by the exact UTF-8 payload; JNI modified UTF-8
// would corrupt supplementary characters and embedded NULs.
extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_londkirs_barcodia_legacy_NativeReader_read(JNIEnv* env, jobject, jbyteArray pixels,
                                                    jint width, jint height, jboolean thorough) {
    if (!pixels || width <= 0 || height <= 0 ||
        static_cast<jlong>(width) * height > env->GetArrayLength(pixels))
        return nullptr;
    try {
        std::vector<uint8_t> frame(static_cast<size_t>(width) * height);
        env->GetByteArrayRegion(pixels, 0, frame.size(), reinterpret_cast<jbyte*>(frame.data()));
        if (env->ExceptionCheck()) return nullptr;
        ZXing::ReaderOptions options;
        options.setTryHarder(thorough).setTryInvert(true).setTryRotate(true);
        auto hit = ZXing::ReadBarcode({frame.data(), width, height, ZXing::ImageFormat::Lum}, options);
        if (!hit.isValid()) return nullptr;
        auto value = hit.text(ZXing::TextMode::Plain);
        unsigned bit = static_cast<unsigned>(hit.format());
        jbyte id = 0;
        while (bit > 1) { bit >>= 1; ++id; }
        auto bytes = env->NewByteArray(static_cast<jsize>(value.size()) + 1);
        if (!bytes) return nullptr;
        env->SetByteArrayRegion(bytes, 0, 1, &id);
        env->SetByteArrayRegion(bytes, 1, value.size(), reinterpret_cast<const jbyte*>(value.data()));
        return bytes;
    } catch (...) { return nullptr; }
}
