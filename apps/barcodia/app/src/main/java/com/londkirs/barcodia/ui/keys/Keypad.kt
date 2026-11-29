package com.londkirs.barcodia.ui.keys

import android.app.Activity
import android.content.res.Configuration
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import com.londkirs.barcodia.core.ContentParser
import com.londkirs.barcodia.core.ShareHelper
import com.londkirs.barcodia.ui.AppViewModel
import com.londkirs.barcodia.ui.Overlay
import com.londkirs.barcodia.ui.Tab

/** One keypad shortcut, as shown on the "קיצורי מקשים" screen. */
data class KeyHint(val key: String, val action: String)

object Keypad {

    val global = listOf(
        KeyHint("1", "סריקה (מצלמה)"),
        KeyHint("2", "יצירת ברקוד"),
        KeyHint("3", "היסטוריה"),
        KeyHint("4", "מדריך והסברים"),
        KeyHint("5", "סריקה מתמונה בגלריה"),
        KeyHint("9", "הגדרות"),
        KeyHint("0", "רשימת קיצורי המקשים (המסך הזה)"),
    )

    val scanner = listOf(
        KeyHint("6", "פנס — הדלקה / כיבוי"),
        KeyHint("7", "סריקה רציפה — הפעלה / כיבוי"),
        KeyHint("8", "החלפת מצלמה (קדמית / אחורית)"),
        KeyHint("*", "הקטנת זום"),
        KeyHint("#", "הגדלת זום"),
    )

    val create = listOf(
        KeyHint("6", "שיתוף ושמירה של הברקוד"),
        KeyHint("7", "הצגה במסך מלא"),
    )

    val result = listOf(
        KeyHint("1", "הפעולה הראשית (פתיחת קישור, חיוג, התחברות ל־Wi‑Fi…)"),
        KeyHint("2", "העתקת התוכן"),
        KeyHint("3", "שיתוף התוכן"),
        KeyHint("4", "הוספה / הסרה מהמועדפים"),
        KeyHint("5", "הצגה במסך מלא"),
    )

    val actionKeys = listOf(
        KeyHint("מקש ימני עליון", "חזרה / סגירה"),
        KeyHint("מקש שמאלי עליון / תפריט", "רשימת קיצורי המקשים"),
        KeyHint("מקש החיוג (ירוק)", "במסך תוצאה: הפעולה הראשית. בכל מקום אחר: סריקה"),
        KeyHint("מקש המצלמה", "סריקה"),
        KeyHint("C / מחיקה", "חזרה (כשלא מקלידים)"),
        KeyHint("חיצים ומקש האישור", "מעבר בין כפתורים ולחיצה"),
    )

    /** True on phones with a physical 12-key keypad or D-pad navigation. */
    fun isKeypadDevice(config: Configuration): Boolean =
        config.keyboard == Configuration.KEYBOARD_12KEY || config.navigation == Configuration.NAVIGATION_DPAD

    private fun back(activity: Activity) {
        (activity as? ComponentActivity)?.onBackPressedDispatcher?.onBackPressed()
    }

    private fun goTab(vm: AppViewModel, tab: Tab) {
        vm.overlays.clear()
        vm.tab = tab
    }

