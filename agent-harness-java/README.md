# Agent harness in Java

Runnable code for the article [Agent Harness in Agentic AI: What It Is and How to Build One in Java](https://javahandson.com/agent-harness).

An agent harness is everything around the model: the loop, the tools, guardrails, error handling and traces. The model only suggests the next step. The harness decides what actually runs. This project shows that in two ways:

1. **A tiny harness in plain Java 21** (`com.javahandson.harness.plain`). It is the exact code from the article: a loop with a step budget, a tool registry, an approval check for write tools, error-to-message handling, output truncation and a basic trace.
2. **The same payout lookup in Spring AI 2.x** (`com.javahandson.harness.springai`). Here `ChatClient` and `ToolCallingAdvisor` run the loop for you, `ToolContext` carries the customer ID, and a custom advisor audits every tool call.

Neither part needs an API key. Both use a fake model, so you can study the harness logic without paying for tokens.

## Run it

Needs JDK 21+ and Maven.

```bash
mvn test
```

Expected: `Tests run: 12, Failures: 0`.

Run the two demos:

```bash
mvn -q exec:java -Dexec.mainClass=com.javahandson.harness.plain.PlainHarnessDemo
mvn -q exec:java -Dexec.mainClass=com.javahandson.harness.springai.SpringAiHarnessDemo
```

Plain Java output:

```
step=1 event=ran getPayoutStatus
step=2 event=final answer
Your payout PO-1042 is on hold. The bank wants to verify the beneficiary name.
```

Spring AI output:

```
audit: model asked for getPayoutStatus {"payoutId":"PO-1042"}
Your payout PO-1042 is on hold. Tool result: {"payoutId":"PO-1042","status":"ON_HOLD","reason":"bank asked for beneficiary name check"}
```

## What the tests check

### The idea in one minute

An AI agent has two pieces:

- **The model** only *suggests* the next step, for example "call getPayoutStatus with PO-1042" or "here is my final answer".
- **The harness** is your Java code. It *decides* what actually happens: it runs the tool, blocks dangerous actions, handles errors and stops the loop when it runs too long.

The tests prove the harness makes the right decision, whatever the model suggests.

### Why a fake model?

A real model costs money, needs an API key and gives slightly different answers every time, which makes tests flaky. The fake model is a few lines of Java that always reply the same way. We are not testing how smart the model is. We are testing the code around it.

### The story both demos act out

A customer asks: *"Why is my payout PO-1042 delayed?"*

1. The harness sends the question to the model.
2. The model replies: "call `getPayoutStatus` for PO-1042".
3. The harness runs that tool, which returns `ON_HOLD: bank asked for beneficiary name check`.
4. The harness gives the result back to the model.
5. The model replies with a final answer, and the loop ends.

That is what the demo output shows: `step=1 event=ran getPayoutStatus` (the harness ran the tool), then `step=2 event=final answer` (the model answered and the loop ended).

### Plain Java harness: `AgentHarnessTest` (7 tests)

Each test plays one situation and checks what the harness does:

| Test | Situation | What the harness must do |
|---|---|---|
| Final answer | The model calls the tool, then answers | Return the model's answer |
| Step budget | The model keeps calling tools and never finishes | Stop after 3 steps with "I could not finish within 3 steps." instead of looping forever |
| Unknown tool | The model asks for `deleteEverything`, which does not exist | Tell the model "no tool named deleteEverything" instead of crashing |
| Blocked write | The model wants to run `issueRefund` without approval | Block it with "needs human approval" |
| Approved write | The same refund, but a human approved it | Let the tool run |
| Tool failure | The tool throws "bank API timed out" | Send the error back to the model so it can try another way |
| Truncation | The tool returns 10,000 characters | Cut it to 500 characters so the context window does not fill up |

Each row is one harness part from the article: the loop and its step budget, the tool registry, guardrails, error handling and context management.

### Spring AI harness: `SpringAiToolLoopTest` (5 tests)

In a real Spring project you do not write the loop yourself. These tests check that Spring AI does those jobs the way the article says:

| Test | What it checks |
|---|---|
| Loop runs by itself | You only call `chatClient...call()`. Spring AI runs the tool and calls the model again on its own (the model is called 2 times) |
| Tool is described to the model | Spring AI tells the model that a tool called `getPayoutStatus` exists |
| Customer ID stays private | `customerId = C-7` goes in through `ToolContext`. The test checks that "C-7" never appears in anything sent to the model, so the model can neither see it nor fake it |
| Another customer is refused | Customer C-9 asks about C-7's payout. The Java code (not the prompt) refuses, and the model only receives the error |
| Audit log | The custom advisor records "the model asked for getPayoutStatus(PO-1042)", and the loop still runs only once |

### Break it on purpose

The best way to see the harness at work is to break it and re-run `mvn test`:

- Remove the `!approval.test(call)` check in `AgentHarness`. `writeToolIsBlockedWithoutApproval` fails.
- Delete the `shorten(...)` call. `largeToolOutputIsTruncatedBeforeItReachesTheContext` fails.
- In `PlainHarnessDemo`, change the step budget `5` to `1` and run the demo. The agent gives up before it can answer.

## What is where

### Plain Java harness

| File | Harness part |
|---|---|
| `ModelReply`, `FinalAnswer`, `ToolCall` | What the model can send back. A sealed interface, so the `switch` in the loop must handle both cases |
| `Model`, `Tool` | The contracts. The model is just one dependency of the harness |
| `AgentHarness` | The loop (`maxSteps` is the step budget), the tool registry, the approval guardrail, `try`/`catch` that turns failures into messages, `shorten()` to protect the context window, and `log()` as a basic trace |
| `PayoutStatusTool`, `PlainHarnessDemo` | A read-only tool and a fake model that calls it once, then answers |
| `AgentHarnessTest` | The 7 plain Java tests described in [What the tests check](#what-the-tests-check) |

### Spring AI harness

| File | What it shows |
|---|---|
| `PayoutTools` | A `@Tool` method that reads `customerId` from `ToolContext` |
| `PayoutService` | The ownership check, done in plain Java code instead of a prompt |
| `AuditingToolCallingAdvisor` | Extends `ToolCallingAdvisor` and overrides `doAfterCall` to record each tool call intent |
| `ScriptedChatModel` | A fake `ChatModel`: it asks for `getPayoutStatus` first, then answers with the tool result |
| `SpringAiHarnessDemo` | `chatClient.prompt().tools(...).toolContext(...).call()` end to end |
| `SpringAiToolLoopTest` | The 5 Spring AI tests described in [What the tests check](#what-the-tests-check) |

## Using a real model

Swap `ScriptedChatModel` for your provider's `ChatModel`. In a Spring Boot 4 app, add a starter such as `spring-ai-starter-model-openai`, set the API key, and inject the auto-configured `ChatClient.Builder`. The tools, `ToolContext` and the advisor stay the same.

One thing a fake model taught us: `ChatClient` attaches tools only when the model's `getOptions()` returns `ToolCallingChatOptions`. Real providers already do this. A hand-written fake model has to do it too, or the loop never starts.

Note that `ToolCallingAdvisor` has no iteration cap in its builder options, so add your own protection against runaway loops in production.

## Versions

Java 21, Spring AI 2.1.0 (`spring-ai-client-chat` only, no Spring Boot), JUnit 5.14.
