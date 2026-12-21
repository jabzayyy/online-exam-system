package com.exam.submission;

import com.exam.exam.Exam;
import com.exam.exam.ExamService;
import com.exam.result.AnswerEvaluator;
import com.exam.result.Result;
import com.exam.result.ResultService;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

public class SubmissionProcessor {
    private static final Logger LOG = Logger.getLogger(SubmissionProcessor.class.getName());
    private static final long TIMEOUT_SECONDS = 60;

    private final SubmissionQueue queue;
    private final ExamService examService;
    private final AnswerEvaluator evaluator;
    private final ResultService resultService;
    private final int consumerCount;
    private final ExecutorService consumerPool;
    private final ExecutorService evaluationPool;
    private final Queue<CompletableFuture<Void>> pending = new ConcurrentLinkedQueue<>();

    public SubmissionProcessor(SubmissionQueue queue, ExamService examService,
                               AnswerEvaluator evaluator, ResultService resultService,
                               int consumerCount, int evaluationThreads) {
        this.queue = queue;
        this.examService = examService;
        this.evaluator = evaluator;
        this.resultService = resultService;
        this.consumerCount = consumerCount;
        this.consumerPool = Executors.newFixedThreadPool(consumerCount);
        this.evaluationPool = Executors.newFixedThreadPool(evaluationThreads);
    }

    public void start() {
        for (int i = 0; i < consumerCount; i++) {
            consumerPool.execute(this::consumeLoop);
        }
    }

    /** Call only after every producer has finished submitting. */
    public void shutdown() throws InterruptedException {
        for (int i = 0; i < consumerCount; i++) {
            queue.put(SubmissionQueue.POISON_PILL);
        }
        consumerPool.shutdown();
        consumerPool.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS);
        CompletableFuture.allOf(pending.toArray(CompletableFuture[]::new)).join();
        evaluationPool.shutdown();
        evaluationPool.awaitTermination(TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }

    private void consumeLoop() {
        try {
            while (true) {
                Submission submission = queue.take();
                if (submission == SubmissionQueue.POISON_PILL) {
                    break;
                }
                pending.add(processAsync(submission));
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private CompletableFuture<Void> processAsync(Submission submission) {
        return CompletableFuture
                .supplyAsync(() -> examService.getExam(submission.examId()), evaluationPool)
                .thenApplyAsync(exam -> evaluateToResult(exam, submission), evaluationPool)
                .thenAccept(resultService::save)
                .exceptionally(ex -> {
                    LOG.log(Level.SEVERE, ex,
                            () -> "Evaluation failed for student " + submission.studentId());
                    return null;
                });
    }

    private Result evaluateToResult(Exam exam, Submission submission) {
        int score = evaluator.evaluate(exam, submission);
        return resultService.buildResult(exam, submission.studentId(), score);
    }
}
