package com.exam.common;

public class StudentNotFoundException extends ExamSystemException {
    private static final long serialVersionUID = 1L;

    public StudentNotFoundException(String studentId) {
        super("Student not found: " + studentId);
    }
}
