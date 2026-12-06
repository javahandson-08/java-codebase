package com.javahandson.agentic;

import java.util.Map;

import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;

/**
 * Runs the fixed sequence and the supervisor once.
 * Uses OpenAI when OPENAI_API_KEY is set, otherwise the fake model.
 */
public class AgenticDemo {

    public static void main(String[] args) {
        String apiKey = System.getenv("OPENAI_API_KEY");
        ChatModel chatModel = apiKey == null || apiKey.isBlank()
                ? new FakeChatModel()
                : OpenAiChatModel.builder().apiKey(apiKey).modelName("gpt-4o-mini").build();
        System.out.println("Model: " + chatModel.getClass().getSimpleName());

        LeaveAgents agents = new LeaveAgents(chatModel);

        System.out.println("\n=== 6.2 Fixed sequence ===");
        UntypedAgent leavePipeline = agents.sequence();
        String reply = (String) leavePipeline.invoke(Map.of("leaveRequestId", "L-1042"));
        System.out.println(reply);

        System.out.println("\n=== 6.3 Supervisor ===");
        SupervisorAgent supervisor = agents.supervisor(chatModel);
        String answer = supervisor.invoke("Why is leave request L-1042 still pending?");
        System.out.println(answer);
    }
}
