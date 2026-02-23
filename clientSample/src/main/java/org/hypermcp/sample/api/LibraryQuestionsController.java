package org.hypermcp.sample.api;

import lombok.NonNull;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.client.ConversationalQuestions;
import org.hypermcp.llm.api.LLMToolDependentAdaptor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

/**
 * Created by: Sharan MH
 * on: 23/02/26
 */

@Slf4j
@RestController
@RequestMapping("/api/library")
public class LibraryQuestionsController {

    private static final String DEFAULT_SYSTEM_MESSAGE = "you are a library";

    private final ConversationalQuestions conversationalQuestions;

    public LibraryQuestionsController(ConversationalQuestions conversationalQuestions) {
        this.conversationalQuestions = conversationalQuestions;
    }

    @PostMapping("/answer")
    public LLMToolDependentAdaptor.Response answer(@RequestBody LibraryQuestionRequest request) {
        return conversationalQuestions
                .build(request.conversationId(), DEFAULT_SYSTEM_MESSAGE)
                .answer(request.question());
    }

    @PostMapping(value = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<LLMToolDependentAdaptor.StreamEvent>> streamAnswer(
            @RequestBody LibraryQuestionRequest request) {
        return conversationalQuestions
                .build(request.conversationId(), DEFAULT_SYSTEM_MESSAGE)
                .streamAnswer(request.question())
                .map(event -> ServerSentEvent.<LLMToolDependentAdaptor.StreamEvent>builder()
                        .event(event.getClass().getSimpleName())
                        .data(event)
                        .build()
                );
    }

    public record LibraryQuestionRequest(@NonNull String conversationId, @NonNull String question) {
    }

}
