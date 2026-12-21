package com.exam.submission;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.exam.TestFixtures;
import com.exam.common.DuplicateSubmissionException;
import com.exam.exam.ExamService;
import com.exam.student.StudentService;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ConcurrentDuplicateSubmissionTest {

    @Test
    void onlyOneOfManyConcurrentSubmissionsIsAccepted() throws Exception {
        StudentService students = new StudentService();
        students.register("S1", "Ali");
        ExamService exams = new ExamService(TestFixtures.CLOCK);
        exams.createExam(TestFixtures.openExam());
        SubmissionQueue queue = new SubmissionQueue(10);
        SubmissionService service = new SubmissionService(students, exams,
                new SubmissionRegistry(), queue, TestFixtures.CLOCK);

        int attempts = 100;
        CountDownLatch startGate = new CountDownLatch(1);
        AtomicInteger accepted = new AtomicInteger();
        AtomicInteger rejected = new AtomicInteger();

        Callable<Void> attempt = () -> {
            startGate.await();
            try {
                service.submit("S1", "EX1", TestFixtures.allCorrectAnswers());
                accepted.incrementAndGet();
            } catch (DuplicateSubmissionException e) {
                rejected.incrementAndGet();
            }
            return null;
        };

        ExecutorService pool = Executors.newFixedThreadPool(20);
        List<Future<Void>> futures = new ArrayList<>();
        for (int i = 0; i < attempts; i++) {
            futures.add(pool.submit(attempt));
        }
        startGate.countDown();
        for (Future<Void> future : futures) {
            future.get(10, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(1, accepted.get());
        assertEquals(attempts - 1, rejected.get());
        assertEquals(1, queue.size());
    }
}
