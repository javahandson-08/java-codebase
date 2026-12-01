package com.javahandson.harness.plain;

import java.util.Map;

record ToolCall(String toolName, Map<String, String> args) implements ModelReply {}
