package com.exam.exam;

import com.exam.common.ExamClosedException;
import com.exam.common.ExamNotFoundException;
import java.time.Clock;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ExamService {
    private final Map<String, Exam> exams = new ConcurrentHashMap<>();
    private final Clock clock;

    public ExamService(Clock clock) {
        this.clock = clock;
    }

    public void createExam(Exam exam) {
        if (exams.putIfAbsent(exam.id(), exam) != null) {
            throw new IllegalStateException("Exam already exists: " + exam.id());
        }
    }

    public Exam getExam(String examId) {
        Exam exam = exams.get(examId);
        if (exam == null) {
            throw new ExamNotFoundException(examId);
        }
        return exam;
    }

    /** Returns the exam if it is open right now, otherwise throws ExamClosedException. */
    public Exam requireOpen(String examId) {
        Exam exam = getExam(examId);
        Instant now = clock.instant();
        if (now.isBefore(exam.startTime()) || now.isAfter(exam.deadline())) {
            throw new ExamClosedException("Exam " + examId + " is not open at " + now);
        }
        return exam;
    }
}
