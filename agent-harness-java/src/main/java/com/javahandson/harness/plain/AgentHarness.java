package com.javahandson.harness.plain;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

final class AgentHarness {
    private static final int MAX_RESULT_CHARS = 500;

    private final Model model;
    private final Map<String, Tool> tools = new HashMap<>();
    private final int maxSteps;
    private final Predicate<ToolCall> approval;

    AgentHarness(Model model, List<Tool> toolList, int maxSteps,
                 Predicate<ToolCall> approval) {
        this.model = model;
        this.maxSteps = maxSteps;
        this.approval = approval;
        toolList.forEach(t -> tools.put(t.name(), t));
    }

    String run(String goal) {
        List<String> context = new ArrayList<>();
        context.add("GOAL: " + goal);

        for (int step = 1; step <= maxSteps; step++) {
            ModelReply reply = model.next(List.copyOf(context));

            switch (reply) {
                case FinalAnswer answer -> {
                    log(step, "final answer");
                    return answer.text();
                }
                case ToolCall call -> context.add(execute(call, step));
            }
        }
        return "I could not finish within " + maxSteps + " steps.";
    }

    private String execute(ToolCall call, int step) {
        Tool tool = tools.get(call.toolName());
        if (tool == null) {
            return "ERROR: no tool named " + call.toolName();
        }
        if (!tool.readOnly() && !approval.test(call)) {
            log(step, "blocked " + tool.name());
            return "BLOCKED: " + tool.name() + " needs human approval";
        }
        try {
            String result = tool.run(call.args());
            log(step, "ran " + tool.name());
            return "RESULT from " + tool.name() + ": " + shorten(result);
        } catch (RuntimeException e) {
            log(step, "failed " + tool.name());
            return "ERROR from " + tool.name() + ": " + e.getMessage();
        }
    }

    private String shorten(String text) {
        return text.length() <= MAX_RESULT_CHARS
                ? text
                : text.substring(0, MAX_RESULT_CHARS) + " ...[truncated]";
    }

    private void log(int step, String event) {
        System.out.printf("step=%d event=%s%n", step, event);
    }
}
