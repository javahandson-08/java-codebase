package com.javahandson.harness;

import java.util.List;

/**
 * The model is just one part the harness talks to.
 * A real one would call an LLM API such as OpenAI or Anthropic.
 */
public interface Model {
    ModelReply next(List<String> conversation);
}
