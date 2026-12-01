package com.javahandson.harness.springai;

import org.springframework.ai.chat.model.ToolContext;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.ai.tool.annotation.ToolParam;

class PayoutTools {

    private final PayoutService payoutService;

    PayoutTools(PayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @Tool(description = "Get the current status of a payout by its payout ID")
    PayoutStatus getPayoutStatus(
            @ToolParam(description = "Payout ID, for example PO-1042") String payoutId,
            ToolContext toolContext) {

        String customerId = (String) toolContext.getContext().get("customerId");
        // The service checks that this customer owns the payout
        return payoutService.findStatus(payoutId, customerId);
    }
}
