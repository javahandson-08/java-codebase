# A first Claude Code session on a small Java project

A tiny library-loans service (books, members, loans) used for a real first session with Claude Code: explore the project, find the missing tests, then let Claude Code write them and run Maven.

| Step | Commit | What changed |
|---|---|---|
| Starting point | [`78f5df8`](https://github.com/javahandson-08/java-codebase/commit/78f5df8ee5763a2570cb30f5550de15dc530ef55) | 3 services, only `BookService` tested (3 tests) |
| After the session | [`9c28252`](https://github.com/javahandson-08/java-codebase/commit/9c282525ca254451933d20a21a807879ec131620) | `LoanServiceTest` written by Claude Code (15 tests); no production code changed |

- [SESSION.md](SESSION.md): the exact prompts, what Claude Code reported, what I checked, and the numbers (turns, time, cost).

Article: [Claude Code for Java Developers: How It Works](https://javahandson.com/claude-code-for-java-developers-what-it-is-and-how-it-works/)

## The code

- `book/`: `BookService` adds books and lists the available ones. `BookServiceTest` has 3 tests.
- `member/`: `MemberService` registers members (trimmed, lower-cased email, no duplicates) and deactivates them. No tests yet.
- `loan/`: `LoanService` lends and takes back books. A member can hold 3 books at most, a loan lasts 14 days, and late returns cost 0.50 a day, capped at 10.00. It takes a `Clock`, so tests can fix the date. `LoanServiceTest` was written by Claude Code in the session.
- `CLAUDE.md`: the project notes Claude Code reads at the start of every session (build command, packages, conventions).

Plain Java 21, JUnit 5 and Mockito. No Spring, so it builds in seconds.

## Run it

```bash
mvn test
```

Expected: `Tests run: 18, Failures: 0`.

## Replay the session

Check out the starting point and give Claude Code the two prompts from [SESSION.md](SESSION.md):

```bash
git checkout 78f5df8 -- claude-code-first-session
cd claude-code-first-session
claude
```

Try it yourself: `MemberService` still has no tests. Ask Claude Code for them the same way.

Results will differ a little from run to run. Read the diff and run the tests yourself either way.
