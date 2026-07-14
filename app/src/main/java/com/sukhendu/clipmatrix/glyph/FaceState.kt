package com.sukhendu.clipmatrix.glyph

internal enum class FaceState { CHARGING, NOTIFICATION, MUSIC, CLOCK }
internal enum class MusicFace { BARS, WAVE, BEAT }

internal fun selectFace(
    charging: Boolean,
    milestoneActive: Boolean,
    musicPlaying: Boolean = false,
    notificationActive: Boolean = false,
    priority: List<FaceState> = DEFAULT_FACE_PRIORITY,
): FaceState {
    val active = setOfNotNull(
        FaceState.CHARGING.takeIf { charging && milestoneActive },
        FaceState.NOTIFICATION.takeIf { notificationActive },
        FaceState.MUSIC.takeIf { musicPlaying },
    )
    return priority.firstOrNull(active::contains) ?: FaceState.CLOCK
}

internal fun crossedMilestone(
    previous: Int,
    current: Int,
    lastShown: Int,
    milestones: Set<Int> = DEFAULT_CHARGE_MILESTONES,
): Int? {
    if (previous < 0 || current <= previous) return null
    return milestones.sorted().lastOrNull { it in (maxOf(previous, lastShown) + 1)..current }
}

internal fun musicPixels(face: MusicFace, waveform: ByteArray): IntArray = when (face) {
    MusicFace.BARS -> audioBarsPixels(waveform)
    MusicFace.WAVE -> audioWaveformPixels(waveform)
    MusicFace.BEAT -> audioBeatPixels(waveform)
}

private fun audioBarsPixels(waveform: ByteArray): IntArray {
    val pixels = IntArray(13 * 13)
    waveformRms(waveform).forEachIndexed { x, rms ->
        val maxHeight = MAX_WAVE_HEIGHT[x] * 2 + 1
        val lit = (rms * maxHeight / AUDIO_FULL_SCALE).toInt().coerceIn(0, maxHeight)
        repeat(lit) { offset ->
            val y = 6 + MAX_WAVE_HEIGHT[x] - offset
            pixels[y * 13 + x] = if (offset == lit - 1) WHITE else DIM
        }
    }
    return pixels
}

