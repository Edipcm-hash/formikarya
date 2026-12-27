package com.formicarium.app.ui.live

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.core.graphics.createBitmap
import com.formicarium.domain.model.AntRole
import com.formicarium.domain.model.Chamber
import com.formicarium.domain.model.ChamberType
import com.formicarium.domain.model.NestGrid
import java.util.Random
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt

private const val TAU_F = (PI * 2).toFloat()
private const val NEST_BITMAP_SCALE = 4.4f
private const val ANT_SPRITE_PX = 160f

private fun Color.a(alpha: Float): Int = copy(alpha = alpha.coerceIn(0f, 1f)).toArgb()
private fun Color.rgb(): Int = toArgb()

private fun softField(canvas: AndroidCanvas, x: Float, y: Float, radius: Float, color: Color, alpha: Float) {
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        shader = RadialGradient(
            x, y, radius,
            intArrayOf(color.a(alpha), color.a(alpha * 0.44f), color.a(0f)),
            floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP,
        )
    }
    canvas.drawRect(x - radius, y - radius, x + radius, y + radius, paint)
}

/**
 * Devasa sahanın zeminini bir kez üretir: yosun adacıkları, toprak taneleri, çakıllar, ince
 * kökler, eşyükselti izleri ve altı koloninin renkli iklim lekeleri. Gerçek dünya fotoğrafı
 * değil; ilk saha defteri tasarımındaki karanlık, organik toprak dili.
 */
