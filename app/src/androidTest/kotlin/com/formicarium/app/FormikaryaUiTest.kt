package com.formicarium.app

import android.Manifest
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.pinch
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.rule.GrantPermissionRule
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.assertTrue
import org.junit.runner.RunWith

/**
 * Compose UI instrumentasyon testleri: gerçek MainActivity, gerçek Room veritabanı ve
 * gerçek motor süreciyle temel kullanıcı akışlarını doğrular.
 */
@RunWith(AndroidJUnit4::class)
class FormikaryaUiTest {
    @get:Rule(order = 0)
    val notificationPermission: GrantPermissionRule =
        GrantPermissionRule.grant(Manifest.permission.POST_NOTIFICATIONS)

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    @Before
    fun ensureEnglishAndGarden() {
        waitForTag("screen_home")
        compose.onNodeWithTag("tab_settings").performClick()
        waitForTag("screen_settings")
        compose.onNodeWithTag("language_en").performClick()
        waitForText("Quiet controls")
        compose.onNodeWithTag("tab_field").performClick()
        waitForTag("screen_home")
    }

    private fun waitForTag(tag: String, timeoutMs: Long = 30_000, unmerged: Boolean = false) {
        compose.waitUntil(timeoutMs) {
            runCatching { compose.onAllNodesWithTag(tag, useUnmergedTree = unmerged).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
        }
    }

    private fun waitForText(text: String, timeoutMs: Long = 30_000) {
        compose.waitUntil(timeoutMs) {
            runCatching { compose.onAllNodesWithText(text).fetchSemanticsNodes().isNotEmpty() }.getOrDefault(false)
        }
    }

    @Test
    fun gardenShowsHeroSpeedControlsFieldAndColonyCards() {
        compose.onNodeWithText("The shared field").assertExists()
        compose.onNodeWithTag("rate_REAL_TIME").assertExists()
        compose.onNodeWithTag("rate_ACCELERATED").assertExists()
        compose.onNodeWithTag("rate_TIME_LAPSE").assertExists()

        // Hız geçişi çökmeden uygulanır; test sonunda varsayılan 3600×'e dönülür.
        compose.onNodeWithTag("rate_ACCELERATED").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("rate_TIME_LAPSE").performClick()
        compose.waitForIdle()

        compose.onNodeWithTag("screen_home").performScrollToNode(hasTestTag("colony_card"))
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("colony_card").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithTag("colony_card")[0].assertExists()
        compose.onNodeWithText("Colonies").assertExists()
    }

    @Test
    fun colonyDetailDrawsNestViewerAndBackReturnsToGarden() {
        compose.onNodeWithTag("screen_home").performScrollToNode(hasTestTag("colony_card"))
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("colony_card").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onAllNodesWithTag("colony_card")[0].performClick()
        waitForTag("screen_detail")
        compose.onNodeWithTag("nest_viewer").assertExists()
        compose.onNodeWithText("NEST CUTAWAY").assertExists()
        compose.onNodeWithTag("screen_detail").performScrollToNode(hasTestTag("detail_relations_card"))
        compose.onNodeWithTag("detail_relations_card").assertExists()
        compose.onNodeWithTag("screen_detail").performScrollToNode(hasTestTag("detail_back"))
        compose.onNodeWithTag("detail_back").performClick()
        waitForTag("screen_home")
        compose.onNodeWithText("The shared field").assertExists()
    }

    @Test
    fun timelineAndSpeciesTabsRenderContentAndOfflineTrivia() {
        compose.onNodeWithTag("tab_journal").performClick()
        waitForTag("screen_journal")
        waitForTag("screen_timeline")
        compose.onNodeWithText("The colony diary").assertExists()

        compose.onNodeWithTag("tab_atlas").performClick()
        waitForTag("screen_atlas")
        compose.onNodeWithTag("atlas_colonies_list").assertExists()
        compose.onNodeWithTag("atlas_tab_species").performClick()
        waitForTag("screen_species")
        compose.onNodeWithText("Six real neighbours").assertExists()
        compose.onNodeWithTag("trivia_card").assertExists()
        // Çevrimdışı bilgi kümesi yüklenene kadar "Başka bir not" görünür olur.
        waitForText("Another note")
        compose.onNodeWithTag("screen_species").performScrollToNode(hasTestTag("species_card"))
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("species_card").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("screen_species").assertExists()
    }

    @Test
    fun languageSwitchesTurkishAndEnglishWithoutRestart() {
        compose.onNodeWithTag("tab_settings").performClick()
        waitForTag("screen_settings")
        compose.onNodeWithTag("language_tr").performClick()
        waitForText("Sessiz kumandalar")

        compose.onNodeWithTag("tab_field").performClick()
        waitForText("Ortak dış alan")

        compose.onNodeWithTag("tab_settings").performClick()
        waitForTag("screen_settings")
        compose.onNodeWithTag("language_en").performClick()
        waitForText("Quiet controls")
    }

    @Test
    fun sampleNoteButtonIsReachableInSettings() {
        compose.onNodeWithTag("tab_settings").performClick()
        waitForTag("screen_settings")
        compose.onNodeWithTag("screen_settings").performScrollToNode(hasTestTag("sample_note_button"))
        compose.waitUntil(10_000) {
            compose.onAllNodesWithTag("sample_note_button").fetchSemanticsNodes().isNotEmpty()
        }
        compose.onNodeWithTag("sample_note_button").performClick()
        compose.waitForIdle()
        compose.onNodeWithTag("screen_settings").assertExists()
    }

    @Test
    fun liveViewOpensFullScreenSwitchesColonyAndExitsBackToGarden() {
        compose.onNodeWithTag("screen_home").performScrollToNode(hasTestTag("live_open_button"))
        // Live görünüm sürekli 60 FPS frame döngüsü çalıştırır; test saatini bu bölümde kendimiz süreriz.
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("live_open_button").performClick()
        waitForLiveTag("screen_live")
        compose.onNodeWithTag("live_canvas", useUnmergedTree = true).assertExists()
        compose.onNodeWithTag("live_species_name", useUnmergedTree = true).assertTextEquals("Messor barbarus")
        assertTrue(liveTagText("live_zoom_level") == "1.0×")

        // Komşuluk Defteri açılır, kapatılır; gerçek Rivalry verisinden gelen satırlar çizilir.
        compose.onNodeWithTag("live_relations_button", useUnmergedTree = true).performClick()
        waitForLiveTag("live_relations_panel")
        compose.onNodeWithTag("live_relations_close", useUnmergedTree = true).performClick()
        waitForLiveTagGone("live_relations_panel")

        // Düğmeyle yakınlaşma seçili koloniye odaklanır; tüm dünyaya dönüş 1.0× yapar.
        compose.onNodeWithTag("live_zoom_in", useUnmergedTree = true).performClick()
        waitForLiveText("live_zoom_level") { it != "1.0×" }
        compose.onNodeWithTag("live_fit", useUnmergedTree = true).performClick()
        waitForLiveText("live_zoom_level") { it == "1.0×" }

        compose.onNodeWithTag("live_chip_1", useUnmergedTree = true).performClick()
        waitForLiveSpecies("Camponotus ligniperda")
        compose.onNodeWithTag("live_exit", useUnmergedTree = true).performClick()
        compose.mainClock.autoAdvance = true
        waitForTag("screen_home")
        assertTrue(compose.onAllNodesWithTag("screen_live", useUnmergedTree = true).fetchSemanticsNodes().isEmpty())
        compose.onNodeWithText("The shared field").assertExists()
    }

    @Test
    fun liveViewAcceptsPinchZoomOnTheWorldCanvas() {
        compose.onNodeWithTag("screen_home").performScrollToNode(hasTestTag("live_open_button"))
        compose.mainClock.autoAdvance = false
        compose.onNodeWithTag("live_open_button").performClick()
        waitForLiveTag("screen_live")
        assertTrue(liveTagText("live_zoom_level") == "1.0×")

        compose.onNodeWithTag("live_canvas", useUnmergedTree = true).performTouchInput {
            pinch(
                start0 = Offset(centerX - 90f, centerY),
                end0 = Offset(centerX - 310f, centerY),
                start1 = Offset(centerX + 90f, centerY),
                end1 = Offset(centerX + 310f, centerY),
                durationMillis = 450,
            )
        }
        waitForLiveText("live_zoom_level") { it != "1.0×" }

        compose.onNodeWithTag("live_exit", useUnmergedTree = true).performClick()
        compose.mainClock.autoAdvance = true
        waitForTag("screen_home")
    }

    private fun liveTagText(tag: String): String =
        compose.onNodeWithTag(tag, useUnmergedTree = true).fetchSemanticsNode()
            .config.getOrNull(SemanticsProperties.Text)?.joinToString("") { it.text }.orEmpty()

    private fun waitForLiveText(tag: String, predicate: (String) -> Boolean) {
        var found = false
        for (i in 0 until 80) {
            compose.mainClock.advanceTimeBy(100)
            val value = runCatching { liveTagText(tag) }.getOrDefault("")
            if (predicate(value)) {
                found = true
                break
            }
        }
        assertTrue("Canlı metin '$tag' beklenen değere ulaşmadı", found)
    }

    private fun waitForLiveTag(tag: String) {
        var found = false
        for (i in 0 until 80) {
            compose.mainClock.advanceTimeBy(100)
            if (compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isNotEmpty()) {
                found = true
                break
            }
        }
        assertTrue("Canlı gözlem katmanı açılmadı", found)
    }

    private fun waitForLiveSpecies(expected: String) {
        var found = false
        for (i in 0 until 60) {
            compose.mainClock.advanceTimeBy(100)
            val ok = runCatching {
                compose.onNodeWithTag("live_species_name", useUnmergedTree = true).assertTextEquals(expected)
                true
            }.getOrDefault(false)
            if (ok) {
                found = true
                break
            }
        }
        assertTrue("Koloni değişimi '$expected' başlığını getirmedi", found)
    }

    private fun waitForLiveTagGone(tag: String) {
        var gone = false
        for (i in 0 until 60) {
            compose.mainClock.advanceTimeBy(100)
            if (compose.onAllNodesWithTag(tag, useUnmergedTree = true).fetchSemanticsNodes().isEmpty()) {
                gone = true
                break
            }
        }
        assertTrue("'$tag' kapanmadı", gone)
    }
}
