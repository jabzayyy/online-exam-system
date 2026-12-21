package com.exam.submission;

import java.time.Instant;
import java.util.Map;
import java.util.Objects;

public record Submission(String studentId, String examId,
                         Map<Integer, String> answers, Instant submittedAt) {
    public Submission {
        if (studentId == null || studentId.isBlank()) {
            throw new IllegalArgumentException("Student id is required");
        }
        if (examId == null || examId.isBlank()) {
            throw new IllegalArgumentException("Exam id is required");
        }
        answers = Map.copyOf(Objects.requireNonNull(answers, "answers"));
    }
}
