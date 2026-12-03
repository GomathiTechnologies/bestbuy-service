package com.example.bestbuyservice.agent;

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class AgentService {
    private static final Logger log = LoggerFactory.getLogger(AgentService.class);
    private final AgentDecisionService decisions;
    private final AgentToolExecutor tools;
    private final int maxIterations;

    public AgentService(AgentDecisionService decisions, AgentToolExecutor tools,
                        @Value("${agent.max-iterations:10}") int maxIterations) {
        if (maxIterations < 1) throw new IllegalArgumentException("agent.max-iterations must be positive");
        this.decisions = decisions;
        this.tools = tools;
        this.maxIterations = maxIterations;
    }

    public AgentResponse run(String goal) {
        AgentState state = new AgentState(goal);
        while (state.getIterationCount() < maxIterations) {
            state.nextIteration();
            long start = System.nanoTime();
            log.info("Agent iteration {} started", state.getIterationCount());
            AgentDecision decision = null;
            String toolResult = null;
            try {
                var available = tools.listTools();
                decision = decisions.decide(state, available);
                if (decision == null || decision.action() == null) throw new IllegalStateException("Invalid decision");
                state.addDecision(decision);
                log.info("Agent iteration {} decision {}: {}", state.getIterationCount(), decision.action(), decision.summary());
                if (decision.action() == AgentDecision.Action.EXECUTE_TOOL) {
                    log.info("Agent iteration {} invoking tool {}", state.getIterationCount(), decision.toolName());
                    try {
                        toolResult = tools.execute(decision.toolName(), decision.arguments(), available);
                        state.addToolResult(new AgentState.ToolResult(decision.toolName(), true, toolResult));
                    } catch (IllegalArgumentException e) {
                        toolResult = e.getMessage();
                        state.addToolResult(new AgentState.ToolResult(decision.toolName(), false, toolResult));
                        addTrace(state, decision, toolResult, start);
                        return response(state, "FAILED", "The agent selected an invalid or unavailable tool or arguments.");
                    } catch (RuntimeException e) {
                        log.warn("Agent tool failed ({})", e.getClass().getSimpleName());
                        toolResult = "Tool execution failed";
                        state.addToolResult(new AgentState.ToolResult(decision.toolName(), false, toolResult));
                        addTrace(state, decision, toolResult, start);
                        return response(state, "FAILED", "The catalog tool could not be executed.");
                    }
                    addTrace(state, decision, toolResult, start);
                    continue;
                }
                if (decision.answer() == null || decision.answer().isBlank()) throw new IllegalStateException("Decision has no answer");
                addTrace(state, decision, null, start);
                return response(state, decision.action().name(), decision.answer());
            } catch (RuntimeException e) {
                log.warn("Agent iteration {} failed ({})", state.getIterationCount(), e.getClass().getSimpleName());
                addTrace(state, decision, "Agent decision or tool discovery failed", start);
                return response(state, "FAILED", "The agent could not complete the request.");
            }
        }
        return response(state, "ITERATION_LIMIT", "The agent reached its iteration limit before completing the request.");
    }

    private void addTrace(AgentState state, AgentDecision decision, String result, long start) {
        long duration = (System.nanoTime() - start) / 1_000_000;
        state.addTrace(new AgentState.TraceEntry(state.getIterationCount(), decision == null || decision.action() == null ? "FAILED" : decision.action().name(),
                decision == null ? "Decision or discovery failed" : decision.summary(), decision == null ? null : decision.toolName(), result, duration));
        log.info("Agent iteration {} completed in {} ms", state.getIterationCount(), duration);
    }

    private AgentResponse response(AgentState state, String status, String answer) {
        return new AgentResponse(answer, status, state.getIterationCount(), state.getTrace());
    }

    public record AgentResponse(String answer, String status, int iterationCount, List<AgentState.TraceEntry> trace) {}
}
