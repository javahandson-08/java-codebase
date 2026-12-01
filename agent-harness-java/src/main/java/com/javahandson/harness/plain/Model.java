package com.javahandson.harness.plain;

import java.util.List;

// The model is just one dependency of the harness
interface Model {
    ModelReply next(List<String> context);
}
