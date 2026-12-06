package com.example.sorting;

import java.time.LocalDate;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/** Sample data used by the demo and the tests. */
public final class EmployeeData {

    private EmployeeData() {
    }

    /**
     * Seven employees. Ravi and Neha both earn 70000 in IT (a tie), Amit and Kiran both
     * earn 50000 in HR, and Meera has no department yet (null).
     */
    public static List<Employee> employees() {
        return Collections.unmodifiableList(Arrays.asList(
                new Employee("Ravi", "IT", 70000, LocalDate.of(2019, 6, 1)),
                new Employee("Amit", "HR", 50000, LocalDate.of(2021, 1, 15)),
                new Employee("Neha", "IT", 70000, LocalDate.of(2018, 3, 10)),
                new Employee("Kiran", "HR", 50000, LocalDate.of(2023, 9, 4)),
                new Employee("Pooja", "Finance", 85000, LocalDate.of(2017, 11, 20)),
                new Employee("Meera", null, 40000, LocalDate.of(2025, 2, 3)),
                new Employee("Arjun", "IT", 95000, LocalDate.of(2016, 7, 25))
        ));
    }
}
