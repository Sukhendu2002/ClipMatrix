package com.sukhendu.clipmatrix.glyph

internal enum class FaceState { CHARGING, NOTIFICATION, MUSIC, CLOCK }
internal enum class ChargingFace { RING, GLOW, LIQUID, BATTERY, BOLT }
internal enum class MusicFace { BARS, WAVE, BEAT }
internal enum class NotificationFace { NUMBER, FILL }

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

internal fun shouldShowLowBatteryAlert(
    level: Int,
    charging: Boolean,
    enabled: Boolean,
    threshold: Int,
    alreadyShown: Boolean,
) = enabled && !charging && !alreadyShown && level in 0..threshold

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

internal fun notificationPixels(face: NotificationFace, count: Int): IntArray {
    val symbols = if (count > 99) "99+" else count.coerceAtLeast(0).toString()
    val digits = digitTextPixels(symbols, y = 4, patterns = DIGITS)
    if (face == NotificationFace.NUMBER) return digits

    val target = (count.coerceIn(0, NOTIFICATION_FILL_CAP) * MATRIX_CELLS.size +
        NOTIFICATION_FILL_CAP / 2) / NOTIFICATION_FILL_CAP
    return bottomFillPixels(target, NOTIFICATION_FILL).apply {
        val totalWidth = symbols.length * 3 + symbols.length - 1
        val startX = (13 - totalWidth) / 2
        for (row in 3..9) {
            for (column in startX - 1..startX + totalWidth) this[row * 13 + column] = 0
        }
        digits.forEachIndexed { index, pixel -> if (pixel != 0) this[index] = WHITE }
    }
}

internal fun chargingPixels(face: ChargingFace, level: Int): IntArray {
    val safeLevel = level.coerceIn(0, 100)
    return when (face) {
        ChargingFace.RING -> chargingRingPixels(safeLevel)
        ChargingFace.GLOW -> chargingGlowPixels(safeLevel)
        ChargingFace.LIQUID -> chargingLiquidPixels(safeLevel)
        ChargingFace.BATTERY -> chargingBatteryPixels(safeLevel)
        ChargingFace.BOLT -> chargingBoltPixels(safeLevel)
    }
}

private fun chargingRingPixels(level: Int) = digitPixels(level, y = 4, patterns = DIGITS).apply {
    CHARGE_BOUNDARY.take(roundedChargeCount(level, CHARGE_BOUNDARY.size)).forEach {
        this[it] = WHITE
    }
}

private fun chargingGlowPixels(level: Int) = IntArray(13 * 13).apply {
    val sweep = level * Math.PI * 2 / 100
    MATRIX_CELLS.forEach { index ->
        if (chargeAngle(index) <= sweep) this[index] = CHARGE_GLOW
    }
    digitPixels(level, y = 4, patterns = DIGITS).forEachIndexed { index, pixel ->
        if (pixel != 0) this[index] = WHITE
    }
}

private fun chargingLiquidPixels(level: Int) =
    bottomFillPixels(roundedChargeCount(level, MATRIX_CELLS.size), CHARGE_LIQUID).apply {
        digitPixels(level, y = 4, patterns = DIGITS).forEachIndexed { index, pixel ->
            if (pixel != 0) this[index] = if (this[index] == 0) WHITE else 0
        }
    }

private fun bottomFillPixels(target: Int, color: Int) = IntArray(13 * 13).apply {
    var remaining = target
    for (row in 12 downTo 0) {
        val columns = MATRIX_MASK[row]
        if (remaining >= columns.count()) {
            columns.forEach { this[row * 13 + it] = color }
            remaining -= columns.count()
        } else if (remaining > 0) {
            val start = columns.first + (columns.count() - remaining) / 2
            repeat(remaining) { this[row * 13 + start + it] = color }
            remaining = 0
        }
    }
}

private fun chargingBatteryPixels(level: Int) = IntArray(13 * 13).apply {
    for (column in 3..9) {
        this[1 * 13 + column] = CHARGE_OUTLINE
        this[11 * 13 + column] = CHARGE_OUTLINE
    }
    for (row in 2..10) {
        this[row * 13 + 3] = CHARGE_OUTLINE
        this[row * 13 + 9] = CHARGE_OUTLINE
    }
    for (column in 5..7) this[column] = CHARGE_OUTLINE

    var remaining = roundedChargeCount(level, 45)
    for (row in 10 downTo 2) {
        val count = minOf(remaining, 5)
        repeat(count) { this[row * 13 + 4 + it] = WHITE }
        remaining -= count
    }
}

private fun chargingBoltPixels(level: Int) = digitPixels(level, y = 4, patterns = DIGITS).apply {
    CHARGE_BOLT.forEach { this[it] = WHITE }
}

internal enum class PuppyMood {
    PLAYFUL,
    CURIOUS,
    SLEEPY,
    HAPPY,
    DANCING,
    CONCERNED,
    ANGRY,
}

