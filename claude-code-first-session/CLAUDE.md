# College

Plain Java 21 service for students and employees. No framework.

## Build and test
- Test: `mvn -q test`
- Java 21, Maven 3.9, JUnit 5

## Packages
- `com.example.college.student`: students, marks and grades
- `com.example.college.employee`: employees, salaries and raises

## Conventions
- Services get their repository through the constructor.
- Tests use the `InMemory*` repositories, not mocks. Look at `StudentServiceTest`.
- Salary is `BigDecimal`. Compare it with `compareTo`, never `equals`.
- Keep tests simple: one behaviour per test, with a clear name.
- Don't change production code to make a test pass without saying why.
