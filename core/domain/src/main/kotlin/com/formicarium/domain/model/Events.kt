package com.formicarium.domain.model

/**
 * Simülasyon günlüğüne yazılan yapısal olay. Metin içermez; uygulama katmanı bunu cihaz diline
 * göre biçimlendirir. [data] alanı sayısal/kimlik bilgilerini taşır.
 */
data class SimEvent(
    val id: Long,
    val tick: Long,
    val type: EventType,
    val importance: EventImportance,
    val colonyId: Long? = null,
    val otherColonyId: Long? = null,
    val data: Map<String, String> = emptyMap(),
)

/** Grafikler için günlük anlık görüntü. */
data class ColonySample(
    val tick: Long,
    val dayIndex: Long,
    val queens: Int,
    val workers: Int,
    val soldiers: Int,
    val scouts: Int,
    val nurses: Int,
    val eggs: Int,
    val larvae: Int,
    val pupae: Int,
    val foodTotalWde: Double,
    val morale: Double,
    val health: Double,
    val territoryShare: Double,
) {
    val adults: Int get() = queens + workers + soldiers + scouts + nurses
    val brood: Int get() = eggs + larvae + pupae
    val population: Int get() = adults + brood
}
