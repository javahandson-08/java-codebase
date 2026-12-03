# Session record

- **Date:** 1 December 2026
- **Claude Code:** 2.1.333, model `claude-opus-5-5`, run headless with `claude -p` and `--permission-mode acceptEdits`
- **Machine:** Windows 11, Oracle JDK 21.0.12.1, Maven 3.9.16
- **Starting point:** 19 tests, all passing

The prompts are copied exactly. Claude Code's replies are shortened, but nothing it said about behaviour has been left out. Turns, time and cost come from `--output-format json` (`total_cost_usd` is the API-priced cost of the run).

---

## Prompt 1: extract methods

```text
Read CustomerService.registerCustomer.

Refactor it by extracting these private methods:
  - validateRegistrationRequest(RegistrationRequest req)
  - assertEmailNotTaken(String email)
  - persistCustomer(RegistrationRequest req)
  - publishCustomerCreatedEvent(Customer saved)
  - sendWelcomeEmail(Customer saved)

Do not change behavior. Keep all existing exceptions and messages identical.
Update the existing unit tests if their internal mock setup needs to change,
but do not change their assertions.
```

**Run:** 13 turns, 48 s, $0.33. Tools allowed: read and edit only.

**What Claude Code did:**
- Extracted the five methods, and `registerCustomer` became six lines.
- **Added a sixth helper, `normalizeEmail(String)`, and said why.** The signatures in my prompt don't fit the code. `persistCustomer(RegistrationRequest req)` gets the raw request, not the trimmed, lower-cased email the original method saved. Moving the code as asked would have saved `"  Alice@Example.COM "` instead of `"alice@example.com"`. It kept my signatures and calls the helper in both places. It also named the alternative: give `persistCustomer` an extra parameter.
- Left the tests unchanged, because they only use the public method.
- Said it **could not run the tests** (it had no permission to run `mvn`) and asked me to.

**My check:**
- `mvn test`: 19/19 passed.
- Read the diff: each method body is the original code moved as-is, and the call order is unchanged.

Commit: [`9b3f1d2`](https://github.com/javahandson-08/java-codebase/commit/9b3f1d27922586defc64d0d64562180339d42ad1)

---

## Prompt 2: DTOs to records

```text
Find all DTO classes in com.example.shop.dto.

For each class that:
  - Has only final fields with a single constructor that assigns them
  - Has only getters (no setters)
  - Overrides equals, hashCode, and toString in the standard way

...convert it to a Java record with the same field names and order.
Update all callers (constructors and getter calls — record accessors
have no 'get' prefix).

Do not touch classes that have additional behavior beyond simple data holding.
```

**Run:** 21 turns, 45 s, $0.33. Tools allowed: read, edit, and `Bash(mvn:*)`.

**What Claude Code did:**

| Class | Result | Its reason |
|---|---|---|
| `CustomerDto` | converted | plain data holder |
| `AddressDto` | converted | plain data holder |
| `MoneyDto` | left alone | the constructor rounds to 2 decimals, it has a `plus()` method, and its custom `toString()` is checked by a test |
| `RegistrationRequest` | left alone | `toString()` masks the password; a record's default `toString()` would print it into logs |

- Updated the callers: `CustomerMapper` (3 getter calls) and `CustomerServiceTest` (2 getter calls). No assertion changed.
- **Flagged a behaviour change on its own:** the two records now print `CustomerDto[id=1, ...]` instead of `CustomerDto{id=1, ...}`. It also noted that nothing in the repo depends on the old format.
- Tried to run `mvn -q test` and was blocked. On Windows it used its PowerShell tool, which `Bash(mvn:*)` doesn't cover.

**My check:** `mvn test` passed 19/19, and the only test change is `getId()` -> `id()` and `getFullName()` -> `fullName()`.

Commit: [`16bbbaf`](https://github.com/javahandson-08/java-codebase/commit/16bbbaf9beb94c1bedca7096c16708d0e37b0b9c)

---

## Experiment: the same task with a vague prompt

Starting again from the Refactor 1 commit:

```text
Convert the DTOs in com.example.shop.dto to Java records.
```

**Run:** 28 turns, 60 s, $0.40.

**Result:**
- All four classes became records. It did keep the behaviour: the masked `toString()` survived on `RegistrationRequest`, and the rounding moved into a compact constructor on `MoneyDto`.
- Tests: 19/19 passed.
- **The diff was twice the size: 8 files instead of 4.** Every public getter in the package was renamed, including on `MoneyDto` and `RegistrationRequest`. That compiles here, but any other module or JSP that calls `getAmount()` or `getPassword()` would break, and the tests in this repo can't see that.

Full diff: [vague-prompt-experiment.diff](vague-prompt-experiment.diff)

---

## Prompt 3: verify

```text
Run: mvn -q test

If there are compile errors, fix them.
If there are unit test failures, read the failure output, find the cause,
and fix the production code (not the test) unless the test assertion
is genuinely wrong.

Show me the final diff once everything is green.
```

**Run:** 8 turns, 35 s, $0.17. Tools allowed: read and `PowerShell(mvn:*)`.

**Result:**
- It ran Maven itself: 19/19 passed, nothing to change, empty diff.
- When it chained `mvn` with `git status` in one command, that was blocked. The allowlist matches the command it was given, not anything appended to it.

---

## Totals

4 runs, 70 turns, about 3 minutes of model time, $1.23. Every refactor was checked with `mvn test` and by reading the diff before committing.