@SuppressLint("UseKtx")
fun renderWorldTerrain(seed: Long): ImageBitmap {
    val resolution = 1.1f
    val w = (LiveWorldGeometry.WORLD_WIDTH * resolution).roundToInt()
    val h = (LiveWorldGeometry.WORLD_HEIGHT * resolution).roundToInt()
    val bitmap = createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    canvas.scale(resolution, resolution)
    val rng = Random(seed xor 0x51ED270BL)
    val hit = Paint(Paint.ANTI_ALIAS_FLAG)
    val worldW = LiveWorldGeometry.WORLD_WIDTH
    val worldH = LiveWorldGeometry.WORLD_HEIGHT
    canvas.drawColor(Color(0xFF071410).rgb())

    // 1) Geniş renk alanları: altı yaşam bölgesi + ıslak yosun/kil/çayır lekeleri
    for (i in 0 until 6) {
        val palette = livePalette(i)
        softField(canvas, LiveWorldGeometry.siteX[i], LiveWorldGeometry.siteY[i] + 40f, LiveWorldGeometry.territoryRadius[i] * 1.18f, palette.glow, 0.075f)
    }
    softField(canvas, worldW * 0.50f, 160f, 460f, Color(0xFF255B45), 0.36f)
    softField(canvas, worldW * 0.12f, 900f, 380f, Color(0xFF2A5B4A), 0.28f)
    softField(canvas, worldW * 0.88f, 1050f, 400f, Color(0xFF124744), 0.32f)
    softField(canvas, worldW * 0.5f, 1600f, 450f, Color(0xFF3F5425), 0.26f)
    softField(canvas, worldW * 0.12f, 2190f, 330f, Color(0xFF162E25), 0.35f)
    softField(canvas, worldW * 0.88f, 2320f, 360f, Color(0xFF124441), 0.33f)
    softField(canvas, worldW * 0.53f, 1900f, 330f, Color(0xFF493B22), 0.22f)

    // 2) Yumuşak eşyükselti halkaları; toprağın nabzı gibi çok düşük alfalı
    hit.style = Paint.Style.STROKE
    hit.strokeCap = Paint.Cap.ROUND
    repeat(15) {
        val cx = 90f + rng.nextFloat() * (worldW - 180f)
        val cy = 130f + rng.nextFloat() * (worldH - 260f)
        val base = 100f + rng.nextFloat() * 250f
        val phase = rng.nextFloat() * TAU_F
        val rings = 2 + rng.nextInt(3)
        repeat(rings) { i ->
            val radius = base + i * (30f + rng.nextFloat() * 27f)
            val path = wobblyPath(cx + (rng.nextFloat() - 0.5f) * 26f, cy + (rng.nextFloat() - 0.5f) * 22f, radius, phase + i * 0.35f, 84, 0.055f + rng.nextFloat() * 0.026f)
            if (i == 0) {
                hit.style = Paint.Style.FILL
                hit.color = Color(0xFF7EAB77).a(0.016f)
                canvas.drawPath(path, hit)
            }
            hit.style = Paint.Style.STROKE
            hit.strokeWidth = 1.0f + rng.nextFloat() * 0.5f
            hit.color = Color(0xFFA3CB91).a(0.055f + rng.nextFloat() * 0.025f)
            canvas.drawPath(path, hit)
        }
    }

    // 3) Yosun adacıkları ve binlerce küçük yosun teli
    val mossCenters = ArrayList<Triple<Float, Float, Float>>()
    repeat(22) {
        val x = 35f + rng.nextFloat() * (worldW - 70f)
        val y = 50f + rng.nextFloat() * (worldH - 100f)
        val radius = 46f + rng.nextFloat() * 112f
        mossCenters.add(Triple(x, y, radius))
        softField(canvas, x, y, radius, Color(0xFF7DAA5C), 0.115f)
    }
    hit.style = Paint.Style.STROKE
    hit.strokeCap = Paint.Cap.ROUND
    repeat(2400) {
        val patch = mossCenters[rng.nextInt(mossCenters.size)]
        val angle = rng.nextFloat() * TAU_F
        val distance = sqrt(rng.nextFloat()) * patch.third * 0.93f
        val x = patch.first + cos(angle) * distance
        val y = patch.second + sin(angle) * distance * 0.72f
        val length = 1.2f + rng.nextFloat() * 3.3f
        val a = rng.nextFloat() * TAU_F
        hit.color = Color(
            red = (0.42f + rng.nextFloat() * 0.24f), green = (0.54f + rng.nextFloat() * 0.22f),
            blue = (0.29f + rng.nextFloat() * 0.15f), alpha = 0.05f + rng.nextFloat() * 0.16f,
        ).rgb()
        hit.strokeWidth = 0.6f + rng.nextFloat() * 0.65f
        canvas.drawLine(x, y, x + cos(a) * length, y + sin(a) * length, hit)
    }

    // 4) Toprak taneleri, mineral kırıntıları
    hit.style = Paint.Style.FILL
    repeat(4600) {
        val x = rng.nextFloat() * worldW
        val y = rng.nextFloat() * worldH
        val light = rng.nextBoolean()
        val alpha = if (light) 0.035f + rng.nextFloat() * 0.10f else 0.12f + rng.nextFloat() * 0.26f
        hit.color = if (light) {
            Color(
                red = 0.54f + rng.nextFloat() * 0.22f, green = 0.61f + rng.nextFloat() * 0.18f,
                blue = 0.45f + rng.nextFloat() * 0.15f, alpha = alpha,
            ).rgb()
        } else {
            Color(
                red = rng.nextFloat() * 0.055f, green = 0.05f + rng.nextFloat() * 0.06f,
                blue = 0.04f + rng.nextFloat() * 0.04f, alpha = alpha,
            ).rgb()
        }
        val r = 0.35f + rng.nextFloat() * rng.nextFloat() * 2.4f
        val rx = r * (1f + rng.nextFloat() * 0.8f)
        canvas.drawOval(RectF(x - rx, y - r, x + rx, y + r), hit)
    }
    repeat(72) {
        val x = rng.nextFloat() * worldW
        val y = rng.nextFloat() * worldH
        hit.color = Color(0xFFE7D19B).a(0.08f + rng.nextFloat() * 0.16f)
        canvas.drawCircle(x, y, 0.6f + rng.nextFloat() * 1.1f, hit)
    }

    // 5) Çakıl taşları: gölge + gövde + ince ışık halkası
    repeat(31) {
        val x = 35f + rng.nextFloat() * (worldW - 70f)
        val y = 35f + rng.nextFloat() * (worldH - 70f)
        val rx = 5f + rng.nextFloat() * 12f
        val ry = rx * (0.45f + rng.nextFloat() * 0.25f)
        val rotation = rng.nextFloat() * 360f
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotation)
        hit.style = Paint.Style.FILL
        hit.color = Color(0xFF030907).copy(alpha = 0.28f).rgb()
        canvas.drawOval(RectF(-rx * 1.03f + 2.5f, -ry * 1.12f + 3f, rx * 1.03f + 2.5f, ry * 1.12f + 3f), hit)
        hit.color = Color(
            red = 0.20f + rng.nextFloat() * 0.10f,
            green = 0.28f + rng.nextFloat() * 0.11f,
            blue = 0.24f + rng.nextFloat() * 0.09f,
            alpha = 0.48f,
        ).rgb()
        canvas.drawOval(RectF(-rx, -ry, rx, ry), hit)
        hit.style = Paint.Style.STROKE
        hit.strokeWidth = 0.75f
        hit.color = Color(0xFFBED4B6).a(0.11f)
        canvas.drawArc(RectF(-rx, -ry, rx, ry), 194f, 60f, false, hit)
        canvas.restore()
    }

    // 6) İnce kökler: toprağın hafızası
    fun root(x0: Float, y0: Float, angle: Float, length: Float, width: Float, depth: Int) {
        val steps = 10
        val bend = (rng.nextFloat() - 0.5f) * 0.9f
        var px = x0
        var py = y0
        for (s in 0 until steps) {
            val a = angle + bend * s / steps
            val nx = px + cos(a) * length / steps
            val ny = py + sin(a) * length / steps
            hit.style = Paint.Style.STROKE
            hit.strokeCap = Paint.Cap.ROUND
            hit.color = Color(0xFFC49F6A).copy(alpha = if (depth == 0) 0.16f else 0.075f + depth * 0.012f).rgb()
            hit.strokeWidth = max(0.5f, width * (1f - s.toFloat() / steps * 0.7f))
            canvas.drawLine(px, py, nx, ny, hit)
            if (depth < 3 && s > 1 && rng.nextFloat() < 0.34f) {
                root(
                    nx, ny, a + (if (rng.nextBoolean()) -1f else 1f) * (0.45f + rng.nextFloat() * 0.45f),
                    length * (0.38f + rng.nextFloat() * 0.2f), width * 0.56f, depth + 1,
                )
            }
            px = nx
            py = ny
        }
    }
    root(18f, -24f, 0.92f, 280f, 5.2f, 0)
    root(440f, -20f, 1.20f, 190f, 3.8f, 0)
    root(worldW - 14f, worldH - 760f, -2.50f, 260f, 4.6f, 0)
    root(worldW - 20f, worldH - 280f, -2.2f, 230f, 4.2f, 0)
    root(-14f, worldH - 1100f, 0.15f, 190f, 3.6f, 0)
    root(worldW * 0.62f, -22f, 1.55f, 170f, 3.2f, 0)

    // 7) Birkaç ince yabani yaprak: kenarlarda canlılık
    hit.style = Paint.Style.FILL
    repeat(26) {
        val x = if (rng.nextBoolean()) 20f + rng.nextFloat() * 130f else worldW - 150f + rng.nextFloat() * 130f
        val y = rng.nextFloat() * worldH
        val length = 12f + rng.nextFloat() * 22f
        val rotation = rng.nextFloat() * 360f
        canvas.save()
        canvas.translate(x, y)
        canvas.rotate(rotation)
        hit.color = Color(0xFF60834E).copy(alpha = 0.11f + rng.nextFloat() * 0.11f).rgb()
        canvas.drawOval(RectF(-length * 0.5f, -length * 0.16f, length * 0.5f, length * 0.16f), hit)
        canvas.restore()
    }

    return bitmap.asImageBitmap()
}

