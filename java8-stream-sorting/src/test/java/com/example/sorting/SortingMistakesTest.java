package com.example.sorting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/** Each test pins down what the broken code really does, so the bug is visible. */
class SortingMistakesTest {

    private final List<Employee> employees = EmployeeData.employees();

    private static List<String> names(List<Employee> list) {
        return list.stream().map(Employee::getName).collect(Collectors.toList());
    }

    @Test
    void reversedAtTheEndAlsoReversesTheTieBreaker() {
        // Neha/Ravi and Amit/Kiran come out Z to A by name.
        assertEquals(Arrays.asList("Arjun", "Pooja", "Ravi", "Neha", "Kiran", "Amit", "Meera"),
                names(SortingMistakes.reversedAtTheEnd(employees)));

        // The fixed version: reversed() right after the salary key only.
        assertEquals(Arrays.asList("Arjun", "Pooja", "Neha", "Ravi", "Amit", "Kiran", "Meera"),
                names(EmployeeSorter.bySalaryHighestFirstThenName(employees)));
    }

    @Test
    void subtractionComparatorOverflows() {
        List<Integer> numbers = Arrays.asList(Integer.MAX_VALUE, -10, 0, Integer.MIN_VALUE);

        assertEquals(Arrays.asList(Integer.MAX_VALUE, Integer.MIN_VALUE, -10, 0),
                SortingMistakes.sortWithSubtraction(numbers));

        assertEquals(Arrays.asList(Integer.MIN_VALUE, -10, 0, Integer.MAX_VALUE),
                SortingMistakes.sortWithIntegerCompare(numbers));
    }

    @Test
    void comparingANullFieldThrows() {
        assertThrows(NullPointerException.class, () -> SortingMistakes.byDepartmentNotNullSafe(employees));
    }

    @Test
    void streamSortedDoesNotSortTheSource() {
        assertEquals(Arrays.asList("Ravi", "Amit", "Neha", "Kiran", "Pooja", "Meera", "Arjun"),
                names(SortingMistakes.sortedButResultIgnored(employees)));
    }
}
