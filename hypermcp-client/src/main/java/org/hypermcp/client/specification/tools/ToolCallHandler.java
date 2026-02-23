package org.hypermcp.client.specification.tools;

import io.modelcontextprotocol.spec.McpSchema;
import java.util.Map;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.client.manager.HyperMcpClientManager;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Created by: Sharan MH
 * on: 19/02/26
 */

@Slf4j
@Component
public class ToolCallHandler {
    private final HyperMcpClientManager mcpClientManager;

    public ToolCallHandler(
            HyperMcpClientManager mcpClientManager
    ) {
        this.mcpClientManager = mcpClientManager;
    }

    public Mono<McpSchema.ListToolsResult> listTools() {
        return mcpClientManager.ensureInitialized()
                .then(mcpClientManager.getAsyncClient().listTools());
    }


    public Mono<McpSchema.CallToolResult> asyncToolExecute(
            @NonNull String toolName,
            @NonNull Map<String, Object> arguments
    ) {
        return mcpClientManager.getAsyncClient().callTool(
                McpSchema.CallToolRequest.builder()
                        .name(toolName)
                        .arguments(arguments).build()
        );
    }

    public Mono<McpSchema.CallToolResult> asyncToolExecute(
            @NonNull McpSchema.CallToolRequest toolRequest
    ) {
        return mcpClientManager.getAsyncClient().callTool(toolRequest);
    }

    public String executeTool(
            @NonNull McpSchema.CallToolRequest toolRequest
    ) {
        return mcpClientManager.getAsyncClient().callTool(toolRequest)
                .map(result -> ((McpSchema.TextContent) result.content().getFirst()).text())
                .onErrorResume(ex -> {
                    log.error("Tool call request to MCP server failed: ", ex);
                    return Mono.just("Tool call request to MCP server failed, Unable to connect to MCP sever for the moment");
                }).block();
    }
}
