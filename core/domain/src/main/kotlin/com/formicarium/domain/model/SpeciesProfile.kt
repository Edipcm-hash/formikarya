package com.formicarium.domain.model

/** Tür verisinin ne kadar doğrudan literatüre dayandığını dürüstçe işaretler. */
enum class DataConfidence { HIGH, MEDIUM, LOW }

/**
 * Bir türün biyolojik parametreleri.
 *
 * Sayısal alanlar literatürdeki aralıkları taşır. Simülasyon başlarken her koloni bu aralıklar içinden
 * deterministik RNG ile kendi yaşam ömrü/olgunluk hedefini seçer; böylece tüm koloniler aynı sabit değerlerle
 * kopyalanmaz. Kaynak anahtarları docs/species-parameters.md içinde URL'lere çözülür.
 */
data class SpeciesProfile(
    val id: SpeciesId,
    val binomial: String,
    val commonNameTr: String,
    val commonNameEn: String,
    /** Küçük/medyan işçilerin yetişkin ömrü (gün). */
    val workerLifespanDays: IntRange,
    /** Asker/major işçiler varsa onların yetişkin ömrü (gün). */
    val soldierLifespanDays: IntRange?,
    val queenLifespanYears: IntRange,
    /** Referans sıcaklıkta yumurtadan ilk yetişkin işçiye kadar toplam gün. */
    val eggToWorkerDays: IntRange,
    /** Gelişimin durduğu alt sıcaklık eşiği (°C). */
    val developmentBaseTempC: Double,
    /** Literatürdeki gelişim süresinin geçerli olduğu sıcaklık aralığı (°C). */
    val developmentReferenceTempC: DoubleRange,
    val stageShares: StageShares,
    val colonySizeMature: IntRange,
    val diet: DietType,
    /** Gerçek, ayrık bir asker sınıfı veya belirgin major işçi polimorfizmi var mı? */
    val hasSoldiers: Boolean,
    /** 1 = Ocak ... 12 = Aralık. */
    val nuptialFlightMonths: IntRange,
    val nestDepthCm: IntRange,
    val temperatureRangeC: DoubleRange,
    val humidityRangePercent: IntRange,
    /** 1-10: literatürdeki saldırganlık tariflerinin niteliksel sentezi; ölçülmüş bir indeks değildir. */
    val aggressionLevel: Int,
    val foragingStrategy: ForagingStrategy,
    val diapauseRequired: Boolean,
    /** Olgun bir kolonide kraliçe başına günlük yumurta aralığı. */
    val queenEggsPerDay: IntRange,
    /** Aynı yuvada görülebilen kraliçe sayısı aralığı. */
    val queenNumberRange: IntRange,
    val workerSizeMm: DoubleRange,
    val queenSizeMm: DoubleRange,
    /** Depolama tamponu: koloninin kaç günlük enerji ihtiyacını depolayabildiği (model politikası). */
    val storageDays: Int,
    val sourceKeys: List<String>,
    val confidence: DataConfidence,
) {
    init {
        require(aggressionLevel in 1..10) { "Saldırganlık 1..10 aralığında olmalıdır" }
        require(nuptialFlightMonths.first in 1..12 && nuptialFlightMonths.last in 1..12) { "Uçuş ayları 1..12 olmalıdır" }
        require(queenEggsPerDay.first > 0 && colonySizeMature.first > 0) { "Üreme ve koloni büyüklüğü pozitif olmalıdır" }
    }
}
