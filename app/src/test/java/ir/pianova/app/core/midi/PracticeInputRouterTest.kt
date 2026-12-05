package ir.pianova.app.core.midi

import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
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
        assertEquals(listOf(60, 60, 64), events.map {
            when (it) {
                is PianoEvent.NoteOn -> it.midiNote
                is PianoEvent.NoteOff -> it.midiNote
                is PianoEvent.Sustain -> -1
            }
        })
        assertEquals(listOf(true, false, true), events.map { it is PianoEvent.NoteOn })
        router.close()
    }

    private class FakePianoInput : PianoInput {
        private val mutableEvents = MutableSharedFlow<PianoEvent>(extraBufferCapacity = 16)
        override val events: SharedFlow<PianoEvent> = mutableEvents

        suspend fun emit(event: PianoEvent) {
            mutableEvents.emit(event)
        }
    }
}
