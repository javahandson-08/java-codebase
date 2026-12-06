# Multi-Agent Orchestration in Java

Runnable code for the article [Multi-Agent Orchestration in Agentic AI: Patterns, Java Code and Real Trade-offs](https://javahandson.com/multi-agent-orchestration/) on javahandson.com.

![Orchestrator-workers flow for a pending leave request](docs/multi-agent-orchestration-orchestrator-workers.jpg)

The article explains the patterns. This repo lets you run them. Both projects answer one simple HR question:

> "Why is leave request L-1042 still pending?"

To answer it, three things have to be looked up: the leave record (status and balance), the leave policy, and the approval history. Those three lookups are the worker agents.

You do **not** need an API key. Every project has a fake model so the demo and the tests run offline. If you set `OPENAI_API_KEY`, the same code talks to a real model.

## Two projects

| Folder | Article section | What it shows |
|---|---|---|
| [`spring-ai-orchestrator`](spring-ai-orchestrator/) | 5. Orchestrator-Workers with Spring AI | An LLM plans the subtasks, workers run in parallel on virtual threads with a timeout each, a synthesizer merges the findings. Exposed as `POST /api/hr/ask` |
| [`langchain4j-agentic`](langchain4j-agentic/) | 6. The Same Idea with LangChain4j Agentic | Three agents (leave lookup, policy, reply writer) run as a fixed sequence, then under a supervisor that picks the next agent at runtime |

Needs JDK 21+ and Maven. Tested on JDK 25 and Maven 3.9.

```bash
git clone https://github.com/javahandson-08/java-codebase.git
cd java-codebase/multi-agent-orchestration
```

## 1. Spring AI orchestrator

Spring Boot 4.1.3, Spring AI 2.0.3.

```bash
cd spring-ai-orchestrator
mvn test                       # 8 tests, no API key needed
```

Run the app with the fake model:

```bash
mvn spring-boot:run -Dspring-boot.run.profiles=fake
```

Run it with a real OpenAI model instead:

```bash
export OPENAI_API_KEY=sk-...   # PowerShell: $env:OPENAI_API_KEY="sk-..."
mvn spring-boot:run
```

Then ask a question:

```bash
curl -X POST localhost:8080/api/hr/ask -H "Content-Type: text/plain" \
     -d "Why is leave request L-1042 still pending?"
```

With a real model (gpt-4o-mini) the answer looked like this:

```
The leave request L-1042 by Asha Rao is still pending because it is awaiting approval from
manager Ravi Kumar, who is currently on leave until December 8, 2026. Additionally, Asha has
requested 9 days of leave, which exceeds her remaining balance of 6 days, necessitating further
approval from HR for the unpaid days. ...
```

Every fact in that answer came from a tool call. The model did not invent any of it.

### The files

| File | What it is |
|---|---|
| [`SubTask`, `Plan`, `WorkerResult`](spring-ai-orchestrator/src/main/java/com/javahandson/orchestration/) | The records from section 5.2. Spring AI maps the planner's JSON straight into `Plan` |
| [`LeaveOrchestrator.java`](spring-ai-orchestrator/src/main/java/com/javahandson/orchestration/LeaveOrchestrator.java) | **The orchestrator** from section 5.3: `createPlan`, `handle` (caps the plan at 5 workers), `runWorkers`, `runWorker`, `synthesize` |
| [`HrTools.java`](spring-ai-orchestrator/src/main/java/com/javahandson/orchestration/HrTools.java) | Read-only `@Tool` methods the workers can call: `leaveRecord`, `leavePolicy`, `approvalLog` |
| [`SupportController.java`](spring-ai-orchestrator/src/main/java/com/javahandson/orchestration/SupportController.java) | The endpoint from section 5.5 |
| [`FakeChatModel.java`](spring-ai-orchestrator/src/main/java/com/javahandson/orchestration/FakeChatModel.java) | A pretend LLM, active with the `fake` profile. It replies as planner, worker or synthesizer |

### The tests

| Test | What it checks |
|---|---|
| `plannerReplyIsMappedIntoATypedPlan` | The planner's JSON becomes a `Plan` with three subtasks |
| `answersWithFindingsFromAllThreeWorkers` | The final answer has findings from the leave record, policy and approval workers |
| `codeCapsWorkersAtFiveEvenIfTheModelPlansMore` | The model plans 8 subtasks, but only 5 workers run. *The prompt suggests limits, the code enforces them* |
| `failedWorkerIsReportedInsteadOfCrashingTheRequest` | One worker throws. The request still answers, and the synthesizer sees `FAILED: approval service is down` |
| `slowWorkerTimesOutAndDoesNotHoldTheRequest` | One worker hangs for 10 s with a 300 ms timeout. The request returns in under 3 s with `FAILED: timed out after 300 ms` |
| `leaveRecordShowsStatusAndBalance`, `unknownLeaveRequestSaysSoInsteadOfGuessing` | The tools return facts, or say clearly that data is missing |
| `askEndpointRunsTheWholeOrchestration` | Starts the full Spring Boot app with the fake model and calls `POST /api/hr/ask` |

### One change from the article code: `shutdownNow()` instead of `try (executor)`

The article puts the executor in a try-with-resources block. That has a hidden problem. `orTimeout()` stops *waiting* for a slow worker, but `executor.close()` then waits for every task to finish. So a stuck model call still holds the request, timeout or not.

The test `slowWorkerTimesOutAndDoesNotHoldTheRequest` proves it. With `try (executor)` it fails: the request took **10.7 seconds** even though the timeout was 300 ms. With `executor.shutdownNow()` in a `finally` block, the stuck worker is interrupted and the request returns at once. You still want a read timeout on the HTTP client, as the article says, but this stops one slow worker from blocking the whole answer.

## 2. LangChain4j agentic

LangChain4j 1.24.1 with `langchain4j-agentic` 1.24.1-beta34. The agentic module is still **experimental**, so its API may change between releases.

```bash
cd langchain4j-agentic
mvn test                       # 7 tests, no API key needed
mvn -q compile exec:java       # uses OpenAI if OPENAI_API_KEY is set, otherwise the fake model
```

Output with the fake model:

```
=== 6.2 Fixed sequence ===
Hi, your leave request is still waiting for approval. Details: L-1042 for Asha Rao (E-101): 9 days
from 2026-12-21 to 2026-12-31, status PENDING_APPROVAL, leave balance 6 days Waiting for manager
Ravi Kumar since 2026-12-01. ... Policy: Leave longer than 5 days needs manager approval. ...

=== 6.3 Supervisor ===
Recap: looked up the leave request, checked the policy and wrote a reply. Final reply: Hi, ...
```

### The files

| File | What it is |
|---|---|
| [`LeaveLookupAgent.java`](langchain4j-agentic/src/main/java/com/javahandson/agentic/LeaveLookupAgent.java) | Section 6.1: an `@Agent` with `outputKey = "leaveStatus"` and the `LeaveTools` |
| [`LeavePolicyAgent.java`](langchain4j-agentic/src/main/java/com/javahandson/agentic/LeavePolicyAgent.java), [`ReplyWriterAgent.java`](langchain4j-agentic/src/main/java/com/javahandson/agentic/ReplyWriterAgent.java) | The other two agents. They read `leaveStatus` and `policyNotes` from the shared `AgenticScope` |
| [`LeaveAgents.java`](langchain4j-agentic/src/main/java/com/javahandson/agentic/LeaveAgents.java) | Builds the agents, then `sequence()` (section 6.2) and `supervisor()` (section 6.3, `SUMMARY` strategy, `maxAgentsInvocations(6)`) |
| [`LeaveTools.java`](langchain4j-agentic/src/main/java/com/javahandson/agentic/LeaveTools.java), [`PolicyTools.java`](langchain4j-agentic/src/main/java/com/javahandson/agentic/PolicyTools.java) | Read-only tools |
| [`FakeChatModel.java`](langchain4j-agentic/src/main/java/com/javahandson/agentic/FakeChatModel.java) | A pretend LLM. It sends back real tool calls (LangChain4j runs the tools) and plays the supervisor's planner step by step |
| [`AgenticDemo.java`](langchain4j-agentic/src/main/java/com/javahandson/agentic/AgenticDemo.java) | Runs the sequence and the supervisor once |

### The tests

| Test | What it checks |
|---|---|
| `sequenceRunsLookupThenPolicyThenWriter` | The reply has facts from both lookup tools and from the policy agent, so all three agents ran in order |
| `sequenceSaysSoWhenTheLeaveRequestDoesNotExist` | For `L-9999` the reply says the request was not found instead of guessing |
| `supervisorPicksAgentsAtRuntimeAndFinishesWithDone` | The planner picks lookup, policy, writer, then `done`: 4 planner calls |
| `supervisorStopsAtMaxAgentInvocationsWhenThePlannerNeverSaysDone` | A planner that never says `done` is stopped after exactly 6 calls by `maxAgentsInvocations(6)` |
| `ToolsTest` (3 tests) | The tools return facts or say that data is missing |

## Payout example vs leave example

The article uses a payout question ("Why is payout P-1042 delayed?"). This repo uses an employee leave request, because everyone knows how leave approval works. The structure is the same. Only the names change:

| Article (payout) | Repo (leave) |
|---|---|
| `PayoutOrchestrator` | `LeaveOrchestrator` |
| Payout status worker, Tool: Payout API | Leave record worker, Tool: Leave records |
| Policy worker, Tool: Policy documents | Policy worker, Tool: Leave policy |
| Bank reference worker, Tool: Bank logs | Approval worker, Tool: Approval logs |
| `PayoutLookupAgent`, `payoutId`, `payoutStatus` | `LeaveLookupAgent`, `leaveRequestId`, `leaveStatus` |
| `/api/support/ask` | `/api/hr/ask` |

## Break it on purpose

- In `LeaveOrchestrator.runWorkers`, replace `executor.shutdownNow()` with `executor.close()`. `slowWorkerTimesOutAndDoesNotHoldTheRequest` fails after about 10 seconds.
- Remove `.limit(MAX_WORKERS)` in `handle()`. `codeCapsWorkersAtFiveEvenIfTheModelPlansMore` fails, because all 8 planned workers run.
- Remove `.exceptionally(...)`. `failedWorkerIsReportedInsteadOfCrashingTheRequest` fails, because one broken worker now crashes the whole request.
- In `LeaveAgents.supervisor()`, remove `.maxAgentsInvocations(...)`. The looping-planner test fails with 10 planner calls instead of 6, because LangChain4j falls back to its default limit of 10.
