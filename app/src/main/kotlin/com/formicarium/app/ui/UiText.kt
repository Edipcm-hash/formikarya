package com.formicarium.app.ui

import android.content.res.Resources
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import com.formicarium.app.R
import com.formicarium.app.i18n.AppLanguage
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.AntTask
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.DietType
import com.formicarium.domain.model.EventImportance
import com.formicarium.domain.model.EventType
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.ForagingStrategy
import com.formicarium.domain.model.InfectionType
import com.formicarium.domain.model.SimEvent
import com.formicarium.domain.model.SpeciesProfile
import com.formicarium.domain.model.WorldState
import java.text.NumberFormat
import java.util.Locale

/** Kök composable tarafından sağlanan aktif arayüz dili. */
val LocalAppLanguage = staticCompositionLocalOf { AppLanguage.TR }

@Composable
fun text(@StringRes id: Int, vararg args: Any): String =
    LocalContext.current.resources.getString(id, *args)

fun AppLanguage.locale(): Locale = Locale.forLanguageTag(isoCode)

fun formatNumber(value: Number, language: AppLanguage, digits: Int = 0): String {
    val format = NumberFormat.getNumberInstance(language.locale())
    format.maximumFractionDigits = digits
    format.minimumFractionDigits = digits
    return format.format(value)
}

fun formatPercent(value: Double, language: AppLanguage): String =
    formatNumber((value * 100).coerceIn(0.0, 100.0), language, 0) + "%"

fun speciesName(profile: SpeciesProfile, language: AppLanguage): String =
    if (language == AppLanguage.TR) profile.commonNameTr else profile.commonNameEn

fun statusLabel(language: AppLanguage, active: Boolean, queens: Int): String = when {
    !active -> if (language == AppLanguage.TR) "Çöktü" else "Collapsed"
    queens == 0 -> if (language == AppLanguage.TR) "Yetim" else "Orphaned"
    else -> if (language == AppLanguage.TR) "Yaşıyor" else "Living"
}

private val monthNamesTr = listOf("Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık")
private val monthNamesEn = listOf("January", "February", "March", "April", "May", "June", "July", "August", "September", "October", "November", "December")

fun monthName(month: Int, language: AppLanguage): String {
    val names = if (language == AppLanguage.TR) monthNamesTr else monthNamesEn
    return names[(month - 1).coerceIn(0, 11)]
}

fun monthRange(range: IntRange, language: AppLanguage): String =
    monthName(range.first, language) + " – " + monthName(range.last, language)

fun dateLine(year: Int, month: Int, day: Int, language: AppLanguage): String =
    "$day ${monthName(month, language)} ${year}"

fun dietLabel(diet: DietType, language: AppLanguage): String = when (language) {
    AppLanguage.TR -> when (diet) {
        DietType.GRANIVORE -> "Tohumcu"
        DietType.CARNIVORE -> "Etçil"
        DietType.OMNIVORE -> "Her şey yiyen"
        DietType.HONEYDEW -> "Bal özü ağırlıklı"
        DietType.FUNGUS -> "Yaprak kesici / mantarçıl"
    }
    AppLanguage.EN -> when (diet) {
        DietType.GRANIVORE -> "Granivore"
        DietType.CARNIVORE -> "Carnivore"
        DietType.OMNIVORE -> "Omnivore"
        DietType.HONEYDEW -> "Honeydew-leaning"
        DietType.FUNGUS -> "Fungus-growing"
    }
}

fun strategyLabel(strategy: ForagingStrategy, language: AppLanguage): String = when (strategy) {
    ForagingStrategy.SOLO -> if (language == AppLanguage.TR) "Tek başına" else "Solo"
    ForagingStrategy.TRAIL -> if (language == AppLanguage.TR) "İz üzerinden" else "Trail-following"
    ForagingStrategy.GROUP_RAID -> if (language == AppLanguage.TR) "Grup akını" else "Group raid"
}

fun roleLabel(role: AntRole, language: AppLanguage): String = when (language) {
    AppLanguage.TR -> when (role) {
        AntRole.QUEEN -> "Kraliçe"; AntRole.WORKER -> "İşçi"; AntRole.SOLDIER -> "Asker"
        AntRole.SCOUT -> "Kaşif"; AntRole.NURSE -> "Bakıcı"
    }
    AppLanguage.EN -> when (role) {
        AntRole.QUEEN -> "Queen"; AntRole.WORKER -> "Worker"; AntRole.SOLDIER -> "Soldier"
        AntRole.SCOUT -> "Scout"; AntRole.NURSE -> "Nurse"
    }
}

