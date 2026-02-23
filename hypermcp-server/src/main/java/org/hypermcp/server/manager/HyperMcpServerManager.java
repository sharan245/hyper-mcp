package org.hypermcp.server.manager;

import io.modelcontextprotocol.server.McpAsyncServer;
import io.modelcontextprotocol.server.McpServer;
import io.modelcontextprotocol.spec.McpSchema;
import io.modelcontextprotocol.spec.McpServerTransportProvider;
import jakarta.annotation.PreDestroy;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 12/02/26
 */

@Slf4j
@Getter
@Component
public final class HyperMcpServerManager {
    private final McpAsyncServer asyncServer;

    //do not make this public to about creation using new out-side of package
    HyperMcpServerManager(
            McpServerTransportProvider mcpTransportProvider,
            @Value("${server.name}") String serverName
    ) {
        this.asyncServer = McpServer.async(mcpTransportProvider)
                .serverInfo(serverName, "1.0.0")
                .capabilities(McpSchema.ServerCapabilities.builder()
                        .tools(false)
                        //.resources(false, false)
                        //.prompts(false)
                        //.experimental()
                        //.logging()
                        //.completions()
                        .build())
                .build();
    }

    @PreDestroy
    public void shutdown() {
        asyncServer
                .closeGracefully()
                .doOnSuccess(v -> log.info("Async McpServer closed"))
                .subscribe();
    }
}
