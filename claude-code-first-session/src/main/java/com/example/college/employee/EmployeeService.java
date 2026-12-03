package com.example.college.employee;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;

public class EmployeeService {

    static final int MAX_RAISE_PERCENT = 20;

    private final EmployeeRepository employeeRepository;

    public EmployeeService(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public Employee hire(String name, String department, BigDecimal salary) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Name is required");
        }
        if (department == null || department.isBlank()) {
            throw new IllegalArgumentException("Department is required");
        }
        if (salary == null || salary.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Salary must be more than zero");
        }
        Employee employee = new Employee(employeeRepository.nextId(), name.trim(), department.trim(), salary);
        return employeeRepository.save(employee);
    }

    /** Raises the salary by 1 to 20 percent, rounded to 2 decimal places. */
    public Employee giveRaise(long employeeId, int percent) {
        if (percent < 1 || percent > MAX_RAISE_PERCENT) {
            throw new IllegalArgumentException("Raise must be between 1 and " + MAX_RAISE_PERCENT + " percent");
        }
        Employee employee = employeeRepository.findById(employeeId)
                .orElseThrow(() -> new IllegalArgumentException("No employee with id " + employeeId));
        BigDecimal increase = employee.getSalary()
                .multiply(BigDecimal.valueOf(percent))
                .divide(BigDecimal.valueOf(100));
        employee.setSalary(employee.getSalary().add(increase).setScale(2, RoundingMode.HALF_UP));
        return employeeRepository.save(employee);
    }

    public List<Employee> findByDepartment(String department) {
        return employeeRepository.findAll().stream()
                .filter(employee -> employee.getDepartment().equalsIgnoreCase(department))
                .sorted(Comparator.comparing(Employee::getName))
                .toList();
    }

    public BigDecimal totalSalary(String department) {
        BigDecimal total = BigDecimal.ZERO;
        for (Employee employee : findByDepartment(department)) {
            total = total.add(employee.getSalary());
        }
        return total;
    }
}
