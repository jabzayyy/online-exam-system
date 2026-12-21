package com.exam.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.exam.TestFixtures;
import com.exam.common.DuplicateSubmissionException;
import com.exam.common.ExamClosedException;
import com.exam.common.ExamNotFoundException;
import com.exam.common.StudentNotFoundException;
import com.exam.exam.ExamService;
import com.exam.student.StudentService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SubmissionServiceTest {
    private SubmissionQueue queue;
    private SubmissionService service;

    @BeforeEach
    void setUp() {
        StudentService students = new StudentService();
        students.register("S1", "Ali");
        ExamService exams = new ExamService(TestFixtures.CLOCK);
        exams.createExam(TestFixtures.openExam());
        exams.createExam(TestFixtures.closedExam());
        queue = new SubmissionQueue(10);
        service = new SubmissionService(students, exams, new SubmissionRegistry(),
                queue, TestFixtures.CLOCK);
    }

    @Test
    void validSubmissionIsAcceptedAndQueued() {
        Submission submission = service.submit("S1", "EX1", TestFixtures.allCorrectAnswers());
        assertEquals("S1", submission.studentId());
        assertEquals(TestFixtures.NOW, submission.submittedAt());
        assertEquals(1, queue.size());
    }

    @Test
    void duplicateSubmissionIsRejectedAndNotQueuedTwice() {
        service.submit("S1", "EX1", TestFixtures.allCorrectAnswers());
        assertThrows(DuplicateSubmissionException.class,
                () -> service.submit("S1", "EX1", TestFixtures.allCorrectAnswers()));
        assertEquals(1, queue.size());
    }

    @Test
    void submissionAfterDeadlineIsRejected() {
        assertThrows(ExamClosedException.class,
                () -> service.submit("S1", "EX-CLOSED", TestFixtures.allCorrectAnswers()));
        assertEquals(0, queue.size());
    }

    @Test
    void unknownStudentIsRejected() {
        assertThrows(StudentNotFoundException.class,
                () -> service.submit("S99", "EX1", TestFixtures.allCorrectAnswers()));
    }

    @Test
    void unknownExamIsRejected() {
        assertThrows(ExamNotFoundException.class,
                () -> service.submit("S1", "NOPE", TestFixtures.allCorrectAnswers()));
    }
}
