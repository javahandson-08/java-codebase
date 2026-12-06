package com.javahandson.agentic;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface LeaveLookupAgent {

    @UserMessage("""
            Find the current status of leave request {{leaveRequestId}} using the tools.
            Return the status, the employee's leave balance and who has to approve it.
            """)
    @Agent(name = "leaveLookupAgent",
           description = "Looks up the live status and approval history of a leave request",
           outputKey = "leaveStatus")
    String lookup(@V("leaveRequestId") String leaveRequestId);
}
