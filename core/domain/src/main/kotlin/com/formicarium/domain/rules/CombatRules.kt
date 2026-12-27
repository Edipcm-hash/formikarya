package com.formicarium.domain.rules

/**
 * Bir savaşta iki tarafın savaşma kapasitesi. [homeBonus] savunan taraf için 0.25, saldıran için 0'dır.
 */
data class BattleStats(
    val colonyId: Long,
    val soldiersCommitted: Int,
    val workersCommitted: Int,
    val aggression: Double,
    val morale: Double,
    val health: Double,
    val homeBonus: Double,
    val recentAttackPressure: Double,
) {
    val committed: Int get() = soldiersCommitted + workersCommitted

    /**
     * Savaş gücü: asker ağırlığı 3, destek işçisi 1; saldırganlık, moral, sağlık, yuva avantajı
     * ve son saldırı deneyimi çarpanlarıyla düzeltilir. Mutlak bir fiziksel birim değil, göreli
     * karşılaştırma puanıdır.
     */
    val power: Double
        get() {
            val base = soldiersCommitted * 3.0 + workersCommitted * 1.0
            val aggressionFactor = 0.50 + 0.50 * aggression.coerceIn(0.0, 1.0)
            val moraleFactor = 0.50 + 0.50 * morale.coerceIn(0.0, 1.0)
            val healthFactor = 0.50 + 0.50 * health.coerceIn(0.0, 1.0)
            val homeFactor = 1.0 + homeBonus.coerceAtLeast(0.0)
            val experience = 1.0 + 0.15 * recentAttackPressure.coerceIn(0.0, 1.0)
            return (base * aggressionFactor * moraleFactor * healthFactor * homeFactor * experience).coerceAtLeast(0.05)
        }
}

data class BattleResult(
    val aWon: Boolean,
    val winnerId: Long,
    val loserId: Long,
    val aSoldierLosses: Int,
    val aWorkerLosses: Int,
    val bSoldierLosses: Int,
    val bWorkerLosses: Int,
    /** Güç farkı çok büyükse ve RNG izin verdiyse kazanan, yenilenin kraliçe odasına ulaşır. */
    val queenDuel: Boolean,
)

/**
 * Savaş çözümü. Sonuç tamamen [BattleStats] ve verilen [rng]'ye bağlıdır.
 *
 * Kayıplar; güç dengesi (baskınlık) ve RNG sapmasıyla belirlenen oranların, gönderilen kuvvetlere
 * uygulanmasıyla bulunur. Askerler kayıpların yaklaşık %60'ını üstlenir; yetersizse kayıp
 * destek işçilerine kayar.
 */
object CombatRules {
    fun resolve(a: BattleStats, b: BattleStats, rng: RandomSource): BattleResult {
        require(a.committed > 0 && b.committed > 0) { "Savaşan tarafların en az bir birey göndermesi gerekir" }
        val jitterA = 0.88 + rng.nextDouble() * 0.24
        val jitterB = 0.88 + rng.nextDouble() * 0.24
        val powerA = a.power * jitterA
        val powerB = b.power * jitterB
        val aWon = powerA >= powerB
        val winnerPower = if (aWon) powerA else powerB
        val loserPower = if (aWon) powerB else powerA
        val dominance = (winnerPower / (winnerPower + loserPower)).coerceIn(0.5, 1.0)

        val winnerCasualtyRate = (0.035 + 0.10 * (1.0 - dominance) + rng.nextDouble() * 0.03).coerceIn(0.02, 0.24)
        val loserCasualtyRate = (0.14 + 0.36 * dominance + rng.nextDouble() * 0.06).coerceIn(0.10, 0.70)
        val winner = if (aWon) a else b
        val loser = if (aWon) b else a
        val winnerLosses = splitLosses(winner, winnerCasualtyRate)
        val loserLosses = splitLosses(loser, loserCasualtyRate)
        val q = rng.nextDouble()
        val queenDuel = dominance >= 0.80 && loserSoldiersRemaining(loser, loserLosses.first) <= 2 && q < 0.07

        return if (aWon) {
            BattleResult(
                aWon = true, winnerId = a.colonyId, loserId = b.colonyId,
                aSoldierLosses = winnerLosses.first, aWorkerLosses = winnerLosses.second,
                bSoldierLosses = loserLosses.first, bWorkerLosses = loserLosses.second,
                queenDuel = queenDuel,
            )
        } else {
            BattleResult(
                aWon = false, winnerId = b.colonyId, loserId = a.colonyId,
                aSoldierLosses = loserLosses.first, aWorkerLosses = loserLosses.second,
                bSoldierLosses = winnerLosses.first, bWorkerLosses = winnerLosses.second,
                queenDuel = queenDuel,
            )
        }
    }

    private fun loserSoldiersRemaining(loser: BattleStats, soldierLosses: Int): Int =
        (loser.soldiersCommitted - soldierLosses).coerceAtLeast(0)

    private fun splitLosses(side: BattleStats, casualtyRate: Double): Pair<Int, Int> {
        val total = (Math.round(side.committed * casualtyRate).toInt()).coerceIn(0, side.committed)
        var soldierLoss = (Math.round(total * 0.60).toInt()).coerceAtMost(side.soldiersCommitted)
        var workerLoss = (total - soldierLoss).coerceAtMost(side.workersCommitted)
        var left = total - soldierLoss - workerLoss
        if (left > 0) {
            val moreSoldiers = (side.soldiersCommitted - soldierLoss).coerceAtMost(left)
            soldierLoss += moreSoldiers
            left -= moreSoldiers
        }
        if (left > 0) {
            val moreWorkers = (side.workersCommitted - workerLoss).coerceAtMost(left)
            workerLoss += moreWorkers
        }
        return soldierLoss to workerLoss
    }
}
