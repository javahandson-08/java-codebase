package com.javahandson.agentic;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface LeavePolicyAgent {

    @UserMessage("""
            Check the leave policy for this leave request using the tools.
            Leave request: {{leaveStatus}}
            Return only the policy rules that apply to it.
            """)
    @Agent(name = "leavePolicyAgent",
           description = "Finds the leave policy rules that apply to a leave request",
           outputKey = "policyNotes")
    String check(@V("leaveStatus") String leaveStatus);
}
