package com.exam.result;

public record Result(String studentId, String examId, int score, int totalMarks, String grade) {
    public double percentage() {
        return totalMarks == 0 ? 0 : score * 100.0 / totalMarks;
    }
}