    /**
     * Handles a key that nothing on screen consumed (text fields keep their digits).
     * Returns true when the key was used.
     */
    fun onKey(activity: Activity, vm: AppViewModel, keyCode: Int, event: KeyEvent): Boolean {
        val top = vm.overlays.lastOrNull()
        // Zoom keys may auto-repeat; everything else acts once per press.
        if (event.repeatCount > 0 && keyCode != KeyEvent.KEYCODE_STAR && keyCode != KeyEvent.KEYCODE_POUND) {
            return keyCode in handledKeys
        }
        if (top is Overlay.Onboarding) {
            return when (keyCode) {
                KeyEvent.KEYCODE_SOFT_RIGHT, KeyEvent.KEYCODE_CLEAR -> { vm.finishOnboarding(); true }
                else -> false
            }
        }

        // ---------- result screen ----------
        if (top is Overlay.Result) {
            val item = vm.findItem(top.item.id) ?: top.item
            val parsed = ContentParser.parse(item.text, item.type)
            when (keyCode) {
                KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_CALL -> {
                    val a = parsed.actions.firstOrNull()
                    if (a != null) ShareHelper.perform(activity, a) else ShareHelper.copyText(activity, item.text)
                    return true
                }
                KeyEvent.KEYCODE_2 -> { ShareHelper.copyText(activity, item.text); return true }
                KeyEvent.KEYCODE_3 -> { ShareHelper.shareText(activity, item.text); return true }
                KeyEvent.KEYCODE_4 -> {
                    val updated = vm.toggleFavorite(item)
                    vm.toast(if (updated.favorite) "נוסף למועדפים" else "הוסר מהמועדפים")
                    return true
                }
                KeyEvent.KEYCODE_5 -> { vm.push(Overlay.Display(item)); return true }
            }
        }

        // ---------- scanner ----------
        if (top == null && vm.tab == Tab.SCAN) {
            when (keyCode) {
                KeyEvent.KEYCODE_6 -> { vm.torch = !vm.torch; vm.toast(if (vm.torch) "הפנס דולק" else "הפנס כבוי"); return true }
                KeyEvent.KEYCODE_7 -> {
                    vm.continuous = !vm.continuous
                    vm.toast(if (vm.continuous) "סריקה רציפה הופעלה" else "סריקה רציפה כובתה")
                    return true
                }
                KeyEvent.KEYCODE_8 -> { vm.frontCamera = !vm.frontCamera; vm.torch = false; return true }
                KeyEvent.KEYCODE_STAR -> { vm.zoom = (vm.zoom - 0.1f).coerceAtLeast(0f); return true }
                KeyEvent.KEYCODE_POUND -> { vm.zoom = (vm.zoom + 0.1f).coerceAtMost(1f); return true }
            }
        }

        // ---------- create ----------
        if (top == null && vm.tab == Tab.CREATE) {
            when (keyCode) {
                KeyEvent.KEYCODE_6 -> { vm.requestCreateShare = true; return true }
                KeyEvent.KEYCODE_7 -> { vm.requestCreateFullscreen = true; return true }
            }
        }

        // ---------- everywhere ----------
        return when (keyCode) {
            KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_CAMERA, KeyEvent.KEYCODE_CALL -> { goTab(vm, Tab.SCAN); true }
            KeyEvent.KEYCODE_2 -> { goTab(vm, Tab.CREATE); true }
            KeyEvent.KEYCODE_3 -> { goTab(vm, Tab.HISTORY); true }
            KeyEvent.KEYCODE_4 -> { goTab(vm, Tab.GUIDE); true }
            KeyEvent.KEYCODE_5 -> { vm.openScanner(fromGallery = true); true }
            KeyEvent.KEYCODE_9 -> { if (top !is Overlay.Settings) vm.push(Overlay.Settings); true }
            KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_SOFT_LEFT, KeyEvent.KEYCODE_MENU -> {
                if (top !is Overlay.Keys) vm.push(Overlay.Keys); true
            }
            KeyEvent.KEYCODE_SOFT_RIGHT, KeyEvent.KEYCODE_CLEAR, KeyEvent.KEYCODE_DEL -> { back(activity); true }
            else -> false
        }
    }

    private val handledKeys = setOf(
        KeyEvent.KEYCODE_0, KeyEvent.KEYCODE_1, KeyEvent.KEYCODE_2, KeyEvent.KEYCODE_3, KeyEvent.KEYCODE_4,
        KeyEvent.KEYCODE_5, KeyEvent.KEYCODE_6, KeyEvent.KEYCODE_7, KeyEvent.KEYCODE_8, KeyEvent.KEYCODE_9,
        KeyEvent.KEYCODE_STAR, KeyEvent.KEYCODE_POUND, KeyEvent.KEYCODE_SOFT_LEFT, KeyEvent.KEYCODE_SOFT_RIGHT,
        KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_CALL, KeyEvent.KEYCODE_CAMERA, KeyEvent.KEYCODE_CLEAR, KeyEvent.KEYCODE_DEL,
    )
}
