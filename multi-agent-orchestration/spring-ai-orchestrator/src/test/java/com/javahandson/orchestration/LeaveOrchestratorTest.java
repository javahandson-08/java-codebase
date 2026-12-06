package com.javahandson.orchestration;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.model.ChatModel;

class LeaveOrchestratorTest {

    private static final String QUESTION = "Why is leave request L-1042 still pending?";

    private final HrTools hrTools = new HrTools();

    private LeaveOrchestrator orchestrator(ChatModel model, Duration timeout) {
        return new LeaveOrchestrator(ChatClient.builder(model), hrTools, timeout);
    }

    /** A plan with the given task types, in the JSON shape Spring AI maps into Plan. */
    private static String planJson(String... types) {
        String tasks = java.util.Arrays.stream(types)
                .map(t -> "{\"type\": \"" + t + "\", \"description\": \"check " + t + "\"}")
                .collect(Collectors.joining(", "));
        return "{\"analysis\": \"test plan\", \"tasks\": [" + tasks + "]}";
    }

    @Test
    void plannerReplyIsMappedIntoATypedPlan() {
        LeaveOrchestrator orchestrator = orchestrator(new FakeChatModel(hrTools), Duration.ofSeconds(5));

        Plan plan = orchestrator.createPlan(QUESTION);

        assertThat(plan.tasks()).extracting(SubTask::type)
                .containsExactly("leave-record", "leave-policy", "approval-log");
    }

    @Test
    void answersWithFindingsFromAllThreeWorkers() {
        LeaveOrchestrator orchestrator = orchestrator(new FakeChatModel(hrTools), Duration.ofSeconds(5));

        String answer = orchestrator.handle(QUESTION);

        assertThat(answer)
                .contains("[leave-record]", "PENDING_APPROVAL", "leave balance 6 days")
                .contains("[leave-policy]", "needs manager approval")
                .contains("[approval-log]", "Ravi Kumar");
    }

    @Test
    void codeCapsWorkersAtFiveEvenIfTheModelPlansMore() {
        AtomicInteger workerCalls = new AtomicInteger();
        ChatModel model = new ScriptedChatModel((system, user) -> {
            if (system.contains("lead investigator")) {
                return planJson(IntStream.rangeClosed(1, 8).mapToObj(i -> "task-" + i).toArray(String[]::new));
            }
            if (system.contains("focused worker")) {
                workerCalls.incrementAndGet();
                return "ok";
            }
            return "done";
        });

        orchestrator(model, Duration.ofSeconds(5)).handle(QUESTION);

        assertThat(workerCalls.get()).isEqualTo(LeaveOrchestrator.MAX_WORKERS);
    }

    @Test
    void failedWorkerIsReportedInsteadOfCrashingTheRequest() {
        AtomicReference<String> synthesizerInput = new AtomicReference<>();
        ChatModel model = new ScriptedChatModel((system, user) -> {
            if (system.contains("lead investigator")) {
                return planJson("leave-record", "approval-log");
            }
            if (system.contains("focused worker")) {
                if (user.contains("approval-log")) {
                    throw new IllegalStateException("approval service is down");
                }
                return "6 days left";
            }
            synthesizerInput.set(user);
            return "final answer";
        });

        String answer = orchestrator(model, Duration.ofSeconds(5)).handle(QUESTION);

        assertThat(answer).isEqualTo("final answer");
        assertThat(synthesizerInput.get())
                .contains("[leave-record]\n6 days left")
                .contains("[approval-log]\nFAILED: approval service is down");
    }

    @Test
    void slowWorkerTimesOutAndDoesNotHoldTheRequest() {
        AtomicReference<String> synthesizerInput = new AtomicReference<>();
        ChatModel model = new ScriptedChatModel((system, user) -> {
            if (system.contains("lead investigator")) {
                return planJson("leave-record", "leave-policy");
            }
            if (system.contains("focused worker")) {
                if (user.contains("leave-policy")) {
                    sleep(Duration.ofSeconds(10)); // a stuck model call
                }
                return "fast result";
            }
            synthesizerInput.set(user);
            return "final answer";
        });

        long start = System.nanoTime();
        orchestrator(model, Duration.ofMillis(300)).handle(QUESTION);
        Duration took = Duration.ofNanos(System.nanoTime() - start);

        assertThat(synthesizerInput.get())
                .contains("[leave-record]\nfast result")
                .contains("[leave-policy]\nFAILED: timed out after 300 ms");
        assertThat(took).isLessThan(Duration.ofSeconds(3));
    }

    private static void sleep(Duration duration) {
        try {
            Thread.sleep(duration);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("interrupted", e);
        }
    }
}
