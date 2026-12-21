package com.exam;

import com.exam.exam.Exam;
import com.exam.exam.Question;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;

public final class TestFixtures {
    public static final Instant NOW = Instant.parse("2026-01-01T10:00:00Z");
    public static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private TestFixtures() {
    }

    public static List<Question> questions() {
        return List.of(
                new Question(1, "Capital of France?", "Paris", 2),
                new Question(2, "2 + 2 = ?", "4", 2),
                new Question(3, "Language used with Maven?", "Java", 2),
                new Question(4, "Thread-safe counter class?", "AtomicInteger", 2),
                new Question(5, "Keyword that locks a method?", "synchronized", 2));
    }

    /** Open at NOW: started 1 hour ago, ends in 1 hour. */
    public static Exam openExam() {
        return new Exam("EX1", "Open exam", questions(),
                NOW.minus(Duration.ofHours(1)), NOW.plus(Duration.ofHours(1)));
    }

    /** Closed at NOW: its deadline was 1 hour ago. */
    public static Exam closedExam() {
        return new Exam("EX-CLOSED", "Closed exam", questions(),
                NOW.minus(Duration.ofHours(3)), NOW.minus(Duration.ofHours(1)));
    }

    public static Map<Integer, String> allCorrectAnswers() {
        return Map.of(1, "Paris", 2, "4", 3, "Java", 4, "AtomicInteger", 5, "synchronized");
    }
}