fun taskLabel(task: AntTask, language: AppLanguage): String {
    val tr = when (task) {
        AntTask.QUEEN -> "Yumurtluyor"; AntTask.NURSING -> "Kuluçka bakıyor"; AntTask.FORAGING -> "Besin topluyor"
        AntTask.SCAVENGING -> "Leş tarıyor"; AntTask.EXCAVATING -> "Kazı yapıyor"; AntTask.STORING -> "Depo düzenliyor"
        AntTask.PATROLLING -> "Bölgeyi tartıyor"; AntTask.DEFENDING -> "Yuvayı savunuyor"; AntTask.MIDDEN -> "Çöp taşıyor"
        AntTask.SCOUTING -> "Yol arıyor"; AntTask.IDLE -> "Dinleniyor"
    }
    if (language == AppLanguage.TR) return tr
    return when (task) {
        AntTask.QUEEN -> "Laying eggs"; AntTask.NURSING -> "Tending brood"; AntTask.FORAGING -> "Foraging"
        AntTask.SCAVENGING -> "Scavenging"; AntTask.EXCAVATING -> "Excavating"; AntTask.STORING -> "Storing"
        AntTask.PATROLLING -> "Patrolling"; AntTask.DEFENDING -> "Defending"; AntTask.MIDDEN -> "Carrying waste"
        AntTask.SCOUTING -> "Scouting"; AntTask.IDLE -> "Resting"
    }
}

fun foodKindLabel(kind: FoodKind, language: AppLanguage): String = if (language == AppLanguage.TR) when (kind) {
    FoodKind.HONEYDEW -> "bal özü"; FoodKind.PREY -> "av"; FoodKind.SEEDS -> "tohum"; FoodKind.FUNGUS -> "mantar"
} else when (kind) {
    FoodKind.HONEYDEW -> "honeydew"; FoodKind.PREY -> "prey"; FoodKind.SEEDS -> "seeds"; FoodKind.FUNGUS -> "fungus"
}

fun infectionLabel(type: InfectionType, language: AppLanguage): String = if (language == AppLanguage.TR) when (type) {
    InfectionType.NONE -> "temiz"; InfectionType.FUNGAL -> "mantar"; InfectionType.MITE -> "akar"
} else when (type) {
    InfectionType.NONE -> "clear"; InfectionType.FUNGAL -> "fungal"; InfectionType.MITE -> "mite"
}

fun chamberLabel(type: ChamberType, language: AppLanguage): String {
    val tr = when (type) {
        ChamberType.ROCK -> "kaya"; ChamberType.TUNNEL -> "tünel"; ChamberType.ENTRANCE -> "giriş"
        ChamberType.QUEEN_CHAMBER -> "kraliçe odası"; ChamberType.EGG_CHAMBER -> "yumurta odası"
        ChamberType.LARVA_CHAMBER -> "larva odası"; ChamberType.PUPA_CHAMBER -> "pupa odası"
        ChamberType.FOOD_STORE -> "besin deposu"; ChamberType.MIDDEN -> "çöp odası"; ChamberType.FUNGUS_GARDEN -> "mantar bahçesi"
    }
    if (language == AppLanguage.TR) return tr
    return when (type) {
        ChamberType.ROCK -> "rock"; ChamberType.TUNNEL -> "tunnel"; ChamberType.ENTRANCE -> "entrance"
        ChamberType.QUEEN_CHAMBER -> "queen chamber"; ChamberType.EGG_CHAMBER -> "egg chamber"
        ChamberType.LARVA_CHAMBER -> "larva chamber"; ChamberType.PUPA_CHAMBER -> "pupa chamber"
        ChamberType.FOOD_STORE -> "food store"; ChamberType.MIDDEN -> "midden"; ChamberType.FUNGUS_GARDEN -> "fungus garden"
    }
}

fun causeLabel(cause: String, language: AppLanguage): String {
    val tr = when (cause) { "age" -> "yaşlılık"; "disease" -> "hastalık"; "starvation" -> "açlık"; else -> "stres" }
    if (language == AppLanguage.TR) return tr
    return when (cause) { "age" -> "old age"; "disease" -> "disease"; "starvation" -> "starvation"; else -> "stress" }
}

