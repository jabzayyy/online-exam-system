package com.exam.exam;

public record Question(int id, String text, String correctAnswer, int marks) {
    public Question {
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Question text is required");
        }
        if (correctAnswer == null || correctAnswer.isBlank()) {
            throw new IllegalArgumentException("Correct answer is required");
        }
        if (marks <= 0) {
            throw new IllegalArgumentException("Marks must be positive");
        }
    }
}
