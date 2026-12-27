package com.formicarium.domain.model

/**
 * Aynı gün yumurtlanmış ve aynı gelişim geçmişini paylaşan yumurta/larva/pupa grubu.
 *
 * Kraliçe günde yüzlerce yumurta bırakabildiği için her yumurtayı ayrı nesne yapmak yerine
 * günlük kohortlar tutulur. Bu, gelişim süresinin sıcaklığa bağlı dağılımını korurken bellek ve
 * işlem yükünü sınırlar.
 */
data class BroodCohort(
    val id: Long,
    var stage: BroodStage,
    /** Kronolojik yaş (gün). */
    var ageDays: Double = 0.0,
    /** Sıcaklık ve bakıma göre biriktirilmiş fizyolojik gelişim (referans gün). */
    var effectiveDevelopmentDays: Double = 0.0,
    var count: Int,
    var health: Double = 1.0,
    var ageSinceStageChangeDays: Double = 0.0,
)