private fun wobblyPath(cx: Float, cy: Float, radius: Float, phase: Float, points: Int, wobble: Float): AndroidPath {
    val path = AndroidPath()
    for (i in 0..points) {
        val a = i.toFloat() / points * TAU_F
        val r = radius * (1f + wobble * (sin(a * 3f + phase) * 0.58f + sin(a * 5f - phase * 1.7f) * 0.42f))
        val x = cx + cos(a) * r
        val y = cy + sin(a) * r * 0.94f
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

/**
 * Gerçek NestGrid hücrelerinden organik yuva katmanı. Komşu hücrelerin taşan yuvarlakları
 * birleşerek yumuşak galeriler kurar; oda tipi hem iç dolguyu hem ışık halkasını belirler.
 * Hücre verisi değiştiğinde (işçiler kazdıkça) katman yeniden üretilir.
 */
@SuppressLint("UseKtx")
fun renderNestLayer(nest: NestGrid, paletteIndex: Int): ImageBitmap {
    val palette = livePalette(paletteIndex)
    val s = NEST_BITMAP_SCALE
    val bitmap = createBitmap((nest.width * s).roundToInt(), (nest.height * s).roundToInt(), Bitmap.Config.ARGB_8888)
    val canvas = AndroidCanvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    val passable = ArrayList<Triple<Int, Int, ChamberType>>()
    for (y in 0 until nest.height) {
        for (x in 0 until nest.width) {
            val type = nest[x, y]
            if (type != ChamberType.ROCK) passable.add(Triple(x, y, type))
        }
    }
    // Dış koyu çeper. Hücreler tek hücrelik galeriler olsa da görsel katman onları taşan
    // yuvarlaklarla şişirir; gerçek topolojideki ince tünel organik bir galeriye dönüşür.
    paint.color = Color(0xFF020B08).a(0.93f)
    for ((x, y, _) in passable) canvas.drawCircle((x + 0.5f) * s, (y + 0.5f) * s, s * 1.90f, paint)
    // Tünel/govde dolgusu; tür rengiyle çok hafif ısıtılmış koyu toprak
    val tunnelFill = mixColor(Color(0xFF20362B), palette.glow, 0.16f)
    paint.color = tunnelFill.rgb()
    for ((x, y, _) in passable) canvas.drawCircle((x + 0.5f) * s, (y + 0.5f) * s, s * 1.45f, paint)
    // Oda hücrelerinin türe özgü sıcak iç rengi
    for ((x, y, type) in passable) {
        if (type == ChamberType.TUNNEL || type == ChamberType.ENTRANCE) continue
        paint.color = mixColor(tunnelFill, chamberTint(type, palette), 0.50f).rgb()
        canvas.drawCircle((x + 0.5f) * s, (y + 0.5f) * s, s * 0.90f, paint)
    }
    // Odaların iç ışığı ve tür işaretleri
    for (chamber in nest.chambers) {
        val type = chamber.type
        val tint = chamberTint(type, palette)
        val cx = (chamber.center.x + 0.5f) * s
        val cy = (chamber.center.y + 0.5f) * s
        val radius = max(chamber.radiusX, chamber.radiusY) * s * 1.25f
        paint.shader = RadialGradient(
            cx, cy, radius,
            intArrayOf(tint.a(0.37f), tint.a(0.10f), tint.a(0f)), floatArrayOf(0f, 0.6f, 1f), Shader.TileMode.CLAMP,
        )
        canvas.drawCircle(cx, cy, radius, paint)
        paint.shader = null
        drawChamberGlyph(canvas, chamber, s, palette)
    }
    return bitmap.asImageBitmap()
}

private fun chamberTint(type: ChamberType, palette: LiveColonyPalette): Color = when (type) {
    ChamberType.QUEEN_CHAMBER -> palette.glow
    ChamberType.EGG_CHAMBER -> mixColor(palette.glow, Color(0xFFFFF6DF), 0.34f)
    ChamberType.LARVA_CHAMBER -> mixColor(palette.glow, palette.bright, 0.22f)
    ChamberType.PUPA_CHAMBER -> mixColor(palette.glow, palette.body, 0.30f)
    ChamberType.FOOD_STORE -> mixColor(palette.glow, Color(0xFFFFD574), 0.34f)
    ChamberType.MIDDEN -> mixColor(palette.glow, Color(0xFF8A8E77), 0.45f)
    ChamberType.FUNGUS_GARDEN -> mixColor(palette.glow, Color(0xFF7DD3A0), 0.55f)
    ChamberType.ENTRANCE -> palette.glow
    ChamberType.TUNNEL, ChamberType.ROCK -> palette.body
}

@SuppressLint("UseKtx")
private fun drawChamberGlyph(canvas: AndroidCanvas, chamber: Chamber, s: Float, palette: LiveColonyPalette) {
    val cx = (chamber.center.x + 0.5f) * s
    val cy = (chamber.center.y + 0.5f) * s
    val unit = max(chamber.radiusX, chamber.radiusY) * s * 0.30f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.bright.a(0.54f)
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = max(1.5f, unit * 0.20f)
    }
    when (chamber.type) {
        ChamberType.QUEEN_CHAMBER -> {
            paint.style = Paint.Style.FILL
            for (dx in listOf(-0.8f, 0f, 0.8f)) canvas.drawCircle(cx + dx * unit, cy, unit * 0.22f, paint)
            paint.style = Paint.Style.STROKE
            canvas.drawArc(RectF(cx - unit, cy - unit, cx + unit, cy + unit), 200f, 140f, false, paint)
        }
        ChamberType.EGG_CHAMBER -> {
            paint.style = Paint.Style.FILL
            for ((dx, dy) in listOf(-0.6f to -0.2f, 0.1f to -0.55f, 0.6f to 0.1f, -0.2f to 0.5f, 0.3f to 0.55f)) {
                canvas.drawOval(RectF(cx + dx * unit - unit * 0.22f, cy + dy * unit - unit * 0.32f, cx + dx * unit + unit * 0.22f, cy + dy * unit + unit * 0.32f), paint)
            }
        }
        ChamberType.LARVA_CHAMBER -> {
            for ((dy, flip) in listOf(-0.5f to 1f, 0.4f to -1f)) {
                val path = AndroidPath()
                path.moveTo(cx - 0.7f * unit, cy + dy * unit)
                path.quadTo(cx, cy + (dy - 0.55f * flip) * unit, cx + 0.7f * unit, cy + dy * unit)
                canvas.drawPath(path, paint)
            }
        }
        ChamberType.PUPA_CHAMBER -> {
            paint.style = Paint.Style.FILL
            for ((dx, dy) in listOf(-0.55f to 0.1f, 0.55f to -0.2f)) {
                canvas.drawOval(RectF(cx + dx * unit - unit * 0.30f, cy + dy * unit - unit * 0.52f, cx + dx * unit + unit * 0.30f, cy + dy * unit + unit * 0.52f), paint)
            }
        }
        ChamberType.FOOD_STORE -> {
            paint.style = Paint.Style.FILL
            for ((dx, dy, rot) in listOf(Triple(-0.55f, -0.1f, -30f), Triple(0.45f, -0.45f, 25f), Triple(0.1f, 0.45f, 70f))) {
                canvas.save()
                canvas.translate(cx + dx * unit, cy + dy * unit)
                canvas.rotate(rot)
                canvas.drawOval(RectF(-unit * 0.52f, -unit * 0.22f, unit * 0.52f, unit * 0.22f), paint)
                canvas.restore()
            }
        }
        ChamberType.MIDDEN -> {
            paint.style = Paint.Style.FILL
            for (i in 0 until 7) {
                val a = i * 1.9f
                canvas.drawCircle(cx + cos(a) * unit * (0.25f + i * 0.08f), cy + sin(a) * unit * (0.25f + i * 0.07f), unit * 0.12f, paint)
            }
        }
        ChamberType.FUNGUS_GARDEN -> {
            canvas.drawLine(cx, cy + unit * 0.7f, cx, cy - unit * 0.2f, paint)
            for (side in listOf(-1f, 1f)) {
                canvas.drawArc(RectF(cx + side * unit * 0.65f - unit * 0.5f, cy - unit * 0.7f, cx + side * unit * 0.65f + unit * 0.5f, cy + unit * 0.3f), if (side < 0) 120f else 0f, 55f, false, paint)
            }
        }
        else -> Unit
    }
}

/**
 * Doksan derece döndürülmüş, eklemli bacaklı ve antenli karınca sprite'ı. Bitmap olarak bir
 * kez üretilir; yüzlerce birey aynı görsel dili paylaşır, koloninin rengini taşır.
 */
@SuppressLint("UseKtx")
fun renderAntSprite(paletteIndex: Int, role: AntRole, gaitFrame: Int = 0, gaitFrames: Int = 1): ImageBitmap {
    val palette = livePalette(paletteIndex)
    val bitmap = createBitmap(ANT_SPRITE_PX.toInt(), ANT_SPRITE_PX.toInt(), Bitmap.Config.ARGB_8888)
    val c = AndroidCanvas(bitmap)
    c.translate(ANT_SPRITE_PX / 2f, ANT_SPRITE_PX / 2f)
    c.scale(3.29f, 3.29f)
    val roleScale = when (role) {
        AntRole.QUEEN -> 1.22f
        AntRole.SOLDIER -> 1.09f
        AntRole.WORKER -> 0.94f
        AntRole.SCOUT -> 1.0f
        AntRole.NURSE -> 0.95f
    }
    val rgbBase = palette.body
    val glow = palette.glow
    var body = rgbBase
    var head = rgbBase
    when (role) {
        AntRole.WORKER -> { body = mixColor(rgbBase, Color(220, 228, 210), 0.12f); head = body }
        AntRole.NURSE -> { body = mixColor(rgbBase, Color(249, 233, 208), 0.42f); head = body }
        AntRole.SCOUT -> { body = mixColor(rgbBase, Color(255, 245, 225), 0.18f); head = body }
        AntRole.SOLDIER -> { body = mixColor(rgbBase, Color(244, 183, 123), 0.12f); head = mixColor(rgbBase, palette.dark, 0.10f) }
        AntRole.QUEEN -> { body = mixColor(glow, Color(234, 190, 112), 0.45f); head = mixColor(glow, Color(247, 212, 146), 0.45f) }
    }
    val edge = mixColor(body, palette.dark, 0.55f)
    val legColor = mixColor(body, palette.dark, 0.45f).a(0.95f)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    val big = role == AntRole.SOLDIER || role == AntRole.QUEEN
    c.scale(roleScale, roleScale)

    // Üç çift eklemli bacak
    paint.style = Paint.Style.STROKE
    paint.color = legColor
    paint.strokeWidth = (if (big) 1.00f else 0.82f) * min(1.08f, roleScale)
    val legs = listOf(
        Triple(1.15f to 0.50f, 2.10f to 3.40f, 3.60f to 5.10f),
        Triple(0.15f to 0.80f, -0.50f to 4.20f, -1.40f to 5.80f),
        Triple(-0.95f to 0.65f, -2.60f to 3.50f, -4.50f to 4.50f),
    )
    val gaitPhase = if (gaitFrames > 1) (gaitFrame.mod(gaitFrames)).toFloat() / gaitFrames * TAU_F else 0f
    var legIndex = 0
    for (side in listOf(-1f, 1f)) {
        for ((a, b, d) in legs) {
            // v1.4: üç ayaklı yürüyüş — aynı tarafın bacakları sırayla kalkıp uzanır.
            val phase = gaitPhase + legIndex * 2.094f + if (side < 0) 0f else PI.toFloat()
            val swing = if (gaitFrames > 1) sin(phase) else 0f
            val lift = if (gaitFrames > 1) max(0f, cos(phase)) else 0f
            val path = AndroidPath()
            path.moveTo(a.first + swing * 0.10f, a.second * side)
            path.quadTo(b.first + swing * 0.55f, (b.second + lift * 0.20f) * side, d.first + swing * 0.95f, (d.second + lift * 0.35f) * side)
            c.drawPath(path, paint)
            legIndex++
        }
    }
    // Duyargalar
    paint.color = mixColor(rgbBase, palette.dark, 0.30f).a(0.95f)
    paint.strokeWidth = (if (big) 0.92f else 0.72f) * min(1.1f, roleScale)
    for (side in listOf(-1f, 1f)) {
        val path = AndroidPath()
        if (role == AntRole.QUEEN) {
            path.moveTo(6.4f, 1.0f * side)
            path.cubicTo(8.1f, 1.6f * side, 9.6f, 3.1f * side, 10.2f, 4.0f * side)
        } else {
            path.moveTo(4.5f, 1.0f * side)
            path.cubicTo(5.8f, 1.7f * side, 7.0f, 3.0f * side, 7.6f, 4.3f * side)
        }
        c.drawPath(path, paint)
    }

    // Karın (arka) + parlaklık
    fun oval(cx: Float, cy: Float, rx: Float, ry: Float, fill: Color, stroke: Color? = null, strokeWidth: Float = 0.65f) {
        val rect = RectF(cx - rx, cy - ry, cx + rx, cy + ry)
        paint.style = Paint.Style.FILL
        paint.color = fill.rgb()
        c.drawOval(rect, paint)
        if (stroke != null) {
            paint.style = Paint.Style.STROKE
            paint.color = stroke.rgb()
            paint.strokeWidth = strokeWidth
            c.drawOval(rect, paint)
        }
    }
    oval(-3.8f, 0f, 3.45f, 2.35f, body, edge, 0.65f)
    if (role == AntRole.QUEEN) {
        paint.style = Paint.Style.STROKE
        paint.color = Color(0xFF764C23).copy(alpha = 0.55f).rgb()
        paint.strokeWidth = 0.62f
        for (off in listOf(-1.2f, 0.3f)) {
            c.drawArc(RectF(-3.9f - 2.48f, off - 0.72f, -3.9f + 2.48f, off + 0.72f), 187f, 166f, false, paint)
        }
        paint.style = Paint.Style.FILL
        paint.color = mixColor(rgbBase, Color(255, 230, 165), 0.25f).a(0.86f)
        c.drawCircle(-5.9f, 0f, 1.05f, paint)
    } else if (role == AntRole.SOLDIER) {
        paint.style = Paint.Style.STROKE
        paint.color = mixColor(rgbBase, palette.dark, 0.30f).a(0.50f)
        paint.strokeWidth = 0.55f
        c.drawLine(-5.7f, -0.2f, -2.3f, -0.2f, paint)
    }
    paint.style = Paint.Style.FILL
    paint.color = Color(0xFFFFF4D6).copy(alpha = 0.20f).rgb()
    c.save()
    c.rotate(-12f, -4.2f, -0.95f)
    c.drawOval(RectF(-4.2f - 1.85f, -0.95f - 0.62f, -4.2f + 1.85f, -0.95f + 0.62f), paint)
    c.restore()
    // Bel, göğüs, baş
    oval(-1.18f, 0f, 0.72f, 0.68f, mixColor(body, palette.dark, 0.22f))
    oval(0.15f, 0f, 2.15f, 1.62f, body, edge, 0.6f)
    paint.style = Paint.Style.FILL
    paint.color = Color(0xFFFFF0CE).copy(alpha = 0.17f).rgb()
    c.drawOval(RectF(0.25f - 1.3f, -0.58f - 0.45f, 0.25f + 1.3f, -0.58f + 0.45f), paint)
    oval(3.35f, 0f, 1.88f, 1.62f, head, edge, 0.65f)
    if (role == AntRole.SOLDIER) {
        oval(3.65f, 0f, 2.25f, 2.05f, head, edge, 0.65f)
        paint.style = Paint.Style.STROKE
        paint.color = mixColor(rgbBase, palette.dark, 0.70f).a(0.98f)
        paint.strokeWidth = 1.05f
        for (side in listOf(-1f, 1f)) {
            val path = AndroidPath()
            path.moveTo(5.1f, 1.1f * side)
            path.quadTo(6.8f, 1.6f * side, 6.45f, 0.25f * side)
            c.drawPath(path, paint)
        }
    }
    // Gözler
    paint.style = Paint.Style.FILL
    paint.color = Color(0xFF080E0C).copy(alpha = 0.90f).rgb()
    for (side in listOf(-1f, 1f)) c.drawOval(RectF(3.7f - 0.5f, 0.92f * side - 0.48f, 3.7f + 0.5f, 0.92f * side + 0.48f), paint)
    paint.color = Color(0xFFFFF8E6).copy(alpha = 0.55f).rgb()
    for (side in listOf(-1f, 1f)) c.drawCircle(3.58f, 0.78f * side, 0.15f, paint)
    if (role == AntRole.QUEEN) {
        paint.style = Paint.Style.STROKE
        paint.color = Color(0xFFFFE6A5).copy(alpha = 0.70f).rgb()
        paint.strokeWidth = 0.56f
        c.drawArc(RectF(-10.6f, -10.6f, 10.6f, 10.6f), 194f, 152f, false, paint)
        paint.style = Paint.Style.FILL
        paint.color = Color(0xFFFFE6A5).copy(alpha = 0.90f).rgb()
        for (a in listOf(PI * 1.16, PI * 1.5, PI * 1.84)) c.drawCircle((cos(a) * 10.6).toFloat(), (sin(a) * 10.6).toFloat(), 0.5f, paint)
    }
    return bitmap.asImageBitmap()
}
