package com.exam.result;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.exam.TestFixtures;
import com.exam.submission.Submission;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SimulatedAiEvaluatorTest {
    private final SimulatedAiEvaluator evaluator = new SimulatedAiEvaluator(2, 0);

    private int scoreOf(Map<Integer, String> answers) {
        Submission submission = new Submission("S1", "EX1", answers, TestFixtures.NOW);
        return evaluator.evaluate(TestFixtures.openExam(), submission);
    }

    @Test
    void allCorrectAnswersGetFullMarks() {
        assertEquals(10, scoreOf(TestFixtures.allCorrectAnswers()));
    }

    @Test
    void partiallyCorrectAnswersGetPartialMarks() {
        assertEquals(4, scoreOf(Map.of(1, "Paris", 2, "4", 3, "C++")));
    }

    @Test
    void comparisonIgnoresCaseAndSurroundingSpaces() {
        assertEquals(2, scoreOf(Map.of(1, "  paris ")));
    }

    @Test
    void unansweredQuestionsGetZero() {
        assertEquals(0, scoreOf(Map.of()));
    }
}
