package com.javahandson.harness.plain;

// What the model can send back to the harness
sealed interface ModelReply permits FinalAnswer, ToolCall {}
