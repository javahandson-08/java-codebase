# Agent harness in Java

A tiny agent harness in plain Java, for the article [Agent Harness in Agentic AI: What It Is and How to Build One in Java](https://javahandson.com/agent-harness).

No frameworks, no API key. Just a few small classes and four easy tests.

## The idea in one minute

An AI agent has two pieces:

- **The model** only *suggests* the next step, for example "call getPayoutStatus for PO-1042" or "here is my final answer".
- **The harness** is your Java code. It *decides* what actually happens: it runs the tool, blocks dangerous actions, handles errors and stops the loop when it runs too long.

This project is that harness, in about 100 lines.

## Run it

You need JDK 21+ and Maven.

```bash
git clone https://github.com/javahandson-08/java-codebase.git
cd java-codebase/agent-harness-java
mvn -q compile exec:java
```

Output:

```
step 1: RESULT from getPayoutStatus: PO-1042 is ON_HOLD: bank asked for beneficiary name check
step 2: model gave the final answer
Your payout PO-1042 is on hold. The bank wants to verify the beneficiary name.
```

What happened:

1. The harness sent the question to the model.
2. The model asked for the `getPayoutStatus` tool.
3. The harness ran the tool and added the result to the conversation (step 1).
4. The model saw the result and gave a final answer, so the loop ended (step 2).

## The files

| File | What it is |
|---|---|
| `ModelReply.java` | What the model sends back: either "run this tool" or "here is my final answer" |
| `Model.java` | The model interface. A real one would call OpenAI, Anthropic or a local LLM |
| `Tool.java` | The tool interface. `isReadOnly()` says whether the tool only reads data or changes something |
| `AgentHarness.java` | **The harness.** The loop with a step budget, the tool map, the read-only guardrail, error handling and output trimming |
| `PayoutStatusTool.java` | A read-only tool that looks up a payout |
| `FakeModel.java` | A fake model. It asks for the tool first, then answers once it sees the result |
| `Demo.java` | Puts everything together and runs one question |

Start with `AgentHarness.java`. The `run` method is the agent loop.

## Why a fake model?

A real model costs money, needs an API key and gives slightly different answers every time. Here we are not testing how smart the model is. We are testing the code around it, so a fake model that always replies the same way is exactly what we need.

## The tests

```bash
mvn test
```

Expected: `Tests run: 4, Failures: 0`.

Each test plays one situation and checks what the harness does:

| Test | Situation | What the harness must do |
|---|---|---|
| `answersAfterUsingTheTool` | The model calls the tool, then answers | Return the model's answer |
| `blocksAToolThatChangesData` | The model wants to run `issueRefund` | Block it with "needs human approval", and never run the refund |
| `stopsWhenTheStepBudgetRunsOut` | The model keeps calling tools and never finishes | Stop after 3 steps with "Sorry, I could not finish within 3 steps." |
| `turnsAToolErrorIntoAMessage` | The tool throws "bank API timed out" | Not crash. Pass the error back to the model so it can try another way |

## Break it on purpose

The best way to see the harness at work is to break it and run `mvn test` again:

- In `AgentHarness`, delete the `if (!tool.isReadOnly())` check. `blocksAToolThatChangesData` fails, because the refund now runs without a human.
- Delete the `try`/`catch` around `tool.run(...)`. `turnsAToolErrorIntoAMessage` fails, because one broken tool now crashes the whole agent.
- In `Demo`, change the step budget from `5` to `1`. The agent gives up before it can answer.

## Next step

In a real Spring Boot project you would not write this loop yourself. Spring AI's `ChatClient` and `ToolCallingAdvisor` do it for you. The article's Spring AI section shows how.
