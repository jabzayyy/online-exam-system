package com.exam.student;

public record Student(String id, String name) {
    public Student {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("Student id is required");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Student name is required");
        }
    }
}
