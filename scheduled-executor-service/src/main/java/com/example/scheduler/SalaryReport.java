package com.example.scheduler;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** The work our scheduled job does: total salary per department, sorted by department name. */
public final class SalaryReport {

    private SalaryReport() {
    }

    public static Map<String, Integer> salaryByDepartment(List<Employee> employees) {
        return employees.stream()
                .collect(Collectors.groupingBy(Employee::getDepartment, TreeMap::new,
                        Collectors.summingInt(Employee::getSalary)));
    }

    public static int totalSalary(List<Employee> employees) {
        return employees.stream().mapToInt(Employee::getSalary).sum();
    }
}
