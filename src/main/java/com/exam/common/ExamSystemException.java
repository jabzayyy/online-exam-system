package com.exam.common;

public class ExamSystemException extends RuntimeException {
    private static final long serialVersionUID = 1L;

    public ExamSystemException(String message) {
        super(message);
    }

    public ExamSystemException(String message, Throwable cause) {
        super(message, cause);
    }
}