internal fun audioWaveformPixels(waveform: ByteArray): IntArray {
    val pixels = IntArray(13 * 13)
    waveformRms(waveform).forEachIndexed { x, rms ->
        val halfHeight = (rms / 18).toInt().coerceIn(0, MAX_WAVE_HEIGHT[x])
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

private fun audioBeatPixels(waveform: ByteArray): IntArray {
    val levels = waveformRms(waveform)
    val rms = kotlin.math.sqrt(levels.sumOf { it * it } / levels.size)
    val radius = (rms / AUDIO_FULL_SCALE).coerceIn(0.0, 1.0) * MAX_BEAT_RADIUS
    return IntArray(13 * 13).apply {
        MAX_WAVE_HEIGHT.forEachIndexed { x, halfHeight ->
            for (y in 6 - halfHeight..6 + halfHeight) {
                val distance = kotlin.math.sqrt(
                    ((x - 6) * (x - 6) + (y - 6) * (y - 6)).toDouble(),
                )
                this[y * 13 + x] = when {
                    distance <= radius -> WHITE
                    distance < radius + 1 -> DIM
                    else -> 0
                }
            }
        }
    }
}

private fun waveformRms(waveform: ByteArray): DoubleArray {
    val levels = DoubleArray(13)
    if (waveform.isEmpty()) return levels
    levels.indices.forEach { x ->
        val from = x * waveform.size / levels.size
        val end = maxOf(from + 1, (x + 1) * waveform.size / levels.size)
        var sum = 0.0
        for (index in from until end) {
            val sample = (waveform[index.coerceAtMost(waveform.lastIndex)].toInt() and 0xff) - 128
            sum += sample * sample
        }
        levels[x] = kotlin.math.sqrt(sum / (end - from))
    }
    return levels
}

internal fun clockPreviewPixels(hour: Int, minute: Int): IntArray =
    digitTextPixels(hour.coerceIn(0, 23).toString().padStart(2, '0'), y = 0, patterns = DIGITS).apply {
        val minutes = digitTextPixels(
            minute.coerceIn(0, 59).toString().padStart(2, '0'),
            y = 7,
            patterns = DIGITS,
        )
        minutes.forEachIndexed { index, pixel -> if (pixel != 0) this[index] = pixel }
    }

internal fun musicPreviewPixels(face: MusicFace = MusicFace.WAVE): IntArray = musicPixels(
    face,
    byteArrayOf(128.toByte(), 156.toByte(), 86.toByte(), 188.toByte(), 72.toByte(), 174.toByte(),
        48.toByte(), 192.toByte(), 82.toByte(), 164.toByte(), 104.toByte(), 148.toByte(), 128.toByte()),
)

internal fun notificationPixels(count: Int): IntArray =
    digitPixels(count.coerceIn(1, 99), y = 4, patterns = DIGITS)

internal fun chargingPixels(level: Int): IntArray {
    val safeLevel = level.coerceIn(0, 100)
    return (if (safeLevel == 100) fullChargeDigits() else digitPixels(safeLevel, y = 4, patterns = DIGITS))
        .apply {
            if (safeLevel > 0) this[CHARGE_BOTTOM_CENTER] = WHITE
            val litCount = symmetricChargeLedCount(safeLevel)
            repeat((litCount - 1).coerceAtLeast(0).coerceAtMost(CHARGE_RING_PAIRS.size)) {
                this[CHARGE_RING_PAIRS[it]] = WHITE
            }
            if (litCount == CHARGE_LED_COUNT) this[CHARGE_TOP_CENTER] = WHITE
        }
}

internal enum class PuppyMood { PLAYFUL, CONCERNED, ANGRY }

internal fun puppyPixels(frame: Int): IntArray = puppyPixels(PuppyMood.PLAYFUL, frame)

internal fun puppyPixels(mood: PuppyMood, frame: Int): IntArray =
    PUPPY_ANIMATIONS.getValue(mood).let { it[frame.coerceIn(it.indices)] }

internal fun puppyFrameCount(mood: PuppyMood) = PUPPY_ANIMATIONS.getValue(mood).size

private fun fullChargeDigits() = IntArray(13 * 13).apply {
    listOf("..#.###.###..", "..#.#.#.#.#..", "..#.#.#.#.#..", "..#.#.#.#.#..", "..#.###.###..")
        .forEachIndexed { y, row ->
            row.forEachIndexed { x, pixel -> if (pixel == '#') this[(y + 4) * 13 + x] = WHITE }
        }
}

private fun digitPixels(value: Int, y: Int, patterns: Map<Char, List<String>>): IntArray =
    digitTextPixels(value.toString(), y, patterns)

private fun digitTextPixels(text: String, y: Int, patterns: Map<Char, List<String>>): IntArray {
    val pixels = IntArray(13 * 13)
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

internal val DEFAULT_CHARGE_MILESTONES = setOf(50, 60, 65, 70, 75, 80, 85, 90, 95, 100)
internal val DEFAULT_FACE_PRIORITY =
    listOf(FaceState.CHARGING, FaceState.NOTIFICATION, FaceState.MUSIC)
private const val CHARGE_BOTTOM_CENTER = 162
private const val CHARGE_TOP_CENTER = 6
private const val CHARGE_LED_COUNT = 32
private val CHARGE_RING_PAIRS = intArrayOf(
    161, 163, 160, 164,
    146, 152, 131, 141,
    118, 128, 104, 116,
    91, 103, 78, 90,
    65, 77, 52, 64,
    40, 50, 27, 37,
    16, 22, 4, 8,
    5, 7,
)

private fun symmetricChargeLedCount(level: Int): Int {
    if (level <= 0) return 0
    if (level >= 100) return CHARGE_LED_COUNT
    val desired = CHARGE_LED_COUNT * level / 100.0
    val floor = kotlin.math.floor(desired).toInt()
    val lower = (if (floor % 2 == 0) floor - 1 else floor).coerceAtLeast(1)
    val upper = (lower + 2).coerceAtMost(CHARGE_LED_COUNT - 1)
    return if (desired - lower <= upper - desired) lower else upper
}
private val MAX_WAVE_HEIGHT = intArrayOf(2, 4, 5, 5, 6, 6, 6, 6, 6, 5, 5, 4, 2)
private val MAX_BEAT_RADIUS = kotlin.math.sqrt(40.0)
private const val AUDIO_FULL_SCALE = 96.0
private const val WHITE = -0x1
private const val DIM = -0xb9b9ba
private const val PUPPY_DIM = 0xffb4b4b4.toInt()
private const val PUPPY_LOW = 0xff787878.toInt()
private val PUPPY_FRAMES = arrayOf(
    sparsePixels(
        intArrayOf(54, 55, 61, 62, 66, 68, 69, 73, 75, 76, 79, 80, 81, 82, 86, 87, 88, 89, 93, 94, 100, 101),
        dim = intArrayOf(67, 74),
    ),
    sparsePixels(intArrayOf(66, 67, 68, 69, 73, 74, 75, 76, 80, 81, 87, 88)),
    sparsePixels(
        intArrayOf(79, 80, 81, 82, 86, 87, 88, 89),
        low = intArrayOf(66, 69, 73, 76),
    ),
    sparsePixels(
        intArrayOf(54, 55, 66, 68, 69, 79, 80, 81, 82, 86, 87, 88, 89, 93, 94),
        dim = intArrayOf(67),
        low = intArrayOf(73, 76),
    ),
    sparsePixels(
        intArrayOf(54, 55, 61, 62, 66, 68, 69, 73, 75, 76, 79, 80, 81, 82, 86, 87, 88, 89, 93, 94, 100, 101),
        dim = intArrayOf(67, 74),
    ),
)

private fun sparsePixels(
    on: IntArray,
    dim: IntArray = intArrayOf(),
    low: IntArray = intArrayOf(),
) = IntArray(13 * 13).apply {
    on.forEach { this[it] = WHITE }
    dim.forEach { this[it] = PUPPY_DIM }
    low.forEach { this[it] = PUPPY_LOW }
}

private fun artPixels(y: Int, vararg rows: String) = IntArray(13 * 13).apply {
    rows.forEachIndexed { rowIndex, row ->
        require(row.length == 13)
        row.forEachIndexed { x, pixel ->
            this[(y + rowIndex) * 13 + x] = when (pixel) {
                '#' -> WHITE
                'd' -> PUPPY_DIM
                'l' -> PUPPY_LOW
                else -> 0
            }
        }
    }
}

private val PUPPY_LOOK_LEFT = sparsePixels(
    intArrayOf(54, 55, 61, 62, 67, 68, 69, 74, 75, 76, 79, 80, 81, 82, 86, 87, 88, 89, 93, 94, 100, 101),
    dim = intArrayOf(66, 73),
)
private val PUPPY_LOOK_RIGHT = sparsePixels(
    intArrayOf(54, 55, 61, 62, 66, 67, 68, 73, 74, 75, 79, 80, 81, 82, 86, 87, 88, 89, 93, 94, 100, 101),
    dim = intArrayOf(69, 76),
)
private val PUPPY_CONCERNED = artPixels(
    3,
    "...##...##...",
    "..#.......#..",
    ".#.........#.",
    "..###...###..",
    ".##d#...#d##.",
    "..###...###..",
)
private val PUPPY_CONCERNED_BLINK = artPixels(
    3,
    "...##...##...",
    "..#.......#..",
    ".#.........#.",
    ".............",
    ".####...####.",
    ".............",
)
private val PUPPY_ANGRY = artPixels(
    3,
    ".##.......##.",
    "...#.....#...",
    "....#...#....",
    "..###...###..",
    ".##d#...#d##.",
    "..###...###..",
)
private val PUPPY_ANGRY_NARROW = artPixels(
    3,
    ".##.......##.",
    "...#.....#...",
    "....#...#....",
    ".............",
    ".####...####.",
    ".............",
)
private val PUPPY_ANGRY_DIM = artPixels(
    3,
    ".##.......##.",
    "...#.....#...",
    "....#...#....",
    "..lll...lll..",
    ".llll...llll.",
    "..lll...lll..",
)
private val PUPPY_ANIMATIONS = mapOf(
    PuppyMood.PLAYFUL to arrayOf(
        PUPPY_FRAMES[0],
        PUPPY_FRAMES[1],
        PUPPY_FRAMES[2],
        PUPPY_FRAMES[1],
        PUPPY_FRAMES[0],
        PUPPY_LOOK_LEFT,
        PUPPY_LOOK_RIGHT,
        PUPPY_FRAMES[3],
        PUPPY_FRAMES[0],
    ),
    PuppyMood.CONCERNED to arrayOf(
        PUPPY_CONCERNED,
        PUPPY_CONCERNED_BLINK,
        PUPPY_CONCERNED,
        PUPPY_LOOK_LEFT,
        PUPPY_CONCERNED,
    ),
    PuppyMood.ANGRY to arrayOf(
        PUPPY_ANGRY,
        PUPPY_ANGRY_NARROW,
        PUPPY_ANGRY,
        PUPPY_ANGRY_DIM,
        PUPPY_ANGRY,
    ),
)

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
