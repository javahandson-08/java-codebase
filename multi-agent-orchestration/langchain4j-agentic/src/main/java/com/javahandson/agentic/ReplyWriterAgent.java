package com.javahandson.agentic;

import dev.langchain4j.agentic.Agent;
import dev.langchain4j.service.UserMessage;
import dev.langchain4j.service.V;

public interface ReplyWriterAgent {

    @UserMessage("""
            Write a short, polite reply to the employee.
            Leave status: {{leaveStatus}}
            Policy notes: {{policyNotes}}
            Use only these facts. Do not invent anything.
            """)
    @Agent(name = "replyWriterAgent",
           description = "Writes the final reply to the employee from the leave status and policy notes",
           outputKey = "reply")
    String write(@V("leaveStatus") String leaveStatus, @V("policyNotes") String policyNotes);
}
