package com.sukhendu.clipmatrix.glyph

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FaceStateTest {
    @Test
    fun chargingOnlyInterruptsForAnActiveMilestone() {
        assertEquals(
            FaceState.CHARGING,
            selectFace(
                charging = true,
                milestoneActive = true,
                musicPlaying = true,
                notificationActive = true,
            ),
        )
        assertEquals(
            FaceState.NOTIFICATION,
            selectFace(
                charging = true,
                milestoneActive = false,
                musicPlaying = true,
                notificationActive = true,
            ),
        )
        assertEquals(
            FaceState.MUSIC,
            selectFace(charging = true, milestoneActive = false, musicPlaying = true),
        )
        assertEquals(FaceState.CLOCK, selectFace(charging = true, milestoneActive = false))
        assertEquals(FaceState.CLOCK, selectFace(charging = false, milestoneActive = true))
    }

    @Test
    fun priorityCanBeReordered() {
        assertEquals(
            FaceState.NOTIFICATION,
            selectFace(
                charging = true,
                milestoneActive = true,
                musicPlaying = true,
                notificationActive = true,
                priority = listOf(FaceState.NOTIFICATION, FaceState.MUSIC, FaceState.CHARGING),
            ),
        )
    }

    @Test
    fun milestoneTriggersOnlyWhenCrossed() {
        assertEquals(50, crossedMilestone(previous = 49, current = 50, lastShown = 0))
        assertEquals(65, crossedMilestone(previous = 59, current = 66, lastShown = 50))
        assertNull(crossedMilestone(previous = 65, current = 65, lastShown = 65))
        assertNull(crossedMilestone(previous = -1, current = 80, lastShown = 0))
        assertEquals(
            55,
            crossedMilestone(
                previous = 54,
                current = 55,
                lastShown = 0,
                milestones = setOf(55),
            ),
        )
    }

    @Test
    fun visualizerUsesCapturedWaveformAmplitude() {
        val silence = audioWaveformPixels(ByteArray(128) { 128.toByte() })
        val loud = audioWaveformPixels(ByteArray(128) { if (it % 2 == 0) 0 else 255.toByte() })
        assertEquals(169, silence.size)
        assert(silence.sliceArray(6 * 13 until 7 * 13).all { it != 0 })
        assertEquals(13, silence.count { it != 0 })
        assert(loud.count { it != 0 } > silence.count { it != 0 })
    }

    @Test
    fun musicFaceOptionsProduceDistinctAudioReactivePatterns() {
        val waveform = byteArrayOf(
            128.toByte(), 156.toByte(), 86.toByte(), 188.toByte(), 72.toByte(),
            174.toByte(), 48.toByte(), 192.toByte(), 82.toByte(), 164.toByte(),
            104.toByte(), 148.toByte(), 128.toByte(),
        )
        val bars = musicPixels(MusicFace.BARS, waveform)
        val wave = musicPixels(MusicFace.WAVE, waveform)
        val beat = musicPixels(MusicFace.BEAT, waveform)

        listOf(bars, wave, beat).forEach {
            assertEquals(169, it.size)
            assertEquals(0, it[0])
            assertEquals(0, it[12])
            assertEquals(0, it[12 * 13])
            assertEquals(0, it.last())
        }
        assertNotEquals(bars.toList(), wave.toList())
        assertNotEquals(wave.toList(), beat.toList())
        assertNotEquals(bars.toList(), beat.toList())
        assertNotEquals(0, bars[12 * 13 + 6])
        assert(wave.sliceArray(6 * 13 until 7 * 13).all { it != 0 })
        assertNotEquals(0, beat[6 * 13 + 6])

        val silence = ByteArray(13) { 128.toByte() }
        assertEquals(0, musicPixels(MusicFace.BARS, silence).count { it != 0 })
        assertEquals(13, musicPixels(MusicFace.WAVE, silence).count { it != 0 })
        assertEquals(1, musicPixels(MusicFace.BEAT, silence).count { it != 0 })
    }

    @Test
    fun clockPreviewContainsBothStackedRows() {
        val preview = clockPreviewPixels(hour = 9, minute = 5)
        assertEquals(169, preview.size)
        assert(preview.sliceArray(0 until 5 * 13).any { it != 0 })
        assert(preview.sliceArray(7 * 13 until 12 * 13).any { it != 0 })
    }

    @Test
    fun notificationFaceShowsOnlyAClearCenteredCount() {
        val notification = notificationPixels(1)
        assertEquals(8, notification.count { it != 0 })
        assert(notification[4 * 13 + 6] != 0)
        assert(notification.sliceArray(9 * 13 until 10 * 13).all { it == 0 })
    }

    @Test
    fun chargingFaceFillsOnlyTheOuterLedsSymmetrically() {
        val half = chargingPixels(50)
        val eighty = chargingPixels(80)
        val full = chargingPixels(100)
        assertEquals(169, half.size)
        assertEquals(half[91], half[103])
        assertNotEquals(0, half[91])
        assertEquals(0, half[78])
        assertEquals(0, half[90])
        assertEquals(eighty[27], eighty[37])
        assertNotEquals(0, eighty[27])
        assertEquals(0, eighty[16])
        assertEquals(0, eighty[22])
        assertEquals(0, full[15])
        assertEquals(0, full[23])
        assertEquals(0, full[145])
        assertEquals(0, full[153])
        assertNotEquals(0, full[6])
        assertEquals(0, full[4 * 13 + 1])
        assertEquals(0, full[4 * 13 + 3])
        assertEquals(0, full[4 * 13 + 7])
        assertEquals(0, full[4 * 13 + 11])
    }

    @Test
    fun puppyLooksBlinksWinksAndLooksAgain() {
        val open = puppyPixels(0)
        val blink = puppyPixels(2)
        val wink = puppyPixels(3)
        assertEquals(24, open.count { it != 0 })
        assert(blink.count { it != 0 } < open.count { it != 0 })
        assertNotEquals(blink.toList(), wink.toList())
        assertArrayEquals(open, puppyPixels(4))
        assert(puppyFrameCount(PuppyMood.PLAYFUL) >= 8)
        assertNotEquals(
            puppyPixels(PuppyMood.CONCERNED, 0).toList(),
            puppyPixels(PuppyMood.ANGRY, 0).toList(),
        )
    }
}
