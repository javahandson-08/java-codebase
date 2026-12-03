# A first Claude Code session on a small Java project

A tiny library-loans service (books, members, loans) used for a real first session with Claude Code: explore the project, find the missing tests, then let Claude Code write them and run Maven.

Article: [Claude Code for Java Developers: What It Is and How It Works](https://javahandson.com/claude-code-for-java-developers-what-it-is-and-how-it-works/)

## The code

- `book/`: `BookService` adds books and lists the available ones. It is the only class with a test (`BookServiceTest`, 3 tests).
- `member/`: `MemberService` registers members (trimmed, lower-cased email, no duplicates) and deactivates them. No tests.
- `loan/`: `LoanService` lends and takes back books. A member can hold 3 books at most, a loan lasts 14 days, and late returns cost 0.50 a day, capped at 10.00. It takes a `Clock`, so tests can fix the date. No tests.
- `CLAUDE.md`: the project notes Claude Code reads at the start of every session (build command, packages, conventions).

Plain Java 21, JUnit 5 and Mockito. No Spring, so it builds in seconds.

## Run it

```bash
mvn test
```
