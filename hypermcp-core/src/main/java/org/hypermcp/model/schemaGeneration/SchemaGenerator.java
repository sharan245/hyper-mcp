package org.hypermcp.model.schemaGeneration;

import io.modelcontextprotocol.json.McpJsonMapper;
import java.io.IOException;
import java.lang.reflect.*;
import java.util.*;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.model.HyperMcpStructuredResponse;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 12/02/26
 */

@Slf4j
@Component
public final class SchemaGenerator {

    private static final String KEY_SCHEMA = "$schema";
    private static final String SCHEMA_DRAFT_2020_12 = "https://json-schema.org/draft/2020-12/schema";
    private static final String KEY_TYPE = "type";
    private static final String TYPE_OBJECT = "object";
    private static final String KEY_PROPERTIES = "properties";
    private static final String ADDITIONAL_PROPERTIES = "additionalProperties";
    private static final String KEY_REQUIRED = "required";
    private static final String KEY_ITEMS = "items";
    private static final String KEY_ENUM = "enum";
    private static final String KEY_DESCRIPTION = "description";
    private static final String KEY_MINIMUM = "minimum";
    private static final String KEY_MAXIMUM = "maximum";
    private static final String KEY_EXCLUSIVE_MINIMUM = "exclusiveMinimum";
    private static final String KEY_EXCLUSIVE_MAXIMUM = "exclusiveMaximum";
    private static final String KEY_MIN_ITEMS = "minItems";
    private static final String KEY_MAX_ITEMS = "maxItems";
    private static final String KEY_UNIQUE_ITEMS = "uniqueItems";
    private static final String KEY_MIN_CONTAINS = "minContains";
    private static final String KEY_MAX_CONTAINS = "maxContains";
    private static final String FORMAT = "format";
    private static final String KEY_PATTERN = "pattern";
    private static final String MULTIPLE_OF = "multipleOf";
    private static final String KEY_EXAMPLES = "examples";
    private static final String KEY_DEFAULT = "default";
    private static final String TYPE_ARRAY = "array";
    private static final String TYPE_STRING = "string";
    private static final String TYPE_BOOLEAN = "boolean";
    private static final String TYPE_INTEGER = "integer";
    private static final String TYPE_NUMBER = "number";
    private static final String ERROR_SCHEMA_SERIALIZATION = "Unable to serialize generated input schema";

    private final McpJsonMapper jsonMapper = McpJsonMapper.getDefault();


    /**
     * Generates JSON schema for MCP tool input from a Java class.
     * Format follows the sample schema shape under resources/SampleToolJson.json.
     */
    public String generateInputScheme(@NonNull Class<?> clazz) {
        try {
            return jsonMapper.writeValueAsString(generateInputSchemeMap(clazz));
        } catch (IOException exception) {
            throw new IllegalStateException(ERROR_SCHEMA_SERIALIZATION, exception);
        }
    }

    public Map<String, Object> generateInputSchemeMap(@NonNull Class<?> clazz) {
        log.info("Generating input schema for class {}", clazz.getName());

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put(KEY_SCHEMA, SCHEMA_DRAFT_2020_12);
        schema.put(KEY_TYPE, TYPE_OBJECT);
        schema.put(ADDITIONAL_PROPERTIES, false);
        schema.putAll(objectClassSchema(clazz, new LinkedHashSet<>()));

        log.trace("Generated schema json for class {}: {}", clazz.getName(), schema);
        return schema;
    }

    public String generateInputSchema(@NonNull Method method) {
        try {
            return jsonMapper.writeValueAsString(generateInputSchemaMap(method));
        } catch (IOException exception) {
            throw new IllegalStateException(ERROR_SCHEMA_SERIALIZATION, exception);
        }
    }

