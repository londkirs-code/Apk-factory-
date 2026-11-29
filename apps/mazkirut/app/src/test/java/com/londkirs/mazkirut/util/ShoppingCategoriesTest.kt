package com.londkirs.mazkirut.util

import org.junit.Assert.assertEquals
import org.junit.Test

class ShoppingCategoriesTest {
    private fun cat(item: String) = ShoppingCategories.categorize(item).id

    @Test
    fun commonItems() {
        assertEquals("dairy", cat("חלב"))
        assertEquals("dairy", cat("ביצים"))
        assertEquals("dairy", cat("גבינה צהובה"))
        assertEquals("produce", cat("עגבניות"))
        assertEquals("produce", cat("תפוחי אדמה"))
        assertEquals("bakery", cat("לחם"))
        assertEquals("bakery", cat("פיתות"))
        assertEquals("meat", cat("חזה עוף"))
        assertEquals("meat", cat("סלמון"))
        assertEquals("drinks", cat("מים"))
        assertEquals("drinks", cat("קולה זירו"))
        assertEquals("frozen", cat("גלידה"))
        assertEquals("cleaning", cat("נייר טואלט"))
        assertEquals("pantry", cat("אורז"))
    }

    @Test
    fun trickyItems() {
        assertEquals("cleaning", cat("אבקת כביסה"))
        assertEquals("pantry", cat("דגני בוקר")) // not fish
        assertEquals("pantry", cat("שוקולד חלב")) // chocolate, not milk
        assertEquals("dairy", cat("החלב")) // definite article
    }

    @Test
    fun unknownGoesToOther() {
        assertEquals("other", cat("מתנה לנועה"))
    }
}
