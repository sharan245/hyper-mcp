package org.hypermcp.llm.openai;

import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Created by: Sharan MH
 * on: 19/02/26
 */

@Getter
@Setter
@ToString
@ConfigurationProperties(prefix = "hypermcp.llm.openai")
public class Properties {

    @ToString.Exclude
    private String apiKey;

    private String baseUrl;
    private String model;
    private int llmRequestTimeOutInSec;
}
