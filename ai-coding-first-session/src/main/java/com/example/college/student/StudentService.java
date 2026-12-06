package com.example.college.student;

import java.util.List;

public class StudentService {

    private final StudentRepository studentRepository;

    public StudentService(StudentRepository studentRepository) {
        this.studentRepository = studentRepository;
    }

    public Student addStudent(String name, String email) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (email == null || !email.contains("@")) {
            throw new IllegalArgumentException("A valid email is required");
        }
        String cleanEmail = email.trim().toLowerCase();
        if (studentRepository.findByEmail(cleanEmail).isPresent()) {
            throw new IllegalStateException("Email already used: " + cleanEmail);
        }
        Student student = new Student(studentRepository.nextId(), name.trim(), cleanEmail);
        return studentRepository.save(student);
    }

    public void addMark(long studentId, int mark) {
        if (mark < 0 || mark > 100) {
            throw new IllegalArgumentException("Mark must be between 0 and 100");
        }
        Student student = findStudent(studentId);
        student.addMark(mark);
        studentRepository.save(student);
    }

    public double averageMark(long studentId) {
        List<Integer> marks = findStudent(studentId).getMarks();
        if (marks.isEmpty()) {
            return 0;
        }
        int total = 0;
        for (int mark : marks) {
            total += mark;
        }
        return (double) total / marks.size();
    }

    /** A for 90 and above, B for 75 and above, C for 50 and above, otherwise F. */
    public String grade(long studentId) {
        double average = averageMark(studentId);
        if (average >= 90) {
            return "A";
        } else if (average >= 75) {
            return "B";
        } else if (average >= 50) {
            return "C";
        }
        return "F";
    }

    private Student findStudent(long studentId) {
        return studentRepository.findById(studentId)
                .orElseThrow(() -> new IllegalArgumentException("No student with id " + studentId));
    }
}
