package com.example.scheduler;

/**
 * A plain employee. Written as a normal class (not a record) so the code compiles on Java 8.
 */
public class Employee {

    private final String name;
    private final String department;
    private final int salary;

    public Employee(String name, String department, int salary) {
        this.name = name;
        this.department = department;
        this.salary = salary;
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

    @Override
    public String toString() {
        return name + "(" + department + ", " + salary + ")";
    }
}
