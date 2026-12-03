# Library loans

Plain Java 21 library service: books, members and loans. No framework.

## Build and test
- Test: `mvn -q test`
- Java 21, Maven 3.9, JUnit 5, Mockito

## Packages
- `com.example.library.book`: books and copy counts
- `com.example.library.member`: member registration
- `com.example.library.loan`: borrowing, returns and late fees

## Conventions
- Services get their dependencies through the constructor.
- Repositories are interfaces; the `InMemory*` classes are the only implementations.
- Never call `LocalDate.now()` without a `Clock`. Dates in tests come from a fixed clock.
- Money is `BigDecimal`. Compare it with `compareTo`, never `equals`.
- Unit tests mock repositories with Mockito, like `BookServiceTest`.
- Don't change production code to make a test pass without saying why.
