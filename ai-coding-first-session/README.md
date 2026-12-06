# A first Claude Code session on a small Java project

A beginner-friendly Java project about **students and employees**, used for a real first session with Claude Code: explore the project, find the missing tests, then let Claude Code write them and run Maven.

| Step | Commit | What changed |
|---|---|---|
| Starting point | [`df5f233`](https://github.com/javahandson-08/java-codebase/commit/df5f2337f5bc8ea9a29554e2a79e7288a71f5d7d) | `StudentService` with 3 tests, `EmployeeService` with none |
| After the session | [`8724fba`](https://github.com/javahandson-08/java-codebase/commit/8724fbaca508f32b0fea98880d3bd99a1d545209) | `EmployeeServiceTest` written by Claude Code (15 tests); no production code changed |

- [SESSION.md](SESSION.md): the exact prompts, what Claude Code reported, what I checked, and the numbers (turns, time, cost).

Article: [Claude Code for Java Developers: How It Works](https://javahandson.com/claude-code-for-java-developers-what-it-is-and-how-it-works/)

## The code

- `student/`: `StudentService` adds students (trimmed name, lower-case email, no duplicates), records marks from 0 to 100, and works out the average and the grade (A, B, C or F). `StudentServiceTest` has 3 tests.
- `employee/`: `EmployeeService` hires employees, gives raises of 1 to 20 percent, lists a department's employees, and adds up a department's salaries. `EmployeeServiceTest` was written by Claude Code in the session.
- `CLAUDE.md`: the project notes Claude Code reads at the start of every session (build command, packages, conventions).

Plain Java 21 and JUnit 5. No Spring and no mocking library, so it is easy to read and builds in seconds.

## Run it

```bash
mvn test
```

Expected: `Tests run: 18, Failures: 0`.

## Replay the session

Check out the starting point and give Claude Code the two prompts from [SESSION.md](SESSION.md):

```bash
git checkout df5f233 -- claude-code-first-session
mv claude-code-first-session ai-coding-first-session   # the folder had its old name at that commit
cd ai-coding-first-session
claude
```

Try it yourself: `StudentService` still has untested methods (`addMark`, `averageMark`, `grade`). Ask Claude Code for those tests the same way.

Results will differ a little from run to run. Read the diff and run the tests yourself either way.
