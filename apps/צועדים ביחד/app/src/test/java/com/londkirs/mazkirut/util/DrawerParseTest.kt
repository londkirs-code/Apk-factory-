package com.londkirs.mazkirut.util

import com.londkirs.mazkirut.data.model.DrawerSection
import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerParseTest {
    @Test
    fun debts() {
        assertEquals(ParsedDrawer(DrawerSection.DEBT, "", "משה", 50.0), DrawerParse.parse("משה חייב לי 50", DrawerSection.IDEA))
        assertEquals(ParsedDrawer(DrawerSection.DEBT, "", "יוסי", 50.0), DrawerParse.parse("יוסי חייב לי חמישים שקל", DrawerSection.IDEA))
        assertEquals(ParsedDrawer(DrawerSection.DEBT, "הפיצה", "דני", -120.0), DrawerParse.parse("אני חייב לדני מאה ועשרים על הפיצה", DrawerSection.IDEA))
    }

    @Test
    fun peopleOrdersIdeas() {
        assertEquals(ParsedDrawer(DrawerSection.PEOPLE, "להגיד למשה על החתונה", "משה"), DrawerParse.parse("להגיד למשה על החתונה", DrawerSection.IDEA))
        assertEquals(ParsedDrawer(DrawerSection.ORDER, "נעליים", "אלי אקספרס"), DrawerParse.parse("הזמנתי נעליים מאלי אקספרס", DrawerSection.IDEA))
        assertEquals(ParsedDrawer(DrawerSection.IDEA, "אפליקציה לקניות"), DrawerParse.parse("רעיון: אפליקציה לקניות", DrawerSection.INFO))
        assertEquals(ParsedDrawer(DrawerSection.INFO, "קוד לשער 1234"), DrawerParse.parse("קוד לשער 1234", DrawerSection.INFO))
    }

    @Test
    fun numberWords() {
        assertEquals(50.0 to 1, DrawerParse.number(listOf("חמישים")))
        assertEquals(3000.0 to 2, DrawerParse.number(listOf("3", "אלף")))
        assertEquals(25.0 to 2, DrawerParse.number(listOf("עשרים", "וחמש")))
    }
}
