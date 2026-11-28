package com.londkirs.apkbridge

import android.app.Activity
import android.app.Dialog
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.Window
import android.widget.LinearLayout
import android.widget.TextView

/** The mini apps (terminal 🧩 button and widget). New ones are added to [ALL] and appear in the grid. */
object MiniApps {
    class App(
        val id: String,
        val screen: Class<out BossActivity>,
        val icon: String,
        val color: Int,
        val name: () -> String,
        val description: () -> String,
    ) {
        fun title() = "$icon ${name()}"
    }

    val ALL = listOf(
        App("battery", BatteryActivity::class.java, "🔋", MiniColors.GREEN, { tr("סוללה", "Battery") },
            { tr("מצב, זרם וטמפרטורה בזמן אמת, בריאות, מי צורך, פעולות", "State, live current and temperature, health, what uses it, actions") }),
        App("memory", MemoryActivity::class.java, "🧠", MiniColors.PURPLE, { tr("זיכרון RAM", "RAM") },
            { tr("שימוש בזמן אמת, פירוט, תהליכים, פינוי זיכרון", "Live usage, breakdown, processes, freeing memory") }),
    )

    private const val COLUMNS = 4

    /** A panel from the bottom with the mini apps as an icon grid, like the phone's app drawer. */
    fun showLauncher(activity: Activity) {
        val dialog = Dialog(activity)
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        val c = activity
        val sheet = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            layoutDirection = Lang.direction
            setPadding(c.dp(16), c.dp(10), c.dp(16), c.dp(22))
            background = GradientDrawable().apply {
                setColor(0xFFFFFFFF.toInt())
                val r = c.dp(24).toFloat()
                cornerRadii = floatArrayOf(r, r, r, r, 0f, 0f, 0f, 0f)
            }
        }
        // The little handle at the top of a bottom sheet.
        sheet.addView(View(c).apply { background = GradientDrawable().apply { cornerRadius = c.dp(3).toFloat(); setColor(0xFFDDD3C9.toInt()) } },
            LinearLayout.LayoutParams(c.dp(36), c.dp(5)).apply { gravity = Gravity.CENTER_HORIZONTAL; bottomMargin = c.dp(12) })
        sheet.addView(TextView(c).apply {
            text = tr("מיני־אפליקציות", "Mini apps"); textSize = 16f; typeface = Typeface.DEFAULT_BOLD; setTextColor(Theme.INK)
            textAlignment = View.TEXT_ALIGNMENT_VIEW_START
        }, LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT).apply { bottomMargin = c.dp(14) })
        ALL.chunked(COLUMNS).forEach { row ->
            val line = LinearLayout(c).apply { orientation = LinearLayout.HORIZONTAL }
            for (k in 0 until COLUMNS) {
                val app = row.getOrNull(k)
                val cell = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; gravity = Gravity.CENTER_HORIZONTAL; setPadding(0, c.dp(4), 0, c.dp(8)) }
                if (app != null) {
                    cell.isClickable = true; cell.isFocusable = true
                    cell.contentDescription = app.name()
                    cell.setOnClickListener { dialog.dismiss(); activity.startActivity(Intent(activity, app.screen)) }
                    Compat.focusRing(cell, Theme.BROWN, 14f)
                    // App icon: a rounded square in the app's color, with a soft lighter top.
                    cell.addView(TextView(c).apply {
                        text = app.icon; textSize = 26f; gravity = Gravity.CENTER
                        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(lighter(app.color), app.color)).apply { cornerRadius = c.dp(18).toFloat() }
                        elevation = c.dp(2).toFloat()
                    }, LinearLayout.LayoutParams(c.dp(58), c.dp(58)))
                    cell.addView(TextView(c).apply {
                        text = app.name(); textSize = 12f; setTextColor(Theme.INK); gravity = Gravity.CENTER; maxLines = 2
                        setPadding(c.dp(2), c.dp(6), c.dp(2), 0)
                    })
                }
                line.addView(cell, LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f))
            }
            sheet.addView(line)
        }
        dialog.setContentView(sheet)
        dialog.window?.apply {
            setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            setGravity(Gravity.BOTTOM)
            setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
            setWindowAnimations(android.R.style.Animation_InputMethod)
        }
        dialog.show()
    }

    private fun lighter(color: Int): Int {
        val r = (Color.red(color) + (255 - Color.red(color)) * 0.25f).toInt()
        val g = (Color.green(color) + (255 - Color.green(color)) * 0.25f).toInt()
        val b = (Color.blue(color) + (255 - Color.blue(color)) * 0.25f).toInt()
        return Color.rgb(r, g, b)
    }
}
