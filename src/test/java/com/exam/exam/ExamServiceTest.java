package com.exam.exam;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.exam.TestFixtures;
import com.exam.common.ExamClosedException;
import com.exam.common.ExamNotFoundException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;

class ExamServiceTest {

    private ExamService serviceAt(Instant instant) {
        ExamService service = new ExamService(Clock.fixed(instant, ZoneOffset.UTC));
        service.createExam(TestFixtures.openExam());
        return service;
    }

    @Test
    void examIsOpenBetweenStartAndDeadline() {
        ExamService service = serviceAt(TestFixtures.NOW);
        assertDoesNotThrow(() -> service.requireOpen("EX1"));
    }

    @Test
    void examIsStillOpenExactlyAtDeadline() {
        ExamService service = serviceAt(TestFixtures.NOW.plus(Duration.ofHours(1)));
        assertDoesNotThrow(() -> service.requireOpen("EX1"));
    }

    @Test
    void examIsClosedOneSecondAfterDeadline() {
        ExamService service = serviceAt(TestFixtures.NOW.plus(Duration.ofHours(1)).plusSeconds(1));
        assertThrows(ExamClosedException.class, () -> service.requireOpen("EX1"));
    }

    @Test
    void examIsNotOpenBeforeStartTime() {
        ExamService service = serviceAt(TestFixtures.NOW.minus(Duration.ofHours(1)).minusSeconds(1));
        assertThrows(ExamClosedException.class, () -> service.requireOpen("EX1"));
    }

    @Test
    void unknownExamIsRejected() {
        ExamService service = serviceAt(TestFixtures.NOW);
        assertThrows(ExamNotFoundException.class, () -> service.requireOpen("NOPE"));
    }
}
