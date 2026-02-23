package org.hypermcp.model.schemaGeneration;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import java.lang.reflect.Method;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.model.HyperMcpStructuredResponse;
import org.slf4j.LoggerFactory;

/**
 * Created by: Sharan MH
 * on: 17/02/26
 */

@Slf4j
public class SchemeGeneratorTester {

    private SchemeGeneratorTester(){

    }

    public enum Priority {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    public enum ChannelType {
        EMAIL,
        SMS,
        PUSH
    }

    public static class GeoPoint {
        @HyperMcpStructuredResponse.Parm(description = "Latitude", minimum = -90, maximum = 90)
        private double latitude;

        @HyperMcpStructuredResponse.Parm(description = "Longitude", minimum = -180, maximum = 180)
        private double longitude;

        private String name;

        @HyperMcpStructuredResponse.Ignore
        private String rawAddress;
    }

    public static class Dimensions {
        @HyperMcpStructuredResponse.Parm(description = "Length in cm", minimum = 0.01)
        private double length;

        @HyperMcpStructuredResponse.Parm(description = "Width in cm", minimum = 0.01)
        private double width;

        @HyperMcpStructuredResponse.Parm(description = "Height in cm", minimum = 0.01)
        private double height;
    }

    public static class Product {
        @HyperMcpStructuredResponse.Parm(description = "Unique product id", minimum = 1)
        private long productId;

        @HyperMcpStructuredResponse.Parm(description = "Name of the product", minimum = 3, maximum = 80)
        private String productName;

        @HyperMcpStructuredResponse.Parm(description = "Current price", exclusiveMinimum = 0)
        private BigDecimal price;

        @HyperMcpStructuredResponse.Parm(description = "Optional discount", required = false, minimum = 0, maximum = 100)
        private double discountPercent;

        @HyperMcpStructuredResponse.Parm(description = "Tags attached to the product", minItems = 1, uniqueItems = true)
        private List<String> tags;

        @HyperMcpStructuredResponse.Parm(description = "Physical dimensions")
        private Dimensions dimensions;

        @HyperMcpStructuredResponse.Parm(description = "Warehouse location")
        private GeoPoint location;

        @HyperMcpStructuredResponse.Parm(description = "Alert channels", required = false)
        private Set<ChannelType> alertChannels;

        @HyperMcpStructuredResponse.Parm(description = "Additional metadata map", required = false)
        private Map<String, String> metadata;
    }

    public static class Contact {
        @HyperMcpStructuredResponse.Parm(description = "Display name", minimum = 2, maximum = 50)
        private String name;

        @HyperMcpStructuredResponse.Parm(
                description = "Primary email",
                pattern = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$"
                )
        private String email;

        @HyperMcpStructuredResponse.Parm(description = "Phone number", required = false, pattern = "^\\+?[0-9]{8,15}$")
        private String phone;
    }

    public static class Ticket {
        @HyperMcpStructuredResponse.Parm(description = "Ticket title", minimum = 5, maximum = 120)
        private String title;

        @HyperMcpStructuredResponse.Parm(description = "Ticket description", minimum = 10)
        private String description;

        @HyperMcpStructuredResponse.Parm(description = "Priority")
        private Priority priority;

        @HyperMcpStructuredResponse.Parm(description = "Created at timestamp", format = "date-time")
        private Instant createdAt;

        @HyperMcpStructuredResponse.Parm(description = "Reporter details")
        private Contact reporter;

        @HyperMcpStructuredResponse.Parm(description = "Related products", minItems = 1)
        private List<Product> relatedProducts;
    }

    public String primitiveAndEnumTest(
            @HyperMcpStructuredResponse.Parm(description = "Integer id", minimum = 1) int id,
            @HyperMcpStructuredResponse.Parm(description = "Priority type") Priority priority,
            @HyperMcpStructuredResponse.Parm(description = "Active flag", required = false) boolean active) {
        return "ok";
    }

    public String listAndArrayTest(
            @HyperMcpStructuredResponse.Parm(description = "Names list", minItems = 1, uniqueItems = true) List<String> names,
            @HyperMcpStructuredResponse.Parm(description = "Scores array") int[] scores,
            @HyperMcpStructuredResponse.Parm(description = "Nested dimensions list", required = false) List<Dimensions> dimensions) {
        return "ok";
    }

    public String mapAndObjectTest(
            @HyperMcpStructuredResponse.Parm(description = "Labels map", required = false) Map<String, String> labels,
            @HyperMcpStructuredResponse.Parm(description = "Single product payload") Product product,
            @HyperMcpStructuredResponse.Parm(description = "Ticket payload", required = false) Ticket ticket,
            @HyperMcpStructuredResponse.Ignore String rawResponse,
            Product testProductId
    ) {
        return "ok";
    }

    static void main(String[] args) throws Exception {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        root.setLevel(Level.TRACE);

        SchemaGenerator schemaGenerator = new SchemaGenerator();
        Method[] methods = SchemeGeneratorTester.class.getDeclaredMethods();

        for (Method method : methods) {
            if (method.getName().endsWith("Test")) {
                String schema = schemaGenerator.generateInputSchema(method);
                log.info("=== {} ===",method.getName());
                log.info(schema);
            }
        }

        Class<?>[] classes = new Class<?>[] {
                Product.class,
                Contact.class,
                Ticket.class,
                Dimensions.class,
                GeoPoint.class
        };

        for (Class<?> clazz : classes) {
            String schema = schemaGenerator.generateInputScheme(clazz);
            log.info("=== class {} schema ===",clazz.getSimpleName());
            log.info(schema);
        }
    }
}
