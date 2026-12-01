package com.javahandson.harness;

import java.util.List;

public class Demo {

    public static void main(String[] args) {
        AgentHarness harness = new AgentHarness(
                new FakeModel(),
                List.of(new PayoutStatusTool()),
                5);   // step budget

        String answer = harness.run("Why is my payout PO-1042 delayed?");
        System.out.println(answer);
    }
}
