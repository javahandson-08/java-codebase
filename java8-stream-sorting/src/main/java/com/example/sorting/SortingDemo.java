package com.example.sorting;

import java.util.Arrays;
import java.util.List;

/** Prints every sort from the article. Run: mvn -q compile, then java -cp target/classes com.example.sorting.SortingDemo */
public class SortingDemo {

    public static void main(String[] args) {
        List<Employee> employees = EmployeeData.employees();

        print("Original order", employees);
        print("1. Names, natural order", EmployeeSorter.namesInNaturalOrder(employees));
        print("2. By name", EmployeeSorter.byName(employees));
        print("3. By salary", EmployeeSorter.bySalary(employees));
        print("4. By salary, highest first", EmployeeSorter.bySalaryHighestFirst(employees));
        print("5. Salary highest first, then name", EmployeeSorter.bySalaryHighestFirstThenName(employees));
        print("6. Department (nulls last), salary desc, name",
                EmployeeSorter.byDepartmentThenSalaryThenName(employees));
        print("7. Newest joiner first", EmployeeSorter.byJoiningDateNewestFirst(employees));
        print("8. Top 3 earners", EmployeeSorter.topEarners(employees, 3));
        print("9. Case-insensitive", EmployeeSorter.caseInsensitive(Arrays.asList("ravi", "Amit", "neha", "Kiran")));
        print("10. Salary bill by department", EmployeeSorter.salaryBillByDepartment(employees));

        System.out.println();
        print("Mistake 1: reversed() at the end", SortingMistakes.reversedAtTheEnd(employees));
        List<Integer> numbers = Arrays.asList(Integer.MAX_VALUE, -10, 0, Integer.MIN_VALUE);
        print("Mistake 2: (a, b) -> a - b", SortingMistakes.sortWithSubtraction(numbers));
        print("Fix 2: Integer::compare", SortingMistakes.sortWithIntegerCompare(numbers));
        try {
            SortingMistakes.byDepartmentNotNullSafe(employees);
        } catch (NullPointerException e) {
            System.out.println("Mistake 3: comparing(getDepartment) -> NullPointerException");
        }
    }

    private static void print(String label, Object value) {
        System.out.println(label + ": " + value);
    }
}
