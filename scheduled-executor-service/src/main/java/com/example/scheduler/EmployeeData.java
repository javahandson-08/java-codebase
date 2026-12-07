package com.example.scheduler;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** The same small team is used by every example. */
public final class EmployeeData {

    private EmployeeData() {
    }

    public static List<Employee> employees() {
        return Collections.unmodifiableList(Arrays.asList(
                new Employee("Ravi", "IT", 70000),
                new Employee("Amit", "HR", 50000),
                new Employee("Neha", "IT", 72000),
                new Employee("Kiran", "HR", 52000),
                new Employee("Pooja", "Finance", 85000)));
    }
}
