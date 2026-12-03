package com.example.college.student;

import java.util.ArrayList;
import java.util.List;

public class Student {

    private final long id;
    private final String name;
    private final String email;
    private final List<Integer> marks = new ArrayList<>();

    public Student(long id, String name, String email) {
        this.id = id;
        this.name = name;
        this.email = email;
    }

    public long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public List<Integer> getMarks() {
        return List.copyOf(marks);
    }

    public void addMark(int mark) {
        marks.add(mark);
    }
}
