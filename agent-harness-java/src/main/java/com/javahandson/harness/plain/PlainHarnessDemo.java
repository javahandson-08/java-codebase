package com.javahandson.harness.plain;

import java.util.List;
import java.util.Map;

public class PlainHarnessDemo {

    public static void main(String[] args) {
        // A fake model so we can test the harness without any API key
        Model fakeModel = context -> {
            boolean hasResult = context.stream().anyMatch(c -> c.startsWith("RESULT"));
            if (!hasResult) {
                return new ToolCall("getPayoutStatus", Map.of("payoutId", "PO-1042"));
            }
            return new FinalAnswer("Your payout PO-1042 is on hold. "
                    + "The bank wants to verify the beneficiary name.");
        };

        AgentHarness harness = new AgentHarness(
                fakeModel,
                List.of(new PayoutStatusTool()),
                5,                  // step budget
                call -> false);     // no write action without a human

        System.out.println(harness.run("Why is my payout PO-1042 delayed?"));
    }
}
