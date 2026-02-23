package org.hypermcp.server.specification.tools;

import io.modelcontextprotocol.json.McpJsonMapper;
import io.modelcontextprotocol.server.McpAsyncServer;
import io.modelcontextprotocol.server.McpAsyncServerExchange;
import io.modelcontextprotocol.server.McpServerFeatures;
import io.modelcontextprotocol.spec.McpSchema;
import java.lang.reflect.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.server.HyperMcpTool;
import org.hypermcp.server.manager.HyperMcpServerManager;
import org.hypermcp.model.schemaGeneration.SchemaGenerator;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Mono;

/**
 * Created by: Sharan MH
 * on: 12/02/26
 */

@Slf4j
@Component
public final class AsyncToolsRegistration {
    private final McpAsyncServer asyncServer;
    private final SchemaGenerator schemaGenerator;
    private final List<HyperMcpTool> hyperMcpTools;
    private final McpJsonMapper jsonMapper = McpJsonMapper.getDefault();

    AsyncToolsRegistration(
            HyperMcpServerManager hyperMcpServerManager,
            SchemaGenerator schemaGenerator,
            List<HyperMcpTool> hyperMcpTools
    ) {
        this.asyncServer = hyperMcpServerManager.getAsyncServer();
        this.schemaGenerator = schemaGenerator;
        this.hyperMcpTools = hyperMcpTools;
    }

    public void registerToolSpecification() {
        log.info("Registering tool specifications for {} HyperMcpTool beans", hyperMcpTools.size());
        for (HyperMcpTool hyperMcpTool : hyperMcpTools) {
            log.debug("Preparing tool registration for tool bean '{}'", hyperMcpTool.getClass().getName());
            registerSpecification(hyperMcpTool);
        }
        log.info("Completed tool specification registration");
    }

    private void registerSpecification(HyperMcpTool hyperMcpTool) {
        List<Method> toolMethods = resolveToolMethod(hyperMcpTool);
        log.debug(
                "Resolved {} @Tool methods for bean '{}': {}",
                toolMethods.size(),
                hyperMcpTool.getClass().getName(),
                toolMethods.stream().map(Method::getName).toList());

        toolMethods.forEach(toolMethod -> {
            log.info(
                    "Registering MCP tool '{}' for method '{}.{}'",
                    hyperMcpTool.getToolName(),
                    hyperMcpTool.getClass().getSimpleName(),
                    toolMethod.getName());
            String inputSchema = schemaGenerator.generateInputSchema(toolMethod);

            McpSchema.Tool tool = McpSchema.Tool.builder()
                    .name(hyperMcpTool.getToolName())
                    .description(hyperMcpTool.getToolDescription())
                    .inputSchema(McpJsonMapper.getDefault(), inputSchema)
                    .build();

            asyncServer.addTool(
                    McpServerFeatures.AsyncToolSpecification.builder()
                            .tool(tool)
                            .callHandler((exchange, request) -> {
                                Map<String, Object> requestArgs = request.arguments() == null ? Map.of() : request.arguments();
                                if(log.isDebugEnabled()) {
                                    log.debug(
                                            "Invoking tool '{}.{}' with {} request args on session '{}'",
                                            hyperMcpTool.getClass().getSimpleName(),
                                            toolMethod.getName(),
                                            requestArgs.size(),
                                            exchange.sessionId());
                                }
                                if(log.isTraceEnabled()) {
                                    log.trace(
                                            "Tool request args for '{}.{}': {}",
                                            hyperMcpTool.getClass().getSimpleName(),
                                            toolMethod.getName(),
                                            requestArgs);
                                }
                                return Mono.fromCallable(
                                                () -> buildSuccessResult(
                                                        invokeToolMethod(hyperMcpTool, toolMethod, exchange, request)
                                                ))
                                        .doOnSuccess(result -> {
                                            if (log.isDebugEnabled()) {
                                                log.debug(
                                                        "Tool invocation succeeded for '{}.{}'",
                                                        hyperMcpTool.getClass().getSimpleName(),
                                                        toolMethod.getName());
                                            }
                                        })
                                        .onErrorResume(error -> Mono.just(buildErrorResult(error)));
                            })
                            .build()
            ).block();
            log.info(
                    "MCP tool '{}' registration complete for '{}.{}'",
                    hyperMcpTool.getToolName(),
                    hyperMcpTool.getClass().getSimpleName(),
                    toolMethod.getName());
        });
    }

