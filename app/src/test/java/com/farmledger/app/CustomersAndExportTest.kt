package com.farmledger.app

import com.farmledger.app.data.CustomerEntity
import com.farmledger.app.data.IncomeEntity
import com.farmledger.app.ui.computeSampleSize
import com.farmledger.app.ui.filterIncomes
import com.farmledger.app.ui.incomesForCustomer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pure-logic tests for the phase-10 fixes: the single income filter shared
 * by screen + PDF/Excel export, exact-name customer grouping, and the
 * photo down-sampling maths that prevents large-photo crashes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CustomersAndExportTest {

    private fun day(y: Int, m: Int, d: Int) = java.time.LocalDate.of(y, m, d).toEpochDay()

    private fun income(id: Long, epochDay: Long, customer: String, invoiceId: String, product: String = "Eggs") =
        IncomeEntity(
            id = id, product = product, totalMinor = 1_000L, epochDay = epochDay,
            customer = customer, invoiceId = invoiceId
        )

    @Test
    fun incomeFilterIsTheOneRuleForScreenAndExport() {
        val incomes = listOf(
            income(1L, day(2026, 12, 5), "Asha", "AHT-2026-0001"),
            income(2L, day(2027, 1, 2), "Asha", "AHT-2027-0001"),
            income(3L, day(2027, 1, 3), "Omar", "AHT-2027-0002", product = "Milk")
        )
        // Same date filter for screen and export:
        assertEquals(3, filterIncomes(incomes, null, null, "").size)
        assertEquals(listOf(2L, 3L), filterIncomes(incomes, day(2027, 1, 1), null, "").map { it.id })
        assertEquals(listOf(1L), filterIncomes(incomes, day(2026, 12, 1), day(2026, 12, 31), "").map { it.id })
        // Invoice IDs are searchable (case-insensitive):
        assertEquals(listOf(2L), filterIncomes(incomes, null, null, "aht-2027-0001").map { it.id })
        // Customer/product search still works:
        assertEquals(listOf(3L), filterIncomes(incomes, null, null, "milk").map { it.id })
        assertEquals(listOf(1L, 2L), filterIncomes(incomes, null, null, "asha").map { it.id })
    }

    @Test
    fun incomesForCustomerMatchesExactNameOnly() {
        val asha = CustomerEntity(id = 7L, name = "Asha Cali")
        val incomes = listOf(
            income(1L, day(2026, 12, 5), "Asha Cali", "AHT-2026-0001").copy(customerId = 7L),
            income(2L, day(2026, 12, 6), "  asha   cali ", "AHT-2026-0002"),
            income(3L, day(2026, 12, 7), "Asha C.", "AHT-2026-0003"),
            income(4L, day(2026, 12, 8), "Omar", "AHT-2026-0004")
        )
        // Linked by id, plus exact-name historical rows; similar name excluded.
        assertEquals(listOf(1L, 2L), incomesForCustomer(incomes, asha).map { it.id })
    }

    @Test
    fun photoSampleSizeDownsamplesLargeImages() {
        assertEquals(1, computeSampleSize(800, 600, 1600))
        assertEquals(1, computeSampleSize(1600, 1200, 1600))
        assertEquals(2, computeSampleSize(4000, 3000, 1600))
        assertEquals(2, computeSampleSize(3200, 2400, 1600))
        assertEquals(4, computeSampleSize(12000, 9000, 1600))
        // The decoded size after sampling must fit the cap on the long side.
        assertTrue(12000 / computeSampleSize(12000, 9000, 1600) <= 1600 * 2)
    }
}