    /**
     * Generates JSON schema for MCP tool input from a Java method signature.
     * Format follows the sample schema shape under resources/SampleToolJson.json.
     */
    public Map<String, Object> generateInputSchemaMap(@NonNull Method method) {
        log.info(
                "Generating input schema for method {}.{} with {} parameters",
                method.getDeclaringClass().getSimpleName(),
                method.getName(),
                method.getParameterCount());

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put(KEY_SCHEMA, SCHEMA_DRAFT_2020_12);
        schema.put(KEY_TYPE, TYPE_OBJECT);
        schema.put(ADDITIONAL_PROPERTIES, false);

        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();

        for (Parameter parameter : method.getParameters()) {
            if (parameter.isAnnotationPresent(HyperMcpStructuredResponse.Ignore.class)) {
                log.debug(
                        "Skipping parameter '{}' in {}.{} from schema generation because of Annotation HyperMcpResponseStructure.Ignore",
                        parameter.getName(),
                        method.getDeclaringClass().getSimpleName(),
                        method.getName());
                continue;
            }

            log.trace(
                    "Generating schema for parameter '{}' of type '{}'",
                    parameter.getName(),
                    parameter.getParameterizedType().getTypeName());

            Map<String, Object> parameterSchema = new LinkedHashMap<>(parameterSchema(parameter));
            HyperMcpStructuredResponse.Parm parm = parameter.getAnnotation(HyperMcpStructuredResponse.Parm.class);
            applyParmMetadata(parameterSchema, parm);

            properties.put(parameter.getName(), parameterSchema);
            if (parm == null || parm.required()) {
                required.add(parameter.getName());
            }

            log.trace(
                    "Parameter '{}' schema generated: {}",
                    parameter.getName(),
                    parameterSchema);
        }

        schema.put(KEY_PROPERTIES, properties);
        schema.put(KEY_REQUIRED, required);

        log.debug(
                "Generated schema for {}.{} with {} properties and {} required fields",
                method.getDeclaringClass().getSimpleName(),
                method.getName(),
                properties.size(),
                required.size());
        log.trace(
                "Generated schema json for {}.{}: {}",
                method.getDeclaringClass().getSimpleName(),
                method.getName(),
                schema);
        return schema;
    }

    private Map<String, Object> parameterSchema(Parameter parameter) {
        log.trace("Resolving schema for parameter '{}'", parameter.getName());
        return typeSchema(parameter.getParameterizedType(), new LinkedHashSet<>());
    }

    private Map<String, Object> typeSchema(Type type, Set<Class<?>> visitedTypes) {
        log.trace("Resolving type schema for '{}'", type.getTypeName());
        if (type instanceof Class<?> clazz) {
            return classSchema(clazz, visitedTypes);
        }

        if (type instanceof ParameterizedType parameterizedType) {
            Type rawType = parameterizedType.getRawType();
            if (rawType instanceof Class<?> rawClass && List.class.isAssignableFrom(rawClass)) {
                Map<String, Object> schema = new LinkedHashMap<>();
                schema.put(KEY_TYPE, TYPE_ARRAY);

                Type[] typeArguments = parameterizedType.getActualTypeArguments();
                if (typeArguments.length > 0) {
                    schema.put(KEY_ITEMS, typeSchema(typeArguments[0], new LinkedHashSet<>(visitedTypes)));
                } else {
                    schema.put(KEY_ITEMS, Map.of(KEY_TYPE, TYPE_OBJECT));
                }
                log.trace("Resolved parameterized list type '{}' as array schema", type.getTypeName());
                return schema;
            }

            log.trace("Unsupported parameterized type '{}' defaulting to object", type.getTypeName());
            return Map.of(KEY_TYPE, TYPE_OBJECT);
        }

        log.trace("Unsupported type '{}' defaulting to object", type.getTypeName());
        return Map.of(KEY_TYPE, TYPE_OBJECT);
    }

    private Map<String, Object> classSchema(Class<?> clazz, Set<Class<?>> visitedTypes) {
        if (clazz == String.class || clazz == Character.class || clazz == char.class) {
            log.trace("Class '{}' mapped to string", clazz.getName());
            return Map.of(KEY_TYPE, TYPE_STRING);
        }
        if (clazz == boolean.class || clazz == Boolean.class) {
            log.trace("Class '{}' mapped to boolean", clazz.getName());
            return Map.of(KEY_TYPE, TYPE_BOOLEAN);
        }
        if (clazz == byte.class || clazz == short.class || clazz == int.class || clazz == long.class
                || clazz == Byte.class || clazz == Short.class || clazz == Integer.class || clazz == Long.class) {
            log.trace("Class '{}' mapped to integer", clazz.getName());
            return Map.of(KEY_TYPE, TYPE_INTEGER);
        }
        if (clazz == float.class || clazz == double.class || clazz == Float.class || clazz == Double.class) {
            log.trace("Class '{}' mapped to number", clazz.getName());
            return Map.of(KEY_TYPE, TYPE_NUMBER);
        }
        if (clazz.isEnum()) {
            log.trace("Class '{}' mapped to enum string", clazz.getName());
            return enumSchema(clazz);
        }
        if (clazz.isArray()) {
            Map<String, Object> schema = new LinkedHashMap<>();
            schema.put(KEY_TYPE, TYPE_ARRAY);
            schema.put(KEY_ITEMS, classSchema(clazz.getComponentType(), new LinkedHashSet<>(visitedTypes)));
            log.trace("Class '{}' mapped to array", clazz.getName());
            return schema;
        }

        log.trace("Class '{}' mapped to nested object schema", clazz.getName());
        return objectClassSchema(clazz, visitedTypes);
    }

