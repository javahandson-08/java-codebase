package com.javahandson.orchestration;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * A pretend LLM so you can run the demo without an API key
 * ({@code --spring.profiles.active=fake}).
 *
 * It looks at the system prompt to see who is calling (planner, worker or
 * synthesizer) and replies the way a real model would. The worker replies read
 * the same in-memory HR data the real tools use. It is not smart, and it does
 * not need to be: the point of the demo is the orchestration code around it.
 */
@Component
@Profile("fake")
public class FakeChatModel implements ChatModel {

    private static final Pattern LEAVE_ID = Pattern.compile("L-\\d+");

    private final HrTools hrTools;

    public FakeChatModel(HrTools hrTools) {
        this.hrTools = hrTools;
    }

    @Override
    public ChatResponse call(Prompt prompt) {
        String system = prompt.getSystemMessage().getText();
        String user = prompt.getUserMessage().getText();
        return reply(answer(system, user));
    }

    private String answer(String system, String user) {
        if (system.contains("lead investigator")) {
            return """
                    {
                      "analysis": "Need the leave record, the policy rules and the approval history.",
                      "tasks": [
                        {"type": "leave-record", "description": "Find the leave request and the employee's leave balance"},
                        {"type": "leave-policy", "description": "Find the policy rules that apply to this request"},
                        {"type": "approval-log", "description": "Find who has to approve the request and why it is waiting"}
                      ]
                    }
                    """;
        }
        if (system.contains("focused worker")) {
            String leaveId = find(LEAVE_ID, user);
            if (user.contains("Your task type: leave-record")) {
                return hrTools.leaveRecord(leaveId);
            }
            if (user.contains("Your task type: leave-policy")) {
                return hrTools.leavePolicy();
            }
            if (user.contains("Your task type: approval-log")) {
                return hrTools.approvalLog(leaveId);
            }
            return "Data missing: I have no tool for this task.";
        }
        // Synthesizer: a real model would write prose. We just echo the findings.
        return "Answer based on the worker findings:\n" + user.substring(user.indexOf("Findings:"));
    }

    private static String find(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group() : "unknown";
    }

    private static ChatResponse reply(String text) {
        return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
    }
}
