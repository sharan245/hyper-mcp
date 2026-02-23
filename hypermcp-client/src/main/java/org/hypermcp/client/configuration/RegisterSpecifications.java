package org.hypermcp.client.configuration;

import lombok.extern.slf4j.Slf4j;
import org.hypermcp.client.specification.tools.ToolCallHandler;
import org.hypermcp.llm.api.LLMToolDependentAdaptor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;

/**
 * Created by: Sharan MH
 * on: 19/02/26
 */

@Slf4j
@Configuration
public class RegisterSpecifications {

    @Bean
    @Order(Ordered.HIGHEST_PRECEDENCE)
    CommandLineRunner registerToolsOnStartup(
            LLMToolDependentAdaptor llmToolDependentAdaptor,
            ToolCallHandler toolCallHandler
    ) {
        return args ->
                toolCallHandler.listTools().doOnSuccess(listToolsResult -> {
                    if (listToolsResult != null) {
                        llmToolDependentAdaptor.registerTools(listToolsResult.tools());
                        llmToolDependentAdaptor.registerExecuteTool(toolCallHandler::executeTool);
                        log.info("MCP Tools initialized LLM module successfully");
                    } else {
                        log.warn("MCP Tool initialization to LLM module failed");
                    }
                }).doOnError(throwable ->
                        log.error("MCP Tool initialization to LLM module failed", throwable)
                ).block();
    }

}
