package com.formicarium.domain.rules

import com.formicarium.domain.model.DietType
import com.formicarium.domain.model.FieldPoint
import com.formicarium.domain.model.FoodKind
import com.formicarium.domain.model.ForagingStrategy
import com.formicarium.domain.model.SpeciesProfile
import kotlin.math.abs

/** Besin türüne göre toplayıcılık payları. Paylar toplamı 1.0'dır. */
object ForagingRules {
    fun dietShares(diet: DietType): Map<FoodKind, Double> = when (diet) {
        DietType.GRANIVORE -> mapOf(FoodKind.SEEDS to 0.80, FoodKind.PREY to 0.20)
        DietType.HONEYDEW -> mapOf(FoodKind.HONEYDEW to 0.70, FoodKind.PREY to 0.30)
        DietType.OMNIVORE -> mapOf(FoodKind.HONEYDEW to 0.40, FoodKind.PREY to 0.35, FoodKind.SEEDS to 0.25)
        DietType.CARNIVORE -> mapOf(FoodKind.PREY to 0.90, FoodKind.HONEYDEW to 0.10)
        DietType.FUNGUS -> mapOf(FoodKind.FUNGUS to 1.0)
    }

    /**
     * Bir toplayıcının günde toplayabildiği brüt WDE. Strateji farkı model parametresidir:
     * grup akınları en yüksek verimi üretir; soliter türler büyük bireysel yüklerle,
     * iz kullanan türler ise daha çok sayıda toplayıcının iş birliğiyle beslenir.
     */
    fun grossYieldPerForagerDay(strategy: ForagingStrategy): Double = when (strategy) {
        ForagingStrategy.SOLO -> 12.5
        ForagingStrategy.TRAIL -> 11.0
        ForagingStrategy.GROUP_RAID -> 14.5
    }

    /** Sahadaki koşu hattı (Bresenham). İz ve etki haritası bu hücrelere yazılır. */
    fun lineCells(from: FieldPoint, to: FieldPoint): List<FieldPoint> {
        val cells = mutableListOf<FieldPoint>()
        var x0 = from.x
        var y0 = from.y
        val x1 = to.x
        val y1 = to.y
        val dx = abs(x1 - x0)
        val sx = if (x0 < x1) 1 else -1
        val dy = -abs(y1 - y0)
        val sy = if (y0 < y1) 1 else -1
        var err = dx + dy
        while (true) {
            cells.add(FieldPoint(x0, y0))
            if (x0 == x1 && y0 == y1) break
            val e2 = 2 * err
            if (e2 >= dy) { err += dy; x0 += sx }
            if (e2 <= dx) { err += dx; y0 += sy }
        }
        return cells
    }

    fun kindPreference(profile: SpeciesProfile, kind: FoodKind): Double = dietShares(profile.diet)[kind] ?: 0.0
}
