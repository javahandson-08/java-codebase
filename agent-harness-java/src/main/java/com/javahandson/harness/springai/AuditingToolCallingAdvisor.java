package com.javahandson.harness.springai;

import org.springframework.ai.chat.client.ChatClientResponse;
import org.springframework.ai.chat.client.advisor.ToolCallingAdvisor;
import org.springframework.ai.chat.client.advisor.api.CallAdvisorChain;
import org.springframework.ai.model.tool.ToolCallingManager;

/**
 * The same tool calling loop as Spring AI's ToolCallingAdvisor, plus an audit
 * record of every tool call the model asks for.
 */
public class AuditingToolCallingAdvisor extends ToolCallingAdvisor {

    private final AuditService audit;

    public AuditingToolCallingAdvisor(AuditService audit) {
        super(ToolCallingManager.builder().build(),
                DEFAULT_TOOL_EXECUTION_ELIGIBILITY_CHECKER,
                DEFAULT_ORDER,
                true);
        this.audit = audit;
    }

    @Override
    protected ChatClientResponse doAfterCall(
            ChatClientResponse response, CallAdvisorChain chain) {
        var toolCalls = response.chatResponse().getResult().getOutput().getToolCalls();
        for (var call : toolCalls) {
            audit.recordIntent(call.name(), call.arguments());
        }
        return response;
    }
}
