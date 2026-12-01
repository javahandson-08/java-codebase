# Refactoring Java code with Claude Code: a recorded session

A small legacy Java service, refactored by Claude Code in two prompts. Each step is its own commit, so you can see exactly what changed:

| Step | Commit | What changed |
|---|---|---|
| Legacy starting point | [`dd5f002`](https://github.com/javahandson-08/java-codebase/commit/dd5f00271047584f89f8d533734913e6c821db2f) | One 57-line `registerCustomer` method, four hand-written DTO classes, 19 characterization tests |
| Refactor 1: extract methods | [`02f0be4`](https://github.com/javahandson-08/java-codebase/commit/02f0be4c5d2af319bf35300ce50971aab433ed44) | `registerCustomer` split into named private steps. 1 file changed |
| Refactor 2: DTOs to records | [`9db34a8`](https://github.com/javahandson-08/java-codebase/commit/9db34a82f680ad02247d4b676640d366b72cb155) | 2 of 4 DTOs converted to records; 2 deliberately left alone. 4 files changed |

- [SESSION.md](SESSION.md): the exact prompts, what Claude Code reported, what I checked, and the numbers (turns, time, cost).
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

To replay the session yourself, check out the first commit and give Claude Code the prompts from [SESSION.md](SESSION.md):

```bash
git checkout dd5f002 -- claude-code-java-refactoring
cd claude-code-java-refactoring
claude
```

Results will differ a little from run to run; the tests are what tell you whether a refactor is safe.
