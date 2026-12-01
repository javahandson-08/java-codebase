package com.javahandson.harness;

/**
 * What the model sends back to the harness.
 * Either "please run this tool" or "here is my final answer".
 */
public class ModelReply {

    private final String toolName;     // set when the model wants a tool
    private final String toolInput;
    private final String finalAnswer;  // set when the model is done

    private ModelReply(String toolName, String toolInput, String finalAnswer) {
        this.toolName = toolName;
        this.toolInput = toolInput;
        this.finalAnswer = finalAnswer;
    }

    public static ModelReply callTool(String toolName, String toolInput) {
        return new ModelReply(toolName, toolInput, null);
    }

    public static ModelReply answer(String text) {
        return new ModelReply(null, null, text);
    }

    public boolean isFinalAnswer() {
        return finalAnswer != null;
    }

    public String getToolName() {
        return toolName;
    }

    public String getToolInput() {
        return toolInput;
    }

    public String getFinalAnswer() {
        return finalAnswer;
    }
}
