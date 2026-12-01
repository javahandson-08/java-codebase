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

## What is where

### Plain Java harness

| File | Harness part |
|---|---|
| `ModelReply`, `FinalAnswer`, `ToolCall` | What the model can send back. A sealed interface, so the `switch` in the loop must handle both cases |
| `Model`, `Tool` | The contracts. The model is just one dependency of the harness |
| `AgentHarness` | The loop (`maxSteps` is the step budget), the tool registry, the approval guardrail, `try`/`catch` that turns failures into messages, `shorten()` to protect the context window, and `log()` as a basic trace |
| `PayoutStatusTool`, `PlainHarnessDemo` | A read-only tool and a fake model that calls it once, then answers |

`AgentHarnessTest` checks each of those parts: final answer, step budget, unknown tool, blocked write tool, approved write tool, tool failure and truncation.

### Spring AI harness

| File | What it shows |
|---|---|
| `PayoutTools` | A `@Tool` method that reads `customerId` from `ToolContext` |
| `PayoutService` | The ownership check, done in plain Java code instead of a prompt |
| `AuditingToolCallingAdvisor` | Extends `ToolCallingAdvisor` and overrides `doAfterCall` to record each tool call intent |
| `ScriptedChatModel` | A fake `ChatModel`: it asks for `getPayoutStatus` first, then answers with the tool result |
| `SpringAiHarnessDemo` | `chatClient.prompt().tools(...).toolContext(...).call()` end to end |

`SpringAiToolLoopTest` checks that:

- `ChatClient` runs the tool loop with no extra setup (it registers `ToolCallingAdvisor` itself)
- the tool definition is sent to the model
- the `ToolContext` value never appears in the messages sent to the model
- another customer is refused by the code check, and by default the error goes back to the model as the tool result
- the auditing advisor records exactly one intent and replaces the default loop instead of running it twice

## Using a real model

Swap `ScriptedChatModel` for your provider's `ChatModel`. In a Spring Boot 4 app, add a starter such as `spring-ai-starter-model-openai`, set the API key, and inject the auto-configured `ChatClient.Builder`. The tools, `ToolContext` and the advisor stay the same.

One thing a fake model taught us: `ChatClient` attaches tools only when the model's `getOptions()` returns `ToolCallingChatOptions`. Real providers already do this. A hand-written fake model has to do it too, or the loop never starts.

Note that `ToolCallingAdvisor` has no iteration cap in its builder options, so add your own protection against runaway loops in production.

## Versions

Java 21, Spring AI 2.1.0 (`spring-ai-client-chat` only, no Spring Boot), JUnit 5.14.
