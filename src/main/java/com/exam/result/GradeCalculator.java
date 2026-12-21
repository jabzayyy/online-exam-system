package com.exam.result;

public final class GradeCalculator {
    private static final double GRADE_A_MIN = 90;
    private static final double GRADE_B_MIN = 80;
    private static final double GRADE_C_MIN = 70;
    private static final double GRADE_D_MIN = 60;

    private GradeCalculator() {
    }

    public static String gradeFor(double percentage) {
        if (percentage < 0 || percentage > 100) {
            throw new IllegalArgumentException("Percentage must be between 0 and 100");
        }
        if (percentage >= GRADE_A_MIN) {
            return "A";
        }
        if (percentage >= GRADE_B_MIN) {
            return "B";
        }
        if (percentage >= GRADE_C_MIN) {
            return "C";
        }
        if (percentage >= GRADE_D_MIN) {
            return "D";
        }
        return "F";
    }
}
