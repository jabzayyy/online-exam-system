package com.exam.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exam.TestFixtures;
import org.junit.jupiter.api.Test;

class ResultServiceTest {
    private final ResultService service = new ResultService();

    @Test
    void fullScoreGivesGradeA() {
        Result result = service.buildResult(TestFixtures.openExam(), "S1", 10);
        assertEquals(100.0, result.percentage());
        assertEquals("A", result.grade());
    }

    @Test
    void eightOutOfTenGivesGradeB() {
        assertEquals("B", service.buildResult(TestFixtures.openExam(), "S1", 8).grade());
    }

    @Test
    void fiveOutOfTenGivesGradeF() {
        assertEquals("F", service.buildResult(TestFixtures.openExam(), "S1", 5).grade());
    }

    @Test
    void savedResultCanBeFound() {
        service.save(service.buildResult(TestFixtures.openExam(), "S1", 6));
        assertEquals("D", service.find("S1", "EX1").orElseThrow().grade());
        assertTrue(service.find("S2", "EX1").isEmpty());
    }
}
