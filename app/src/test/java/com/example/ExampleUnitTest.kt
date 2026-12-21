package com.example

import com.example.data.*
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.*
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun moshi_serializes_and_deserializes_store_database() {
        val moshi = Moshi.Builder().add(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(StoreDatabase::class.java)
        val db = StoreDatabase()
        val json = adapter.toJson(db)
        assertTrue(json.isNotBlank())
        val parsed = adapter.fromJson(json)
        assertNotNull(parsed)
        assertEquals(db.settings.store, parsed!!.settings.store)
        assertEquals(5, parsed.items.size)
        assertEquals(1, parsed.warehouses.size)
        assertEquals(1, parsed.cashboxes.size)
    }

    @Test
    fun calcSalePrice_and_currency_lots_work_accurately() {
        assertEquals(120.0, calcSalePrice(80.0, 50.0), 0.001)

        val db = StoreDatabase()
        db.cash.add(
            CashTransaction(
                date = "2026-01-01",
                type = "قبض",
                ref = "FX-IN",
                amount = 14000.0,
                boxId = 1L,
                currency = "سعودي",
                units = 100.0,
                cost = 14000.0
            )
        )
        val lot = db.currencyLotsFor(1L, "سعودي")
        assertEquals(100.0, lot.units, 0.001)
        assertEquals(14000.0, lot.cost, 0.001)
        assertEquals(140.0, lot.rate, 0.001)

        val sim = db.simulateFxLines(1L, listOf(FxDraftLine("سعودي", 50.0, 145.0)))
        assertEquals(1, sim.size)
        assertFalse(sim[0].shortfall)
        assertEquals(7000.0, sim[0].costOut, 0.001)
        assertEquals(7250.0, sim[0].baseValue, 0.001)
        assertEquals(250.0, sim[0].gain, 0.001)
    }
}
