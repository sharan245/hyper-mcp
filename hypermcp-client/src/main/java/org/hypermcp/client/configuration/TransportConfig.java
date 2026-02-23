package org.hypermcp.client.configuration;

import io.modelcontextprotocol.client.transport.WebFluxSseClientTransport;
import io.modelcontextprotocol.json.McpJsonMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Created by: Sharan MH
 * on: 12/02/26
 */

@Slf4j
@Configuration
public class TransportConfig {
    private static final String SSE_ENDPOINT = "/mcp/sse";

    @Bean
    WebFluxSseClientTransport webFluxSseClientTransport(
            @Value("${hypermcp.server.base-url}") String mcpServerBaseURL
    ) {
        WebClient.Builder webClientBuilder = WebClient.builder().baseUrl(mcpServerBaseURL);
        return WebFluxSseClientTransport.builder(webClientBuilder)
                .jsonMapper(McpJsonMapper.getDefault())
                .sseEndpoint(SSE_ENDPOINT)
                .build();
    }


}
