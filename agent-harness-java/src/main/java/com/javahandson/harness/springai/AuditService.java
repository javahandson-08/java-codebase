package com.javahandson.harness.springai;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/** Keeps every tool call the model asked for. A real one would write to a database or log. */
public class AuditService {

    public record ToolIntent(String toolName, String arguments) {}

    private final List<ToolIntent> intents = new CopyOnWriteArrayList<>();

    public void recordIntent(String toolName, String arguments) {
        intents.add(new ToolIntent(toolName, arguments));
        System.out.printf("audit: model asked for %s %s%n", toolName, arguments);
    }

    public List<ToolIntent> intents() {
        return List.copyOf(intents);
    }
}
