package com.example.sorting;

import java.time.LocalDate;

/**
 * A plain employee. Written as a normal class (not a record) so the code compiles on Java 8.
 * The department is null for a new joiner who has not been assigned to a team yet.
 */
public class Employee {

    private final String name;
    private final String department;
    private final int salary;
    private final LocalDate joiningDate;

    public Employee(String name, String department, int salary, LocalDate joiningDate) {
        this.name = name;
        this.department = department;
        this.salary = salary;
        this.joiningDate = joiningDate;
    }

    public String getName() {
        return name;
    }

    public String getDepartment() {
        return department;
    }

    public int getSalary() {
        return salary;
    }

    public LocalDate getJoiningDate() {
        return joiningDate;
    }

    @Override
    public String toString() {
        return name + "(" + department + ", " + salary + ")";
    }
}
