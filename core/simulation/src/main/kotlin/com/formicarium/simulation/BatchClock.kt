package com.formicarium.simulation

import com.formicarium.domain.model.ObservationRate
import com.formicarium.domain.model.SimulationTiming
import kotlin.math.floor

data class CatchUpPlan(
    val ticksToRun: Long,
    val carrySimSeconds: Double,
    val simSecondsPlanned: Double,
)

/**
 * Gerçek zamanlı gözlem ile çevrimdışı ilerleme arasındaki köprü.
 *
 * Simülasyon zamanı gerçek zamandan [ObservationRate.multiplier] ile ayrılır:
 *  - 1x:    gerçek zamanla aynı,
 *  - 60x:   bir gerçek saniye = bir sim dakikası,
 *  - 3600x: bir gerçek saniye = bir sim saati.
 *
 * Kalan küsurat sim saniyesi [carrySimSeconds] olarak taşınır; böylece ardışık çağrılar
 * tick kaybetmez ve "şimdi - son kayıt" süresi tam olarak ilerletilir.
 */
object BatchCatchUp {
    fun plan(
        elapsedRealMillis: Long,
        rate: ObservationRate,
        carrySimSeconds: Double = 0.0,
    ): CatchUpPlan {
        require(elapsedRealMillis >= 0) { "Geçen gerçek süre negatif olamaz" }
        require(carrySimSeconds >= 0.0) { "Artık sim süresi negatif olamaz" }
        val elapsedSimSeconds = elapsedRealMillis / 1000.0 * rate.multiplier
        val total = elapsedSimSeconds + carrySimSeconds
        val ticks = floor(total / SimulationTiming.TICK_SECONDS).toLong()
        val carry = total - ticks * SimulationTiming.TICK_SECONDS
        return CatchUpPlan(ticks, carry, total)
    }
}

/**
 * Uygulama açıldığında ya da ön plana döndüğünde `now - lastSaved` süresini İLERLETİR.
 * Tick döngüsü motorun `advance` fonksiyonunda gerçek batch olarak koşar; burada yalnızca
 * süre planlaması ve deterministik artık yönetimi yapılır.
 */
object OfflineCatchUp {
    fun apply(
        engine: SimulationEngine,
        state: SimulationState,
        elapsedRealMillis: Long,
        rate: ObservationRate,
    ): SimulationState {
        val plan = BatchCatchUp.plan(elapsedRealMillis, rate, state.carrySimSeconds)
        val advanced = engine.advance(state, plan.ticksToRun)
        return advanced.copy(carrySimSeconds = plan.carrySimSeconds)
    }
}
