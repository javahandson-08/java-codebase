# Session record

- **Date:** 3 December 2026
- **Claude Code:** 2.1.335, model `claude-opus-5-5`, run headless with `claude -p`
- **Machine:** Windows 11, Oracle JDK 21.0.12.1, Maven 3.9.16
- **Starting point:** 3 tests (`StudentServiceTest`), all passing

The prompts are copied exactly. Claude Code's replies are shortened, but nothing it said about the code has been left out. Turns, time and cost come from `--output-format json` (`total_cost_usd` is the API-priced cost of the run).

---

## Prompt 1: explore

```text
Explore this project and explain the architecture. Then tell me which service classes are missing unit tests.
```

**Run:** 9 turns, 27 s, $0.22. Tools allowed: `Read`, `Glob`, `Grep` (read-only).

**What Claude Code did:** one `Glob` for `**/*.{java,xml}`, then it read the two services, the test, the domain classes and `pom.xml`. It changed nothing.

**What it reported:**
- The layout: two packages (`student`, `employee`), each with a domain class, a repository interface, an in-memory implementation and a service. The service holds the rules, and the repository is passed in through the constructor.
- A one-line summary of every rule in both services (email clean-up, mark range 0-100, grade boundaries, raise limit 1-20%, rounding `HALF_UP`).
- Missing tests:

| Service | Its verdict |
|---|---|
| `EmployeeService` | No tests at all, and it has the trickiest logic |
| `StudentService` | Partly covered: the 3 tests only check `addStudent`. `addMark`, `averageMark` and `grade` are untested |

- A list of cases worth testing, including the raise boundaries (0% and 21% rejected, 1% and 20% allowed), a rounding example, and a reminder from `CLAUDE.md` to compare salaries with `compareTo`.

**My check:** correct on every point.

---

## Prompt 2: write the tests

```text
Add unit tests for the EmployeeService class, following the same pattern as the existing service tests. Run mvn -q test and fix any failures. Tell me if you find a bug in EmployeeService instead of silently changing it.
```

**Run:** 11 turns, 55 s, $0.28. Tools allowed: `Read`, `Glob`, `Grep`, `Edit`, `Write`, `PowerShell(mvn *)`, with `--permission-mode acceptEdits`. No permission was denied.

**What Claude Code did:**
- Read `EmployeeService`, `Employee`, the repository classes and `StudentServiceTest`.
- Wrote [`EmployeeServiceTest`](src/test/java/com/example/college/employee/EmployeeServiceTest.java): 15 tests.
- Ran `mvn -q test` through its PowerShell tool (this is Windows). It passed on the first run, 18/18.
- Changed no production code.

**How it followed the project's pattern:** a real `InMemoryEmployeeRepository` created in `@BeforeEach`, like `StudentServiceTest`, one behaviour per test, and names like `giveRaise_rejectsZeroPercent`. Salaries are compared with `compareTo` through a small `assertSalary` helper, as `CLAUDE.md` asks. The one exception is the rounding test, which uses `equals` on purpose to check the exact value `1100.06`, and it said so.

**What the tests cover:**
- `hire`: trims name and department, assigns an id, rejects a blank name, a blank department, a zero salary and a null salary.
- `giveRaise`: 10% of 50000, rounding half-up (1000.05 + 10% = 1100.06), 20% allowed, 0% and 21% rejected, unknown employee rejected.
- `findByDepartment`: ignores case and sorts by name; empty list for an unknown department.
- `totalSalary`: adds up one department only; zero for an empty department.

**What it flagged:** no bug. It explained why `divide(BigDecimal.valueOf(100))` without a rounding mode is safe here. It also pointed out two behaviours to decide on, and left them untested because it wasn't sure they were intended:
1. Sorting by name is case-sensitive, so "zara" sorts after "Bob".
2. `hire` keeps the salary exactly as given (`50000`), while `giveRaise` always gives 2 decimal places (`55000.00`).

**My check:**
- `mvn test`: 18/18 passed (3 + 15).
- One new file, no other changes.
- Both observations are correct.

---

## Totals

2 prompts, 82 seconds of running time, $0.50 at API prices.

## Try it yourself

`StudentService` still has untested methods: `addMark`, `averageMark` and `grade`. Give Claude Code the same kind of prompt for `StudentService` and compare its tests with `EmployeeServiceTest`.
