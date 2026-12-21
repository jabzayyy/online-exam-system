package com.exam.result;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class GradeCalculatorTest {

    @ParameterizedTest
    @CsvSource({"100,A", "90,A", "89.99,B", "80,B", "79.99,C", "70,C",
                "69.99,D", "60,D", "59.99,F", "0,F"})
    void shouldReturnCorrectGrade(double percentage, String expectedGrade) {
        assertEquals(expectedGrade, GradeCalculator.gradeFor(percentage));
    }

    @ParameterizedTest
    @ValueSource(doubles = {-0.1, 100.1})
    void shouldRejectPercentageOutOfRange(double percentage) {
        assertThrows(IllegalArgumentException.class, () -> GradeCalculator.gradeFor(percentage));
    }
}
