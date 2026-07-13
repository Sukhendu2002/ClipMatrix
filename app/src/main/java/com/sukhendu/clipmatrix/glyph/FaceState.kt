package com.sukhendu.clipmatrix.glyph

internal enum class FaceState { CHARGING, NOTIFICATION, MUSIC, CLOCK }

internal fun selectFace(
    charging: Boolean,
    milestoneActive: Boolean,
    musicPlaying: Boolean = false,
    notificationActive: Boolean = false,
) = when {
    charging && milestoneActive -> FaceState.CHARGING
    notificationActive -> FaceState.NOTIFICATION
    musicPlaying -> FaceState.MUSIC
    else -> FaceState.CLOCK
}

internal fun crossedMilestone(previous: Int, current: Int, lastShown: Int): Int? {
    if (previous < 0 || current <= previous) return null
    return CHARGE_MILESTONES.lastOrNull { it in (maxOf(previous, lastShown) + 1)..current }
}

internal fun audioWaveformPixels(waveform: ByteArray): IntArray {
    val heights = IntArray(13)
    if (waveform.isNotEmpty()) {
        heights.indices.forEach { x ->
            val from = x * waveform.size / heights.size
            val end = maxOf(from + 1, (x + 1) * waveform.size / heights.size)
            var sum = 0.0
            for (index in from until end) {
                val sample = (waveform[index.coerceAtMost(waveform.lastIndex)].toInt() and 0xff) - 128
                sum += sample * sample
            }
            val rms = kotlin.math.sqrt(sum / (end - from))
            heights[x] = (rms / 18).toInt().coerceIn(0, MAX_WAVE_HEIGHT[x])
        }
    }

    val pixels = IntArray(13 * 13)
    heights.forEachIndexed { x, halfHeight ->
        pixels[6 * 13 + x] = WHITE
        repeat(halfHeight) { offset ->
            pixels[(5 - offset) * 13 + x] = WHITE
            pixels[(7 + offset) * 13 + x] = WHITE
        }
        if (halfHeight in 1 until MAX_WAVE_HEIGHT[x]) {
            pixels[(5 - halfHeight) * 13 + x] = DIM
            pixels[(7 + halfHeight) * 13 + x] = DIM
        }
    }
    return pixels
}

internal fun notificationPixels(count: Int): IntArray =
    digitPixels(count.coerceIn(1, 99), y = 4, patterns = DIGITS)

internal fun chargingPixels(level: Int): IntArray =
    digitPixels(level.coerceIn(0, 100), y = 4, patterns = DIGITS).apply {
        val safeLevel = level.coerceIn(0, 100)
        if (safeLevel > 0) this[CHARGE_BOTTOM_CENTER] = WHITE
        val target = kotlin.math.round(CHARGE_LED_COUNT * safeLevel / 100.0).toInt()
        val litPairs = target / 2
        repeat((litPairs * 2).coerceAtMost(CHARGE_RING_PAIRS.size)) {
            this[CHARGE_RING_PAIRS[it]] = WHITE
        }
        if (safeLevel == 100) this[CHARGE_TOP_CENTER] = WHITE
    }

private fun digitPixels(value: Int, y: Int, patterns: Map<Char, List<String>>): IntArray {
    val pixels = IntArray(13 * 13)
    val text = value.toString()
    val startX = (13 - (text.length * 3 + text.length - 1)) / 2
    text.forEachIndexed { digitIndex, digit ->
        patterns.getValue(digit).forEachIndexed { rowIndex, row ->
            row.forEachIndexed { x, on ->
                if (on == '1') pixels[(y + rowIndex) * 13 + startX + digitIndex * 4 + x] = WHITE
            }
        }
    }
    return pixels
}

private val CHARGE_MILESTONES = intArrayOf(50, 60, 65, 70, 75, 80, 85, 90, 95, 100)
private const val CHARGE_BOTTOM_CENTER = 162
private const val CHARGE_TOP_CENTER = 6
private const val CHARGE_LED_COUNT = 36
private val CHARGE_RING_PAIRS = intArrayOf(
    161, 163, 160, 164,
    146, 152, 145, 153,
    131, 141, 118, 128,
    104, 116, 91, 103,
    78, 90, 65, 77,
    52, 64, 40, 50,
    27, 37, 15, 23,
    16, 22, 4, 8,
    5, 7,
)
private val MAX_WAVE_HEIGHT = intArrayOf(2, 4, 5, 5, 6, 6, 6, 6, 6, 5, 5, 4, 2)
private const val WHITE = -0x1
private const val DIM = -0xb9b9ba
private val DIGITS = mapOf(
    '0' to listOf("111", "101", "101", "101", "111"),
    '1' to listOf("010", "110", "010", "010", "111"),
    '2' to listOf("111", "001", "111", "100", "111"),
    '3' to listOf("111", "001", "111", "001", "111"),
    '4' to listOf("101", "101", "111", "001", "001"),
    '5' to listOf("111", "100", "111", "001", "111"),
    '6' to listOf("111", "100", "111", "101", "111"),
    '7' to listOf("111", "001", "001", "001", "001"),
    '8' to listOf("111", "101", "111", "101", "111"),
    '9' to listOf("111", "101", "111", "001", "111"),
)
