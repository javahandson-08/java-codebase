package com.javahandson.harness.plain;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

class AgentHarnessTest {

    /** Records every context the harness hands to the model. */
    static final class RecordingModel implements Model {
        final List<List<String>> seen = new ArrayList<>();
        private final Model script;

        RecordingModel(Model script) {
            this.script = script;
        }

        @Override
        public ModelReply next(List<String> context) {
            seen.add(context);
            return script.next(context);
        }

        String lastLine() {
            List<String> last = seen.get(seen.size() - 1);
            return last.get(last.size() - 1);
        }
    }

    /** Calls the given tool once, then answers with whatever the harness fed back. */
    static Model callOnceThenAnswer(String toolName) {
        return context -> context.size() == 1
                ? new ToolCall(toolName, Map.of("payoutId", "PO-1042"))
                : new FinalAnswer("done");
    }

    static Tool tool(String name, boolean readOnly, String result) {
        return new Tool() {
            public String name() { return name; }
            public boolean readOnly() { return readOnly; }
            public String run(Map<String, String> args) { return result; }
        };
    }

    @Test
    void returnsTheModelsFinalAnswerAfterRunningTheTool() {
        Model model = context -> context.stream().anyMatch(c -> c.startsWith("RESULT"))
                ? new FinalAnswer("on hold")
                : new ToolCall("getPayoutStatus", Map.of("payoutId", "PO-1042"));

        var harness = new AgentHarness(model, List.of(new PayoutStatusTool()), 5, call -> false);

        assertEquals("on hold", harness.run("Why is my payout delayed?"));
    }

    @Test
    void stopsAtTheStepBudgetWhenTheModelNeverFinishes() {
        RecordingModel model = new RecordingModel(
                context -> new ToolCall("getPayoutStatus", Map.of("payoutId", "PO-1042")));

        var harness = new AgentHarness(model, List.of(new PayoutStatusTool()), 3, call -> false);

        assertEquals("I could not finish within 3 steps.", harness.run("loop forever"));
        assertEquals(3, model.seen.size());
    }

    @Test
    void unknownToolBecomesAnErrorMessageForTheModel() {
        RecordingModel model = new RecordingModel(callOnceThenAnswer("deleteEverything"));

        new AgentHarness(model, List.of(new PayoutStatusTool()), 5, call -> false).run("goal");

        assertEquals("ERROR: no tool named deleteEverything", model.lastLine());
    }

    @Test
    void writeToolIsBlockedWithoutApproval() {
        RecordingModel model = new RecordingModel(callOnceThenAnswer("issueRefund"));
        Tool refund = tool("issueRefund", false, "refunded");

        new AgentHarness(model, List.of(refund), 5, call -> false).run("refund me");

        assertEquals("BLOCKED: issueRefund needs human approval", model.lastLine());
    }

    @Test
    void writeToolRunsWhenApproved() {
        RecordingModel model = new RecordingModel(callOnceThenAnswer("issueRefund"));
        Tool refund = tool("issueRefund", false, "refunded");

        new AgentHarness(model, List.of(refund), 5, call -> true).run("refund me");

        assertEquals("RESULT from issueRefund: refunded", model.lastLine());
    }

    @Test
    void toolFailureIsFedBackInsteadOfCrashingTheRun() {
        RecordingModel model = new RecordingModel(callOnceThenAnswer("flaky"));
        Tool flaky = new Tool() {
            public String name() { return "flaky"; }
            public boolean readOnly() { return true; }
            public String run(Map<String, String> args) {
                throw new IllegalStateException("bank API timed out");
            }
        };

        String answer = new AgentHarness(model, List.of(flaky), 5, call -> false).run("goal");

        assertEquals("done", answer);
        assertEquals("ERROR from flaky: bank API timed out", model.lastLine());
    }

    @Test
    void largeToolOutputIsTruncatedBeforeItReachesTheContext() {
        RecordingModel model = new RecordingModel(callOnceThenAnswer("bigLog"));
        Tool bigLog = tool("bigLog", true, "x".repeat(10_000));

        new AgentHarness(model, List.of(bigLog), 5, call -> false).run("goal");

        String fed = model.lastLine();
        assertTrue(fed.endsWith(" ...[truncated]"));
        assertEquals("RESULT from bigLog: ".length() + 500 + " ...[truncated]".length(), fed.length());
    }
}
