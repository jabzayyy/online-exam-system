package com.exam.common;

public class DuplicateSubmissionException extends ExamSystemException {
    private static final long serialVersionUID = 1L;

    public DuplicateSubmissionException(String studentId, String examId) {
        super("Duplicate submission by student " + studentId + " for exam " + examId);
    }
}
