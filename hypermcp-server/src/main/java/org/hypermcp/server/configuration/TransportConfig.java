package org.hypermcp.server.configuration;

import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.server.transport.WebFluxSseServerTransportProvider;
import java.time.Duration;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.server.RouterFunction;

/**
 * Created by: Sharan MH
 * on: 12/02/26
 */

@Slf4j
@Configuration
public class TransportConfig {
    private static final String SSE_ENDPOINT = "/mcp/sse";
    private static final String MESSAGE_ENDPOINT = "/mcp/message";
    private static final Duration KEEP_ALIVE_INTERVAL = Duration.ofSeconds(15);

    @Bean
    WebFluxSseServerTransportProvider webFluxSseServerTransportProvider() {
        return WebFluxSseServerTransportProvider.builder()
                .jsonMapper(McpJsonMapper.getDefault())
                .sseEndpoint(SSE_ENDPOINT)
                .messageEndpoint(MESSAGE_ENDPOINT)
                .keepAliveInterval(KEEP_ALIVE_INTERVAL)
                .build();
    }

    @Bean
    RouterFunction<?> mcpRouterFunction(WebFluxSseServerTransportProvider transportProvider) {
        return transportProvider.getRouterFunction();
    }
}
