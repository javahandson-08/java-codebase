package com.javahandson.harness.springai;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

class SpringAiToolLoopTest {

    private final ScriptedChatModel model = new ScriptedChatModel();
    private final AuditService audit = new AuditService();

    private String ask(ChatClient chatClient, String customerId) {
        return chatClient.prompt()
                .user("Why is my payout PO-1042 delayed?")
                .tools(new PayoutTools(new PayoutService()))
                .toolContext(Map.of("customerId", customerId))
                .call()
                .content();
    }

    @Test
    void chatClientRunsTheToolLoopWithoutAnyExtraSetup() {
        // No advisor added: ChatClient registers ToolCallingAdvisor by itself
        String answer = ask(ChatClient.builder(model).build(), "C-7");

        assertEquals(2, model.received().size(), "model called, tool ran, model called again");
        assertTrue(answer.contains("ON_HOLD"), answer);
    }

    @Test
    void toolDefinitionsAreSentToTheModel() {
        ask(ChatClient.builder(model).build(), "C-7");

        var options = assertInstanceOf(ToolCallingChatOptions.class,
                model.received().get(0).getOptions());
        assertEquals("getPayoutStatus",
                options.getToolCallbacks().get(0).getToolDefinition().name());
    }

    @Test
    void toolContextNeverAppearsInTheMessagesSentToTheModel() {
        ask(ChatClient.builder(model).build(), "C-7");

        model.received().forEach(prompt ->
                assertFalse(ScriptedChatModel.allText(prompt).contains("C-7"),
                        "customerId leaked into the conversation"));
    }

    @Test
    void ownershipCheckInCodeStopsAnotherCustomer() {
        // C-9 does not own PO-1042. The tool throws, and by default Spring AI
        // sends the error back to the model as the tool result.
        String answer = ask(ChatClient.builder(model).build(), "C-9");

        assertTrue(answer.contains("No payout PO-1042 for this customer"), answer);
        assertFalse(answer.contains("ON_HOLD"), answer);
    }

    @Test
    void auditingAdvisorRecordsEachToolCallIntent() {
        ChatClient chatClient = ChatClient.builder(model)
                .defaultAdvisors(new AuditingToolCallingAdvisor(audit))
                .build();

        String answer = ask(chatClient, "C-7");

        assertTrue(answer.contains("ON_HOLD"), answer);
        assertEquals(1, audit.intents().size());
        assertEquals("getPayoutStatus", audit.intents().get(0).toolName());
        assertEquals("{\"payoutId\":\"PO-1042\"}", audit.intents().get(0).arguments());
        assertEquals(2, model.received().size(), "custom advisor replaces the default loop, no double run");
    }
}
