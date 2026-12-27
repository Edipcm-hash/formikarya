package com.formicarium.app.ui.live

import androidx.compose.ui.graphics.Color

/**
 * Canlı dünya sahnesinin renk paleti. Açık kâğıt temadaki soluk tür renklerinden farklı olarak
 * koyu toprak üzerinde parlayan, tür başına ayırt edilebilir bir renk ailesi kullanır.
 */
data class LiveColonyPalette(
    val glow: Color,
    val body: Color,
    val bright: Color,
    val dark: Color,
)

private val LivePalettes = listOf(
    // Messor barbarus — Hasat Yaylası: sıcak buğday/kehribar
    LiveColonyPalette(
        glow = Color(0xFFF2BC6A), body = Color(0xFFD79A52),
        bright = Color(0xFFFFE2AA), dark = Color(0xFF382313),
    ),
    // Camponotus ligniperda — Marangoz Koyağı: alacakaranlık çivit/levanta
    LiveColonyPalette(
        glow = Color(0xFF9ABEFF), body = Color(0xFF7E9FE2),
        bright = Color(0xFFDDEAFF), dark = Color(0xFF15213D),
    ),
    // Formica rufa — Kızıl Tepe: kor kırmızı-turuncu
    LiveColonyPalette(
        glow = Color(0xFFF58C6A), body = Color(0xFFDC6E52),
        bright = Color(0xFFFFD0B8), dark = Color(0xFF391410),
    ),
    // Lasius niger — Gece Bahçesi: nane yeşili
    LiveColonyPalette(
        glow = Color(0xFF86DDAA), body = Color(0xFF69B88B),
        bright = Color(0xFFD3F9E1), dark = Color(0xFF10281B),
    ),
    // Pheidole pallidula — Asker Koyağı: orkide/mor
    LiveColonyPalette(
        glow = Color(0xFFD7A8F8), body = Color(0xFFB584D9),
        bright = Color(0xFFF1DCFF), dark = Color(0xFF221635),
    ),
    // Tetramorium caespitum — Taş Labirenti: turkuaz
    LiveColonyPalette(
        glow = Color(0xFF73DAD9), body = Color(0xFF56B9BD),
        bright = Color(0xFFCBF6F2), dark = Color(0xFF0D2A2E),
    ),
)

fun livePalette(index: Int): LiveColonyPalette = LivePalettes[index.mod(LivePalettes.size)]

fun mixColor(a: Color, b: Color, t: Float): Color {
    val k = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * k,
        green = a.green + (b.green - a.green) * k,
        blue = a.blue + (b.blue - a.blue) * k,
        alpha = a.alpha + (b.alpha - a.alpha) * k,
    )
}

fun Color.withAlpha(a: Float): Color = copy(alpha = a.coerceIn(0f, 1f))
