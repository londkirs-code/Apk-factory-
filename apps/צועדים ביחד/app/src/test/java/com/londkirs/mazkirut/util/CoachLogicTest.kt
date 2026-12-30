package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CoachLogicTest {
    @Test fun distressPhrases() {
        assertTrue(Distress.needsHelp("אני   לא רוצה לחיות יותר"))
        assertFalse(Distress.needsHelp("אני מת על פיצה"))
        assertTrue(Distress.REPLY.contains("1201"))
    }

    private val snap = Snapshot(
        today = listOf("להתקשר לרופא", "לשלם חשמל"), next = "להתקשר לרופא · 10:00",
        shopping = listOf("חלב"), debts = listOf("משה" to 50.0, "דני" to -30.0),
        info = listOf("הקוד של השער 1234", "מידת נעליים 43"),
    )

    @Test fun answersCommonQuestions() {
        assertEquals("היום:\n• להתקשר לרופא\n• לשלם חשמל", QuickAnswers.answer("מה יש לי היום?", snap))
        assertEquals("הבא בתור: להתקשר לרופא · 10:00", QuickAnswers.answer("מה הבא", snap))
        assertEquals("חובות:\n• משה חייב לך 50\n• אתה חייב לדני 30", QuickAnswers.answer("מי חייב לי?", snap))
        assertEquals("• הקוד של השער 1234", QuickAnswers.answer("מה הקוד של השער?", snap))
        assertNull(QuickAnswers.answer("איך לבנות הרגל של ריצה?", snap))
    }
}
