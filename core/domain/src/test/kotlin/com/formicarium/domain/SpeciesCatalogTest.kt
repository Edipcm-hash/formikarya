package com.formicarium.domain

import com.formicarium.domain.model.DataConfidence
import com.formicarium.domain.model.DietType
import com.formicarium.domain.model.ForagingStrategy
import com.formicarium.domain.model.SpeciesId
import com.formicarium.domain.species.SpeciesCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeciesCatalogTest {
    @Test
    fun `katalog alti farkli gercek tur icerir`() {
        val all = SpeciesCatalog.all
        assertEquals(6, all.size)
        assertEquals(6, all.map { it.id }.toSet().size)
        assertEquals(6, all.map { it.binomial }.toSet().size)
        assertEquals(
            setOf(
                "Messor barbarus", "Camponotus ligniperda", "Formica rufa",
                "Lasius niger", "Pheidole pallidula", "Tetramorium caespitum",
            ),
            all.map { it.binomial }.toSet(),
        )
        for (p in all) {
            assertEquals(p.id, SpeciesCatalog.require(p.id).id)
            assertTrue(p.commonNameEn.isNotBlank() && p.commonNameTr.isNotBlank())
            assertTrue(p.sourceKeys.isNotEmpty())
            assertTrue(p.confidence != DataConfidence.LOW || p.sourceKeys.contains("S7"))
        }
    }

    @Test
    fun `tum sayisal araliklar tutarli ve pozitiftir`() {
        for (p in SpeciesCatalog.all) {
            assertTrue(p.binomial, p.workerLifespanDays.first >= 30)
            assertTrue(p.binomial, p.workerLifespanDays.last >= p.workerLifespanDays.first)
            assertTrue(p.binomial, p.queenLifespanYears.first >= 1)
            assertTrue(p.binomial, p.eggToWorkerDays.last >= p.eggToWorkerDays.first)
            assertTrue(p.binomial, p.eggToWorkerDays.first >= 20)
            assertTrue(p.binomial, p.eggToWorkerDays.last <= 130)
            assertTrue(p.binomial, p.colonySizeMature.first >= 500)
            assertTrue(p.binomial, p.colonySizeMature.last >= p.colonySizeMature.first)
            assertTrue(p.binomial, p.nuptialFlightMonths.first in 1..12 && p.nuptialFlightMonths.last in 1..12)
            assertTrue(p.binomial, p.nestDepthCm.first > 0 && p.nestDepthCm.last >= p.nestDepthCm.first)
            assertTrue(p.binomial, p.temperatureRangeC.min < p.temperatureRangeC.max)
            assertTrue(p.binomial, p.humidityRangePercent.first in 1..100 && p.humidityRangePercent.last <= 100)
            assertTrue(p.binomial, p.aggressionLevel in 1..10)
            assertTrue(p.binomial, p.queenEggsPerDay.first > 0 && p.queenEggsPerDay.last >= p.queenEggsPerDay.first)
            assertTrue(p.binomial, p.queenNumberRange.first >= 1)
            assertTrue(p.binomial, p.workerSizeMm.min > 0 && p.workerSizeMm.max >= p.workerSizeMm.min)
            assertTrue(p.binomial, p.queenSizeMm.min > p.workerSizeMm.min)
            assertTrue(p.binomial, p.storageDays in 5..40)
            assertEquals(p.binomial, 1.0, p.stageShares.egg + p.stageShares.larva + p.stageShares.pupa, 1e-9)
            assertEquals(p.binomial, p.hasSoldiers, p.soldierLifespanDays != null)
        }
    }

    @Test
    fun `turler farkli beslenme ve yasam bicimlerine sahiptir`() {
        val all = SpeciesCatalog.all
        assertTrue(all.any { it.diet == DietType.GRANIVORE })
        assertTrue(all.any { it.diet == DietType.HONEYDEW })
        assertTrue(all.any { it.diet == DietType.OMNIVORE })
        assertTrue(all.any { it.hasSoldiers })
        assertTrue(all.any { !it.hasSoldiers })
        assertTrue(all.any { it.foragingStrategy == ForagingStrategy.SOLO })
        assertTrue(all.any { it.foragingStrategy == ForagingStrategy.TRAIL })
        assertTrue(all.any { it.foragingStrategy == ForagingStrategy.GROUP_RAID })
        assertTrue(all.all { it.diapauseRequired })
        assertTrue(all.any { it.queenNumberRange.last > 1 })
        assertTrue(all.count { it.queenNumberRange.last == 1 } >= 4)
    }

    @Test
    fun `bilinen tur degerleri literatur araligindadir`() {
        val rufa = SpeciesCatalog.require(SpeciesId.FORMICA_RUFA)
        assertEquals(100_000..400_000, rufa.colonySizeMature)
        assertEquals(4..6, rufa.nuptialFlightMonths)
        assertEquals(ForagingStrategy.GROUP_RAID, rufa.foragingStrategy)
        assertTrue(rufa.queenLifespanYears.first >= 20)
        assertTrue(rufa.workerLifespanDays.last >= 1_825)

        val lasius = SpeciesCatalog.require(SpeciesId.LASIUS_NIGER)
        assertEquals(28..42, lasius.eggToWorkerDays)
        assertTrue(lasius.queenLifespanYears.last >= 28)
        assertFalse(lasius.hasSoldiers)

        val messor = SpeciesCatalog.require(SpeciesId.MESSOR_BARBARUS)
        assertEquals(DietType.GRANIVORE, messor.diet)
        assertEquals(9..12, messor.nuptialFlightMonths)
        assertTrue(messor.hasSoldiers)
        assertNotNull(messor.soldierLifespanDays)

        val camponotus = SpeciesCatalog.require(SpeciesId.CAMPONOTUS_LIGNIPERDA)
        assertEquals(95..112, camponotus.eggToWorkerDays)
        assertEquals(DietType.HONEYDEW, camponotus.diet)

        val pheidole = SpeciesCatalog.require(SpeciesId.PHEIDOLE_PALLIDULA)
        assertEquals(28..35, pheidole.eggToWorkerDays)
        assertEquals(600..6_000, pheidole.colonySizeMature)

        val tetramorium = SpeciesCatalog.require(SpeciesId.TETRAMORIUM_CAESPITUM)
        assertEquals(49..56, tetramorium.eggToWorkerDays)
        assertEquals(3_000..31_000, tetramorium.colonySizeMature)
    }
}
