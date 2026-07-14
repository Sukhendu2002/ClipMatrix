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
    fun lowBatteryAlertTriggersOnceOnlyWhileDischargingBelowThreshold() {
        assert(
            shouldShowLowBatteryAlert(
                level = 20,
                charging = false,
                enabled = true,
                threshold = 20,
                alreadyShown = false,
            ),
        )
        assertEquals(
            false,
            shouldShowLowBatteryAlert(21, charging = false, enabled = true, threshold = 20, alreadyShown = false),
        )
        assertEquals(
            false,
            shouldShowLowBatteryAlert(20, charging = true, enabled = true, threshold = 20, alreadyShown = false),
        )
        assertEquals(
            false,
            shouldShowLowBatteryAlert(20, charging = false, enabled = false, threshold = 20, alreadyShown = false),
        )
        assertEquals(
            false,
            shouldShowLowBatteryAlert(20, charging = false, enabled = true, threshold = 20, alreadyShown = true),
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
    fun notificationFacesShowNumberOrFillWithoutBurst() {
        val number = notificationPixels(NotificationFace.NUMBER, 7)
        val fill = notificationPixels(NotificationFace.FILL, 7)
        assertEquals(169, number.size)
        assertEquals(169, fill.size)
        assertNotEquals(number.toList(), fill.toList())
        assertEquals(0, number[0])
        assertEquals(0, fill[0])
        assertNotEquals(0, number[4 * 13 + 5])
        assertNotEquals(0, fill[12 * 13 + 6])

        val fullFill = notificationPixels(NotificationFace.FILL, 20)
        assertNotEquals(0, fullFill[6 * 13 + 1])
        assertEquals(0, fullFill[3 * 13 + 6])
        assertEquals(0, fullFill[6 * 13 + 2])
        assertNotEquals(0, fullFill[4 * 13 + 3])

        assertArrayEquals(
            notificationPixels(NotificationFace.NUMBER, 100),
            notificationPixels(NotificationFace.NUMBER, 150),
        )
    }

    @Test
    fun chargingFaceOptionsProduceDistinctLevelAwarePatterns() {
        val frames = ChargingFace.entries.associateWith { chargingPixels(it, 68) }

        frames.values.forEach {
            assertEquals(169, it.size)
            assertEquals(0, it[0])
            assertEquals(0, it[12])
            assertEquals(0, it[12 * 13])
            assertEquals(0, it.last())
        }
        assertEquals(ChargingFace.entries.size, frames.values.map(IntArray::toList).toSet().size)

        val ring = frames.getValue(ChargingFace.RING)
        val glow = frames.getValue(ChargingFace.GLOW)
        val liquid = frames.getValue(ChargingFace.LIQUID)
        val battery = frames.getValue(ChargingFace.BATTERY)
        val bolt = frames.getValue(ChargingFace.BOLT)
        assertNotEquals(0, ring[6])
        assertNotEquals(0, glow[6 * 13 + 12])
        assertEquals(0, glow[6 * 13])
        assertNotEquals(0, liquid[12 * 13 + 6])
        assertEquals(0, liquid[6])
        assertNotEquals(0, battery[6])
        assertNotEquals(0, battery[10 * 13 + 6])
        assertNotEquals(0, bolt[18])

        assertArrayEquals(
            chargingPixels(ChargingFace.RING, 0),
            chargingPixels(ChargingFace.RING, -1),
        )
        assertArrayEquals(
            chargingPixels(ChargingFace.LIQUID, 100),
            chargingPixels(ChargingFace.LIQUID, 101),
        )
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

    @Test
    fun everyPuppyMoodHasAVisibleAnimation() {
        PuppyMood.entries.forEach { mood ->
            val frames = (0 until puppyFrameCount(mood)).map { puppyPixels(mood, it) }
            assert(frames.size >= 5)
            assert(frames.all { it.size == 169 && it.any { pixel -> pixel != 0 } })
            assert(frames.map(IntArray::toList).distinct().size >= 2)
        }
    }

    @Test
    fun idlePuppyGetsCuriousByDayAndSleepyAtNight() {
        assertEquals(PuppyMood.CURIOUS, idlePuppyMood(hour = 12, nightMode = true, variation = 0))
        assertEquals(PuppyMood.PLAYFUL, idlePuppyMood(hour = 12, nightMode = true, variation = 1))
        assertEquals(PuppyMood.SLEEPY, idlePuppyMood(hour = 22, nightMode = true, variation = 1))
        assertEquals(PuppyMood.SLEEPY, idlePuppyMood(hour = 6, nightMode = true, variation = 1))
        assertEquals(
            PuppyMood.SLEEPY,
            idlePuppyMood(hour = 12, nightMode = true, variation = 1, isDark = true),
        )
        assertEquals(PuppyMood.PLAYFUL, idlePuppyMood(hour = 23, nightMode = false, variation = 1))
    }

    @Test
    fun importantPuppyReactionsOutrankQueuedIdleMoods() {
        assertEquals(
            PuppyMood.CONCERNED,
            preferredPuppyMood(PuppyMood.PLAYFUL, PuppyMood.CONCERNED),
        )
        assertEquals(
            PuppyMood.ANGRY,
            preferredPuppyMood(PuppyMood.CONCERNED, PuppyMood.ANGRY),
        )
        assertEquals(
            PuppyMood.ANGRY,
            preferredPuppyMood(PuppyMood.ANGRY, PuppyMood.HAPPY),
        )
    }

    @Test
    fun nightModeDimsPuppyAndUsesGentlerTiming() {
        assertEquals(117, puppyBrightnessForHour(brightness = 180, hour = 23, nightMode = true))
        assertEquals(
            117,
            puppyBrightnessForHour(
                brightness = 180,
                hour = 12,
                nightMode = true,
                isDark = true,
            ),
        )
        assertEquals(180, puppyBrightnessForHour(brightness = 180, hour = 12, nightMode = true))
        assertEquals(180, puppyBrightnessForHour(brightness = 180, hour = 23, nightMode = false))
        assert(puppyFrameDuration(PuppyMood.SLEEPY) > puppyFrameDuration(PuppyMood.PLAYFUL))
        assert(puppyFrameDuration(PuppyMood.DANCING) < puppyFrameDuration(PuppyMood.PLAYFUL))
    }

    @Test
    fun puppyChoosesUsefulReactionsForPhoneStateChanges() {
        assertEquals(
            PuppyMood.CONCERNED,
            notificationPuppyReaction(wasConcerned = false, isConcerned = true),
        )
        assertEquals(
            PuppyMood.HAPPY,
            notificationPuppyReaction(wasConcerned = true, isConcerned = false),
        )
        assertEquals(
            PuppyMood.ANGRY,
            batteryPuppyReaction(
                previousLevel = 16,
                level = 15,
                wasCharging = false,
                charging = false,
                lowBatteryAlreadyShown = false,
            ),
        )
        assertEquals(
            PuppyMood.HAPPY,
            batteryPuppyReaction(
                previousLevel = 15,
                level = 15,
                wasCharging = false,
                charging = true,
                lowBatteryAlreadyShown = true,
            ),
        )
        assertEquals(PuppyMood.DANCING, musicPuppyReaction(wasPlaying = true, isPlaying = false))
        assertNull(musicPuppyReaction(wasPlaying = false, isPlaying = false))
    }

    @Test
    fun puppyEyesFollowTiltWithAStableCenterZone() {
        assertEquals(
            PuppyGlance.LEFT,
            puppyGlanceForAcceleration(PuppyGlance.CENTER, horizontal = 3f),
        )
        assertEquals(
            PuppyGlance.LEFT,
            puppyGlanceForAcceleration(PuppyGlance.LEFT, horizontal = 2f),
        )
        assertEquals(
            PuppyGlance.CENTER,
            puppyGlanceForAcceleration(PuppyGlance.LEFT, horizontal = 1f),
        )
        assertEquals(
            PuppyGlance.RIGHT,
            puppyGlanceForAcceleration(PuppyGlance.CENTER, horizontal = -3f),
        )
        assertNotEquals(
            puppyPixels(PuppyMood.PLAYFUL, 0, PuppyGlance.LEFT).toList(),
            puppyPixels(PuppyMood.PLAYFUL, 0, PuppyGlance.RIGHT).toList(),
        )
        assertArrayEquals(
            puppyPixels(PuppyMood.SLEEPY, 0),
            puppyPixels(PuppyMood.SLEEPY, 0, PuppyGlance.LEFT),
        )
    }

    @Test
    fun pickupGreetingRespectsPocketStateAndCooldown() {
        assert(shouldReactToPickup(now = 1_000, lastReactionAt = -1, phoneCovered = false))
        assertEquals(
            false,
            shouldReactToPickup(now = 200_000, lastReactionAt = -1, phoneCovered = true),
        )
        assertEquals(
            false,
            shouldReactToPickup(now = 100_000, lastReactionAt = 50_000, phoneCovered = false),
        )
        assert(shouldReactToPickup(now = 170_000, lastReactionAt = 50_000, phoneCovered = false))
    }

    @Test
    fun persistedPuppyScheduleSurvivesServiceRestarts() {
        val now = 1_000_000L
        assertEquals(
            now + 3_000,
            restoredPuppyAppearanceAt(now, savedAppearanceAt = 0, maximumDelay = 1_800_000),
        )
        assertEquals(
            now + 600_000,
            restoredPuppyAppearanceAt(
                now,
                savedAppearanceAt = now + 600_000,
                maximumDelay = 1_800_000,
            ),
        )
        assertEquals(
            now - 1_000,
            restoredPuppyAppearanceAt(
                now,
                savedAppearanceAt = now - 1_000,
                maximumDelay = 1_800_000,
            ),
        )
        assertEquals(
            now + 1_800_000,
            restoredPuppyAppearanceAt(
                now,
                savedAppearanceAt = now + 3_600_000,
                maximumDelay = 1_800_000,
            ),
        )
    }
}
