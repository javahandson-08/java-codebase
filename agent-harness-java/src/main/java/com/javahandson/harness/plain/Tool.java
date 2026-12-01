package com.javahandson.harness.plain;

import java.util.Map;

interface Tool {
    String name();
    boolean readOnly();
    String run(Map<String, String> args);
}
