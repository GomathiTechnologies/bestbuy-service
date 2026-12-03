package com.example.bestbuyservice.agent;

import java.util.Map;

public record AgentDecision(Action action, String summary, String toolName,
                            Map<String, Object> arguments, String answer) {
    public enum Action { EXECUTE_TOOL, COMPLETE, CLARIFY, FAILED }
}
