package com.javahandson.agentic;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class ToolsTest {

    private final LeaveTools leaveTools = new LeaveTools();

    @Test
    void leaveRecordShowsStatusAndBalance() {
        assertThat(leaveTools.leaveRecord("L-1042"))
                .isEqualTo("L-1042 for Asha Rao (E-101): 9 days from 2026-12-21 to 2026-12-31, "
                        + "status PENDING_APPROVAL, leave balance 6 days");
    }

    @Test
    void unknownLeaveRequestSaysSoInsteadOfGuessing() {
        assertThat(leaveTools.leaveRecord("L-9999")).isEqualTo("No leave request found with id L-9999");
        assertThat(leaveTools.approvalLog("L-9999")).isEqualTo("No approval history for L-9999");
    }

    @Test
    void policyNeedsManagerApprovalForLongLeave() {
        assertThat(new PolicyTools().leavePolicy()).startsWith("Leave longer than 5 days needs manager approval.");
    }
}
