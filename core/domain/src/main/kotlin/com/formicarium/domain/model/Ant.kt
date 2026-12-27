package com.formicarium.domain.model

/**
 * Bireysel olarak izlenen karınca.
 *
 * [representative] = true olan işçiler, koloninin gerçek nüfus sayımlarından tohumlu RNG ile
 * seçilen gözlem örneklemidir. Kraliçeler her zaman gerçek bireylerdir. Nüfus toplamları
 * [CasteCounts] içinde kesin olarak tutulur; örneklem bireyler bu toplamları şişirmez.
 * Bu iki katmanlı yaklaşım, yüz binlerce işçili türlerde mobil cihazda çalışabilmeyi sağlar.
 */
data class Ant(
    val id: Long,
    val colonyId: Long,
    val role: AntRole,
    var ageDays: Double,
    /** 0..1 arasında enerji rezervi. */
    var energy: Double,
    var task: AntTask,
    /** Yuva kesitindeki hücre. */
    var position: GridPoint,
    /** 0..1 arasında sağlık. */
    var health: Double,
    var carriedLoad: FoodLoad? = null,
    /** Dış görevdeyken üzerinde bulunduğu yem alanı hücresi; iç görevde null. */
    var fieldPosition: FieldPoint? = null,
    /** İşçi/asker/kaşif/bakıcı örneklemi mi? Kraliçe için daima false. */
    val representative: Boolean,
)
