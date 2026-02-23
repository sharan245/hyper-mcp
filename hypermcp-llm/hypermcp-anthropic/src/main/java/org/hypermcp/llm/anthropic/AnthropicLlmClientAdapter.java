package org.hypermcp.llm.anthropic;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(AnthropicLlmProperties.class)
public class AnthropicLlmClientAdapter {

    private final AnthropicLlmProperties properties;

    public AnthropicLlmClientAdapter(AnthropicLlmProperties properties) {
        this.properties = properties;
    }
}
