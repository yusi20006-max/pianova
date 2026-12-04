package ir.pianova.app.core.audio

import ir.pianova.app.core.midi.PianoEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class AcousticNoteTrackerTest {
    @Test
    fun onsetRequiresConsecutiveQualifyingFrames() {
        val tracker = AcousticNoteTracker()

        assertEquals(emptyList<PianoEvent>(), tracker.update(listOf(60), 0.9f, 0.7f, 1))
        assertEquals(emptyList<PianoEvent>(), tracker.update(emptyList(), 0.9f, 0.7f, 2))
        assertEquals(emptyList<PianoEvent>(), tracker.update(listOf(60), 0.9f, 0.7f, 3))
        assertEquals(
            listOf(PianoEvent.NoteOn(60, 0.7f, 4)),
            tracker.update(listOf(60), 0.9f, 0.7f, 4)
        )
    }

    @Test
    fun lowConfidenceFrameResetsPendingOnset() {
        val tracker = AcousticNoteTracker()

        assertEquals(emptyList<PianoEvent>(), tracker.update(listOf(64), 0.9f, 0.5f, 1))
        assertEquals(emptyList<PianoEvent>(), tracker.update(listOf(64), 0.1f, 0.5f, 2))
        assertEquals(emptyList<PianoEvent>(), tracker.update(listOf(64), 0.9f, 0.5f, 3))
        assertEquals(
            listOf(PianoEvent.NoteOn(64, 0.5f, 4)),
            tracker.update(listOf(64), 0.9f, 0.5f, 4)
        )
    }

    @Test
    fun releaseRequiresTwoConsecutiveMissingFrames() {
        val tracker = AcousticNoteTracker()
        tracker.update(listOf(60), 0.9f, 0.8f, 1)
        val onset = tracker.update(listOf(60), 0.9f, 0.8f, 2)
        assertEquals(listOf(PianoEvent.NoteOn(60, 0.8f, 2)), onset)

        assertEquals(emptyList<PianoEvent>(), tracker.update(emptyList(), 0.9f, 0.8f, 3))
        assertEquals(listOf(PianoEvent.NoteOff(60, 4)), tracker.update(emptyList(), 0.9f, 0.8f, 4))
    }

    @Test
    fun releaseAllClearsHeldAndPendingNotes() {
        val tracker = AcousticNoteTracker()
        tracker.update(listOf(60), 0.9f, 0.8f, 1)
        tracker.update(listOf(60), 0.9f, 0.8f, 2)
        tracker.update(listOf(64), 0.9f, 0.8f, 3)

        assertEquals(listOf(PianoEvent.NoteOff(60, 4)), tracker.releaseAll(4))
        assertEquals(emptyList<PianoEvent>(), tracker.releaseAll(5))
        assertEquals(emptyList<PianoEvent>(), tracker.update(listOf(64), 0.9f, 0.8f, 6))
        assertEquals(listOf(PianoEvent.NoteOn(64, 0.8f, 7)), tracker.update(listOf(64), 0.9f, 0.8f, 7))
    }
}