    private List<Method> resolveToolMethod(HyperMcpTool hyperMcpTool) {
        List<Method> toolMethods = findToolMethods(hyperMcpTool.getClass());
        if (toolMethods.isEmpty()) {
            throw new IllegalStateException("No @HyperMcpTool.Tool Annotated method found on " + hyperMcpTool.getClass().getName());
        }
        log.trace("Resolved tool methods for '{}': {}", hyperMcpTool.getClass().getName(), toolMethods);
        return toolMethods;
    }

    private List<Method> findToolMethods(Class<?> toolClass) {
        List<Method> methods = new ArrayList<>();
        for (Method method : toolClass.getDeclaredMethods()) {
            if (method.isAnnotationPresent(HyperMcpTool.Tool.class)) {
                methods.add(method);
                log.trace("Detected @Tool method '{}.{}'", toolClass.getName(), method.getName());
            }
        }
        if (methods.isEmpty()) {
            log.debug("No @Tool methods found on class '{}'", toolClass.getName());
        }
        return methods;
    }

    private String invokeToolMethod(
            HyperMcpTool hyperMcpTool,
            Method toolMethod,
            McpAsyncServerExchange exchange,
            McpSchema.CallToolRequest request
    ) {
        try {
            Object[] arguments = buildInvocationArguments(toolMethod, exchange, request);
            if(log.isTraceEnabled()) {
                log.trace(
                        "Invoking '{}.{}' with ordered arguments: {}",
                        hyperMcpTool.getClass().getSimpleName(),
                        toolMethod.getName(),
                        Arrays.toString(arguments));
            }
            Object result = toolMethod.invoke(hyperMcpTool, arguments);
            if(log.isTraceEnabled()) {
                log.trace(
                        "Invocation completed for '{}.{}' with result type '{}'",
                        hyperMcpTool.getClass().getSimpleName(),
                        toolMethod.getName(),
                        result == null ? "null" : result.getClass().getName());
            }
            return result == null ? "" : result.toString();
        } catch (IllegalAccessException | InvocationTargetException exception) {
            log.error(
                    "Invocation failed for '{}.{}': {}",
                    hyperMcpTool.getClass().getSimpleName(),
                    toolMethod.getName(),
                    exception.getMessage(),
                    exception);
            throw new IllegalStateException(
                    "Failed to invoke tool method " + toolMethod.getName()+", Unable to get Tool Result at this moment.",
                    exception
            );
        }
    }

    private Object[] buildInvocationArguments(
            Method toolMethod,
            McpAsyncServerExchange exchange,
            McpSchema.CallToolRequest request
    ) {
        Parameter[] parameters = toolMethod.getParameters();
        if (parameters.length == 0) {
            return new Object[0];
        }

        Map<String, Object> requestArguments = request.arguments() == null ? Map.of() : request.arguments();
        Object[] invocationArgs = new Object[parameters.length];

        for (int i = 0; i < parameters.length; i++) {
            Parameter parameter = parameters[i];
            Class<?> parameterType = parameter.getType();

            if (McpAsyncServerExchange.class.isAssignableFrom(parameterType)) {
                log.trace(
                        "Binding parameter '{}' at index {} as McpAsyncServerExchange",
                        parameter.getName(),
                        i);
                invocationArgs[i] = exchange;
                continue;
            }

            String parameterName = parameter.getName();
            if (!requestArguments.containsKey(parameterName)) {
                if (parameterType.isPrimitive()) {
                    log.debug(
                            "Missing required primitive argument '{}' for method '{}'",
                            parameterName,
                            toolMethod.getName());
                    throw new IllegalArgumentException("Missing required primitive argument: " + parameterName);
                }
                log.trace(
                        "Argument '{}' not present in request; binding null to parameter index {}",
                        parameterName,
                        i);
                invocationArgs[i] = null;
            }else{
                Object rawValue = requestArguments.get(parameterName);
                log.trace(
                            "Converting argument '{}' (raw type '{}') to parameter type '{}'",
                            parameterName,
                            rawValue == null ? "null" : rawValue.getClass().getName(),
                            parameterType.getName());

                invocationArgs[i] = convertArgumentValue(rawValue, parameterType, parameter.getParameterizedType());
            }
        }

        return invocationArgs;
    }

