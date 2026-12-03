# A first Claude Code session on a small Java project

A beginner-friendly Java project about **students and employees**, used for a real first session with Claude Code: explore the project, find the missing tests, then let Claude Code write them and run Maven.

Article: [Claude Code for Java Developers: How It Works](https://javahandson.com/claude-code-for-java-developers-what-it-is-and-how-it-works/)

## The code

- `student/`: `StudentService` adds students (trimmed name, lower-case email, no duplicates), records marks from 0 to 100, and works out the average and the grade (A, B, C or F). `StudentServiceTest` has 3 tests.
- `employee/`: `EmployeeService` hires employees, gives raises of 1 to 20 percent, lists a department's employees, and adds up a department's salaries. No tests yet.
- `CLAUDE.md`: the project notes Claude Code reads at the start of every session (build command, packages, conventions).

Plain Java 21 and JUnit 5. No Spring and no mocking library, so it is easy to read and builds in seconds.

## Run it

```bash
mvn test
```
