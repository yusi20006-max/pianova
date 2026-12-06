package ir.pianova.app.core.audio

import ir.pianova.app.core.midi.PianoEvent
import ir.pianova.app.core.midi.PianoInput
import ir.pianova.app.core.midi.PracticeInputMode
import ir.pianova.app.core.midi.PracticeInputRouter
import ir.pianova.app.domain.evaluation.EvaluationEngine
import ir.pianova.app.domain.evaluation.EvaluationStatus
import ir.pianova.app.domain.model.LessonStep
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.sin

/** Generated PCM -> detector -> tracker -> router -> evaluator, without hardware. */
class SyntheticPracticePipelineTest {
    private val sampleRate = 22_050

    @Test
    fun generatedChordFlowsThroughAudioTrackingRouterAndChordEvaluation() = runBlocking {
        val midi = FakePianoInput()
        val microphone = FakePianoInput()
        val router = PracticeInputRouter(midi, microphone, this)
        router.setMode(PracticeInputMode.MICROPHONE)
        val session = EvaluationEngine(router).start(
            LessonStep.PlayChord("synthetic-c-major", "آکورد دو ماژور", listOf(60, 64, 67)), this
        )
        val detector = PolyphonicPitchDetector()
        val tracker = AcousticNoteTracker()
        repeat(5) { yield() }
        val chord = detect(detector, listOf(60, 64, 67), 0.22f)
        assertTrue("C major pitches missing: ${chord.midiNotes}", chord.midiNotes.containsAll(listOf(60, 64, 67)))
        repeat(2) { frame ->
            tracker.update(chord.midiNotes, chord.confidence, 0.8f, frame.toLong() + 1L)
                .forEach { microphone.emit(it) }
        }
        val result = withTimeout(5_000) { session.state.first { it.status == EvaluationStatus.CORRECT } }
        assertTrue(result.isComplete)
        assertEquals(3, result.completedUnits)
        router.close()
    }

    @Test
    fun wrongSyntheticPitchCanBeReleasedAndRetriedWithExpectedPitch() = runBlocking {
        val midi = FakePianoInput()
        val microphone = FakePianoInput()
        val router = PracticeInputRouter(midi, microphone, this)
        router.setMode(PracticeInputMode.MICROPHONE)
        val session = EvaluationEngine(router).start(LessonStep.PlayNote("synthetic-a4", "لا", 69), this)
        val detector = PolyphonicPitchDetector()
        val tracker = AcousticNoteTracker()
        repeat(5) { yield() }
        val wrong = detect(detector, listOf(71), 0.45f)
        repeat(2) { frame ->
            tracker.update(wrong.midiNotes, wrong.confidence, 0.8f, frame.toLong() + 1L)
                .forEach { microphone.emit(it) }
        }
        withTimeout(5_000) { session.state.first { it.status == EvaluationStatus.WRONG_NOTE } }
        repeat(2) { frame ->
            tracker.update(emptyList(), 0f, 0f, frame.toLong() + 3L)
                .forEach { microphone.emit(it) }
        }
        val expected = detect(detector, listOf(69), 0.45f)
        repeat(2) { frame ->
            tracker.update(expected.midiNotes, expected.confidence, 0.8f, frame.toLong() + 5L)
                .forEach { microphone.emit(it) }
        }
        val result = withTimeout(5_000) { session.state.first { it.status == EvaluationStatus.CORRECT } }
        assertTrue(result.isComplete)
        router.close()
    }

    @Test
    fun silenceAndNoiseDoNotCreateNotesAndInterruptionReleasesHeldNotes() {
        val detector = PolyphonicPitchDetector()
        val tracker = AcousticNoteTracker()
        val silence = detector.detect(ShortArray(4096), sampleRate)
        val noise = detector.detect(ShortArray(4096) { ((it * 31 % 17) - 8).toShort() }, sampleRate)
        assertTrue(silence.midiNotes.isEmpty())
        assertTrue(noise.midiNotes.isEmpty())
        assertTrue(tracker.update(silence.midiNotes, silence.confidence, 0f, 1L).isEmpty())
        assertTrue(tracker.update(noise.midiNotes, noise.confidence, 0f, 2L).isEmpty())
        val note = detect(detector, listOf(60), 0.45f)
        tracker.update(note.midiNotes, note.confidence, 0.8f, 3L)
        assertEquals(listOf(PianoEvent.NoteOn(60, 0.8f, 4L)), tracker.update(note.midiNotes, note.confidence, 0.8f, 4L))
        assertEquals(listOf(PianoEvent.NoteOff(60, 5L)), tracker.releaseAll(5L))
        assertTrue(tracker.releaseAll(6L).isEmpty())
    }

    private fun detect(detector: PolyphonicPitchDetector, notes: List<Int>, amplitude: Float): PitchDetectionResult {
        val samples = ShortArray(4096) { index ->
            val time = index.toDouble() / sampleRate
            val mixed = notes.sumOf { note -> sin(2.0 * PI * PolyphonicPitchDetector.midiToFrequency(note) * time) } * amplitude.toDouble()
            (mixed.coerceIn(-0.95, 0.95) * 32767).toInt().toShort()
        }
        return detector.detect(samples, sampleRate)
    }

    private class FakePianoInput : PianoInput {
        private val mutableEvents = MutableSharedFlow<PianoEvent>(extraBufferCapacity = 32)
        override val events: SharedFlow<PianoEvent> = mutableEvents
        suspend fun emit(event: PianoEvent) = mutableEvents.emit(event)
    }
}
