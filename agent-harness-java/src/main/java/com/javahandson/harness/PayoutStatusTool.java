package com.javahandson.harness;

/** A read-only tool. A real one would call the payout database or a bank API. */
public class PayoutStatusTool implements Tool {

    public String getName() {
        return "getPayoutStatus";
    }

    public boolean isReadOnly() {
        return true;
    }

    public String run(String payoutId) {
        return payoutId + " is ON_HOLD: bank asked for beneficiary name check";
    }
}
