package com.javahandson.harness;

/** Something the agent can use, like "look up a payout" or "issue a refund". */
public interface Tool {
    String getName();
    boolean isReadOnly();   // true = only reads data, false = changes something
    String run(String input);
}
