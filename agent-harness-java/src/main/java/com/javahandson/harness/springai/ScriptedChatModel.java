package com.javahandson.harness.springai;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.Message;
import org.springframework.ai.chat.messages.ToolResponseMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.ChatOptions;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;

/**
 * A fake ChatModel that plays the model's part in the tool calling loop, so the
 * demo and tests run without an API key:
 * <ul>
 *   <li>first call: asks for getPayoutStatus(PO-1042)</li>
 *   <li>once a tool result is in the conversation: answers using that result</li>
 * </ul>
 * Every prompt it receives is kept, so tests can check what the model was sent.
 */
public class ScriptedChatModel implements ChatModel {

    private final List<Prompt> received = new CopyOnWriteArrayList<>();

    @Override
    public ChatResponse call(Prompt prompt) {
        received.add(prompt);

        ToolResponseMessage toolResult = prompt.getInstructions().stream()
                .filter(ToolResponseMessage.class::isInstance)
                .map(ToolResponseMessage.class::cast)
                .reduce((first, second) -> second)
                .orElse(null);

        AssistantMessage reply;
        if (toolResult == null) {
            var call = new AssistantMessage.ToolCall("call-1", "function",
                    "getPayoutStatus", "{\"payoutId\":\"PO-1042\"}");
            reply = AssistantMessage.builder().content("").toolCalls(List.of(call)).build();
        } else {
            String data = toolResult.getResponses().get(0).responseData();
            reply = AssistantMessage.builder()
                    .content("Your payout PO-1042 is on hold. Tool result: " + data)
                    .build();
        }
        return new ChatResponse(List.of(new Generation(reply)));
    }

    /**
     * Real providers (OpenAI, Anthropic, Ollama...) return options that implement
     * ToolCallingChatOptions. Without that, ChatClient has nowhere to put the tool
     * definitions and the tool calling loop never starts.
     */
    @Override
    public ChatOptions getOptions() {
        return ToolCallingChatOptions.builder().build();
    }

    public List<Prompt> received() {
        return List.copyOf(received);
    }

    /** Every piece of text in a prompt, including tool results. */
    public static String allText(Prompt prompt) {
        StringBuilder sb = new StringBuilder();
        for (Message m : prompt.getInstructions()) {
            sb.append(m.getText()).append('\n');
            if (m instanceof ToolResponseMessage t) {
                t.getResponses().forEach(r -> sb.append(r.responseData()).append('\n'));
            }
        }
        return sb.toString();
    }
}
