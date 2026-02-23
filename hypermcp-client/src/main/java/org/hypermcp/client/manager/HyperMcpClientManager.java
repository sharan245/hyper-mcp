package org.hypermcp.client.manager;

import io.modelcontextprotocol.client.McpAsyncClient;
import io.modelcontextprotocol.client.McpClient;
import io.modelcontextprotocol.client.transport.WebFluxSseClientTransport;
import io.modelcontextprotocol.spec.McpSchema;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import java.time.Duration;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Created by: Sharan MH
 * on: 19/02/26
 */


@Slf4j
@Getter
@Component
public class HyperMcpClientManager {
    private static final Duration REQUEST_INTERVAL = Duration.ofSeconds(10);
    private final McpAsyncClient asyncClient;

    //do not make this public to about creation using new out-side of package
    HyperMcpClientManager(
            WebFluxSseClientTransport mcpTransportProvider
    ) {
        asyncClient = McpClient.async(mcpTransportProvider)
                .requestTimeout(REQUEST_INTERVAL)
                .capabilities(McpSchema.ClientCapabilities.builder().build())
                .build();
    }

    @PostConstruct
    private void initialize() {
        McpSchema.InitializeResult initializeResult = asyncClient.initialize().block(REQUEST_INTERVAL);
        if (initializeResult == null) {
            throw new IllegalStateException("MCP client initialization returned null result");
        }
        log.info(
                "MCP client initialized. Server='{}', version='{}'",
                initializeResult.serverInfo().name(),
                initializeResult.serverInfo().version()
        );
    }


    public Mono<Void> ensureInitialized() {
        if (asyncClient.isInitialized()) {
            return Mono.empty();
        }
        return asyncClient.initialize().then();
    }


    @PreDestroy
    public void shutdown() {
        asyncClient
                .closeGracefully()
                .doOnSuccess(v -> log.info("Async McpClient closed"))
                .subscribe();
    }
}
