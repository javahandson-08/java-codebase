package com.javahandson.harness;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;

import org.junit.jupiter.api.Test;

class AgentHarnessTest {

    /**
     * A test model: it asks for the given tool once, then gives back
     * whatever the harness told it as its "final answer". That lets each
     * test see exactly what the harness did with the tool call.
     */
    private Model callToolOnceThenRepeat(String toolName) {
        return conversation -> {
            String lastMessage = conversation.get(conversation.size() - 1);
            if (lastMessage.startsWith("QUESTION")) {
                return ModelReply.callTool(toolName, "PO-1042");
            }
            return ModelReply.answer(lastMessage);
        };
    }

    @Test
    void answersAfterUsingTheTool() {
        AgentHarness harness = new AgentHarness(
                new FakeModel(), List.of(new PayoutStatusTool()), 5);

        String answer = harness.run("Why is my payout PO-1042 delayed?");

        assertEquals("Your payout PO-1042 is on hold. "
                + "The bank wants to verify the beneficiary name.", answer);
    }

    @Test
    void blocksAToolThatChangesData() {
        boolean[] refundRan = {false};
        Tool refundTool = new Tool() {
            public String getName() { return "issueRefund"; }
            public boolean isReadOnly() { return false; }
            public String run(String input) {
                refundRan[0] = true;
                return "refunded";
            }
        };
        AgentHarness harness = new AgentHarness(
                callToolOnceThenRepeat("issueRefund"), List.of(refundTool), 5);

        String answer = harness.run("Refund my payout");

        assertEquals("BLOCKED: issueRefund needs human approval", answer);
        assertFalse(refundRan[0], "the refund must never run without a human");
    }

    @Test
    void stopsWhenTheStepBudgetRunsOut() {
        // This model never gives a final answer
        Model neverStops = conversation -> ModelReply.callTool("getPayoutStatus", "PO-1042");
        AgentHarness harness = new AgentHarness(
                neverStops, List.of(new PayoutStatusTool()), 3);

        String answer = harness.run("Why is my payout PO-1042 delayed?");

        assertEquals("Sorry, I could not finish within 3 steps.", answer);
    }

    @Test
    void turnsAToolErrorIntoAMessage() {
        Tool brokenTool = new Tool() {
            public String getName() { return "getPayoutStatus"; }
            public boolean isReadOnly() { return true; }
            public String run(String input) {
                throw new IllegalStateException("bank API timed out");
            }
        };
        AgentHarness harness = new AgentHarness(
                callToolOnceThenRepeat("getPayoutStatus"), List.of(brokenTool), 5);

        String answer = harness.run("Why is my payout PO-1042 delayed?");

        assertEquals("ERROR from getPayoutStatus: bank API timed out", answer);
    }
}
