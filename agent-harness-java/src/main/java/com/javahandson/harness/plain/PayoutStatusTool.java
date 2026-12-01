package com.javahandson.harness.plain;

import java.util.Map;

class PayoutStatusTool implements Tool {
    public String name() { return "getPayoutStatus"; }
    public boolean readOnly() { return true; }
    public String run(Map<String, String> args) {
        String id = args.get("payoutId");
        return id + " is ON_HOLD: bank asked for beneficiary name check";
    }
}
