package org.hypermcp.llm.openai.adaptor.toolDependentAdaptor;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import io.modelcontextprotocol.spec.McpSchema;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.llm.api.LLMToolDependentAdaptor;
import org.hypermcp.llm.api.Message;
import org.hypermcp.llm.openai.Properties;
import org.hypermcp.llm.openai.adaptor.OpenAiAdaptorUtil;
import org.hypermcp.llm.openai.configuration.OpenAiConfiguration;
import org.hypermcp.llm.openai.serializer.SchemaSerializer;
import org.hypermcp.model.HyperMcpStructuredResponse;
import org.hypermcp.model.schemaGeneration.SchemaGenerator;
import org.slf4j.LoggerFactory;

/**
 * Created by: Sharan MH
 * on: 20/02/26
 */

@Slf4j
public class OpenAiToolAdaptorTest {
    Properties properties;
    OpenAiConfiguration openAiConfiguration;
    OpenAiToolDependentAdaptor openAiAdapter;

    private OpenAiToolAdaptorTest() {
        properties = new Properties();
        properties.setApiKey("sk-proj-....");
        properties.setModel("gpt-4.1-nano");
        properties.setBaseUrl("https://api.openai.com/v1");
        properties.setLlmRequestTimeOutInSec(10);

        openAiConfiguration = new OpenAiConfiguration(properties);

        openAiAdapter = new OpenAiToolDependentAdaptor(
                properties,
                new SchemaSerializer(new SchemaGenerator()),
                new OpenAiAdaptorUtil(
                        openAiConfiguration.openAIAsyncClient(),
                        openAiConfiguration.openAiRequestOptions()
                )
        );
    }


    @Getter
    @Setter
    @ToString
    public static class Person {
        @HyperMcpStructuredResponse.Parm(description = "The first name and surname of the person.")
        public String name;
        @HyperMcpStructuredResponse.Parm(required = true)
        public int birthYear;

        @HyperMcpStructuredResponse.Parm(description = "The year the person died, or 'present' if the person is living.")
        public String deathYear;
    }

    @Getter
    @Setter
    @ToString
    public static class Book {
        @HyperMcpStructuredResponse.Parm(required = true)
        public String title;

        @HyperMcpStructuredResponse.Parm(required = true)
        public Person author;

        @HyperMcpStructuredResponse.Parm(description = "The year in which the book was first published.")
        public int publicationYear;

        @ToString.Exclude
        @HyperMcpStructuredResponse.Ignore
        public String genre;
        @ToString.Exclude
        @HyperMcpStructuredResponse.Ignore
        public String isbn;
    }

    @ToString
    @Getter
    @Setter
    public static class BookList implements HyperMcpStructuredResponse {
        public List<Book> books;
    }

    public static List<McpSchema.Tool> getTools() {
        return Arrays.asList(
                McpSchema.Tool.builder()
                        .name("Calculate_cosine")
                        .description("Use this tool for basic financial and trigonometric cosine calculations")
                        .inputSchema(
                                new McpSchema.JsonSchema(
                                        "object",
                                        Map.of("angleInRadians",
                                                Map.of(
                                                        "type", "number",
                                                        "description", "Angle in radians for cosine calculation",
                                                        "examples", Arrays.asList("0", "1.57079632679", "3.14159265359")
                                                )
                                        ),
                                        Collections.singletonList("angleInRadians"),
                                        false,
                                        Map.of(),
                                        Map.of()
                                )
                        ).build(),
                McpSchema.Tool.builder()
                        .name("Calculate_sine")
                        .description("Use this tool for basic financial and trigonometric sine calculations")
                        .inputSchema(
                                new McpSchema.JsonSchema(
                                        "object",
                                        Map.of("angleInRadians",
                                                Map.of(
                                                        "type", "number",
                                                        "description", "Angle in radians for sine calculation",
                                                        "examples", Arrays.asList("0", "1.57079632679", "3.14159265359")
                                                )
                                        ),
                                        Collections.singletonList("angleInRadians"),
                                        false,
                                        Map.of(),
                                        Map.of()
                                )
                        ).build()
        );
    }

    static void main() {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        root.setLevel(Level.TRACE);

        LLMToolDependentAdaptor aiAdapter = new OpenAiToolAdaptorTest().openAiAdapter;
        aiAdapter.registerTools(getTools());
        aiAdapter.registerExecuteTool(
                toolRequest -> {
                    if (toolRequest.name().equals("Calculate_cosine")) {
                        return String.valueOf(Math.cos(Double.parseDouble(toolRequest.arguments().get("angleInRadians").toString())));
                    } else if (toolRequest.name().equals("Calculate_sine"))
                        return String.valueOf(Math.sin(Double.parseDouble(toolRequest.arguments().get("angleInRadians").toString())));
                    else throw new UnsupportedOperationException("Tool not defined " + toolRequest);
                }
        );

        log.info("All Tool registration Completed");

        /*log.info(
                aiAdapter.request(
                        LLMToolDependentAdaptor.Request.builder()
                                .conversations(Arrays.asList(
                                        Message.systemMessage("you are a Calculator, use tools to calculate values"),
                                        Message.userMessage("give me sin and cos value of 1.544")
                                ))
                                .build()
                ).toString()
        );*/


        aiAdapter.requestStream(
                LLMToolDependentAdaptor.Request.builder()
                        .conversations(Arrays.asList(
                                Message.systemMessage("you are a Calculator, use tools to calculate values"),
                                Message.userMessage("give me sin and cos value of 1.544")
                        ))
                        .build()
        ).subscribe(event -> {
            if (event instanceof LLMToolDependentAdaptor.StreamEvent.Token token) {
                log.info(token.text()); // streaming text
            } else if (event instanceof LLMToolDependentAdaptor.StreamEvent.Completed(
                    LLMToolDependentAdaptor.Response response
            )) {
                log.info("FINAL RESPONSE OBJECT");
                log.info(response.toString());
            }
        });

    }
}
