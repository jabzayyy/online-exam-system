package com.exam.common;

public class ExamClosedException extends ExamSystemException {
    private static final long serialVersionUID = 1L;

    public ExamClosedException(String message) {
        super(message);
    }
}
