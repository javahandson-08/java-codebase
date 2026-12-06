package com.javahandson.agentic;

import java.util.Map;

import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;

/** Read-only HR tools for the lookup agent. The data is in memory so the demo runs anywhere. */
public class LeaveTools {

    private final Map<String, String> leaveRecords = Map.of(
            "L-1042", "L-1042 for Asha Rao (E-101): 9 days from 2026-12-21 to 2026-12-31, "
                    + "status PENDING_APPROVAL, leave balance 6 days");

    private final Map<String, String> approvals = Map.of(
            "L-1042", "Waiting for manager Ravi Kumar since 2026-12-01. Ravi is on leave until 2026-12-08.");

    @Tool("Get a leave request and the employee's remaining leave balance in days")
    public String leaveRecord(@P("leave request id, for example L-1042") String leaveRequestId) {
        return leaveRecords.getOrDefault(leaveRequestId, "No leave request found with id " + leaveRequestId);
    }

    @Tool("Get the approval history of a leave request")
    public String approvalLog(@P("leave request id, for example L-1042") String leaveRequestId) {
        return approvals.getOrDefault(leaveRequestId, "No approval history for " + leaveRequestId);
    }
}
