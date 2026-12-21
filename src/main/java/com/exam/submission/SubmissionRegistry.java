package com.exam.submission;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.locks.ReentrantLock;

public class SubmissionRegistry {
    private final Set<String> accepted = new HashSet<>();
    private final ReentrantLock lock = new ReentrantLock();

    /** Returns true only for the first registration of this student+exam pair. */
    public boolean tryRegister(String studentId, String examId) {
        lock.lock();
        try {
            return accepted.add(key(studentId, examId));
        } finally {
            lock.unlock();
        }
    }

    public void unregister(String studentId, String examId) {
        lock.lock();
        try {
            accepted.remove(key(studentId, examId));
        } finally {
            lock.unlock();
        }
    }

    private static String key(String studentId, String examId) {
        return studentId + ":" + examId;
    }
}
