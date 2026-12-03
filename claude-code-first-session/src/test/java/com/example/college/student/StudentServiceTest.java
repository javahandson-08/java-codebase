package com.example.college.student;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class StudentServiceTest {

    private StudentService studentService;

    @BeforeEach
    void setUp() {
        studentService = new StudentService(new InMemoryStudentRepository());
    }

    @Test
    void addStudent_savesTrimmedNameAndLowerCaseEmail() {
        Student student = studentService.addStudent("  Asha Rao ", " Asha@College.EDU ");

        assertEquals(1, student.getId());
        assertEquals("Asha Rao", student.getName());
        assertEquals("asha@college.edu", student.getEmail());
    }

    @Test
    void addStudent_rejectsEmailWithoutAtSign() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> studentService.addStudent("Asha Rao", "asha.college.edu"));

        assertEquals("A valid email is required", ex.getMessage());
    }

    @Test
    void addStudent_rejectsDuplicateEmail() {
        studentService.addStudent("Asha Rao", "asha@college.edu");

        IllegalStateException ex = assertThrows(IllegalStateException.class,
                () -> studentService.addStudent("Another Asha", "ASHA@college.edu"));

        assertEquals("Email already used: asha@college.edu", ex.getMessage());
    }
}
