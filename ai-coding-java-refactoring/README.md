# Refactoring Java code with an AI coding assistant: a recorded session

A small legacy Java service, refactored by an AI coding assistant in two prompts. Each step is its own commit, so you can see exactly what changed:

| Step | Commit | What changed |
|---|---|---|
| Legacy starting point | [`4b6fa0a`](https://github.com/javahandson-08/java-codebase/commit/4b6fa0a691aa1eb6ea4fb435d727deeccdda7018) | One 57-line `registerCustomer` method, four hand-written DTO classes, 19 characterization tests |
| Refactor 1: extract methods | [`9b3f1d2`](https://github.com/javahandson-08/java-codebase/commit/9b3f1d27922586defc64d0d64562180339d42ad1) | `registerCustomer` split into named private steps. 1 file changed |
| Refactor 2: DTOs to records | [`16bbbaf`](https://github.com/javahandson-08/java-codebase/commit/16bbbaf9beb94c1bedca7096c16708d0e37b0b9c) | 2 of 4 DTOs converted to records; 2 deliberately left alone. 4 files changed |

- [SESSION.md](SESSION.md): the exact prompts, what the assistant reported, what I checked, and the numbers (turns, time, cost).
- [vague-prompt-experiment.diff](vague-prompt-experiment.diff): the same records task with a one-line vague prompt, for comparison (8 files changed instead of 4).

Article: [Writing Java Code with Claude Code](https://javahandson.com/claude-writing-java-code/)

## The code

- `customer/CustomerService.java`: the method being refactored. It validates the request, normalises the email, rejects duplicates, hashes the password, saves, publishes an event and sends a welcome email (a mail failure must not fail the registration).
- `dto/`: `CustomerDto` and `AddressDto` are plain data holders. `MoneyDto` rounds amounts and has a `plus()` method. `RegistrationRequest` hides the password in `toString()`.
- `CustomerServiceTest`: pins the current behaviour before any refactoring: exception messages, email normalisation, the save -> publish -> email order, and the mail-failure path.

Plain Java 21, JUnit 5 and Mockito. No Spring, so it builds in seconds.

## Run it

```bash
mvn test
```

Expected: `Tests run: 19, Failures: 0` at every commit.

To replay the session yourself, check out the first commit and give the assistant the prompts from [SESSION.md](SESSION.md):

```bash
mkdir refactoring-start
git archive 70bc2339ca | tar -x -C refactoring-start   # the project as it was at commit 4b6fa0a
cd refactoring-start
# start your AI coding assistant here
```

Results will differ a little from run to run; the tests are what tell you whether a refactor is safe.