fun weatherLabel(weather: com.formicarium.domain.model.Weather, language: AppLanguage): String = if (language == AppLanguage.TR) when (weather) {
    com.formicarium.domain.model.Weather.CLEAR -> "Açık"; com.formicarium.domain.model.Weather.CLOUDY -> "Bulutlu"
    com.formicarium.domain.model.Weather.RAIN -> "Yağmurlu"; com.formicarium.domain.model.Weather.HEATWAVE -> "Sıcak hava dalgası"
    com.formicarium.domain.model.Weather.COLD_SNAP -> "Soğuk hava"; com.formicarium.domain.model.Weather.SNOW -> "Kar"; com.formicarium.domain.model.Weather.DROUGHT -> "Kuraklık"
} else when (weather) {
    com.formicarium.domain.model.Weather.CLEAR -> "Clear"; com.formicarium.domain.model.Weather.CLOUDY -> "Cloudy"
    com.formicarium.domain.model.Weather.RAIN -> "Rain"; com.formicarium.domain.model.Weather.HEATWAVE -> "Heatwave"
    com.formicarium.domain.model.Weather.COLD_SNAP -> "Cold snap"; com.formicarium.domain.model.Weather.SNOW -> "Snow"; com.formicarium.domain.model.Weather.DROUGHT -> "Drought"
}

fun confidenceLabel(level: com.formicarium.domain.model.DataConfidence, language: AppLanguage): String = when (language) {
    AppLanguage.TR -> when (level) { com.formicarium.domain.model.DataConfidence.HIGH -> "Yüksek"; com.formicarium.domain.model.DataConfidence.MEDIUM -> "Orta"; com.formicarium.domain.model.DataConfidence.LOW -> "Düşük" }
    AppLanguage.EN -> when (level) { com.formicarium.domain.model.DataConfidence.HIGH -> "High"; com.formicarium.domain.model.DataConfidence.MEDIUM -> "Medium"; com.formicarium.domain.model.DataConfidence.LOW -> "Low" }
}

fun eventPresentation(res: Resources, language: AppLanguage, event: SimEvent, world: WorldState): Pair<String, String> =
    eventPresentation(res, language, event) { id ->
        id?.let { world.colony(it) }?.let { if (language == AppLanguage.TR) it.profile.commonNameTr else it.profile.commonNameEn }
    }

/**
 * v2.0: değişmez WorldFrame ekranları için koloni adını yalnız sağlanan çözümleyiciden alan
 * saf olay sunumu. Mutable WorldState'e erişmez.
 */
