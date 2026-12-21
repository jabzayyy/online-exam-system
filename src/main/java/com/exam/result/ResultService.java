package com.exam.result;

import com.exam.exam.Exam;
import java.util.Collection;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

public class ResultService {
    private final Map<String, Result> results = new ConcurrentHashMap<>();

    public Result buildResult(Exam exam, String studentId, int score) {
        int total = exam.totalMarks();
        double percentage = total == 0 ? 0 : score * 100.0 / total;
        return new Result(studentId, exam.id(), score, total, GradeCalculator.gradeFor(percentage));
    }

    public void save(Result result) {
        results.put(key(result.studentId(), result.examId()), result);
    }

    public Optional<Result> find(String studentId, String examId) {
        return Optional.ofNullable(results.get(key(studentId, examId)));
    }

    public Collection<Result> all() {
        return results.values();
    }

    public int count() {
        return results.size();
    }

    private static String key(String studentId, String examId) {
        return studentId + ":" + examId;
    }
}
