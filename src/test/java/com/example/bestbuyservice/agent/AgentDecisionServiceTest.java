package com.example.bestbuyservice.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.model.tool.ToolCallingChatOptions;
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class AgentDecisionServiceTest {
    @Test void sendsStateAndToolSchemaAndParsesStructuredDecisionWithoutAutomaticExecution() {
        ChatModel model = mock(ChatModel.class);
        when(model.call(any(Prompt.class))).thenReturn(new ChatResponse(List.of(new Generation(new AssistantMessage(
                "{\"action\":\"EXECUTE_TOOL\",\"summary\":\"Find plans\",\"toolName\":\"getProvinceProducts\",\"arguments\":{\"province\":\"ON\"},\"answer\":null}")))));
        AgentState state = new AgentState("Find Ontario plans");
        var schema = new McpSchema.JsonSchema("object", Map.of("province", Map.of("type", "string")), List.of("province"), false, null, null);
        var result = new AgentDecisionService(model, new ObjectMapper()).decide(state,
                List.of(new AgentToolExecutor.ToolDefinition("getProvinceProducts", "Find sample plans", schema, true)));
        assertThat(result.action()).isEqualTo(AgentDecision.Action.EXECUTE_TOOL);
        assertThat(result.arguments()).containsEntry("province", "ON");
        ArgumentCaptor<Prompt> prompt = ArgumentCaptor.forClass(Prompt.class);
        verify(model).call(prompt.capture());
        assertThat(prompt.getValue().getContents()).contains("Find Ontario plans", "getProvinceProducts", "Find sample plans", "province");
        var options = (ToolCallingChatOptions) prompt.getValue().getOptions();
        assertThat(options.getInternalToolExecutionEnabled()).isFalse();
        assertThat(options.getToolCallbacks()).isEmpty();
    }
}
