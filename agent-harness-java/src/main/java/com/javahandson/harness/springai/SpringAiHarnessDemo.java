package com.javahandson.harness.springai;

import java.util.Map;

import org.springframework.ai.chat.client.ChatClient;

/**
 * Runs the Spring AI tool calling loop end to end with the scripted model.
 * To use a real model, build the ChatClient from your provider's ChatModel
 * (for example the one Spring Boot auto-configures) instead of ScriptedChatModel.
 */
public class SpringAiHarnessDemo {

    public static void main(String[] args) {
        PayoutService payoutService = new PayoutService();
        AuditService audit = new AuditService();

        ChatClient chatClient = ChatClient.builder(new ScriptedChatModel())
                .defaultAdvisors(new AuditingToolCallingAdvisor(audit))
                .build();

        String answer = chatClient.prompt()
                .user("Why is my payout PO-1042 delayed?")
                .tools(new PayoutTools(payoutService))
                .toolContext(Map.of("customerId", "C-7"))
                .call()
                .content();

        System.out.println(answer);
    }
}
