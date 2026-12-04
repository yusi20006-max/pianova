package ir.pianova.app.core.audio

import ir.pianova.app.core.midi.PianoEvent

/**
 * Converts frame-by-frame pitch detections into stable note events.
 *
 * Onsets and releases require consecutive qualifying frames. A missed or
 * low-confidence frame resets a pending onset so isolated detections cannot
 * accumulate into a false NoteOn.
 */
class AcousticNoteTracker(
    private val confidenceGate: Float = 0.22f,
    private val onsetFrames: Int = 2,
    private val releaseFrames: Int = 2
) {
    private val heldNotes = linkedSetOf<Int>()
    private val stableFrames = mutableMapOf<Int, Int>()
    private val missingFrames = mutableMapOf<Int, Int>()

    init {
        require(confidenceGate in 0f..1f)
        require(onsetFrames >= 1)
        require(releaseFrames >= 1)
    }

    fun update(
        midiNotes: Collection<Int>,
        confidence: Float,
        velocity: Float,
        timestampMs: Long
    ): List<PianoEvent> {
        val detected = if (confidence >= confidenceGate) midiNotes.toSet() else emptySet()
        val events = mutableListOf<PianoEvent>()

        // Pending notes must be present in consecutive qualifying frames.
        stableFrames.keys.filter { it !in detected && it !in heldNotes }
            .forEach { stableFrames.remove(it) }

        detected.forEach { note ->
            missingFrames[note] = 0
            val stable = (stableFrames[note] ?: 0) + 1
            stableFrames[note] = stable
            if (stable >= onsetFrames && heldNotes.add(note)) {
                events += PianoEvent.NoteOn(note, velocity.coerceIn(0.0f, 1.0f), timestampMs)
            }
        }

        heldNotes.toList().filter { it !in detected }.forEach { note ->
            val missing = (missingFrames[note] ?: 0) + 1
            missingFrames[note] = missing
            if (missing >= releaseFrames) {
                heldNotes.remove(note)
                events += PianoEvent.NoteOff(note, timestampMs)
                stableFrames.remove(note)
                missingFrames.remove(note)
            }
        }

        return events
    }

    fun releaseAll(timestampMs: Long): List<PianoEvent> {
        val events = heldNotes.map { PianoEvent.NoteOff(it, timestampMs) }
        heldNotes.clear()
        stableFrames.clear()
        missingFrames.clear()
        return events
    }
}
