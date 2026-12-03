package com.example.college.employee;

import java.util.List;
import java.util.Optional;

public interface EmployeeRepository {

    Optional<Employee> findById(long id);

    List<Employee> findAll();

    Employee save(Employee employee);

    long nextId();
}
