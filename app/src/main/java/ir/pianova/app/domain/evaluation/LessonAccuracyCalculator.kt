package ir.pianova.app.domain.evaluation

import ir.pianova.app.domain.lesson.LessonStepEntry
import ir.pianova.app.domain.model.LessonStep

/**
 * One terminal evaluation per explicit attempt. Intermediate wrong/extra
 * transitions are retained as evidence, but the attempt is scored once from
 * its cumulative NoteOn events when it is completed or explicitly finished.
 */
data class LessonEvaluationRecord(
    val attemptId: String,
    val stepId: String,
    val status: EvaluationStatus,
    val receivedMidiNotes: List<Int>,
    val occurredAtEpochMillis: Long
)

data class LessonAccuracySummary(
    val correctUnits: Int = 0,
    val incorrectUnits: Int = 0,
    val missingUnits: Int = 0,
    val extraUnits: Int = 0
) {
    val totalUnits: Int
        get() = correctUnits + incorrectUnits + missingUnits + extraUnits

    /** Empty lessons with no scored practice units do not fail the accuracy gate. */
    val accuracyPercent: Int
        get() = if (totalUnits == 0) 100 else correctUnits * 100 / totalUnits
}

object LessonAccuracyCalculator {
    fun calculate(
        entries: List<LessonStepEntry>,
        records: List<LessonEvaluationRecord>
    ): LessonAccuracySummary {
        val stepsById = entries.associate { it.step.id to it.step }
        val terminalAttempts = records
            .filter { it.status == EvaluationStatus.CORRECT || it.status == EvaluationStatus.MISSING_NOTE }
            .groupBy(LessonEvaluationRecord::attemptId)
            .values
            .mapNotNull { attempts -> attempts.maxByOrNull(LessonEvaluationRecord::occurredAtEpochMillis) }

        var correct = 0
        var incorrect = 0
        var missing = 0
        var extra = 0

        terminalAttempts.forEach { attempt ->
            when (val step = stepsById[attempt.stepId]) {
                is LessonStep.PlayNote -> {
                    val accepted = attempt.receivedMidiNotes.count { note ->
                        when {
                            step.acceptedMidiNotes.isNotEmpty() -> note in step.acceptedMidiNotes
                            step.acceptedPitchClasses.isNotEmpty() -> note.mod(12) in step.acceptedPitchClasses
                            else -> note == step.midiNote
                        }
                    }
                    correct += accepted
                    incorrect += (attempt.receivedMidiNotes.size - accepted).coerceAtLeast(0)
                    if (attempt.status == EvaluationStatus.MISSING_NOTE) {
                        missing += (step.repetitionCount - accepted).coerceAtLeast(0)
                    }
                }
                is LessonStep.PlaySequence -> {
                    var sequenceIndex = 0
                    attempt.receivedMidiNotes.forEach { note ->
                        if (sequenceIndex < step.midiNotes.size && note == step.midiNotes[sequenceIndex]) {
                            correct++
                            sequenceIndex++
                        } else if (note in step.midiNotes) {
                            incorrect++
                        } else {
                            extra++
                        }
                    }
                    if (attempt.status == EvaluationStatus.MISSING_NOTE) {
                        missing += (step.midiNotes.size - sequenceIndex).coerceAtLeast(0)
                    }
                }
                is LessonStep.PlayChord -> {
                    val expected = step.midiNotes.distinct()
                    extra += attempt.receivedMidiNotes.count { it !in expected }
                    if (attempt.status == EvaluationStatus.CORRECT) {
                        correct += expected.size
                    } else {
                        // A chord is one simultaneous unit: a partial chord earns
                        // no correct-note credit, even if its notes were tried separately.
                        missing += expected.size
                    }
                }
                else -> Unit
            }
        }

        return LessonAccuracySummary(
            correctUnits = correct,
            incorrectUnits = incorrect,
            missingUnits = missing,
            extraUnits = extra
        )
    }
}

object LessonCompletionPolicy {
    fun isSatisfied(
        allStepIds: Set<String>,
        completedStepIds: Set<String>,
        requireAllSteps: Boolean,
        minimumAccuracyPercent: Int,
        accuracyPercent: Int
    ): Boolean {
        require(minimumAccuracyPercent in 0..100)
        require(accuracyPercent in 0..100)
        return (!requireAllSteps || completedStepIds.containsAll(allStepIds)) &&
            accuracyPercent >= minimumAccuracyPercent
    }
}
