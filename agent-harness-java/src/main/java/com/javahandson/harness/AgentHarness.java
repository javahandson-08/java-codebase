package com.javahandson.harness;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AgentHarness {

    private static final int MAX_RESULT_LENGTH = 200;

    private final Model model;
    private final Map<String, Tool> tools = new HashMap<>();
    private final int maxSteps;

    public AgentHarness(Model model, List<Tool> toolList, int maxSteps) {
        this.model = model;
        this.maxSteps = maxSteps;
        for (Tool tool : toolList) {
            tools.put(tool.getName(), tool);
        }
    }

    public String run(String question) {
        List<String> conversation = new ArrayList<>();
        conversation.add("QUESTION: " + question);

        for (int step = 1; step <= maxSteps; step++) {
            ModelReply reply = model.next(conversation);

            if (reply.isFinalAnswer()) {
                System.out.println("step " + step + ": model gave the final answer");
                return reply.getFinalAnswer();
            }

            String result = runTool(reply);
            System.out.println("step " + step + ": " + result);
            conversation.add(result);
        }
        return "Sorry, I could not finish within " + maxSteps + " steps.";
    }

    private String runTool(ModelReply reply) {
        Tool tool = tools.get(reply.getToolName());
        if (tool == null) {
            return "ERROR: no tool named " + reply.getToolName();
        }
        if (!tool.isReadOnly()) {
            return "BLOCKED: " + tool.getName() + " needs human approval";
        }
        try {
            String output = tool.run(reply.getToolInput());
            return "RESULT from " + tool.getName() + ": " + shorten(output);
        } catch (RuntimeException e) {
            return "ERROR from " + tool.getName() + ": " + e.getMessage();
        }
    }

    private String shorten(String text) {
        if (text.length() <= MAX_RESULT_LENGTH) {
            return text;
        }
        return text.substring(0, MAX_RESULT_LENGTH) + " ...[cut]";
    }
}