    private Map<String, Object> objectClassSchema(Class<?> clazz, Set<Class<?>> visitedTypes) {
        if (visitedTypes.contains(clazz)) {
            log.trace("Detected recursive type '{}' defaulting nested schema to object", clazz.getName());
            return Map.of(KEY_TYPE, TYPE_OBJECT);
        }

        Set<Class<?>> nextVisited = new LinkedHashSet<>(visitedTypes);
        nextVisited.add(clazz);

        Map<String, Object> properties = new LinkedHashMap<>();
        List<String> required = new ArrayList<>();

        for (Field field : clazz.getDeclaredFields()) {
            if (Modifier.isStatic(field.getModifiers()) || field.isSynthetic() || field.isAnnotationPresent(HyperMcpStructuredResponse.Ignore.class)) {
                log.trace("Skipping field '{}' on '{}' because it is static/synthetic/HyperMcpResponseStructure.Ignore", field.getName(), clazz.getName());
                continue;
            }

            Map<String, Object> fieldSchema = new LinkedHashMap<>(
                    typeSchema(field.getGenericType(), new LinkedHashSet<>(nextVisited)));

            HyperMcpStructuredResponse.Parm parm = field.getAnnotation(HyperMcpStructuredResponse.Parm.class);
            applyParmMetadata(fieldSchema, parm);

            properties.put(field.getName(), fieldSchema);
            if (parm == null || parm.required()) {
                required.add(field.getName());
            }

            log.trace("Field '{}' on '{}' schema generated: {}", field.getName(), clazz.getName(), fieldSchema);
        }

        Map<String, Object> objectSchema = new LinkedHashMap<>();
        objectSchema.put(KEY_TYPE, TYPE_OBJECT);
        objectSchema.put(KEY_PROPERTIES, properties);
        objectSchema.put(ADDITIONAL_PROPERTIES,false);
        objectSchema.put(KEY_REQUIRED, required);

        log.trace("Object schema generated for '{}' with {} fields", clazz.getName(), properties.size());
        return objectSchema;
    }

    private Map<String, Object> enumSchema(Class<?> enumClass) {
        int size = Array.getLength(enumClass.getEnumConstants());
        List<String> values = new ArrayList<>(size);
        for (Object constant : enumClass.getEnumConstants()) {
            values.add(((Enum<?>) constant).name());
        }

        Map<String, Object> schema = new LinkedHashMap<>();
        schema.put(KEY_TYPE, TYPE_STRING);
        schema.put(KEY_ENUM, values);
        log.trace("Enum schema generated for '{}' with values {}", enumClass.getName(), values);
        return schema;
    }

    private void applyParmMetadata(Map<String, Object> schema, HyperMcpStructuredResponse.Parm parm) {
        if (parm == null) {
            return;
        }

        if (!parm.description().isBlank()) {
            schema.put(KEY_DESCRIPTION, parm.description());
        }
        if (parm.examples().length > 0) {
            List<String> examples = new ArrayList<>();
            for (String example : parm.examples()) {
                if (example != null && !example.isBlank()) {
                    examples.add(example);
                }
            }
            if (!examples.isEmpty()) {
                schema.put(KEY_EXAMPLES, examples);
            }
        }
        if (!parm.defaultValue().isBlank()) {
            schema.put(KEY_DEFAULT, parm.defaultValue());
        }
        if (!parm.pattern().isBlank()) {
            schema.put(KEY_PATTERN, parm.pattern());
        }
        if (!parm.pattern().isBlank()) {
            schema.put(FORMAT, parm.format());
        }


        if (!Double.isNaN(parm.multipleOf())) {
            schema.put(MULTIPLE_OF, parm.multipleOf());
        }
        if (!Double.isNaN(parm.minimum())) {
            schema.put(KEY_MINIMUM, parm.minimum());
        }
        if (!Double.isNaN(parm.maximum())) {
            schema.put(KEY_MAXIMUM, parm.maximum());
        }
        if (!Double.isNaN(parm.exclusiveMinimum())) {
            schema.put(KEY_EXCLUSIVE_MINIMUM, parm.exclusiveMinimum());
        }
        if (!Double.isNaN(parm.exclusiveMaximum())) {
            schema.put(KEY_EXCLUSIVE_MAXIMUM, parm.exclusiveMaximum());
        }

        if (parm.uniqueItems()) {
            schema.put(KEY_UNIQUE_ITEMS, true);
        }
        if (parm.minItems() >= 0) {
            schema.put(KEY_MIN_ITEMS, parm.minItems());
        }
        if (parm.maxItems() >= 0) {
            schema.put(KEY_MAX_ITEMS, parm.maxItems());
        }
        if (parm.minContains() >= 0) {
            schema.put(KEY_MIN_CONTAINS, parm.minContains());
        }
        if (parm.maxContains() >= 0) {
            schema.put(KEY_MAX_CONTAINS, parm.maxContains());
        }

        log.trace("Applied @parm metadata. Current schema fragment: {}", schema);
    }

}
