package org.hypermcp.llm.openai.serializer;

import com.openai.core.JsonValue;
import com.openai.models.responses.FunctionTool;
import com.openai.models.responses.ResponseFormatTextJsonSchemaConfig;
import com.openai.models.responses.ResponseFunctionToolCall;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.model.cache.ConcurrentLRUCache;
import org.hypermcp.model.schemaGeneration.SchemaGenerator;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 20/02/26
 */

@Slf4j
@Component
public final class SchemaSerializer {
    private final SchemaGenerator schemaGenerator;

    private static final ConcurrentLRUCache<String, ResponseFormatTextJsonSchemaConfig.Schema> schemaCache = new ConcurrentLRUCache<>(100);
    private static final ConcurrentLRUCache<String, FunctionTool> functionCache = new ConcurrentLRUCache<>(200);// 200 tool cache

    public SchemaSerializer(
            SchemaGenerator schemaGenerator
    ) {
        this.schemaGenerator = schemaGenerator;
    }

    public ResponseFormatTextJsonSchemaConfig.Schema generateSchema(Class<?> classRef) {
        return schemaCache.computeIfAbsent(classRef.getName(), _ -> {
            log.info("Caching Open Ai Schema for {}", classRef.getName());

            Map<String, JsonValue> schemaMap = new HashMap<>();
            schemaGenerator.generateInputSchemeMap(classRef)
                    .forEach((k, v) -> schemaMap.put(k, JsonValue.from(v)));

            ResponseFormatTextJsonSchemaConfig.Schema schema = ResponseFormatTextJsonSchemaConfig.Schema
                    .builder()
                    .additionalProperties(schemaMap)
                    .build();

            if (log.isTraceEnabled()) {
                log.trace("Cached Open Ai Schema for {} Schema {}", classRef.getName(), schema);
            }

            return schema;
        }).orElseThrow(() -> new UnsupportedOperationException("Unable to generate schema for " + classRef.getName()));
    }


    public FunctionTool generateToolCall(McpSchema.Tool tool) {
        return functionCache.computeIfAbsent(tool.name(), _->{
            log.info("Caching Open Ai Tool Schema for {}", tool.name());

            McpSchema.JsonSchema inputSchema = tool.inputSchema();
            FunctionTool functionTool= FunctionTool.builder()
                    .type(JsonValue.from("function"))
                    .name(tool.name())
                    .description(tool.description())
                    .parameters(
                            FunctionTool.Parameters.builder()
                                    .putAdditionalProperty("type", JsonValue.from(inputSchema.type()))
                                    .putAdditionalProperty("additionalProperties", JsonValue.from(inputSchema.additionalProperties()))
                                    .putAdditionalProperty("required", JsonValue.from(inputSchema.required()))
                                    .putAdditionalProperty("properties", JsonValue.from(inputSchema.properties()))
                                    .build()
                    ).strict(true).build();


            if (log.isTraceEnabled()) {
                log.trace("Cached Open Ai Tool Schema for {} Schema {}", tool.name(), functionTool);
            }

            return functionTool;
        }).orElseThrow(() -> new UnsupportedOperationException("Unable to generate function schema for tool " + tool.name()));

    }

    public List<FunctionTool> generateToolCall(List<McpSchema.Tool> tools) {
        return tools.stream().map(this::generateToolCall).toList();
    }

    @SuppressWarnings("unchecked")
    public McpSchema.CallToolRequest generateToolCallRequest(ResponseFunctionToolCall responseFunctionToolCall){
        return McpSchema.CallToolRequest.builder()
                .name(responseFunctionToolCall.name())
                .arguments(responseFunctionToolCall.arguments(Map.class))
                .build();
    }
}
