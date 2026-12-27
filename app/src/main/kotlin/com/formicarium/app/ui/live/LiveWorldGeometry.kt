package com.formicarium.app.ui.live

import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.NestGrid
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/** Dünya sahnesindeki her şeyin ölçek ve konum kaynağı. Saf Kotlin; test edilebilir. */
object LiveWorldGeometry {
    const val WORLD_WIDTH = 1400f
    const val WORLD_HEIGHT = 2520f
    const val CELL_WORLD = 1.28f
    const val SPRITE_WORLD = 62f
    const val MAX_ZOOM = 5.5f
    const val FOCUS_ZOOM = 2.35f

    /**
     * v2.0: 1 km² sahanın 24 yuva noktası (4 sütun × 6 satır). Site sırası koloni listesinin
     * sırasıdır; tür/palet indeksi ayrı taşınır. Görsel noktalar saha girişlerinden türetilmiş
     * düzenlenmiş bir yerleşimdir, simülasyon koordinatı değildir.
     */
    val siteX = floatArrayOf(
        190f, 530f, 870f, 1210f,
        190f, 530f, 870f, 1210f,
        190f, 530f, 870f, 1210f,
        190f, 530f, 870f, 1210f,
        190f, 530f, 870f, 1210f,
        190f, 530f, 870f, 1210f,
    )
    val siteY = floatArrayOf(
        560f, 560f, 560f, 560f,
        900f, 900f, 900f, 900f,
        1240f, 1240f, 1240f, 1240f,
        1580f, 1580f, 1580f, 1580f,
        1920f, 1920f, 1920f, 1920f,
        2190f, 2190f, 2190f, 2190f,
    )
    val territoryRadius = FloatArray(24) { 142f }

    fun placement(index: Int, nest: NestGrid): NestPlacement {
        val i = index.coerceIn(0, siteX.size - 1)
        return NestPlacement(
            index = i,
            siteX = siteX[i],
            siteY = siteY[i],
            originX = siteX[i] - (nest.width * 0.5f + 0.5f) * CELL_WORLD,
            originY = siteY[i] - 8.5f * CELL_WORLD,
            nestWidth = nest.width,
            nestHeight = nest.height,
        )
    }

    fun roleScale(role: AntRole): Float = when (role) {
        AntRole.QUEEN -> 1.62f
        AntRole.SOLDIER -> 1.28f
        AntRole.WORKER -> 1.0f
        AntRole.SCOUT -> 1.04f
        AntRole.NURSE -> 0.96f
    }
}

data class NestPlacement(
    val index: Int,
    val siteX: Float,
    val siteY: Float,
    val originX: Float,
    val originY: Float,
    val nestWidth: Int,
    val nestHeight: Int,
) {
    fun worldX(gridX: Float): Float = originX + gridX * LiveWorldGeometry.CELL_WORLD
    fun worldY(gridY: Float): Float = originY + gridY * LiveWorldGeometry.CELL_WORLD
}

/** Bir bireyin o anki dünya üzerindeki çizim konumu. */
data class SampledAntWorld(
    val worldX: Float,
    val worldY: Float,
    val headingRad: Float,
    val bodyScale: Float,
    val walkPhase: Float = 0f,
)

/**
 * Görsel yürüyüş örnekleyicisi. Yuva içi rotalar [LiveAntRoute.points] üzerinde iki yönlü
 * ilerler; yüzeydeki toplayıcılar giriş çevresinde hafif eliptik, düzensiz bir devriye çizer.
 * Hem çizim hem de "karıncaya dokun" seçimi aynı örnekleyiciyi kullanır.
 */
object LiveAntAnimator {
    fun sample(
        route: LiveAntRoute,
        timeSec: Float,
        placement: NestPlacement,
        surfaceOrdinal: Int = 0,
    ): SampledAntWorld? {
        return if (route.onSurface) sampleSurface(route, timeSec, placement, surfaceOrdinal)
        else sampleNest(route, timeSec, placement)
    }

