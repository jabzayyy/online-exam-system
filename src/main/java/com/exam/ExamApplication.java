package com.exam;

import com.exam.common.DuplicateSubmissionException;
import com.exam.exam.Exam;
import com.exam.exam.ExamService;
import com.exam.exam.Question;
import com.exam.result.Result;
import com.exam.result.ResultService;
import com.exam.result.SimulatedAiEvaluator;
import com.exam.student.StudentService;
import com.exam.submission.SubmissionProcessor;
import com.exam.submission.SubmissionQueue;
import com.exam.submission.SubmissionRegistry;
import com.exam.submission.SubmissionService;
import java.time.Clock;
import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Logger;

public class ExamApplication {
    static {
        System.setProperty("java.util.logging.SimpleFormatter.format", "%1$tT [%4$s] %5$s%n");
    }

    private static final Logger LOG = Logger.getLogger(ExamApplication.class.getName());
    private static final String EXAM_ID = "EX1";
    private static final int STUDENT_COUNT = 50;
    private static final long AI_LATENCY_MS = 200;
    private static final String[] CORRECT = {"Paris", "4", "Java", "AtomicInteger", "synchronized"};
    private static final AtomicInteger ACCEPTED = new AtomicInteger();
    private static final AtomicInteger DUPLICATES = new AtomicInteger();

    public static void main(String[] args) throws InterruptedException {
        Clock clock = Clock.systemUTC();
        StudentService studentService = new StudentService();
        ExamService examService = new ExamService(clock);
        ResultService resultService = new ResultService();
        SubmissionQueue queue = new SubmissionQueue(10);
        SubmissionService submissionService = new SubmissionService(
                studentService, examService, new SubmissionRegistry(), queue, clock);

        for (int i = 1; i <= STUDENT_COUNT; i++) {
            studentService.register("S" + i, "Student " + i);
        }
        Instant now = clock.instant();
        examService.createExam(new Exam(EXAM_ID, "Software Construction Final",
                sampleQuestions(), now.minusSeconds(60), now.plusSeconds(600)));

        SimulatedAiEvaluator evaluator = new SimulatedAiEvaluator(3, AI_LATENCY_MS);
        SubmissionProcessor processor = new SubmissionProcessor(
                queue, examService, evaluator, resultService, 3, 4);
        processor.start();

        LOG.info("Exam open. " + STUDENT_COUNT
                + " students submitting twice each (duplicates expected)...");
        long startNanos = System.nanoTime();
        ExecutorService studentPool = Executors.newFixedThreadPool(20);
        for (int i = 1; i <= STUDENT_COUNT; i++) {
            String studentId = "S" + i;
            Map<Integer, String> answers = answersFor(i);
            for (int attempt = 0; attempt < 2; attempt++) {
                studentPool.execute(() -> trySubmit(submissionService, studentId, answers));
            }
        }
        studentPool.shutdown();
        studentPool.awaitTermination(1, TimeUnit.MINUTES);
        processor.shutdown();
        long elapsedMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNanos);

        double average = resultService.all().stream()
                .mapToDouble(Result::percentage).average().orElse(0);
        LOG.info("Accepted submissions     : " + ACCEPTED.get());
        LOG.info("Duplicates rejected      : " + DUPLICATES.get());
        LOG.info("Results generated        : " + resultService.count());
        LOG.info(String.format("Average score           : %.1f%%", average));
        LOG.info("Peak parallel evaluations: " + evaluator.getPeakConcurrency() + " (limit 3)");
        LOG.info("Total time               : " + elapsedMs
                + " ms (sequential would be about " + STUDENT_COUNT * AI_LATENCY_MS + " ms)");
    }

    private static void trySubmit(SubmissionService service, String studentId,
                                  Map<Integer, String> answers) {
        try {
            service.submit(studentId, EXAM_ID, answers);
            ACCEPTED.incrementAndGet();
        } catch (DuplicateSubmissionException e) {
            DUPLICATES.incrementAndGet();
        }
    }

    private static Map<Integer, String> answersFor(int studentNumber) {
        Map<Integer, String> answers = new HashMap<>();
        int correctCount = studentNumber % 6;
        for (int q = 1; q <= CORRECT.length; q++) {
            answers.put(q, q <= correctCount ? CORRECT[q - 1] : "wrong");
        }
        return answers;
    }

    private static List<Question> sampleQuestions() {
        return List.of(
                new Question(1, "Capital of France?", CORRECT[0], 2),
                new Question(2, "2 + 2 = ?", CORRECT[1], 2),
                new Question(3, "Language used with Maven?", CORRECT[2], 2),
                new Question(4, "Thread-safe counter class?", CORRECT[3], 2),
                new Question(5, "Keyword that locks a method?", CORRECT[4], 2));
    }
}
