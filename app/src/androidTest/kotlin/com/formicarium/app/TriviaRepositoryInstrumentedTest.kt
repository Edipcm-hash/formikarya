package com.formicarium.app

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.formicarium.app.content.TriviaRepository
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TriviaRepositoryInstrumentedTest {
    @Test
    fun curatedPoolHasOneHundredTwentyTo150UniqueSourcedNotes() = runBlocking {
        val repository = TriviaRepository(ApplicationProvider.getApplicationContext())
        val facts = repository.interesting()
        assertTrue("Beklenen 120–150 özenli not, bulunan ${facts.size}", facts.size in 120..150)
        assertEquals("Not kimlikleri benzersiz olmalı", facts.size, facts.map { it.id }.toSet().size)
        assertTrue("Her notun kaynağı olmalı", facts.all { it.source.isNotBlank() })
        assertTrue("Türkçe ve İngilizce metin dolu olmalı", facts.all { it.textTr.isNotBlank() && it.textEn.isNotBlank() })
    }
}
