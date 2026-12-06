package com.javahandson.orchestration;

import java.util.Map;

import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Component;

/**
 * Read-only HR tools the workers can call. The data is in memory so the demo
 * runs anywhere. In a real system these methods would call your HR service.
 * None of them changes anything: approving or rejecting leave is not a worker's job.
 */
@Component
public class HrTools {

    record LeaveRequest(String id, String employeeId, String employeeName,
                        String from, String to, int days, String status) {}

    private final Map<String, LeaveRequest> leaveRequests = Map.of(
            "L-1042", new LeaveRequest("L-1042", "E-101", "Asha Rao",
                    "2026-12-21", "2026-12-31", 9, "PENDING_APPROVAL"));

    private final Map<String, Integer> leaveBalance = Map.of("E-101", 6);

    private final Map<String, String> approvals = Map.of(
            "L-1042", "Waiting for manager Ravi Kumar since 2026-12-01. Ravi is on leave until 2026-12-08.");

    @Tool(description = "Get a leave request and the employee's remaining leave balance in days")
    public String leaveRecord(String leaveRequestId) {
        LeaveRequest request = leaveRequests.get(leaveRequestId);
        if (request == null) {
            return "No leave request found with id " + leaveRequestId;
        }
        return "%s for %s (%s): %d days from %s to %s, status %s, leave balance %d days"
                .formatted(request.id(), request.employeeName(), request.employeeId(),
                        request.days(), request.from(), request.to(), request.status(),
                        leaveBalance.getOrDefault(request.employeeId(), 0));
    }

    @Tool(description = "Read the company leave policy")
    public String leavePolicy() {
        return """
                1. Leave longer than 5 days needs manager approval.
                2. If the manager is away, HR can approve after 5 working days.
                3. Days beyond the leave balance are unpaid and need HR approval.
                """;
    }

    @Tool(description = "Get the approval history of a leave request")
    public String approvalLog(String leaveRequestId) {
        return approvals.getOrDefault(leaveRequestId, "No approval history for " + leaveRequestId);
    }
}
