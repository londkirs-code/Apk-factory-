package com.londkirs.mazkirut.util

import java.time.LocalDate

/**
 * "משפטי עידוד": short, warm, never pushy. Picked deterministically (by day / task),
 * so the same moment does not change its words on every redraw.
 */
object Encourage {

    enum class Moment { DONE, WAS_STUCK, ALL_DONE_TODAY, FIRST_TODAY }

    /** The line under the date on "היום". */
    val daily = listOf(
        "צעד אחד בכל פעם. זה מספיק.",
        "לא צריך לעשות הכול היום. רק את הדבר הבא.",
        "מה שהספקת אתמול כבר שלך.",
        "גם יום חלקי הוא יום טוב.",
        "קודם הדבר הקטן. הגדול יחכה בסבלנות.",
        "מותר לנוח. המשימות לא בורחות.",
        "כל משימה שסגרת היא מקום פנוי בראש.",
        "אין איחור. יש דרך.",
        "חמש דקות של התחלה שוות יותר משעה של תכנון.",
        "מה שנדחה פעם אחת עדיין יכול להיעשות היום.",
        "להיות חבר של עצמך, לא מפקח.",
        "יום חדש, דף נקי.",
        "הדבר הכי חשוב עכשיו הוא בדרך כלל הכי פשוט.",
        "לא חייבים להרגיש מוכנים כדי להתחיל.",
    )

    private val done = listOf(
        "כל הכבוד!",
        "יופי, אחד פחות.",
        "סגור. מה הלאה?",
        "עוד צעד קדימה.",
        "מצוין.",
        "זה נעשה. אפשר לנשום.",
        "ככה זה נראה כשמתקדמים.",
        "בדיוק כך.",
    )

    private val wasStuck = listOf(
        "סוף סוף! זה חיכה הרבה זמן.",
        "את זה דחית כמה פעמים, ובכל זאת עשית. כל הכבוד.",
        "המשימה הקשה של היום מאחוריך.",
        "זה היה תקוע, ועכשיו זה זז.",
    )

    private val allDone = listOf(
        "סיימת את כל מה שתוכנן להיום! 🎉",
        "היום נקי. מגיעה לך מנוחה.",
        "הכול סגור להיום. יפה מאוד.",
    )

    private val first = listOf(
        "ההתחלה של היום. היא הכי קשה, וכבר עשית אותה.",
        "פתחת את היום. מכאן זה רק ממשיך.",
    )

    fun ofDay(day: LocalDate): String = daily[Math.floorMod(day.toEpochDay(), daily.size.toLong()).toInt()]

    fun pool(moment: Moment) = when (moment) {
        Moment.DONE -> done
        Moment.WAS_STUCK -> wasStuck
        Moment.ALL_DONE_TODAY -> allDone
        Moment.FIRST_TODAY -> first
    }

    fun forMoment(moment: Moment, seed: Long): String {
        val p = pool(moment)
        return p[Math.floorMod(seed, p.size.toLong()).toInt()]
    }

    /**
     * Which moment a just-finished task is.
     * [snoozeCount] of the task; [openTodayAfter] = tasks due today still open after this one;
     * [doneTodayBefore] = tasks already finished today before this one.
     */
    fun momentOf(snoozeCount: Int, wasDueToday: Boolean, openTodayAfter: Int, doneTodayBefore: Int): Moment = when {
        wasDueToday && openTodayAfter == 0 && doneTodayBefore > 0 -> Moment.ALL_DONE_TODAY
        snoozeCount >= 2 -> Moment.WAS_STUCK
        doneTodayBefore == 0 -> Moment.FIRST_TODAY
        else -> Moment.DONE
    }
}
