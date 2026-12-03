package com.example.bestbuyservice.agent;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class AgentServiceTest {
    private final AgentDecisionService decisions = mock(AgentDecisionService.class);
    private final AgentToolExecutor tools = mock(AgentToolExecutor.class);
    private final AgentService service = new AgentService(decisions, tools, 10);
    private final AgentDecision call = new AgentDecision(AgentDecision.Action.EXECUTE_TOOL,
            "Find Ontario plans", "getProvinceProducts", Map.of("province", "ON"), null);

    @Test void executesToolThenUsesResultToCompleteGoal() {
        when(tools.listTools()).thenReturn(List.of());
        when(tools.execute(anyString(), anyMap(), anyList())).thenReturn("Ontario Essential 500Mbps 59.99 CAD");
        when(decisions.decide(any(), anyList())).thenReturn(call,
                new AgentDecision(AgentDecision.Action.COMPLETE, "Compared plans", null, null,
                        "Ontario Essential 500Mbps costs CAD 59.99 per month."));
        var result = service.run("Find the cheapest internet plan in Ontario with at least 500 Mbps");
        assertThat(result.status()).isEqualTo("COMPLETE");
        assertThat(result.iterationCount()).isEqualTo(2);
        assertThat(result.answer()).contains("59.99");
        assertThat(result.trace()).hasSize(2);
        ArgumentCaptor<AgentState> states = ArgumentCaptor.forClass(AgentState.class);
        verify(decisions, times(2)).decide(states.capture(), anyList());
        assertThat(states.getValue().getGoal()).contains("Ontario");
        assertThat(states.getValue().getDecisions()).hasSize(2);
        assertThat(states.getValue().getToolResults()).singleElement().satisfies(r -> assertThat(r.result()).contains("500Mbps"));
    }

    @Test void returnsFailureForInvalidTool() {
        when(decisions.decide(any(), anyList())).thenReturn(new AgentDecision(AgentDecision.Action.EXECUTE_TOOL,
                "Try cart", "addToCart", Map.of(), null));
        when(tools.execute(anyString(), anyMap(), anyList())).thenThrow(new IllegalArgumentException("Tool is not allowed"));
        var result = service.run("Buy something");
        assertThat(result.status()).isEqualTo("FAILED");
        assertThat(result.trace()).singleElement().satisfies(t -> assertThat(t.toolResult()).contains("not allowed"));
    }

    @Test void reportsToolFailureWithoutLeakingException() {
        when(decisions.decide(any(), anyList())).thenReturn(call);
        when(tools.execute(anyString(), anyMap(), anyList())).thenThrow(new IllegalStateException("private detail"));
        var result = service.run("Ontario");
        assertThat(result.status()).isEqualTo("FAILED");
        assertThat(result.answer()).doesNotContain("private detail");
        assertThat(result.trace().get(0).toolResult()).isEqualTo("Tool execution failed");
    }

    @Test void stopsAtIterationLimit() {
        when(decisions.decide(any(), anyList())).thenReturn(call);
        when(tools.execute(anyString(), anyMap(), anyList())).thenReturn("plans");
        var result = service.run("Ontario");
        assertThat(result.status()).isEqualTo("ITERATION_LIMIT");
        assertThat(result.iterationCount()).isEqualTo(10);
        assertThat(result.trace()).hasSize(10);
        verify(decisions, times(10)).decide(any(), anyList());
    }

    @Test void supportsClarification() {
        when(decisions.decide(any(), anyList())).thenReturn(new AgentDecision(AgentDecision.Action.CLARIFY,
                "Province missing", null, null, "Which province?"));
        assertThat(service.run("Find a plan").status()).isEqualTo("CLARIFY");
        verify(tools, never()).execute(any(), any(), any());
    }
}
