package com.example.sorting;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Code that compiles and looks right but sorts wrongly. SortingMistakesTest
 * shows what each one really does next to the fixed version.
 */
public final class SortingMistakes {

    private SortingMistakes() {
    }

    // Mistake 1: reversed() at the end flips the tie-breaker too,
    // so equal salaries come out Z to A by name.
    public static List<Employee> reversedAtTheEnd(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparingInt(Employee::getSalary)
                        .thenComparing(Employee::getName)
                        .reversed())
                .collect(Collectors.toList());
    }

    // Mistake 2: a "minus" comparator overflows for large or negative numbers.
    public static List<Integer> sortWithSubtraction(List<Integer> numbers) {
        return numbers.stream()
                .sorted((a, b) -> a - b)
                .collect(Collectors.toList());
    }

    // The fix for mistake 2.
    public static List<Integer> sortWithIntegerCompare(List<Integer> numbers) {
        return numbers.stream()
                .sorted(Integer::compare)
                .collect(Collectors.toList());
    }

    // Mistake 3: comparing on a field that can be null throws NullPointerException.
    public static List<Employee> byDepartmentNotNullSafe(List<Employee> employees) {
        return employees.stream()
                .sorted(Comparator.comparing(Employee::getDepartment))
                .collect(Collectors.toList());
    }

    // Mistake 4: sorted() on a stream does not sort the source list.
    // This returns the list it was given, still in the original order.
    public static List<Employee> sortedButResultIgnored(List<Employee> employees) {
        employees.stream().sorted(Comparator.comparing(Employee::getName));
        return employees;
    }
}
