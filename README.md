# javahandson codebase

Runnable code that goes with articles on [javahandson.com](https://javahandson.com). Each folder is a self-contained project with its own README.

| Project | Article | What's inside |
|---|---|---|
| [java21-vs-java25-benchmarks](java21-vs-java25-benchmarks/) | [Java 21 vs Java 25](https://javahandson.com/java-25-vs-java-21-key-differences/) | Benchmarks of virtual thread pinning, compact object headers, Spring Boot startup with the AOT cache, and upgrade checks |
| [agent-harness-java](agent-harness-java/) | [Agent Harness in Agentic AI](https://javahandson.com/agent-harness) | A tiny agent harness in plain Java: the loop with a step budget, a tool map, a guardrail that blocks write tools, and error handling. A fake model and 4 easy tests, no API key needed |
| [multi-agent-orchestration](multi-agent-orchestration/) | [Multi-Agent Orchestration in Agentic AI](https://javahandson.com/multi-agent-orchestration/) | Orchestrator-workers for an employee leave question: Spring AI planner with parallel workers on virtual threads, timeouts and a worker cap, plus LangChain4j agentic sequence and supervisor. Fake model and 15 tests, no API key needed |
| [ai-coding-java-refactoring](ai-coding-java-refactoring/) | [Writing Java Code with Claude Code](https://javahandson.com/claude-writing-java-code/) | A recorded AI coding assistant refactoring session: legacy service, the exact prompts, one commit per step, and a vague-prompt comparison |
| [ai-coding-first-session](ai-coding-first-session/) | [Claude Code for Java Developers](https://javahandson.com/claude-code-for-java-developers-what-it-is-and-how-it-works/) | A first AI coding assistant session on a beginner-friendly students and employees project: it explores the code, finds the missing tests, writes 15 tests and runs Maven. Prompts, results and cost in SESSION.md |
| [saga-pattern-demo](saga-pattern-demo/) | Saga Pattern in Spring Boot (article coming soon) | Four Spring Boot 4 services (order, payment, inventory and an orchestrator), each with its own H2 database. Compensating transactions that run in reverse order, idempotent refunds, saga state saved after every step, and a Postman collection |
| [java8-stream-sorting](java8-stream-sorting/) | [Sorting Streams in Java 8](https://javahandson.com/sorting-streams-in-java-8/) | Every Java 8 stream sort on one Employee list: one field, reverse, multiple fields, nulls last, dates, top N, map by value. Four sorting mistakes that compile fine, 16 tests, compiles with `--release 8` |
