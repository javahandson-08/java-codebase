package com.javahandson.agentic;

import dev.langchain4j.agentic.AgenticServices;
import dev.langchain4j.agentic.UntypedAgent;
import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.agentic.supervisor.SupervisorResponseStrategy;
import dev.langchain4j.model.chat.ChatModel;

/** Builds the three agents and wires them as a fixed sequence or under a supervisor. */
public class LeaveAgents {

    static final int MAX_AGENT_INVOCATIONS = 6;

    private final LeaveLookupAgent leaveLookupAgent;
    private final LeavePolicyAgent leavePolicyAgent;
    private final ReplyWriterAgent replyWriterAgent;

    public LeaveAgents(ChatModel chatModel) {
        leaveLookupAgent = AgenticServices
                .agentBuilder(LeaveLookupAgent.class)
                .chatModel(chatModel)
                .tools(new LeaveTools())
                .build();

        leavePolicyAgent = AgenticServices
                .agentBuilder(LeavePolicyAgent.class)
                .chatModel(chatModel)
                .tools(new PolicyTools())
                .build();

        replyWriterAgent = AgenticServices
                .agentBuilder(ReplyWriterAgent.class)
                .chatModel(chatModel)
                .build();
    }

    /** Section 6.2: your code fixes the order. */
    public UntypedAgent sequence() {
        return AgenticServices
                .sequenceBuilder()
                .subAgents(leaveLookupAgent, leavePolicyAgent, replyWriterAgent)
                .outputKey("reply")
                .build();
    }

    /** Section 6.3: a planner model picks the next agent at runtime. */
    public SupervisorAgent supervisor(ChatModel plannerModel) {
        return AgenticServices
                .supervisorBuilder()
                .chatModel(plannerModel)
                .subAgents(leaveLookupAgent, leavePolicyAgent, replyWriterAgent)
                .responseStrategy(SupervisorResponseStrategy.SUMMARY)
                .maxAgentsInvocations(MAX_AGENT_INVOCATIONS)
                .build();
    }
}
