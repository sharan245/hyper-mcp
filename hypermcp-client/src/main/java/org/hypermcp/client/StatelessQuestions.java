package org.hypermcp.client;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import lombok.NonNull;
import org.hypermcp.llm.api.LLMToolDependentAdaptor;
import org.hypermcp.llm.api.LLMToolIndependentAdaptor;
import org.hypermcp.llm.api.Message;
import org.hypermcp.model.HyperMcpStructuredResponse;
import org.springframework.stereotype.Component;
import reactor.core.publisher.Flux;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

@Component
public class StatelessQuestions {
    private final LLMToolDependentAdaptor llmToolDependentAdaptor;
    private final LLMToolIndependentAdaptor llmToolIndependentAdaptor;


    public StatelessQuestions(
            LLMToolDependentAdaptor llmToolDependentAdaptor,
            LLMToolIndependentAdaptor llmToolIndependentAdaptor
    ) {
        this.llmToolDependentAdaptor = llmToolDependentAdaptor;
        this.llmToolIndependentAdaptor = llmToolIndependentAdaptor;
    }

    public <T extends HyperMcpStructuredResponse> LLMToolIndependentAdaptor.StructuredOutputResponse<T> answerWithOutTools(
            @NonNull String question,
            @NonNull Class<T> responseFormat) {
        return llmToolIndependentAdaptor.toolIndependentStructuredOutput(
                LLMToolIndependentAdaptor.StructuredOutputRequest.<T>builder()
                        .conversations(Collections.singletonList(
                                Message.userMessage(question)
                        ))
                        .responseFormat(responseFormat).build()
        );
    }

    public <T extends HyperMcpStructuredResponse> LLMToolIndependentAdaptor.StructuredOutputResponse<T> answerWithOutTools(
            @NonNull String systemMessage,
            @NonNull String question,
            @NonNull Class<T> responseFormat) {
        return llmToolIndependentAdaptor.toolIndependentStructuredOutput(
                LLMToolIndependentAdaptor.StructuredOutputRequest.<T>builder()
                        .conversations(Arrays.asList(
                                Message.systemMessage(systemMessage),
                                Message.userMessage(question)
                        ))
                        .responseFormat(responseFormat).build()
        );
    }

    public LLMToolIndependentAdaptor.Response answerWithOutTools(
            @NonNull String systemMessage,
            @NonNull String question) {
        return llmToolIndependentAdaptor.toolIndependentRequest(
                LLMToolIndependentAdaptor.Request.builder()
                        .conversations(Arrays.asList(
                                Message.systemMessage(systemMessage),
                                Message.userMessage(question)
                        )).build()
        );
    }

    public LLMToolIndependentAdaptor.Response answerWithOutTools(
            @NonNull String question) {
        return llmToolIndependentAdaptor.toolIndependentRequest(
                LLMToolIndependentAdaptor.Request.builder()
                        .conversations(Collections.singletonList(
                                Message.userMessage(question)
                        )).build()
        );
    }

    public LLMToolIndependentAdaptor.Response answerWithOutTools(
            @NonNull List<Message<String>> messageList) {
        return llmToolIndependentAdaptor.toolIndependentRequest(
                LLMToolIndependentAdaptor.Request.builder()
                        .conversations(messageList).build()
        );
    }

    public LLMToolDependentAdaptor.Response answer(
            @NonNull List<Message<String>> messageList) {
        if (messageList.isEmpty()) {
            throw new UnsupportedOperationException("messageList cannot be empty");
        }
        return llmToolDependentAdaptor.request(
                LLMToolDependentAdaptor.Request.builder()
                        .conversations(messageList).build()
        );
    }

    public Flux<LLMToolDependentAdaptor.StreamEvent> streamAnswer(
            @NonNull List<Message<String>> messageList) {
        if (messageList.isEmpty()) {
            throw new UnsupportedOperationException("messageList cannot be empty");
        }

        return llmToolDependentAdaptor.requestStream(
                LLMToolDependentAdaptor.Request.builder()
                        .conversations(messageList).build()
        );
    }

    public Flux<LLMToolDependentAdaptor.StreamEvent> streamAnswer(
            @NonNull String systemMessage,
            @NonNull String question) {
        return llmToolDependentAdaptor.requestStream(
                LLMToolDependentAdaptor.Request.builder()
                        .conversations(Arrays.asList(
                                Message.systemMessage(systemMessage),
                                Message.userMessage(question)
                        )).build()
        );
    }

    public Flux<LLMToolDependentAdaptor.StreamEvent> streamAnswer(
            @NonNull String question) {
        return llmToolDependentAdaptor.requestStream(
                LLMToolDependentAdaptor.Request.builder()
                        .conversations(Collections.singletonList(
                                Message.userMessage(question)
                        )).build()
        );
    }

    public LLMToolDependentAdaptor.Response answer(
            @NonNull String question) {
        return llmToolDependentAdaptor.request(
                LLMToolDependentAdaptor.Request.builder()
                        .conversations(Collections.singletonList(
                                Message.userMessage(question)
                        )).build()
        );
    }

    public LLMToolDependentAdaptor.Response answer(
            @NonNull String systemMessage,
            @NonNull String question) {
        return llmToolDependentAdaptor.request(
                LLMToolDependentAdaptor.Request.builder()
                        .conversations(Arrays.asList(
                                Message.systemMessage(systemMessage),
                                Message.userMessage(question)
                        )).build()
        );
    }
}
