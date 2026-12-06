package com.javahandson.agentic;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import dev.langchain4j.agent.tool.ToolExecutionRequest;
import dev.langchain4j.agent.tool.ToolSpecification;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.data.message.SystemMessage;
import dev.langchain4j.data.message.ToolExecutionResultMessage;
import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;

/**
 * A pretend LLM so the demo and the tests run without an API key.
 *
 * It behaves like a real model in the ways that matter for orchestration:
 * agents with tools get a real tool call back (LangChain4j runs the tool),
 * and the supervisor's planner gets an agent invocation as JSON, step by step,
 * until it says "done". The text it writes is simple, because the point here
 * is the wiring between agents, not how clever the model is.
 */
public class FakeChatModel implements ChatModel {

    private static final Pattern LEAVE_ID = Pattern.compile("L-\\d+");

    @Override
    public ChatResponse doChat(ChatRequest request) {
        List<ChatMessage> messages = request.messages();
        String system = textOf(messages, SystemMessage.class);
        String user = textOf(messages, UserMessage.class);

        AiMessage reply;
        if (system.contains("planner expert")) {
            reply = AiMessage.from(plan(user));
        } else if (!toolResults(messages).isEmpty()) {
            reply = AiMessage.from(String.join(" ", toolResults(messages)));
        } else if (request.toolSpecifications() != null && !request.toolSpecifications().isEmpty()) {
            reply = AiMessage.from(callEveryTool(request.toolSpecifications(), user));
        } else if (user.contains("Write a short, polite reply")) {
            reply = AiMessage.from(writeReply(user));
        } else {
            reply = AiMessage.from("Data missing: I do not know how to answer this.");
        }
        return ChatResponse.builder().aiMessage(reply).build();
    }

    /** The supervisor's planner: picks the next agent from what the last agent returned. */
    private static String plan(String user) {
        String lastResponse = between(user, "The last received response is: '", "'.");
        if (lastResponse.isBlank()) {
            return invocation("leaveLookupAgent", "leaveRequestId", find(LEAVE_ID, user));
        }
        if (lastResponse.startsWith("Hi,")) {
            // The reply writer has answered, so the job is finished
            return invocation("done", "response", "Recap: looked up the leave request, checked the policy "
                    + "and wrote a reply. Final reply: " + lastResponse);
        }
        if (lastResponse.contains("needs manager approval")) {
            return invocation("replyWriterAgent", "policyNotes", lastResponse);
        }
        if (lastResponse.contains("PENDING_APPROVAL")) {
            return invocation("leavePolicyAgent", "leaveStatus", lastResponse);
        }
        return invocation("done", "response", "Could not find the leave request: " + lastResponse);
    }

    /** Asks for every tool the agent has, all in one go, like a model calling tools in parallel. */
    private static List<ToolExecutionRequest> callEveryTool(List<ToolSpecification> tools, String user) {
        List<ToolExecutionRequest> calls = new ArrayList<>();
        for (ToolSpecification tool : tools) {
            StringBuilder arguments = new StringBuilder("{");
            if (tool.parameters() != null) {
                tool.parameters().properties().keySet().forEach(name ->
                        arguments.append(arguments.length() > 1 ? ", " : "")
                                .append(json(name)).append(": ").append(json(find(LEAVE_ID, user))));
            }
            arguments.append("}");
            calls.add(ToolExecutionRequest.builder()
                    .id("call-" + (calls.size() + 1))
                    .name(tool.name())
                    .arguments(arguments.toString())
                    .build());
        }
        return calls;
    }

    private static String writeReply(String user) {
        return "Hi, your leave request is still waiting for approval. "
                + "Details: " + between(user, "Leave status: ", "\n").strip() + " "
                + "Policy: " + between(user, "Policy notes: ", "\n").strip();
    }

    private static String invocation(String agentName, String argument, String value) {
        return "{\"agentName\": " + json(agentName) + ", \"arguments\": {" + json(argument) + ": " + json(value) + "}}";
    }

    private static List<String> toolResults(List<ChatMessage> messages) {
        return messages.stream()
                .filter(ToolExecutionResultMessage.class::isInstance)
                .map(m -> ((ToolExecutionResultMessage) m).text())
                .toList();
    }

    /** Text of the last message of the given type, or "" if there is none. */
    private static String textOf(List<ChatMessage> messages, Class<? extends ChatMessage> type) {
        String text = "";
        for (ChatMessage message : messages) {
            if (message instanceof SystemMessage s && type == SystemMessage.class) {
                text = s.text();
            } else if (message instanceof UserMessage u && type == UserMessage.class) {
                text = u.singleText();
            }
        }
        return text;
    }

    private static String between(String text, String start, String end) {
        int from = text.indexOf(start);
        if (from < 0) {
            return "";
        }
        from += start.length();
        int to = text.indexOf(end, from);
        return to < 0 ? text.substring(from) : text.substring(from, to);
    }

    private static String find(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group() : "unknown";
    }

    private static String json(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\"";
    }
}
