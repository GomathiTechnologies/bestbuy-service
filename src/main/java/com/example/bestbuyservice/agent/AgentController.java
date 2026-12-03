package com.example.bestbuyservice.agent;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/agent")
public class AgentController {
    private final AgentService agent;
    public AgentController(AgentService agent) { this.agent = agent; }

    @PostMapping("/chat")
    public AgentService.AgentResponse chat(@RequestBody AgentRequest request) {
        if (request.goal() == null || request.goal().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "goal is required");
        }
        return agent.run(request.goal());
    }

    public record AgentRequest(String goal) {}
}
