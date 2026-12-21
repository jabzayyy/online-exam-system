package com.exam.common;

public class ExamNotFoundException extends ExamSystemException {
    private static final long serialVersionUID = 1L;

    public ExamNotFoundException(String examId) {
        super("Exam not found: " + examId);
    }
}
