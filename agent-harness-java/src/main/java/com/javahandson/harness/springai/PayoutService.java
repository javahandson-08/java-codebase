package com.javahandson.harness.springai;

import java.util.Map;

/**
 * In-memory stand-in for a real payout service. The ownership check lives here,
 * in plain Java, so the model can never read another customer's payout.
 */
public class PayoutService {

    private record Payout(String customerId, PayoutStatus status) {}

    private final Map<String, Payout> payouts = Map.of(
            "PO-1042", new Payout("C-7", new PayoutStatus("PO-1042", "ON_HOLD",
                    "bank asked for beneficiary name check")),
            "PO-2001", new Payout("C-9", new PayoutStatus("PO-2001", "PAID", "settled")));

    public PayoutStatus findStatus(String payoutId, String customerId) {
        Payout payout = payouts.get(payoutId);
        if (payout == null || !payout.customerId().equals(customerId)) {
            throw new IllegalArgumentException("No payout " + payoutId + " for this customer");
        }
        return payout.status();
    }
}
