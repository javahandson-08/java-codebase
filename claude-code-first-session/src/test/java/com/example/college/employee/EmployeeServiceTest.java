package com.example.college.employee;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmployeeServiceTest {

    private EmployeeService employeeService;

    @BeforeEach
    void setUp() {
        employeeService = new EmployeeService(new InMemoryEmployeeRepository());
    }

    private static void assertSalary(String expected, BigDecimal actual) {
        assertEquals(0, new BigDecimal(expected).compareTo(actual),
                () -> "expected salary " + expected + " but was " + actual);
    }

    @Test
    void hire_savesTrimmedNameAndDepartment() {
        Employee employee = employeeService.hire("  Ravi Kumar ", " Physics ", new BigDecimal("50000"));

        assertEquals(1, employee.getId());
        assertEquals("Ravi Kumar", employee.getName());
        assertEquals("Physics", employee.getDepartment());
        assertSalary("50000", employee.getSalary());
    }

    @Test
    void hire_rejectsBlankName() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> employeeService.hire("   ", "Physics", new BigDecimal("50000")));

        assertEquals("Name is required", ex.getMessage());
    }

    @Test
    void hire_rejectsBlankDepartment() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> employeeService.hire("Ravi Kumar", " ", new BigDecimal("50000")));

        assertEquals("Department is required", ex.getMessage());
    }

    @Test
    void hire_rejectsZeroSalary() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> employeeService.hire("Ravi Kumar", "Physics", BigDecimal.ZERO));

        assertEquals("Salary must be more than zero", ex.getMessage());
    }

    @Test
    void hire_rejectsNullSalary() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> employeeService.hire("Ravi Kumar", "Physics", null));

        assertEquals("Salary must be more than zero", ex.getMessage());
    }

    @Test
    void giveRaise_increasesSalaryByPercent() {
        Employee employee = employeeService.hire("Ravi Kumar", "Physics", new BigDecimal("50000"));

        Employee raised = employeeService.giveRaise(employee.getId(), 10);

        assertSalary("55000.00", raised.getSalary());
    }

    @Test
    void giveRaise_roundsToTwoDecimalPlacesHalfUp() {
        Employee employee = employeeService.hire("Ravi Kumar", "Physics", new BigDecimal("1000.05"));

        Employee raised = employeeService.giveRaise(employee.getId(), 10);

        assertEquals(new BigDecimal("1100.06"), raised.getSalary());
    }

    @Test
    void giveRaise_allowsMaximumPercent() {
        Employee employee = employeeService.hire("Ravi Kumar", "Physics", new BigDecimal("50000"));

        Employee raised = employeeService.giveRaise(employee.getId(), 20);

        assertSalary("60000", raised.getSalary());
    }

    @Test
    void giveRaise_rejectsPercentAboveMaximum() {
        Employee employee = employeeService.hire("Ravi Kumar", "Physics", new BigDecimal("50000"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> employeeService.giveRaise(employee.getId(), 21));

        assertEquals("Raise must be between 1 and 20 percent", ex.getMessage());
    }

    @Test
    void giveRaise_rejectsZeroPercent() {
        Employee employee = employeeService.hire("Ravi Kumar", "Physics", new BigDecimal("50000"));

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> employeeService.giveRaise(employee.getId(), 0));

        assertEquals("Raise must be between 1 and 20 percent", ex.getMessage());
    }

    @Test
    void giveRaise_rejectsUnknownEmployee() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> employeeService.giveRaise(99, 10));

        assertEquals("No employee with id 99", ex.getMessage());
    }

    @Test
    void findByDepartment_ignoresCaseAndSortsByName() {
        employeeService.hire("Meera Iyer", "Physics", new BigDecimal("40000"));
        employeeService.hire("Arjun Das", "Chemistry", new BigDecimal("45000"));
        employeeService.hire("Anil Shah", "physics", new BigDecimal("42000"));

        List<Employee> physics = employeeService.findByDepartment("PHYSICS");

        assertEquals(List.of("Anil Shah", "Meera Iyer"),
                physics.stream().map(Employee::getName).toList());
    }

    @Test
    void findByDepartment_returnsEmptyListForUnknownDepartment() {
        employeeService.hire("Meera Iyer", "Physics", new BigDecimal("40000"));

        assertTrue(employeeService.findByDepartment("History").isEmpty());
    }

    @Test
    void totalSalary_addsSalariesInDepartment() {
        employeeService.hire("Meera Iyer", "Physics", new BigDecimal("40000.50"));
        employeeService.hire("Anil Shah", "Physics", new BigDecimal("42000.25"));
        employeeService.hire("Arjun Das", "Chemistry", new BigDecimal("45000"));

        assertSalary("82000.75", employeeService.totalSalary("Physics"));
    }

    @Test
    void totalSalary_isZeroForEmptyDepartment() {
        assertSalary("0", employeeService.totalSalary("History"));
    }
}
