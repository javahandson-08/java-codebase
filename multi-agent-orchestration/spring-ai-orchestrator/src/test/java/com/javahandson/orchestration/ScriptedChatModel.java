package com.javahandson.orchestration;

import java.util.List;
import java.util.function.BiFunction;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;

/** A test model: you pass a function (system prompt, user prompt) -> reply. */
class ScriptedChatModel implements ChatModel {

    private final BiFunction<String, String, String> script;

    ScriptedChatModel(BiFunction<String, String, String> script) {
        this.script = script;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        String reply = script.apply(prompt.getSystemMessage().getText(), prompt.getUserMessage().getText());
        return new ChatResponse(List.of(new Generation(new AssistantMessage(reply))));
    }
}
