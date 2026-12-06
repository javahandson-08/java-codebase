package com.example.sorting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

class EmployeeSorterTest {

    private final List<Employee> employees = EmployeeData.employees();

    private static List<String> names(List<Employee> list) {
        return list.stream().map(Employee::getName).collect(Collectors.toList());
    }

    @Test
    void namesInNaturalOrderAreAlphabetical() {
        assertEquals(Arrays.asList("Amit", "Arjun", "Kiran", "Meera", "Neha", "Pooja", "Ravi"),
                EmployeeSorter.namesInNaturalOrder(employees));
    }

    @Test
    void sortsByName() {
        assertEquals(Arrays.asList("Amit", "Arjun", "Kiran", "Meera", "Neha", "Pooja", "Ravi"),
                names(EmployeeSorter.byName(employees)));
    }

    @Test
    void sortsBySalaryAndKeepsTheOriginalOrderForTies() {
        // sorted() is stable: Ravi came before Neha in the source, so he stays first.
        assertEquals(Arrays.asList("Meera", "Amit", "Kiran", "Ravi", "Neha", "Pooja", "Arjun"),
                names(EmployeeSorter.bySalary(employees)));
    }

    @Test
    void sortsBySalaryHighestFirst() {
        assertEquals(Arrays.asList("Arjun", "Pooja", "Ravi", "Neha", "Amit", "Kiran", "Meera"),
                names(EmployeeSorter.bySalaryHighestFirst(employees)));
    }

    @Test
    void breaksSalaryTiesByName() {
        assertEquals(Arrays.asList("Arjun", "Pooja", "Neha", "Ravi", "Amit", "Kiran", "Meera"),
                names(EmployeeSorter.bySalaryHighestFirstThenName(employees)));
    }

    @Test
    void sortsByThreeKeysWithNoDepartmentLast() {
        assertEquals(Arrays.asList("Pooja", "Amit", "Kiran", "Arjun", "Neha", "Ravi", "Meera"),
                names(EmployeeSorter.byDepartmentThenSalaryThenName(employees)));
    }

    @Test
    void sortsByJoiningDateNewestFirst() {
        assertEquals(Arrays.asList("Meera", "Kiran", "Amit", "Ravi", "Neha", "Pooja", "Arjun"),
                names(EmployeeSorter.byJoiningDateNewestFirst(employees)));
    }

    @Test
    void returnsTopThreeEarners() {
        assertEquals(Arrays.asList("Arjun", "Pooja", "Neha"), EmployeeSorter.topEarners(employees, 3));
    }

    @Test
    void sortsStringsIgnoringCase() {
        assertEquals(Arrays.asList("Amit", "Kiran", "neha", "ravi"),
                EmployeeSorter.caseInsensitive(Arrays.asList("ravi", "Amit", "neha", "Kiran")));
    }

    @Test
    void naturalOrderPutsUpperCaseBeforeLowerCase() {
        // Why the case-insensitive comparator is needed: 'K' (75) sorts before 'a' (97).
        assertEquals(Arrays.asList("Kiran", "amit"),
                Arrays.asList("amit", "Kiran").stream().sorted().collect(Collectors.toList()));
    }

    @Test
    void sortsMapByValueAndKeepsTheOrder() {
        Map<String, Integer> bill = EmployeeSorter.salaryBillByDepartment(employees);
        assertEquals(Arrays.asList("IT", "HR", "Finance"), Arrays.asList(bill.keySet().toArray()));
        assertEquals(235000, bill.get("IT"));
    }

    @Test
    void streamSortDoesNotChangeTheSourceButListSortDoes() {
        List<String> before = names(employees);
        EmployeeSorter.byName(employees);
        assertEquals(before, names(employees));

        assertEquals(names(EmployeeSorter.byName(employees)), names(EmployeeSorter.copySortedInPlace(employees)));
    }
}