    private fun sampleNest(route: LiveAntRoute, time: Float, placement: NestPlacement): SampledAntWorld? {
        val points = route.points
        if (points.isEmpty()) return null
        val body = LiveWorldGeometry.SPRITE_WORLD * LiveWorldGeometry.roleScale(route.role)
        if (points.size == 1) {
            val heading = sin(time * 1.6f + route.phase * 6.283f) * 0.16f + if (route.role == AntRole.QUEEN) PI.toFloat() else 0f
            return SampledAntWorld(
                placement.worldX(points[0].x + 0.5f), placement.worldY(points[0].y + 0.5f),
                heading, body, time * 0.6f + route.phase * 4f,
            )
        }
        var total = 0f
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            total += hypot((b.x - a.x).toFloat(), (b.y - a.y).toFloat())
        }
        if (total <= 0f) return null
        val cycle = total * 2f
        // v1.4: hızlanıp yavaşlayan doğal adım ritmi; efektif zaman monoton arttığı için geri gitmez.
        val effectiveTime = time + 0.25f * sin(time * 0.55f + route.phase * 9f)
        val travel = ((effectiveTime * route.speedCellsPerSecond + route.phase * cycle) % cycle + cycle) % cycle
        val forward = travel <= total
        val distance = if (forward) travel else cycle - travel
        var accumulated = 0f
        var gx = points.last().x + 0.5f
        var gy = points.last().y + 0.5f
        var heading = 0f
        for (i in 0 until points.size - 1) {
            val a = points[i]
            val b = points[i + 1]
            val dx = (b.x - a.x).toFloat()
            val dy = (b.y - a.y).toFloat()
            val segment = hypot(dx, dy)
            if (segment <= 0f) continue
            if (distance <= accumulated + segment) {
                val f = (distance - accumulated) / segment
                gx = a.x + 0.5f + dx * f
                gy = a.y + 0.5f + dy * f
                heading = atan2(dy, dx)
                if (!forward) heading += PI.toFloat()
                break
            }
            accumulated += segment
        }
        // Duvara değmeden, hafif kıvrılarak yürüyüş
        val side = heading + (PI / 2).toFloat()
        val wobble = sin(time * 4.1f + route.phase * 32f) * 0.11f
        gx += cos(side) * wobble
        gy += sin(side) * wobble
        return SampledAntWorld(
            worldX = placement.worldX(gx),
            worldY = placement.worldY(gy),
            headingRad = heading + sin(time * 2.3f + route.phase * 20f) * 0.11f,
            bodyScale = body,
            walkPhase = travel * 2.6f + route.phase * 12f,
        )
    }

    private fun sampleSurface(route: LiveAntRoute, time: Float, placement: NestPlacement, ordinal: Int): SampledAntWorld {
        val phase = route.phase * 6.283185f + ordinal * 0.83f
        val idAbs = abs(route.id)
        val patrol = 13f + (idAbs % 6).toFloat() * 3.1f
        val omega = 0.19f + (idAbs % 5).toFloat() * 0.026f
        // v1.4: devriyede de durup hızlanan bir ritim ve bacak salınımı.
        val t = time + 0.30f * sin(time * 0.42f + phase * 1.7f)
        val rx = patrol * (1.0f + 0.22f * sin(t * 0.37f + phase * 1.7f))
        val ry = patrol * (0.40f + 0.15f * sin(t * 0.29f + phase))
        fun gxAt(t: Float): Float = placement.nestWidth * 0.5f + 0.5f + cos(t * omega + phase) * rx
        fun gyAt(t: Float): Float = 8.5f + sin(t * omega + phase) * ry + sin(t * 0.73f + phase * 2f) * 1.3f
        val gx = gxAt(t)
        val gy = gyAt(t)
        val dt = 0.04f
        val heading = atan2(gyAt(t + dt) - gy, gxAt(t + dt) - gx)
        return SampledAntWorld(
            worldX = placement.worldX(gx),
            worldY = placement.worldY(gy),
            headingRad = heading,
            bodyScale = LiveWorldGeometry.SPRITE_WORLD * LiveWorldGeometry.roleScale(route.role),
            walkPhase = time * (3.2f + (idAbs % 4) * 0.28f) + ordinal * 0.7f,
        )
    }
}
