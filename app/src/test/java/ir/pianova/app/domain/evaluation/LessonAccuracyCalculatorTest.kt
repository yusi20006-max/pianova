package ir.pianova.app.domain.evaluation

import ir.pianova.app.domain.lesson.LessonStepEntry
import ir.pianova.app.domain.model.LessonStep
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LessonAccuracyCalculatorTest {
    @Test
    fun aggregatesCorrectWrongExtraAndMissingUnitsAcrossWholeLessonAndRetries() {
        val sequence = LessonStep.PlaySequence("scale", "سه نت", listOf(60, 62, 64))
        val singleNote = LessonStep.PlayNote("middle-g", "سل", 67)
        val entries = listOf(entry(sequence), entry(singleNote))
        val records = listOf(
            LessonEvaluationRecord("attempt-1", "scale", EvaluationStatus.CORRECT, listOf(60, 62, 64), 1L),
            LessonEvaluationRecord("attempt-2", "scale", EvaluationStatus.MISSING_NOTE, listOf(62, 70, 60), 2L),
            LessonEvaluationRecord("attempt-3", "middle-g", EvaluationStatus.CORRECT, listOf(67), 3L)
        )

        val summary = LessonAccuracyCalculator.calculate(entries, records)

        assertEquals(5, summary.correctUnits)
        assertEquals(1, summary.incorrectUnits)
        assertEquals(2, summary.missingUnits)
        assertEquals(1, summary.extraUnits)
        assertEquals(55, summary.accuracyPercent)
    }

    @Test
    fun acceptedPitchClassesAreCountedAsCorrectRatherThanComparedToReferenceMidi() {
        val whiteKey = LessonStep.PlayNote(
            id = "white",
            title = "کلید سفید",
            midiNote = 60,
            acceptedPitchClasses = listOf(0, 2, 4, 5, 7, 9, 11)
        )
        val summary = LessonAccuracyCalculator.calculate(
            listOf(entry(whiteKey)),
            listOf(LessonEvaluationRecord("attempt", "white", EvaluationStatus.CORRECT, listOf(62), 1L))
        )

        assertEquals(1, summary.correctUnits)
        assertEquals(0, summary.incorrectUnits)
        assertEquals(100, summary.accuracyPercent)
    }

    @Test
    fun incompleteChordDoesNotAwardSequentiallyPressedNotes() {
        val chord = LessonStep.PlayChord("chord", "آکورد", listOf(60, 64, 67))
        val summary = LessonAccuracyCalculator.calculate(
            listOf(entry(chord)),
            listOf(LessonEvaluationRecord("attempt", "chord", EvaluationStatus.MISSING_NOTE, listOf(60, 64, 72), 1L))
        )

        assertEquals(0, summary.correctUnits)
        assertEquals(3, summary.missingUnits)
        assertEquals(1, summary.extraUnits)
        assertEquals(0, summary.accuracyPercent)
    }

    @Test
    fun completionRequiresAccuracyAndOptionallyEveryStep() {
        val allSteps = setOf("one", "two")

        assertFalse(
            LessonCompletionPolicy.isSatisfied(allSteps, allSteps, true, 80, 79)
        )
        assertFalse(
            LessonCompletionPolicy.isSatisfied(allSteps, setOf("one"), true, 80, 100)
        )
        assertTrue(
            LessonCompletionPolicy.isSatisfied(allSteps, setOf("one"), false, 80, 80)
        )
    }

    private fun entry(step: LessonStep) =
        LessonStepEntry("chapter", "فصل", step, 0)
}
