package com.javahandson.orchestration;

import java.time.Duration;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.stream.Collectors;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class LeaveOrchestrator {

    static final int MAX_WORKERS = 5;

    private final ChatClient chatClient;
    private final HrTools hrTools;
    private final Duration workerTimeout;

    @Autowired
    public LeaveOrchestrator(ChatClient.Builder builder, HrTools hrTools) {
        this(builder, hrTools, Duration.ofSeconds(60));
    }

    // Tests use a short timeout so they do not wait 60 seconds
    LeaveOrchestrator(ChatClient.Builder builder, HrTools hrTools, Duration workerTimeout) {
        this.chatClient = builder.build();
        this.hrTools = hrTools;
        this.workerTimeout = workerTimeout;
    }

    public String handle(String question) {
        Plan plan = createPlan(question);

        // Never trust the model alone to respect a limit
        List<SubTask> tasks = plan.tasks().stream()
                .limit(MAX_WORKERS)
                .toList();

        List<WorkerResult> results = runWorkers(question, tasks);
        return synthesize(question, results);
    }

    Plan createPlan(String question) {
        return chatClient.prompt()
                .system("""
                        You are a lead investigator for employee leave questions.
                        Break the question into 1 to 5 independent subtasks.
                        Give each subtask a short type and a clear description.
                        Subtasks must not overlap.
                        """)
                .user(question)
                .call()
                .entity(Plan.class);
    }

    List<WorkerResult> runWorkers(String question, List<SubTask> tasks) {
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        try {
            List<CompletableFuture<WorkerResult>> futures = tasks.stream()
                    .map(task -> CompletableFuture
                            .supplyAsync(() -> runWorker(question, task), executor)
                            .orTimeout(workerTimeout.toMillis(), TimeUnit.MILLISECONDS)
                            .exceptionally(ex -> new WorkerResult(task,
                                    "FAILED: " + describe(ex))))
                    .toList();

            return futures.stream()
                    .map(CompletableFuture::join)
                    .toList();
        } finally {
            // close() would wait for a stuck worker; shutdownNow() interrupts it instead
            executor.shutdownNow();
        }
    }

    private WorkerResult runWorker(String question, SubTask task) {
        String prompt = """
                Original question: %s
                Your task type: %s
                Your task: %s
                """.formatted(question, task.type(), task.description());

        String output = chatClient.prompt()
                .system("""
                        You are a focused worker. Do only the task given to you.
                        Return short findings with facts. Say clearly if data is missing.
                        """)
                .user(prompt)
                .tools(hrTools) // read-only tools
                .call()
                .content();

        return new WorkerResult(task, output);
    }

    private String synthesize(String question, List<WorkerResult> results) {
        String findings = results.stream()
                .map(r -> "[" + r.task().type() + "]\n" + r.output())
                .collect(Collectors.joining("\n\n"));

        return chatClient.prompt()
                .system("""
                        Combine the worker findings into one clear answer.
                        If a worker failed, say what is missing.
                        Do not invent any facts.
                        """)
                .user("Question: " + question + "\n\nFindings:\n" + findings)
                .call()
                .content();
    }

    private String describe(Throwable ex) {
        Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
        return cause instanceof TimeoutException
                ? "timed out after " + workerTimeout.toMillis() + " ms"
                : cause.getMessage();
    }
}
