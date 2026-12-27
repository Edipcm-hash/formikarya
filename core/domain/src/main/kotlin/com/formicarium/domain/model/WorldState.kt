package com.formicarium.domain.model

/** Simülasyon motoru ve gözlem katmanı için yapılandırma. Testler daha küçük ızgaralarla çalışabilir. */
data class WorldConfig(
    val nestWidth: Int = NestArchitect.DEFAULT_WIDTH,
    val nestHeight: Int = NestArchitect.DEFAULT_HEIGHT,
    val fieldWidth: Int = 60,
    val fieldHeight: Int = 40,
    val focalAntsPerColony: Int = 48,
    val eventLogCapacity: Int = 600,
    val historyCapacity: Int = 400,
    val worldWidthCells: Int = 200,
    val worldHeightCells: Int = 120,
    /** v2.0: tür başına koloni sayısı. Varsayılan 1 eski altı kolonili dünyaları/testleri korur. */
    val coloniesPerSpecies: Int = 1,
)

/**
 * Ortak makroiklim. Altı tür aynı dış ortamı paylaşır; türlerin sıcaklık/nem toleransları
 * farklı olduğu için aynı hava farklı kolonileri farklı etkiler.
 */
data class EnvironmentState(
    var dayOfYear: Int = 60,
    var year: Int = 1,
    var hourOfDay: Int = 0,
    var season: Season = Season.SPRING,
    var airTemperatureC: Double = 15.0,
    var deepSoilTemperatureC: Double = 13.0,
    var humidityPercent: Double = 60.0,
    var rainfallMm: Double = 0.0,
    var weather: Weather = Weather.CLEAR,
    /** v2.0: hava geçişi için son darbe; WeatherEngine tarafından yönetilir. */
    var previousWeather: Weather = Weather.CLEAR,
    var weatherRemainingTicks: Int = 0,
    var weatherTransitionTick: Long = -1L,
    /** 0..1 yüzey nemi; yağmur/kuraklıkta değişir, besin yenilenmesini etkiler. */
    var surfaceHumidity: Double = 0.5,
    var daylightHours: Double = 12.0,
    var dailyMeanTemperatureC: Double = 15.0,
    var dailyMeanHumidityPercent: Double = 60.0,
)

/**
 * Dünyanın bütün kalıcı durumu. [tick] 3 sim dakikalık sabit adımların sayısıdır.
 * Rastgelelik durumu bilinçli olarak bu sınıfın dışında, simülasyon katmanındaki RNG'dedir.
 */
class WorldState(
    val seed: Long,
    val config: WorldConfig,
    val environment: EnvironmentState,
    val colonies: MutableList<Colony>,
    val ground: ForagingGround,
    val events: MutableList<SimEvent> = mutableListOf(),
    var tick: Long = 0,
    var nextEntityId: Long = 1,
    var lastDayIndex: Long = -1,
    var lastSimYear: Int = 1,
    /** v2.0: dünya seviyesindeki yaprak biti düğümleri; sahiplik Long koloni kimliğidir. */
    val aphidPatches: MutableList<AphidPatch> = mutableListOf(),
    /** v2.0: aynı sim gününde en fazla üç dış besin bırakılabilir. */
    var offeringsToday: Int = 0,
    var offeringsDayIndex: Long = -1,
) {
    fun newId(): Long = nextEntityId++

    fun colony(id: Long): Colony? = colonies.firstOrNull { it.id == id }

    /** Olay günlüğü kapasitesi sınırlıdır; eski olaylar düşer. */
    fun emit(event: SimEvent) {
        events.add(event)
        if (events.size > config.eventLogCapacity) {
            events.removeAt(0)
        }
    }

    fun aliveColonies(): List<Colony> = colonies.filter { it.alive }
}

object SimulationTiming {
    const val ENGINE_HZ = 20
    const val SECONDS_PER_DAY = 86_400L
    /** Sabit simülasyon tick'i: 3 sim dakikası. Günde 480 tick; 3600x hızda 20 Hz'e denk gelir. */
    const val TICK_SECONDS = 180L
    const val TICKS_PER_DAY = SECONDS_PER_DAY / TICK_SECONDS
    const val START_MONTH = 4
    const val START_DAY_OF_MONTH = 15
    const val START_DAY_OF_YEAR = 105
    const val DAYS_PER_YEAR = 365
}
