package com.javahandson.orchestration;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class HrToolsTest {

    private final HrTools tools = new HrTools();

    @Test
    void leaveRecordShowsStatusAndBalance() {
        assertThat(tools.leaveRecord("L-1042"))
                .isEqualTo("L-1042 for Asha Rao (E-101): 9 days from 2026-12-21 to 2026-12-31, "
                        + "status PENDING_APPROVAL, leave balance 6 days");
    }

    @Test
    void unknownLeaveRequestSaysSoInsteadOfGuessing() {
        assertThat(tools.leaveRecord("L-9999")).isEqualTo("No leave request found with id L-9999");
        assertThat(tools.approvalLog("L-9999")).isEqualTo("No approval history for L-9999");
    }
}
