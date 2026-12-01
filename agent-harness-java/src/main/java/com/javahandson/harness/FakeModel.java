package com.javahandson.harness;

import java.util.List;

/**
 * A fake model, so we can try the harness without any API key.
 * It asks for the payout tool first. Once it sees the tool result, it answers.
 */
public class FakeModel implements Model {

    public ModelReply next(List<String> conversation) {
        String lastMessage = conversation.get(conversation.size() - 1);

        if (lastMessage.startsWith("RESULT")) {
            return ModelReply.answer("Your payout PO-1042 is on hold. "
                    + "The bank wants to verify the beneficiary name.");
        }
        return ModelReply.callTool("getPayoutStatus", "PO-1042");
    }
}
