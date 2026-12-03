package com.example.bestbuyservice.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgentToolExecutorTest {
    private final McpSyncClient client = mock(McpSyncClient.class);
    private final AgentToolExecutor executor = new AgentToolExecutor(List.of(client), new ObjectMapper());
    private final AgentToolExecutor.ToolDefinition province = new AgentToolExecutor.ToolDefinition("getProvinceProducts", "Plans", null, true);

    @Test void blocksUnapprovedToolAndInvalidArgumentsBeforeCallingMcp() {
        assertThatThrownBy(() -> executor.execute("addToCart", Map.of(), List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> executor.execute("getProvinceProducts", Map.of("province", " "), List.of(province))).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> executor.execute("getProvinceProducts", Map.of("province", "ON"), List.of())).isInstanceOf(IllegalArgumentException.class);
        verifyNoInteractions(client);
    }

    @Test void propagatesMcpToolErrors() {
        when(client.callTool(any())).thenReturn(new McpSchema.CallToolResult("bad request", true));
        assertThatThrownBy(() -> executor.execute("getProvinceProducts", Map.of("province", "ON"), List.of(province)))
                .isInstanceOf(IllegalStateException.class);
    }
}
