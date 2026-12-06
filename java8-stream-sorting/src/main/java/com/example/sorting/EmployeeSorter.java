package com.example.sorting;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Every sort from the article, one method each. Each method returns a new list
 * and never changes the list it was given.
 */
public final class EmployeeSorter {

    private EmployeeSorter() {
    }

    // 1. Natural order: Strings and Integers already implement Comparable.
    public static List<String> namesInNaturalOrder(List<Employee> employees) {
        return employees.stream()
                .map(Employee::getName)
                .sorted()
                .collect(Collectors.toList());
    }

    // 2. Sort by one field.
    public static List<Employee> byName(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparing(Employee::getName))
                .collect(Collectors.toList());
    }

    // 3. Sort by a number field without boxing every int.
    public static List<Employee> bySalary(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparingInt(Employee::getSalary))
                .collect(Collectors.toList());
    }

    // 4. Reverse order: highest salary first.
    public static List<Employee> bySalaryHighestFirst(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparingInt(Employee::getSalary).reversed())
                .collect(Collectors.toList());
    }

    // 5. Multiple fields: salary high to low, then name A to Z for equal salaries.
    public static List<Employee> bySalaryHighestFirstThenName(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparingInt(Employee::getSalary).reversed()
                        .thenComparing(Employee::getName))
                .collect(Collectors.toList());
    }

    // 6. Three keys, with a null-safe first key: department A to Z (no department last),
    //    then salary high to low, then name.
    public static List<Employee> byDepartmentThenSalaryThenName(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparing(Employee::getDepartment,
                                Comparator.nullsLast(Comparator.naturalOrder()))
                        .thenComparing(Employee::getSalary, Comparator.reverseOrder())
                        .thenComparing(Employee::getName))
                .collect(Collectors.toList());
    }

    // 7. Sort by a date: newest joiner first.
    public static List<Employee> byJoiningDateNewestFirst(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparing(Employee::getJoiningDate).reversed())
                .collect(Collectors.toList());
    }

    // 8. Top N: sort, then limit.
    public static List<String> topEarners(List<Employee> employees, int n) {
        return employees.stream()
                .sorted(Comparator.comparingInt(Employee::getSalary).reversed()
                        .thenComparing(Employee::getName))
                .limit(n)
                .map(Employee::getName)
                .collect(Collectors.toList());
    }

    // 9. Case-insensitive sort of plain strings.
    public static List<String> caseInsensitive(List<String> names) {
        return names.stream()
                .sorted(String.CASE_INSENSITIVE_ORDER)
                .collect(Collectors.toList());
    }

    // 10. Sort a map by value: total salary per department, biggest first.
    //     Collect into a LinkedHashMap, or the order is lost.
    public static Map<String, Integer> salaryBillByDepartment(List<Employee> employees) {
        Map<String, Integer> totals = employees.stream()
                .filter(e -> e.getDepartment() != null)
                .collect(Collectors.groupingBy(Employee::getDepartment,
                        Collectors.summingInt(Employee::getSalary)));

        return totals.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue,
                        (a, b) -> a, LinkedHashMap::new));
    }

    // 11. Sorting the list itself (no stream): List.sort changes the list in place.
    public static List<Employee> copySortedInPlace(List<Employee> employees) {
        List<Employee> copy = new ArrayList<>(employees);
        copy.sort(Comparator.comparing(Employee::getName));
        return copy;
    }
}
