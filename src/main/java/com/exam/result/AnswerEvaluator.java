package com.exam.result;

import com.exam.exam.Exam;
import com.exam.submission.Submission;

public interface AnswerEvaluator {
    int evaluate(Exam exam, Submission submission);
}
