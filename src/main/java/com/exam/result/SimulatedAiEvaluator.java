package com.exam.result;

import com.exam.common.ExamSystemException;
import com.exam.exam.Exam;
import com.exam.exam.Question;
import com.exam.submission.Submission;
import java.util.concurrent.Semaphore;
import java.util.concurrent.atomic.AtomicInteger;

public class SimulatedAiEvaluator implements AnswerEvaluator {
    private final Semaphore aiSlots;
    private final long latencyMillis;
    private final AtomicInteger active = new AtomicInteger();
    private final AtomicInteger peak = new AtomicInteger();

    public SimulatedAiEvaluator(int maxConcurrentEvaluations, long latencyMillis) {
        this.aiSlots = new Semaphore(maxConcurrentEvaluations);
        this.latencyMillis = latencyMillis;
    }

    @Override
    public int evaluate(Exam exam, Submission submission) {
        try {
            aiSlots.acquire();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExamSystemException("Evaluation interrupted while waiting for an AI slot", e);
        }
        // Permit acquired: from here on it must always be released.
        try {
            peak.accumulateAndGet(active.incrementAndGet(), Math::max);
            simulateLatency();
            return score(exam, submission);
        } finally {
            active.decrementAndGet();
            aiSlots.release();
        }
    }

    public int getPeakConcurrency() {
        return peak.get();
    }

    private void simulateLatency() {
        if (latencyMillis <= 0) {
            return;
        }
        try {
            Thread.sleep(latencyMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ExamSystemException("Evaluation interrupted", e);
        }
    }

    private int score(Exam exam, Submission submission) {
        int score = 0;
        for (Question question : exam.questions()) {
            String answer = submission.answers().get(question.id());
            if (answer != null && answer.trim().equalsIgnoreCase(question.correctAnswer().trim())) {
                score += question.marks();
            }
        }
        return score;
    }
}
