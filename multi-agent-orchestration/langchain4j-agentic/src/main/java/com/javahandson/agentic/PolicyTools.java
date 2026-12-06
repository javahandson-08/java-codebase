package com.javahandson.agentic;

import dev.langchain4j.agent.tool.Tool;

/** Read-only policy tool for the policy agent. */
public class PolicyTools {

    @Tool("Read the company leave policy")
    public String leavePolicy() {
        return "Leave longer than 5 days needs manager approval. "
                + "If the manager is away, HR can approve after 5 working days. "
                + "Days beyond the leave balance are unpaid and need HR approval.";
    }
}