internal enum class PuppyGlance { CENTER, LEFT, RIGHT }

internal fun puppyPixels(frame: Int): IntArray = puppyPixels(PuppyMood.PLAYFUL, frame)

internal fun puppyPixels(mood: PuppyMood, frame: Int): IntArray =
    PUPPY_ANIMATIONS.getValue(mood).let { it[frame.coerceIn(it.indices)] }

internal fun puppyPixels(mood: PuppyMood, frame: Int, glance: PuppyGlance): IntArray = when {
    mood != PuppyMood.PLAYFUL && mood != PuppyMood.CURIOUS -> puppyPixels(mood, frame)
    glance == PuppyGlance.LEFT -> PUPPY_LOOK_LEFT
    glance == PuppyGlance.RIGHT -> PUPPY_LOOK_RIGHT
    else -> puppyPixels(mood, frame)
}

internal fun puppyFrameCount(mood: PuppyMood) = PUPPY_ANIMATIONS.getValue(mood).size

internal fun idlePuppyMood(
    hour: Int,
    nightMode: Boolean,
    variation: Int,
    isDark: Boolean = false,
): PuppyMood = when {
    nightMode && (isDark || hour.mod(24) >= 22 || hour.mod(24) < 7) -> PuppyMood.SLEEPY
    variation.mod(4) == 0 -> PuppyMood.CURIOUS
    else -> PuppyMood.PLAYFUL
}

internal fun preferredPuppyMood(current: PuppyMood?, candidate: PuppyMood): PuppyMood =
    if (current == null || candidate.priority >= current.priority) candidate else current

internal fun puppyFrameDuration(mood: PuppyMood) = when (mood) {
    PuppyMood.DANCING -> 360L
    PuppyMood.SLEEPY -> 900L
    else -> 600L
}

internal fun puppyBrightnessForHour(
    brightness: Int,
    hour: Int,
    nightMode: Boolean,
    isDark: Boolean = false,
): Int = if (nightMode && (isDark || hour.mod(24) >= 22 || hour.mod(24) < 7)) {
    (brightness * 65 / 100).coerceAtLeast(25)
} else {
    brightness
}

internal fun notificationPuppyReaction(
    wasConcerned: Boolean,
    isConcerned: Boolean,
): PuppyMood? = when {
    !wasConcerned && isConcerned -> PuppyMood.CONCERNED
    wasConcerned && !isConcerned -> PuppyMood.HAPPY
    else -> null
}

internal fun batteryPuppyReaction(
    previousLevel: Int,
    level: Int,
    wasCharging: Boolean,
    charging: Boolean,
    lowBatteryAlreadyShown: Boolean,
    lowBatteryLevel: Int = 15,
): PuppyMood? = when {
    !charging && level in 0..lowBatteryLevel && !lowBatteryAlreadyShown -> PuppyMood.ANGRY
    (!wasCharging && charging && previousLevel >= 0) ||
        (previousLevel in 0..99 && level == 100) -> PuppyMood.HAPPY
    else -> null
}

internal fun musicPuppyReaction(wasPlaying: Boolean, isPlaying: Boolean): PuppyMood? =
    PuppyMood.DANCING.takeIf { wasPlaying && !isPlaying }

internal fun puppyGlanceForAcceleration(current: PuppyGlance, horizontal: Float): PuppyGlance =
    when {
        horizontal >= 2.5f -> PuppyGlance.LEFT
        horizontal <= -2.5f -> PuppyGlance.RIGHT
        kotlin.math.abs(horizontal) <= 1.25f -> PuppyGlance.CENTER
        else -> current
    }

internal fun shouldReactToPickup(
    now: Long,
    lastReactionAt: Long,
    phoneCovered: Boolean,
    cooldown: Long = 120_000L,
): Boolean = !phoneCovered && (lastReactionAt < 0 || now - lastReactionAt >= cooldown)

internal fun restoredPuppyAppearanceAt(
    now: Long,
    savedAppearanceAt: Long,
    maximumDelay: Long,
    firstGreetingDelay: Long = 3_000L,
): Long = when {
    savedAppearanceAt <= 0 -> now + firstGreetingDelay
    savedAppearanceAt > now + maximumDelay -> now + maximumDelay
    else -> savedAppearanceAt
}

