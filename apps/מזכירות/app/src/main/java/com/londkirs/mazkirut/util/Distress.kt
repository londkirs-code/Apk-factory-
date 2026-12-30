package com.londkirs.mazkirut.util

/** Words that may mean someone is in danger. Then the coach stops and points to real people. */
object Distress {
    const val REPLY = "אני שומעת שקשה לך מאוד עכשיו, וזה חשוב לי. אני רק אפליקציה, ומגיע לך אדם אמיתי שיקשיב.\n" +
        "ער\"ן, עזרה ראשונה נפשית: 1201, בכל שעה.\n" +
        "סה\"ר, תמיכה בצ'אט: sahar.org.il\n" +
        "אם יש סכנה מיידית: מד\"א 101 או משטרה 100.\n" +
        "אפשר גם לפנות עכשיו למישהו קרוב. אני כאן כשתרצה לחזור."

    private val PHRASES = listOf(
        "להתאבד", "התאבדות", "לשים קץ", "לא רוצה לחיות", "לא רוצה להמשיך לחיות", "אין טעם לחיות",
        "לפגוע בעצמי", "פוגע בעצמי", "פוגעת בעצמי", "לחתוך את עצמי", "רוצה למות", "בא לי למות",
        "עדיף שלא אהיה", "אין לי בשביל מה לחיות",
    )

    fun needsHelp(text: String): Boolean {
        val t = text.replace(Regex("\\s+"), " ")
        return PHRASES.any { t.contains(it) }
    }
}
