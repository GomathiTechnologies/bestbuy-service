package com.example.bestbuyservice.agent;

import java.util.ArrayList;
import java.util.List;

public class AgentState {
    private final String goal;
    private int iterationCount;
    private final List<AgentDecision> decisions = new ArrayList<>();
    private final List<ToolResult> toolResults = new ArrayList<>();
    private final List<TraceEntry> trace = new ArrayList<>();

    public AgentState(String goal) { this.goal = goal; }
    public String getGoal() { return goal; }
    public int getIterationCount() { return iterationCount; }
    public List<AgentDecision> getDecisions() { return List.copyOf(decisions); }
    public List<ToolResult> getToolResults() { return List.copyOf(toolResults); }
    public List<TraceEntry> getTrace() { return List.copyOf(trace); }
    void nextIteration() { iterationCount++; }
    void addDecision(AgentDecision decision) { decisions.add(decision); }
    void addToolResult(ToolResult result) { toolResults.add(result); }
    void addTrace(TraceEntry entry) { trace.add(entry); }

    public record ToolResult(String toolName, boolean success, String result) {}
    public record TraceEntry(int iteration, String action, String summary, String toolName,
                             String toolResult, long durationMs) {}
}
