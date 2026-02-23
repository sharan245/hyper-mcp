package org.hypermcp.llm.openai.adaptor;

import com.openai.client.OpenAIClientAsync;
import com.openai.core.RequestOptions;
import com.openai.core.http.AsyncStreamResponse;
import com.openai.helpers.ResponseAccumulator;
import com.openai.models.responses.ResponseCreateParams;
import com.openai.models.responses.ResponseInputItem;
import com.openai.models.responses.ResponseStreamEvent;
import java.util.ArrayList;
import java.util.List;
import lombok.extern.slf4j.Slf4j;
import org.hypermcp.llm.api.Message;
import org.hypermcp.llm.openai.serializer.MessageSerializer;
import org.springframework.stereotype.Component;

/**
 * Created by: Sharan MH
 * on: 22/02/26
 */

@Slf4j
@Component
public class OpenAiAdaptorUtil {
    private final OpenAIClientAsync openAIClientAsync;
    private final RequestOptions openAiRequestOptions;

    public OpenAiAdaptorUtil(
            OpenAIClientAsync openAIClientAsync,
            RequestOptions openAiRequestOptions
    ) {
        this.openAIClientAsync = openAIClientAsync;
        this.openAiRequestOptions = openAiRequestOptions;
    }

    public List<ResponseInputItem> createInitialConversation(
            String previousConversationId,
            List<Message<String>> conversations
    ) {
        List<ResponseInputItem> inputItems = new ArrayList<>();

        if (previousConversationId != null) {
            inputItems.add(MessageSerializer.inputMessage(conversations.getLast()));
        } else {
            conversations.forEach(msg -> inputItems.add(MessageSerializer.inputMessage(msg)));
        }

        return inputItems;
    }


    public ResponseAccumulator streamAsyncAccumulatedAnswerFromOpenAi(ResponseCreateParams createParams) {
        ResponseAccumulator responseAccumulator = ResponseAccumulator.create();
        var responses = openAIClientAsync.responses().createStreaming(createParams, openAiRequestOptions);

        if (log.isTraceEnabled()) {
            log.trace("Request: {}", createParams);

            responses.subscribe(event -> {
                responseAccumulator.accumulate(event);
                log.trace(event.toString());
            });

        } else {
            responses.subscribe(responseAccumulator::accumulate);
        }

        responses.onCompleteFuture().join();
        if (log.isTraceEnabled()) {
            log.trace("Response {}", responseAccumulator.response());
        }

        return responseAccumulator;
    }

    public AsyncStreamResponse<ResponseStreamEvent> streamAsyncAnswerFromOpenAi(ResponseCreateParams createParams) {
        if (log.isTraceEnabled()) {
            log.trace("Request: {}", createParams);
        }
        return openAIClientAsync.responses().createStreaming(createParams, openAiRequestOptions);
    }
}
