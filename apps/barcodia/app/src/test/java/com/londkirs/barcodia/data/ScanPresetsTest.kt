package com.londkirs.barcodia.data

import android.content.Context
import com.londkirs.barcodia.model.BarcodeType.*
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28], manifest = Config.NONE)
class ScanPresetsTest {
    @Test fun presetsAndManualEditsSurviveReopening() {
        val context = RuntimeEnvironment.getApplication()
        val prefs = context.getSharedPreferences("settings", Context.MODE_PRIVATE)
        prefs.edit().putInt("schema", 3).putStringSet("formats", setOf("AZTEC")).commit()
        val store = SettingsStore(context)
        assertEquals(setOf(AZTEC), store.settings.value.enabledFormats)
        val presets = ScanPresets.toMap()
        assertEquals(setOf(QR_CODE, EAN_13, EAN_8, UPC_A, UPC_E), presets.getValue("QR ומוצרים בחנויות"))
        assertEquals(setOf(CODE_128, CODE_39, ITF, DATA_MATRIX, PDF_417, QR_CODE), presets.getValue("משלוחים ומחסן"))
        for ((_, formats) in ScanPresets) {
            store.update { it.copy(enabledFormats = formats) }
            assertEquals(formats, SettingsStore(context).settings.value.enabledFormats)
        }
        store.update { it.copy(enabledFormats = it.enabledFormats - QR_CODE) }
        assertEquals(presets.getValue("משלוחים ומחסן") - QR_CODE, SettingsStore(context).settings.value.enabledFormats)
    }
}
