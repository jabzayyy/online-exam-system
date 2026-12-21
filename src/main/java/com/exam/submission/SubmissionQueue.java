package com.exam.submission;

import java.time.Instant;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

public class SubmissionQueue {
    /** Special marker telling a consumer to stop. Compared by identity. */
    public static final Submission POISON_PILL =
            new Submission("__STOP__", "__STOP__", Map.of(), Instant.EPOCH);

    private final BlockingQueue<Submission> queue;

    public SubmissionQueue(int capacity) {
        this.queue = new LinkedBlockingQueue<>(capacity);
    }

    public void put(Submission submission) throws InterruptedException {
        queue.put(submission);
    }

    public Submission take() throws InterruptedException {
        return queue.take();
    }

    public int size() {
        return queue.size();
    }
}
