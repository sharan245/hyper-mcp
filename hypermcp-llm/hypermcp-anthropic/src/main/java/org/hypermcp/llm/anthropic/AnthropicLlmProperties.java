package org.hypermcp.llm.anthropic;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "hypermcp.llm.anthropic")
public class AnthropicLlmProperties {
    private String apiKey;
    private String baseUrl = "https://api.anthropic.com";
    private String model = "claude-3-5-haiku-latest";
}
