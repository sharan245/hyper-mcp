package org.hypermcp.llm.openai.adaptor.toolIndependentAdaptor;

import com.openai.models.responses.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.llm.api.LLMToolIndependentAdaptor;
import org.hypermcp.llm.api.Message;
import org.hypermcp.llm.openai.Properties;
import org.hypermcp.llm.openai.adaptor.OpenAiAdaptorUtil;
import org.hypermcp.llm.openai.serializer.SchemaSerializer;
import org.hypermcp.model.HyperMcpStructuredResponse;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class OpenAiToolIndependentAdaptor implements LLMToolIndependentAdaptor {

    private final Properties properties;
    private final SchemaSerializer schemaSerializer;
    private final OpenAiAdaptorUtil openAiAdaptorUtil;

    public OpenAiToolIndependentAdaptor(
            Properties properties,
            SchemaSerializer schemaSerializer,
            OpenAiAdaptorUtil openAiAdaptorUtil
    ) {
        this.properties = properties;
        this.schemaSerializer = schemaSerializer;
        this.openAiAdaptorUtil = openAiAdaptorUtil;
    }


    @Override
    public Response toolIndependentRequest(
            @NonNull LLMToolIndependentAdaptor.Request request) {

        List<ResponseInputItem> inputItems = openAiAdaptorUtil.createInitialConversation(request.previousConversationsId(), request.conversations());

        if (log.isTraceEnabled()) {
            log.trace("input:" + inputItems);
        }

        com.openai.models.responses.Response response = openAiAdaptorUtil.streamAsyncAccumulatedAnswerFromOpenAi(
                ResponseCreateParams.builder()
                        .inputOfResponse(inputItems)
                        .previousResponseId(Optional.ofNullable(request.previousConversationsId()))
                        .model(properties.getModel())
                        .build()
        ).response();

        if (log.isTraceEnabled()) {
            log.trace("output:" + response);
        }
        Message<String> responseMsg = Message.assistantMessage(response.output().getFirst().asMessage().content().getFirst().asOutputText().text());
        List<Message<String>> conversations = new ArrayList<>(request.conversations());
        conversations.add(responseMsg);

        return Response.builder()
                .llmResponse(responseMsg)
                .conversations(conversations)
                .conversationsId(response.id())
                .build();
    }


    @Override
    public <T extends HyperMcpStructuredResponse> StructuredOutputResponse<T> toolIndependentStructuredOutput(
            @NonNull LLMToolIndependentAdaptor.StructuredOutputRequest<T> request) {
        List<ResponseInputItem> inputItems = openAiAdaptorUtil.createInitialConversation(request.previousConversationsId(), request.conversations());

        if (log.isTraceEnabled()) {
            log.trace("input: {}", inputItems);
        }

        StructuredResponse<T> response = openAiAdaptorUtil.streamAsyncAccumulatedAnswerFromOpenAi(
                ResponseCreateParams.builder()
                        .inputOfResponse(inputItems)
                        .model(properties.getModel())
                        .text(buildStructuredResponseText(request.responseFormat()))
                        .build()
        ).response(request.responseFormat());

        if (log.isTraceEnabled()) {
            log.trace("output: {}", response);
        }

        StructuredResponseOutputMessage<T> structuredResponseOutputMessage = response.output().getFirst().asMessage();
        Message<String> rawResponse = Message.assistantMessage(structuredResponseOutputMessage.rawMessage().content().getFirst().asOutputText().text());

        List<Message<String>> conversations = new ArrayList<>(request.conversations());
        conversations.add(rawResponse);

        return StructuredOutputResponse.<T>builder()
                .llmResponse(Message.assistantMessage(structuredResponseOutputMessage.content().getFirst().asOutputText()))
                .conversations(conversations)
                .llmRawResponse(rawResponse)
                .conversationsId(response.id())
                .build();
    }


    private ResponseTextConfig buildStructuredResponseText(Class<?> classRef) {
        return ResponseTextConfig.builder().format(
                ResponseFormatTextJsonSchemaConfig.builder()
                        .name(classRef.getSimpleName())
                        .strict(true)
                        .schema(schemaSerializer.generateSchema(classRef))
                        .build()
        ).build();
    }

}
