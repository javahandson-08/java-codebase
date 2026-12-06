package com.javahandson.agentic;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.Test;

import dev.langchain4j.agentic.supervisor.SupervisorAgent;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.response.ChatResponse;

class LeaveAgentsTest {

    private final FakeChatModel model = new FakeChatModel();
    private final LeaveAgents agents = new LeaveAgents(model);

    @Test
    void sequenceRunsLookupThenPolicyThenWriter() {
        String reply = (String) agents.sequence().invoke(Map.of("leaveRequestId", "L-1042"));

        assertThat(reply)
                .startsWith("Hi, your leave request is still waiting for approval.")
                .contains("PENDING_APPROVAL", "leave balance 6 days")  // from the leaveRecord tool
                .contains("Ravi Kumar")                                 // from the approvalLog tool
                .contains("needs manager approval");                    // from the policy agent
    }

    @Test
    void sequenceSaysSoWhenTheLeaveRequestDoesNotExist() {
        String reply = (String) agents.sequence().invoke(Map.of("leaveRequestId", "L-9999"));

        assertThat(reply).contains("No leave request found with id L-9999");
    }

    @Test
    void supervisorPicksAgentsAtRuntimeAndFinishesWithDone() {
        CountingModel planner = new CountingModel(model);
        SupervisorAgent supervisor = agents.supervisor(planner);

        String answer = supervisor.invoke("Why is leave request L-1042 still pending?");

        assertThat(answer)
                .startsWith("Recap: looked up the leave request, checked the policy and wrote a reply.")
                .contains("PENDING_APPROVAL", "Ravi Kumar", "needs manager approval");
        // lookup, policy, writer, then "done"
        assertThat(planner.calls.get()).isEqualTo(4);
    }

    @Test
    void supervisorStopsAtMaxAgentInvocationsWhenThePlannerNeverSaysDone() {
        ChatModel loopingPlanner = new ChatModel() {
            @Override
            public ChatResponse doChat(ChatRequest request) {
                return ChatResponse.builder()
                        .aiMessage(AiMessage.from(
                                "{\"agentName\": \"leaveLookupAgent\", \"arguments\": {\"leaveRequestId\": \"L-1042\"}}"))
                        .build();
            }
        };
        CountingModel planner = new CountingModel(loopingPlanner);

        String answer = agents.supervisor(planner).invoke("Why is leave request L-1042 still pending?");

        assertThat(planner.calls.get()).isEqualTo(LeaveAgents.MAX_AGENT_INVOCATIONS);
        assertThat(answer).contains("PENDING_APPROVAL"); // the last thing the lookup agent said
    }

    /** Wraps a model and counts how many times it is called. */
    private static class CountingModel implements ChatModel {

        final AtomicInteger calls = new AtomicInteger();
        private final ChatModel delegate;

        CountingModel(ChatModel delegate) {
            this.delegate = delegate;
        }

        @Override
        public ChatResponse doChat(ChatRequest request) {
            calls.incrementAndGet();
            return delegate.doChat(request);
        }
    }
}
