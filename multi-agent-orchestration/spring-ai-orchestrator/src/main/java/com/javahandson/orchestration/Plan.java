package com.javahandson.orchestration;

import java.util.List;

public record Plan(String analysis, List<SubTask> tasks) {}
