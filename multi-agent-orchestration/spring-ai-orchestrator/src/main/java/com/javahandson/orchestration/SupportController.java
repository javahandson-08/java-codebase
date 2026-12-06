package com.javahandson.orchestration;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/hr")
public class SupportController {

    private final LeaveOrchestrator orchestrator;

    public SupportController(LeaveOrchestrator orchestrator) {
        this.orchestrator = orchestrator;
    }

    @PostMapping("/ask")
    public String ask(@RequestBody String question) {
        return orchestrator.handle(question);
    }
}
