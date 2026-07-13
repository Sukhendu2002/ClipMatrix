package com.sukhendu.clipmatrix.glyph

internal enum class FaceState { CHARGING, CLOCK }

internal fun selectFace(charging: Boolean, milestoneActive: Boolean) =
    if (charging && milestoneActive) FaceState.CHARGING else FaceState.CLOCK

internal fun crossedMilestone(previous: Int, current: Int, lastShown: Int): Int? {
    if (previous < 0 || current <= previous) return null
    return CHARGE_MILESTONES.lastOrNull { it in (maxOf(previous, lastShown) + 1)..current }
}

internal fun minimalFacePixels(value: Int, barSegments: Int): IntArray {
    val pixels = IntArray(13 * 13)
    val text = value.coerceIn(0, 100).toString()
    val width = text.length * 3 + text.length - 1
    val startX = (13 - width) / 2

    text.forEachIndexed { digitIndex, digit ->
        DIGITS.getValue(digit).forEachIndexed { y, row ->
            row.forEachIndexed { x, on ->
                if (on == '1') pixels[(y + 3) * 13 + startX + digitIndex * 4 + x] = WHITE
            }
        }
    }
    repeat(barSegments.coerceIn(0, 5)) { pixels[9 * 13 + 3 + it] = WHITE }
    return pixels
}

private val CHARGE_MILESTONES = intArrayOf(50, 60, 65, 70, 75, 80, 85, 90, 95, 100)
private const val WHITE = -0x1
private val DIGITS = mapOf(
    '0' to listOf("111", "101", "101", "101", "111"),
    '1' to listOf("111", "001", "010", "010", "010"),
    '2' to listOf("111", "001", "111", "100", "111"),
    '3' to listOf("111", "001", "111", "001", "111"),
    '4' to listOf("101", "101", "111", "001", "001"),
    '5' to listOf("111", "100", "111", "001", "111"),
    '6' to listOf("111", "100", "111", "101", "111"),
    '7' to listOf("111", "001", "001", "001", "001"),
    '8' to listOf("111", "101", "111", "101", "111"),
    '9' to listOf("111", "101", "111", "001", "111"),
)