fun eventPresentation(res: Resources, language: AppLanguage, event: SimEvent, nameOf: (Long?) -> String?): Pair<String, String> {
    fun colonyName(id: Long?): String = id?.let(nameOf) ?: res.getString(R.string.timeline_someone)
    fun longArg(key: String, fallback: Long = -1L) = event.data[key]?.toLongOrNull() ?: fallback
    fun intArg(key: String) = event.data[key]?.toIntOrNull() ?: 0
    val name = colonyName(event.colonyId)
    val title: String
    val desc: String
    when (event.type) {
        EventType.COLONY_FOUNDED -> {
            title = res.getString(R.string.event_founded_title)
            desc = res.getString(R.string.event_founded_desc, name)
        }
        EventType.QUEEN_DIED -> {
            title = res.getString(R.string.event_queen_died_title)
            desc = res.getString(R.string.event_queen_died_desc, name, causeLabel(event.data["cause"] ?: "stress", language), intArg("ageDays"))
        }
        EventType.COLONY_COLLAPSED -> {
            title = res.getString(R.string.event_collapsed_title)
            desc = res.getString(R.string.event_collapsed_desc, name)
        }
        EventType.ORPHAN_DECLINE -> {
            title = res.getString(R.string.event_orphan_title)
            desc = res.getString(R.string.event_orphan_desc, name)
        }
        EventType.BATTLE -> {
            title = res.getString(R.string.event_battle_title)
            val plundered = intArg("foodTaken")
            desc = if (plundered > 0) {
                res.getString(
                    R.string.event_battle_desc_raid,
                    colonyName(longArg("winnerId")), colonyName(longArg("loserId")),
                    intArg("attackerLosses"), intArg("defenderLosses"), plundered,
                )
            } else {
                res.getString(
                    R.string.event_battle_desc,
                    colonyName(longArg("winnerId")), colonyName(longArg("loserId")),
                    intArg("attackerLosses"), intArg("defenderLosses"),
                )
            }
        }
        EventType.WAR_STARTED -> {
            title = res.getString(R.string.event_war_started_title)
            desc = res.getString(R.string.event_war_started_desc, name, colonyName(event.otherColonyId))
        }
        EventType.WAR_ENDED -> {
            title = res.getString(R.string.event_war_ended_title)
            desc = res.getString(R.string.event_war_ended_desc, name, colonyName(event.otherColonyId))
        }
        EventType.QUEEN_DUEL -> {
            title = res.getString(R.string.event_queen_duel_title)
            desc = res.getString(R.string.event_queen_duel_desc, colonyName(longArg("winnerId")), colonyName(longArg("loserId")))
        }
        EventType.DISEASE_OUTBREAK -> {
            title = res.getString(R.string.event_disease_title)
            val kind = runCatching { InfectionType.valueOf(event.data["type"].orEmpty()) }.getOrDefault(InfectionType.FUNGAL)
            desc = res.getString(R.string.event_disease_desc, name, infectionLabel(kind, language))
        }
        EventType.DISEASE_RECOVERED -> {
            title = res.getString(R.string.event_recovered_title)
            desc = res.getString(R.string.event_recovered_desc, name)
        }
        EventType.NUPTIAL_FLIGHT -> {
            title = res.getString(R.string.event_flight_title)
            desc = res.getString(R.string.event_flight_desc, name)
        }
        EventType.EXCAVATION -> {
            title = res.getString(R.string.event_excavation_title)
            val kind = runCatching { ChamberType.valueOf(event.data["type"].orEmpty()) }.getOrDefault(ChamberType.TUNNEL)
            desc = res.getString(R.string.event_excavation_desc, name, chamberLabel(kind, language), intArg("x"), intArg("y"))
        }
        EventType.STARVATION -> {
            title = res.getString(R.string.event_starvation_title)
            desc = res.getString(R.string.event_starvation_desc, name, intArg("deaths"))
        }
        EventType.BROOD_EMERGED -> {
            title = res.getString(R.string.event_brood_title)
            desc = res.getString(R.string.event_brood_desc, name, intArg("count"))
        }
        EventType.RESOURCE_DEPLETED -> {
            title = res.getString(R.string.event_depleted_title)
            val kind = runCatching { FoodKind.valueOf(event.data["kind"].orEmpty()) }.getOrDefault(FoodKind.SEEDS)
            desc = res.getString(R.string.event_depleted_desc, name, foodKindLabel(kind, language))
        }
        EventType.DAY_MILESTONE -> {
            title = res.getString(R.string.event_day_title)
            desc = res.getString(R.string.event_day_desc, name)
        }
        EventType.FIRST_CONTACT -> {
            title = res.getString(R.string.event_first_contact_title)
            desc = res.getString(R.string.event_first_contact_desc, name, colonyName(event.otherColonyId))
        }
        EventType.BORDER_SKIRMISH -> {
            title = res.getString(R.string.event_border_skirmish_title)
            desc = res.getString(
                R.string.event_border_skirmish_desc,
                colonyName(longArg("winnerId")), colonyName(longArg("loserId")),
                intArg("winnerLosses"), intArg("loserLosses"),
            )
        }
        EventType.TRUCE_SIGNED -> {
            title = res.getString(R.string.event_truce_title)
            desc = res.getString(R.string.event_truce_desc, name, colonyName(event.otherColonyId), intArg("days"))
        }
        EventType.WEATHER_CHANGED -> {
            title = res.getString(R.string.event_weather_title)
            val to = runCatching { com.formicarium.domain.model.Weather.valueOf(event.data["to"].orEmpty()) }
                .getOrDefault(com.formicarium.domain.model.Weather.CLEAR)
            desc = res.getString(R.string.event_weather_desc, weatherLabel(to, language))
        }
        EventType.DIAPAUSE_ENTERED -> {
            title = res.getString(R.string.event_diapause_entered_title)
            desc = res.getString(R.string.event_diapause_entered_desc, name)
        }
        EventType.DIAPAUSE_EXITED -> {
            title = res.getString(R.string.event_diapause_exited_title)
            desc = res.getString(R.string.event_diapause_exited_desc, name)
        }
        EventType.APHID_FARM_ESTABLISHED -> {
            title = res.getString(R.string.event_aphid_title)
            desc = res.getString(R.string.event_aphid_desc, name)
        }
        EventType.SUCCESSION_QUEEN -> {
            title = res.getString(R.string.event_succession_title)
            desc = res.getString(R.string.event_succession_desc, name)
        }
        EventType.FOOD_SPOILED -> {
            title = res.getString(R.string.event_spoiled_title)
            val kind = runCatching { FoodKind.valueOf(event.data["kind"].orEmpty()) }.getOrDefault(FoodKind.SEEDS)
            desc = res.getString(R.string.event_spoiled_desc, foodKindLabel(kind, language))
        }
    }
    return title to desc
}

fun importanceLabel(importance: EventImportance, language: AppLanguage): String = when (language) {
    AppLanguage.TR -> when (importance) { EventImportance.INFO -> "not"; EventImportance.NOTABLE -> "dikkat"; EventImportance.CRITICAL -> "kritik" }
    AppLanguage.EN -> when (importance) { EventImportance.INFO -> "info"; EventImportance.NOTABLE -> "notable"; EventImportance.CRITICAL -> "critical" }
}
