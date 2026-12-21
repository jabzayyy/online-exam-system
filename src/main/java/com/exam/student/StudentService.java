package com.exam.student;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class StudentService {
    private final Map<String, Student> students = new ConcurrentHashMap<>();

    public Student register(String id, String name) {
        Student student = new Student(id, name);
        if (students.putIfAbsent(id, student) != null) {
            throw new IllegalStateException("Student already registered: " + id);
        }
        return student;
    }

    public boolean exists(String id) {
        return students.containsKey(id);
    }

    public Optional<Student> find(String id) {
        return Optional.ofNullable(students.get(id));
    }

    public int count() {
        return students.size();
    }
}