    private Object convertArgumentValue(Object rawValue, Class<?> parameterType, Type genericType) {
        if (rawValue == null) {
            return null;
        }

        if (parameterType.isInstance(rawValue)) {
            log.trace("No conversion required for type '{}'", parameterType.getName());
            return rawValue;
        }

        Object enumValue = tryConvertEnum(rawValue, parameterType);
        if (enumValue != null) {
            return enumValue;
        }

        if (parameterType.isArray()) {
            return convertArrayValue(rawValue, parameterType);
        }

        Object listValue = tryConvertParameterizedList(rawValue, parameterType, genericType);
        if (listValue != null) {
            return listValue;
        }

        if (isRawMapValue(rawValue, parameterType)) {
            log.trace("Using raw map argument for parameter type '{}'", parameterType.getName());
            return rawValue;
        }

        log.trace("Converting raw value to '{}' using McpJsonMapper", parameterType.getName());
        return jsonMapper.convertValue(rawValue, parameterType);
    }

    @SuppressWarnings("unchecked")
    private Object tryConvertEnum(Object rawValue, Class<?> parameterType) {
        if (!parameterType.isEnum() || !(rawValue instanceof String enumValue)) {
            return null;
        }

        log.trace("Converting enum value '{}' to type '{}'", enumValue, parameterType.getName());
        try {
            return Enum.valueOf((Class<Enum>) parameterType.asSubclass(Enum.class), enumValue);
        } catch (IllegalArgumentException _) {
            log.error("Invalid enum value '{}' for type '{}'", enumValue, parameterType.getName());
            return null;
        }
    }

    private Object convertArrayValue(Object rawValue, Class<?> parameterType) {
        if (!(rawValue instanceof List<?> listValue)) {
            log.trace("Converting non-list raw value to array type '{}'", parameterType.getName());
            return jsonMapper.convertValue(rawValue, parameterType);
        }

        Class<?> componentType = parameterType.getComponentType();
        Object array = Array.newInstance(componentType, listValue.size());
        for (int i = 0; i < listValue.size(); i++) {
            Object converted = convertArgumentValue(listValue.get(i), componentType, componentType);
            Array.set(array, i, converted);
        }
        if(log.isTraceEnabled()){
            log.trace("Converted list argument to array type '{}' with size {}", parameterType.getName(), listValue.size());
        }
        return array;
    }

    private Object tryConvertParameterizedList(Object rawValue, Class<?> parameterType, Type genericType) {
        if (!(genericType instanceof ParameterizedType parameterizedType)
                || !List.class.isAssignableFrom(parameterType)
                || !(rawValue instanceof List<?> listValue)) {
            return null;
        }

        Type itemType = parameterizedType.getActualTypeArguments()[0];
        Class<?> itemClass = itemType instanceof Class<?> c ? c : Object.class;
        List<Object> converted = new ArrayList<>(listValue.size());
        for (Object item : listValue) {
            converted.add(convertArgumentValue(item, itemClass, itemType));
        }
        if(log.isTraceEnabled()) {
            log.trace(
                    "Converted list argument for parameterized type '{}' with {} items",
                    parameterType.getName(),
                    converted.size());
        }
        return converted;
    }

    private boolean isRawMapValue(Object rawValue, Class<?> parameterType) {
        return Map.class.isAssignableFrom(parameterType) && rawValue instanceof Map<?, ?>;
    }

    private McpSchema.CallToolResult buildSuccessResult(String result) {
        return McpSchema.CallToolResult.builder()
                .isError(false)
                .addTextContent(result)
                .build();
    }

    private McpSchema.CallToolResult buildErrorResult(Throwable error) {
        String message = error.getMessage();
        if (message == null || message.isBlank()) {
            message = "Tool execution failed";
        }
        return McpSchema.CallToolResult.builder()
                .isError(true)
                .addTextContent(message)
                .build();
    }
}
