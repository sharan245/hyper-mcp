package org.hypermcp.llm.openai.adaptor.toolIndependentAdaptor;

import ch.qos.logback.classic.Level;
import ch.qos.logback.classic.Logger;
import java.util.Arrays;
import java.util.List;
import lombok.Getter;
import lombok.Setter;
import lombok.ToString;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.llm.api.LLMToolIndependentAdaptor;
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
public class OpenAiAdaptorTest {
    Properties properties;
    OpenAiConfiguration openAiConfiguration;
    OpenAiToolIndependentAdaptor openAiAdapter;

    private OpenAiAdaptorTest() {
        properties = new Properties();
        properties.setApiKey("sk-proj-....");
        properties.setModel("gpt-4.1-nano");
        properties.setBaseUrl("https://api.openai.com/v1");
        properties.setLlmRequestTimeOutInSec(10);

        openAiConfiguration = new OpenAiConfiguration(properties);

        openAiAdapter = new OpenAiToolIndependentAdaptor(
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

    static void main() {
        Logger root = (Logger) LoggerFactory.getLogger(org.slf4j.Logger.ROOT_LOGGER_NAME);
        root.setLevel(Level.TRACE);

        LLMToolIndependentAdaptor aiAdapter = new OpenAiAdaptorTest().openAiAdapter;

        log.info(
                aiAdapter.toolIndependentRequest(
                        LLMToolIndependentAdaptor.Request.builder()
                                .conversations(Arrays.asList(
                                        Message.systemMessage("you are a library"),
                                        Message.userMessage("Hi what are you")
                                ))
                                .build()
                ).toString()
        );

        log.info(
                aiAdapter.toolIndependentStructuredOutput(
                        LLMToolIndependentAdaptor.StructuredOutputRequest.<BookList>builder()
                                .conversations(Arrays.asList(
                                        Message.systemMessage("you are a library"),
                                        Message.userMessage("List some famous late twentieth century novels.")
                                ))
                                .responseFormat(BookList.class)
                                .build()
                ).toString()
        );

    }
}
