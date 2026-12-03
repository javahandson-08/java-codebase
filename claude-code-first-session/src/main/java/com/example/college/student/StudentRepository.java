package com.example.college.student;

import java.util.Optional;

public interface StudentRepository {

    Optional<Student> findById(long id);

    Optional<Student> findByEmail(String email);

    Student save(Student student);

    long nextId();
}
