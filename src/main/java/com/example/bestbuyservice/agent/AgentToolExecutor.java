package com.example.bestbuyservice.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Component;

@Component
public class AgentToolExecutor {
    private static final String ALLOWED_TOOL = "getProvinceProducts";
    private final McpSyncClient client;
    private final ObjectMapper mapper;

    public AgentToolExecutor(List<McpSyncClient> clients, ObjectMapper mapper) {
        if (clients.size() != 1) throw new IllegalStateException("Agent requires one product catalog MCP client");
        this.client = clients.get(0);
        this.mapper = mapper;
    }

    public List<ToolDefinition> listTools() {
        List<ToolDefinition> tools = new ArrayList<>();
        Set<String> cursors = new HashSet<>();
        String cursor = null;
        do {
            var page = cursor == null ? client.listTools() : client.listTools(cursor);
            for (var tool : page.tools()) {
                tools.add(new ToolDefinition(tool.name(), tool.description(), tool.inputSchema(),
                        ALLOWED_TOOL.equals(tool.name())));
            }
            cursor = page.nextCursor();
            if (cursor != null && !cursor.isBlank() && !cursors.add(cursor)) {
                throw new IllegalStateException("MCP server repeated a tools cursor");
            }
        } while (cursor != null && !cursor.isBlank());
        return List.copyOf(tools);
    }

    public String execute(String name, Map<String, Object> arguments, List<ToolDefinition> available) {
        if (!ALLOWED_TOOL.equals(name) || available.stream().noneMatch(t -> t.name().equals(name) && t.allowed())) {
            throw new IllegalArgumentException("Tool is not allowed or not available");
        }
        if (arguments == null || arguments.size() != 1 || !(arguments.get("province") instanceof String province)
                || province.isBlank()) {
            throw new IllegalArgumentException("Tool requires a nonblank province");
        }
        var result = client.callTool(new McpSchema.CallToolRequest(name, arguments));
        if (result == null || Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException("MCP tool returned an error");
        }
        try {
            return mapper.writeValueAsString(result.content());
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unable to serialize MCP result", e);
        }
    }

    public record ToolDefinition(String name, String description, McpSchema.JsonSchema inputSchema, boolean allowed) {}
}