private val PuppyMood.priority: Int
    get() = when (this) {
        PuppyMood.ANGRY -> 6
        PuppyMood.CONCERNED -> 5
        PuppyMood.HAPPY -> 4
        PuppyMood.DANCING -> 3
        PuppyMood.PLAYFUL, PuppyMood.CURIOUS, PuppyMood.SLEEPY -> 1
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
private val MATRIX_MASK = arrayOf(
    4..8, 2..10, 1..11, 1..11, 0..12, 0..12, 0..12,
    0..12, 0..12, 1..11, 1..11, 2..10, 4..8,
)
private val MATRIX_CELLS = buildList {
    MATRIX_MASK.forEachIndexed { row, columns ->
        columns.forEach { column -> add(row * 13 + column) }
    }
}
private val CHARGE_BOUNDARY = MATRIX_CELLS
    .filter { index ->
        val row = index / 13
        val column = index % 13
        !inMatrix(row - 1, column) || !inMatrix(row + 1, column) ||
            !inMatrix(row, column - 1) || !inMatrix(row, column + 1)
    }
    .sortedBy(::chargeAngle)
private val CHARGE_BOLT = intArrayOf(6, 7, 18, 19, 32, 33, 44, 45)
private val MAX_WAVE_HEIGHT = intArrayOf(2, 4, 5, 5, 6, 6, 6, 6, 6, 5, 5, 4, 2)
private val MAX_BEAT_RADIUS = kotlin.math.sqrt(40.0)
private const val AUDIO_FULL_SCALE = 96.0
private const val WHITE = -0x1
private const val DIM = -0xb9b9ba
private const val CHARGE_GLOW = 0xff6e6e6e.toInt()
private const val CHARGE_LIQUID = 0xffb4b4b4.toInt()
private const val CHARGE_OUTLINE = 0xffc8c8c8.toInt()
private const val NOTIFICATION_FILL_CAP = 20
private const val NOTIFICATION_FILL = 0xff969696.toInt()
private const val PUPPY_DIM = 0xffb4b4b4.toInt()
private const val PUPPY_LOW = 0xff787878.toInt()
private fun roundedChargeCount(level: Int, total: Int) = (level * total + 50) / 100

private fun inMatrix(row: Int, column: Int) =
    row in MATRIX_MASK.indices && column in MATRIX_MASK[row]

private fun chargeAngle(index: Int): Double {
    val row = index / 13
    val column = index % 13
    val angle = kotlin.math.atan2((column - 6).toDouble(), (6 - row).toDouble())
    return if (angle < 0) angle + Math.PI * 2 else angle
}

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
private val PUPPY_CURIOUS = artPixels(
    2,
    "..###........",
    "..........##.",
    ".............",
    ".####...###..",
    ".#dd#...#d#..",
    ".####...###..",
)
private val PUPPY_CURIOUS_BLINK = artPixels(
    2,
    "..###........",
    "..........##.",
    ".............",
    ".............",
    ".####...###..",
    ".............",
)
private val PUPPY_SLEEPY = artPixels(
    2,
    ".........###.",
    "........#....",
    ".......###...",
    ".............",
    ".####...####.",
    "..lll...lll..",
)
private val PUPPY_SLEEPY_CLOSED = artPixels(
    2,
    "...........#.",
    "..........#..",
    ".........##..",
    ".............",
    "..lll...lll..",
    ".####...####.",
)
private val PUPPY_HAPPY = artPixels(
    3,
    ".............",
    "..#.......#..",
    ".#.#.....#.#.",
    "#...#...#...#",
    ".............",
    "..d.......d..",
)
private val PUPPY_HAPPY_SQUINT = artPixels(
    3,
    ".............",
    ".............",
    ".###.....###.",
    "#...#...#...#",
    ".............",
    "..d.......d..",
)
private val PUPPY_DANCE_LEFT = artPixels(
    2,
    ".##.......#..",
    "..#.......##.",
    "..#.......#..",
    "....##.##....",
    "...#d#.#d#...",
    "....##.##....",
)
private val PUPPY_DANCE_RIGHT = artPixels(
    2,
    "..#.......##.",
    ".##.......#..",
    "..#.......#..",
    "....##.##....",
    "...#d#.#d#...",
    "....##.##....",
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
    PuppyMood.CURIOUS to arrayOf(
        PUPPY_CURIOUS,
        PUPPY_LOOK_LEFT,
        PUPPY_CURIOUS,
        PUPPY_CURIOUS_BLINK,
        PUPPY_CURIOUS,
        PUPPY_LOOK_RIGHT,
        PUPPY_CURIOUS,
    ),
    PuppyMood.SLEEPY to arrayOf(
        PUPPY_SLEEPY,
        PUPPY_SLEEPY_CLOSED,
        PUPPY_SLEEPY,
        PUPPY_SLEEPY_CLOSED,
        PUPPY_SLEEPY,
    ),
    PuppyMood.HAPPY to arrayOf(
        PUPPY_HAPPY,
        PUPPY_HAPPY_SQUINT,
        PUPPY_HAPPY,
        PUPPY_LOOK_LEFT,
        PUPPY_HAPPY,
        PUPPY_HAPPY_SQUINT,
        PUPPY_HAPPY,
    ),
    PuppyMood.DANCING to arrayOf(
        PUPPY_DANCE_LEFT,
        PUPPY_DANCE_RIGHT,
        PUPPY_DANCE_LEFT,
        PUPPY_DANCE_RIGHT,
        PUPPY_HAPPY,
        PUPPY_DANCE_LEFT,
        PUPPY_DANCE_RIGHT,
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
    '+' to listOf("010", "010", "111", "010", "010"),
)
