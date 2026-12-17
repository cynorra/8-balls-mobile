package com.rork.ballsurge.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CatalogAndLogicTest {

    @Test
    fun catalog_hasUniqueIds_andValidEconomy() {
        assertEquals(22, Catalog.salons.size)
        assertEquals(Catalog.salons.size, Catalog.salons.map { it.id }.toSet().size)
        Catalog.salons.forEach { s ->
            assertTrue("Salon ${s.id} stake must be > 0", s.stake > 0)
            assertTrue("Salon ${s.id} prize must be >= stake", s.prize >= s.stake)
            assertTrue("Salon ${s.id} aiDifficulty in 0..1", s.aiDifficulty in 0f..1f)
        }

        assertEquals(Catalog.cues.size, Catalog.cues.map { it.id }.toSet().size)
        assertEquals(Catalog.ballSkins.size, Catalog.ballSkins.map { it.id }.toSet().size)
        assertEquals(Catalog.tableSkins.size, Catalog.tableSkins.map { it.id }.toSet().size)
        assertEquals(Catalog.chalks.size, Catalog.chalks.map { it.id }.toSet().size)
        assertEquals(Catalog.chests.size, Catalog.chests.map { it.id }.toSet().size)
        assertEquals(Catalog.avatars.size, Catalog.avatars.map { it.id }.toSet().size)
    }

    @Test
    fun formatChips_and_xpCurve_areValid() {
        assertEquals("500", Catalog.formatChips(500L))
        assertEquals("5.0K", Catalog.formatChips(5_000L))
        assertEquals("1.5M", Catalog.formatChips(1_500_000L))
        for (lvl in 1..50) {
            assertTrue("xpForLevel($lvl) must be positive", Catalog.xpForLevel(lvl) > 0L)
        }
    }

    @Test
    fun inviteMilestones_areStrictlyIncreasing() {
        val counts = PlayerRepository.inviteMilestones.map { it.count }
        assertTrue(counts.isNotEmpty())
        for (i in 1 until counts.size) {
            assertTrue(counts[i] > counts[i - 1])
        }
    }
}
