package com.exam.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exam.TestFixtures;
import com.exam.exam.ExamService;
import com.exam.result.Result;
import com.exam.result.ResultService;
import com.exam.result.SimulatedAiEvaluator;
import com.exam.student.StudentService;
import java.util.Map;
import org.junit.jupiter.api.Test;

class SubmissionProcessorTest {

    @Test
    void allSubmissionsAreEvaluatedConcurrentlyAndResultsAreCorrect() throws Exception {
        StudentService students = new StudentService();
        ExamService exams = new ExamService(TestFixtures.CLOCK);
        exams.createExam(TestFixtures.openExam());
        ResultService results = new ResultService();
        SubmissionQueue queue = new SubmissionQueue(5);
        SubmissionService service = new SubmissionService(students, exams,
                new SubmissionRegistry(), queue, TestFixtures.CLOCK);
        SimulatedAiEvaluator evaluator = new SimulatedAiEvaluator(2, 20);
        SubmissionProcessor processor =
                new SubmissionProcessor(queue, exams, evaluator, results, 3, 4);
        processor.start();

        int perfectStudents = 30;
        for (int i = 1; i <= perfectStudents; i++) {
            students.register("S" + i, "Student " + i);
            service.submit("S" + i, "EX1", TestFixtures.allCorrectAnswers());
        }
        students.register("WEAK", "Weak Student");
        service.submit("WEAK", "EX1", Map.of(1, "wrong"));

        processor.shutdown();

        assertEquals(perfectStudents + 1, results.count());
        Result perfect = results.find("S1", "EX1").orElseThrow();
        assertEquals(10, perfect.score());
        assertEquals("A", perfect.grade());
        Result weak = results.find("WEAK", "EX1").orElseThrow();
        assertEquals(0, weak.score());
        assertEquals("F", weak.grade());
        assertTrue(evaluator.getPeakConcurrency() <= 2, "Semaphore must cap parallel evaluations");
    }
}
