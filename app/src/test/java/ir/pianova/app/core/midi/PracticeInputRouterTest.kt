package ir.pianova.app.core.midi

import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PracticeInputRouterTest {
    @Test
    fun routesOnlyTheSelectedSyntheticMidiOrMicrophoneStream() = runBlocking {
        val midi = FakePianoInput()
        val microphone = FakePianoInput()
        val router = PracticeInputRouter(midi, microphone, this)
        val received = async { router.events.take(3).toList() }
        repeat(5) { yield() }
        midi.emit(PianoEvent.NoteOn(60, 0.8f, 1L))
        midi.emit(PianoEvent.NoteOff(60, 2L))
        repeat(3) { yield() }
        router.setMode(PracticeInputMode.MICROPHONE)
        midi.emit(PianoEvent.NoteOn(62, 0.8f, 3L))
        microphone.emit(PianoEvent.NoteOn(64, 0.8f, 4L))
        val events = withTimeout(5_000) { received.await() }
        assertEquals(listOf(60, 60, 64), events.map { it.note() })
        assertEquals(listOf(true, false, true), events.map { it is PianoEvent.NoteOn })
        router.close()
    }

    @Test
    fun switchingModesReleasesHeldNotesAndSustainInBothDirections() = runBlocking {
        val midi = FakePianoInput()
        val microphone = FakePianoInput()
        val router = PracticeInputRouter(midi, microphone, this)
        val received = async { router.events.take(9).toList() }
        repeat(5) { yield() }
        midi.emit(PianoEvent.NoteOn(60, 0.8f, 1L))
        midi.emit(PianoEvent.Sustain(true, 2L))
        repeat(3) { yield() }
        router.setMode(PracticeInputMode.MICROPHONE)
        microphone.emit(PianoEvent.NoteOn(64, 0.8f, 3L))
        microphone.emit(PianoEvent.Sustain(true, 4L))
        repeat(3) { yield() }
        router.setMode(PracticeInputMode.MIDI)
        midi.emit(PianoEvent.NoteOn(67, 0.8f, 5L))
        val events = withTimeout(5_000) { received.await() }
        assertEquals(PianoEvent.NoteOn(60, 0.8f, 1L), events[0])
        assertEquals(PianoEvent.Sustain(true, 2L), events[1])
        assertTrue(events[2] is PianoEvent.NoteOff && (events[2] as PianoEvent.NoteOff).midiNote == 60)
        assertTrue(events[3] is PianoEvent.Sustain && !(events[3] as PianoEvent.Sustain).enabled)
        assertEquals(PianoEvent.NoteOn(64, 0.8f, 3L), events[4])
        assertEquals(PianoEvent.Sustain(true, 4L), events[5])
        assertTrue(events[6] is PianoEvent.NoteOff && (events[6] as PianoEvent.NoteOff).midiNote == 64)
        assertTrue(events[7] is PianoEvent.Sustain && !(events[7] as PianoEvent.Sustain).enabled)
        assertEquals(PianoEvent.NoteOn(67, 0.8f, 5L), events[8])
        router.close()
    }

    @Test
    fun closeDrainsFinalNoteOffAndSustainReleaseEvents() = runBlocking {
        val midi = FakePianoInput()
        val microphone = FakePianoInput()
        val router = PracticeInputRouter(midi, microphone, this)
        val received = async { router.events.take(4).toList() }
        repeat(5) { yield() }
        midi.emit(PianoEvent.NoteOn(72, 0.7f, 10L))
        midi.emit(PianoEvent.Sustain(true, 11L))
        repeat(3) { yield() }
        router.close()
        val events = withTimeout(5_000) { received.await() }
        assertEquals(PianoEvent.NoteOn(72, 0.7f, 10L), events[0])
        assertEquals(PianoEvent.Sustain(true, 11L), events[1])
        assertTrue(events[2] is PianoEvent.NoteOff && (events[2] as PianoEvent.NoteOff).midiNote == 72)
        assertTrue(events[3] is PianoEvent.Sustain && !(events[3] as PianoEvent.Sustain).enabled)
    }

    @Test
    fun closedRouterDoesNotForwardLaterSourceEvents() = runBlocking {
        val midi = FakePianoInput()
        val microphone = FakePianoInput()
        val router = PracticeInputRouter(midi, microphone, this)
        val firstEvent = CompletableDeferred<PianoEvent>()
        val finalReleaseEvent = CompletableDeferred<PianoEvent>()
        val observed = mutableListOf<PianoEvent>()
        val collector = launch {
            router.events.collect { event ->
                observed += event
                when (observed.size) {
                    1 -> firstEvent.complete(event)
                    2 -> finalReleaseEvent.complete(event)
                }
            }
        }
        repeat(5) { yield() }
        midi.emit(PianoEvent.NoteOn(60, 0.8f, 1L))
        assertEquals(PianoEvent.NoteOn(60, 0.8f, 1L), withTimeout(5_000) { firstEvent.await() })

        router.close()
        val finalRelease = withTimeout(5_000) { finalReleaseEvent.await() }
        assertTrue(finalRelease is PianoEvent.NoteOff && finalRelease.midiNote == 60)

        midi.emit(PianoEvent.NoteOn(62, 0.8f, 2L))
        repeat(5) { yield() }
        assertEquals(
            listOf(PianoEvent.NoteOn(60, 0.8f, 1L), finalRelease),
            observed
        )
        collector.cancel()
    }

    private fun PianoEvent.note(): Int = when (this) {
        is PianoEvent.NoteOn -> midiNote
        is PianoEvent.NoteOff -> midiNote
        is PianoEvent.Sustain -> -1
    }

    private class FakePianoInput : PianoInput {
        private val mutableEvents = MutableSharedFlow<PianoEvent>(extraBufferCapacity = 32)
        override val events: SharedFlow<PianoEvent> = mutableEvents
        suspend fun emit(event: PianoEvent) = mutableEvents.emit(event)
    }
}
