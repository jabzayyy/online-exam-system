package com.exam.submission;

import com.exam.common.DuplicateSubmissionException;
import com.exam.common.ExamSystemException;
import com.exam.common.StudentNotFoundException;
import com.exam.exam.ExamService;
import com.exam.student.StudentService;
import java.time.Clock;
import java.util.Map;

public class SubmissionService {
    private final StudentService studentService;
    private final ExamService examService;
    private final SubmissionRegistry registry;
    private final SubmissionQueue queue;
    private final Clock clock;

    public SubmissionService(StudentService studentService, ExamService examService,
                             SubmissionRegistry registry, SubmissionQueue queue, Clock clock) {
        this.studentService = studentService;
        this.examService = examService;
        this.registry = registry;
        this.queue = queue;
        this.clock = clock;
    }

    public Submission submit(String studentId, String examId, Map<Integer, String> answers) {
        if (!studentService.exists(studentId)) {
            throw new StudentNotFoundException(studentId);
        }
        examService.requireOpen(examId);
        if (!registry.tryRegister(studentId, examId)) {
            throw new DuplicateSubmissionException(studentId, examId);
        }
        Submission submission = new Submission(studentId, examId, answers, clock.instant());
        try {
            queue.put(submission);
        } catch (InterruptedException e) {
            registry.unregister(studentId, examId);
            Thread.currentThread().interrupt();
            throw new ExamSystemException("Submission interrupted", e);
        }
        return submission;
    }
}
