package com.exam.exam;

import java.time.Instant;
import java.util.List;

public record Exam(String id, String title, List<Question> questions,
                   Instant startTime, Instant deadline) {
    public Exam {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Exam id is required");
        }
        if (questions == null || questions.isEmpty()) {
            throw new IllegalArgumentException("Exam needs at least one question");
        }
        if (startTime == null || deadline == null || !deadline.isAfter(startTime)) {
            throw new IllegalArgumentException("Deadline must be after start time");
        }
        questions = List.copyOf(questions);
    }

    public int totalMarks() {
        return questions.stream().mapToInt(Question::marks).sum();
    }
}
