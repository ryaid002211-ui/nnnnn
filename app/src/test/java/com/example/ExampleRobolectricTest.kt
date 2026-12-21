package com.example

import com.example.viewmodel.AppRoute
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleRobolectricTest {
    @Test
    fun routes_have_arabic_titles() {
        assertEquals("الرئيسية", AppRoute.DASHBOARD.title)
        assertEquals("الإعدادات", AppRoute.SETTINGS.title)
        assertTrue(AppRoute.entries.size >= 15)
    }
}
